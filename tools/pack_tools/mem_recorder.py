#!/usr/bin/env python3
"""Records where the memory of the running game goes, from outside the game (reads /proc only).

Every second: RSS and system memory. Every 5 s and at each jump: RSS split by kind of mapping.
At a jump (JUMP_MB within JUMP_WINDOW s) it also asks the JVM, through its attach socket, for the heap
numbers and a thread dump, which show what was running. Nothing is changed in the game.
Once, HISTOGRAM_AT seconds after the start or as soon as the PC reaches CRITICAL_PCT of RAM, it asks for the class
histogram of live objects (the game stops for about 2 s) and for the JVM's own native memory summary.
Output: logs/mem/<start>.tsv, <start>-jumpN.txt and <start>-heap.txt, last KEEP sessions. Compare the times with logs/latest.log.
It runs all the time as the user service pipinha-mem-recorder (install: tools/pack_tools/install_mem_recorder.sh).
  python3 -I tools/pack_tools/mem_recorder.py <instance dir> [hours to wait for games, default: forever]
"""
import os
import re
import signal
import socket
import sys
import time
from collections import deque
from pathlib import Path

JUMP_MB, JUMP_WINDOW, JUMP_PAUSE, MAX_JUMPS = 500, 10, 20, 12
SPLIT_EVERY = 5
HISTOGRAM_AT, HISTOGRAM_LINES = 900, 400
CRITICAL_PCT = 90       # the game may be closed at 95%, so the picture is taken before that
KEEP = 20               # sessions kept in logs/mem
HEAP_END = 0x800000000   # zero-based compressed oops: the heap ends at 32 GB, class space comes after
KINDS = ["heap", "class", "code", "arena", "anon", "nvidia", "file", "shm"]


def find_game(marker):
    for p in Path("/proc").iterdir():
        if p.name.isdigit():
            try:
                cmd = (p / "cmdline").read_bytes().split(b"\0")
            except OSError:
                continue
            xmx = next((c for c in cmd if c.startswith(b"-Xmx")), None)
            # the Crash Assistant helper is also a Java process of this instance, but has no --gameDir
            game = b"--gameDir" in cmd or marker == b"memtestmarker"
            if xmx and game and cmd[0].endswith(b"java") and marker in b"\0".join(cmd):
                n, unit = re.match(rb"-Xmx(\d+)([mgMG])", xmx).groups()
                return int(p.name), int(n) << (30 if unit in b"gG" else 20)
    return None


def status(pid):
    d = dict(re.findall(r"^(\w+):\s+(.*)$", Path(f"/proc/{pid}/status").read_text(), re.M))
    return {k: int(d[k].split()[0]) // 1024 for k in ("VmRSS", "VmSwap")} | {"ns": d["NSpid"].split()[-1]}


def system():
    d = dict(re.findall(r"^(\w+):\s+(\d+)", Path("/proc/meminfo").read_text(), re.M))
    return (int(d["MemTotal"]) - int(d["MemAvailable"])) // 1024, (int(d["SwapTotal"]) - int(d["SwapFree"])) // 1024


def total_ram():
    return int(re.search(r"^MemTotal:\s+(\d+)", Path("/proc/meminfo").read_text(), re.M)[1]) // 1024


def prune(out):
    """Drops the recordings of the oldest sessions."""
    for old in sorted(out.glob("????-??-??_??-??-??.tsv"))[:-KEEP]:
        for f in out.glob(old.stem + "*"):
            f.unlink()


def split(pid, xmx):
    """(MB per kind, {start: (MB, name)} of every mapping)."""
    out, maps, kind, start, name = dict.fromkeys(KINDS, 0), {}, "anon", 0, ""
    for line in Path(f"/proc/{pid}/smaps").read_text(errors="replace").splitlines():
        m = re.match(r"([0-9a-f]+)-([0-9a-f]+) (\S+) \S+ \S+ \d+\s*(.*)", line)
        if m:
            start, end, perm, name = int(m[1], 16), int(m[2], 16), m[3], m[4]
            if "nvidia" in name:
                kind = "nvidia"
            elif name.startswith("/") and ("memfd:" in name or "/dev/shm" in name or "SYSV" in name):
                kind = "shm"
            elif name.startswith("/"):
                kind = "file"
            elif HEAP_END - xmx - (1 << 26) <= start < HEAP_END:
                kind = "heap"
            elif HEAP_END <= start < HEAP_END + (3 << 30):
                kind = "class"
            elif "x" in perm:
                kind = "code"
            elif name == "[heap]" or (start % (1 << 26) == 0 and end - start <= 1 << 26):
                kind = "arena"   # glibc malloc
            else:
                kind = "anon"    # jemalloc (LWJGL), direct buffers, metaspace, stacks, driver
        elif line.startswith("Rss:"):
            kb = int(line.split()[1])
            out[kind] += kb
            maps[start] = (kb // 1024, f"{kind} {name}")
    return {k: v // 1024 for k, v in out.items()}, maps


def ask_jvm(pid, ns, *command, timeout=10):
    """HotSpot attach protocol, by hand: the JRE of the launcher has no jcmd."""
    sock = Path(f"/proc/{pid}/root/tmp/.java_pid{ns}")
    if not sock.exists():
        flag = Path(f"/proc/{pid}/root/tmp/.attach_pid{ns}")
        flag.touch()
        try:
            os.kill(pid, signal.SIGQUIT)
            for _ in range(50):
                if sock.exists():
                    break
                time.sleep(0.1)
        finally:
            flag.unlink(missing_ok=True)
    with socket.socket(socket.AF_UNIX) as s:
        s.settimeout(timeout)
        s.connect(str(sock))
        args = (list(command) + ["", "", ""])[:4]
        s.sendall(b"1\0" + b"".join(a.encode() + b"\0" for a in args))
        data = b""
        while chunk := s.recv(65536):
            data += chunk
    return data.decode(errors="replace")


def record(pid, xmx, out):
    stamp = time.strftime("%Y-%m-%d_%H-%M-%S")
    recent, last_maps, last_split, last_jump, jumps = deque(), {}, 0, 0, 0
    begin, histogram_done, ram = time.time(), False, total_ram()
    with open(out / f"{stamp}.tsv", "w", buffering=1) as f:
        f.write(f"# pid {pid} xmx {xmx >> 20} MB\ntime\trss\tswap\tsys_used\tsys_swap\t" + "\t".join(KINDS) + "\n")
        while True:
            now = time.time()
            try:
                st = status(pid)
                used, swap = system()
                total = st["VmRSS"] + st["VmSwap"]
                recent.append((now, total))
                while now - recent[0][0] > JUMP_WINDOW:
                    recent.popleft()
                grown = total - min(t for _, t in recent)
                jump = grown >= JUMP_MB and now - last_jump > JUMP_PAUSE and jumps < MAX_JUMPS
                parts = None
                if jump or now - last_split >= SPLIT_EVERY:
                    parts, maps = split(pid, xmx)
                    last_split = now
                row = [time.strftime("%H:%M:%S"), st["VmRSS"], st["VmSwap"], used, swap]
                f.write("\t".join(map(str, row + ([parts[k] for k in KINDS] if parts else []))) + "\n")
                if jump:
                    jumps, last_jump = jumps + 1, now
                    big = sorted(((mb - last_maps.get(a, (0, ""))[0], a, mb, n) for a, (mb, n) in maps.items()), reverse=True)
                    with open(out / f"{stamp}-jump{jumps}.txt", "w", buffering=1) as j:
                        j.write(f"{row[0]} +{grown} MB in {JUMP_WINDOW} s, rss {row[1]} swap {row[2]}\n{parts}\n\nmappings that grew:\n")
                        j.writelines(f"+{d} MB at {a:x} (now {mb}) {n}\n" for d, a, mb, n in big[:25] if d > 0)
                        for command in (("jcmd", "GC.heap_info"), ("jcmd", "VM.native_memory summary"), ("threaddump",)):
                            try:
                                j.write(f"\n== {' '.join(command)}\n{ask_jvm(pid, st['ns'], *command)}\n")
                            except OSError as err:
                                j.write(f"\n== {command}: {err}\n")
                if parts:
                    last_maps = maps
                if not histogram_done and (now - begin >= HISTOGRAM_AT or used * 100 >= ram * CRITICAL_PCT):
                    histogram_done = True
                    try:
                        text = ask_jvm(pid, st["ns"], "jcmd", "GC.class_histogram", timeout=120).splitlines()
                        text = text[:HISTOGRAM_LINES] + text[-1:]
                        text += ["", "== native memory of the JVM", ask_jvm(pid, st["ns"], "jcmd", "VM.native_memory summary")]
                    except OSError as err:
                        text = [f"histogram failed: {err}"]
                    (out / f"{stamp}-heap.txt").write_text(f"{row[0]}\n" + "\n".join(text) + "\n")
            except (FileNotFoundError, ProcessLookupError, KeyError):
                f.write(f"# game ended {time.strftime('%H:%M:%S')}\n")
                return
            time.sleep(max(0.05, 1 - (time.time() - now)))


def main():
    root = Path(sys.argv[1]).resolve()
    until = time.time() + float(sys.argv[2]) * 3600 if len(sys.argv) > 2 else float("inf")
    marker = (sys.argv[3] if len(sys.argv) > 3 else root.name).encode()
    out = root / "logs/mem"
    out.mkdir(parents=True, exist_ok=True)
    while time.time() < until:
        game = find_game(marker)
        if game:
            prune(out)
            record(*game, out)
        time.sleep(3)


if __name__ == "__main__":
    main()

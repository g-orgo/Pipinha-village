"""Lists writes to `global.x` in server and client scripts. KubeJS 2101 refuses them and stops the whole
script there; use global.runtime.x (startup_scripts/000_port_runtime.js). Exit code 1 when it finds one.
Usage: python3 -I tools/pack_tools/check_global_writes.py"""
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2] / "kubejs"
WRITE = re.compile(r"^(?!\s*//).*(?<![\w.$])global(\.\w+|\[[^\]]+\])\s*(=(?![=>])|\+=|-=|\+\+|--)")
found = 0
for folder in ("server_scripts", "client_scripts"):
    for script in sorted((ROOT / folder).rglob("*.js")):
        for number, line in enumerate(script.read_text(encoding="utf-8").splitlines(), 1):
            if WRITE.search(line):
                found += 1
                print("%s:%d: %s" % (script.relative_to(ROOT), number, line.strip()[:120]))
print("writes to global:", found)
sys.exit(1 if found else 0)

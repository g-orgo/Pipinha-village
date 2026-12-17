"""Desloca posicoes absolutas de um conjunto de chunks em um save de Minecraft 1.21.1 (overworld).

Uma posicao (x, y, z) cujo chunk (floor(x) >> 4, floor(z) >> 4) esta no conjunto S e cujo y
esta em [ys, 320) recebe y += n. Cobre: compounds com X/Y/Z (ou x/y/z, ou prefixo PX/PY/PZ),
int arrays de 3, listas Pos de 3 numeros e longs empacotados como BlockPos. Os registros de
POI sao regrupados por secao depois do deslocamento. Os arquivos sao lidos com nbtmini e
regravados com as funcoes de regen_chunks. Nada e gravado em modo dry.
"""
import glob
import gzip
import math
import os
import struct
import sys
import zlib
from collections import Counter

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

from nbtmini import NBTReader  # noqa: E402
from regen_chunks import rewrite, _enc_str, _enc_payload, chunks_of  # noqa: E402

NUM_TYPES = (1, 2, 3, 4, 5, 6)
OVERWORLD = 'minecraft:overworld'
PACKED_SKIP_WORDS = ('UUID', 'Seed', 'Time', 'time')
PAIR_SKIP_LISTS = ('Motion', 'Rotation')


def _in_chunks(x, z, S):
    return (math.floor(x) >> 4, math.floor(z) >> 4) in S


def _is_pos(x, y, z, S, ys):
    return _in_chunks(x, z, S) and ys <= y < 320


def _shift_y(tid, y, n):
    # keep the original numeric type: float tags (5, 6) stay float
    if tid in (5, 6):
        return float(y) + n
    return y + n


def _unpack_block(v):
    x = v >> 38
    z = (v >> 12) & 0x3FFFFFF
    if z >= 1 << 25:
        z -= 1 << 26
    y = v & 0xFFF
    if y >= 2048:
        y -= 4096
    return x, y, z


def _pack_block(x, y, z):
    v = ((x & 0x3FFFFFF) << 38) | ((z & 0x3FFFFFF) << 12) | (y & 0xFFF)
    if v >= 1 << 63:
        v -= 1 << 64
    return v


def _join(path, key):
    if path == '' or path.endswith(':'):
        return path + key
    return path + '/' + key


def _shift_value(tid, val, key, path, S, ys, n, stats):
    """Shifts one tag value. key is the name of the enclosing compound entry (None for list items)."""
    if tid == 10:
        return _shift_compound(val, path, S, ys, n, stats, frozenset())
    if tid == 9:
        et, items = val
        if et in (3, 6) and key is not None and key not in PAIR_SKIP_LISTS and len(items) == 3:
            x, y, z = items
            if _is_pos(x, y, z, S, ys):
                stats[path + '{Pos}'] += 1
                return (et, [x, _shift_y(et, y, n), z])
            return (et, list(items))
        if et in (9, 10, 11):
            return (et, [_shift_value(et, it, None, path + '[]', S, ys, n, stats) for it in items])
        return (et, list(items))
    if tid == 11:
        if len(val) == 3 and _is_pos(val[0], val[1], val[2], S, ys):
            stats[path + '{int3}'] += 1
            return [val[0], val[1] + n, val[2]]
        return list(val)
    if tid == 4 and key is not None and not any(w in key for w in PACKED_SKIP_WORDS):
        x, y, z = _unpack_block(val)
        # packed BlockPos rule: chunk in S and -64 <= y < 320 (no ys bound, as specified)
        if _in_chunks(x, z, S) and -64 <= y < 320:
            stats[path + '{packed}'] += 1
            return _pack_block(x, y + n, z)
    return val


def _shift_compound(d, path, S, ys, n, stats, skip):
    """Shifts a compound. skip holds top-level keys (and prefix groups touching them) to leave alone."""
    new_y = {}
    triples = [(k[:-1], k, k[:-1] + 'Y', k[:-1] + 'Z') for k in d if k.endswith('X')]
    triples.append(('', 'x', 'y', 'z'))
    for prefix, kx, ky, kz in triples:
        if kx not in d or ky not in d or kz not in d:
            continue
        if any(k in skip for k in (kx, ky, kz)):
            continue
        if any(d[k][0] not in NUM_TYPES for k in (kx, ky, kz)):
            continue
        x, y, z = d[kx][1], d[ky][1], d[kz][1]
        if not _is_pos(x, y, z, S, ys):
            continue
        label = prefix + ('xyz' if kx == 'x' else 'XYZ')
        stats[path + '{' + label + '}'] += 1
        new_y[ky] = _shift_y(d[ky][0], y, n)
    out = {}
    for key, (t, v) in d.items():
        if key in new_y:
            out[key] = (t, new_y[key])
        elif key in skip:
            out[key] = (t, v)
        else:
            out[key] = (t, _shift_value(t, v, key, _join(path, key), S, ys, n, stats))
    return out


def shift_tree(tid, val, S, ys, n, stats, prefix='', skip_keys=()):
    """Returns a shifted copy of a tag value; the input is not mutated.

    prefix is the category path used in stats (e.g. 'entities:'). skip_keys are top-level keys
    of the root compound that are copied unchanged (a prefix group is skipped if any of its keys is listed).
    """
    if tid == 10:
        return _shift_compound(val, prefix, S, ys, n, stats, frozenset(skip_keys))
    return _shift_value(tid, val, None, prefix, S, ys, n, stats)


def shift_poi_root(root, S, ys, n, stats):
    """Shifts POI records of a poi/*.mca root compound and regroups them by the new section y."""
    sections = root['Sections'][1]
    src = {}      # source section y -> Valid flag
    src_comp = {}  # source section y -> original section compound
    records = []
    for skey, (_, sec) in sections.items():
        sy = int(skey)
        valid = sec['Valid'][1] if 'Valid' in sec else 1
        src[sy] = valid
        src_comp[sy] = sec
        if 'Records' in sec:
            for rec in sec['Records'][1][1]:
                records.append((valid, rec))
    out_recs = {}
    out_valid = {sy: (0 if v == 0 else 1) for sy, v in src.items()}
    for valid, rec in records:
        x, y, z = rec['pos'][1]
        if _is_pos(x, y, z, S, ys):
            y += n
            stats['poi:Sections/Records[]/pos{int3}'] += 1
            rec = dict(rec)
            rec['pos'] = (11, [x, y, z])
        ny = y >> 4
        out_recs.setdefault(ny, []).append(rec)
        out_valid.setdefault(ny, 1)
        if valid == 0:
            out_valid[ny] = 0
    new_sections = {}
    for sy in sorted(set(src) | set(out_valid)):
        comp = dict(src_comp.get(sy, {}))
        comp['Valid'] = (1, out_valid.get(sy, 1))
        comp['Records'] = (9, (10, out_recs.get(sy, [])))
        new_sections[str(sy)] = (10, comp)
    new_root = dict(root)
    new_root['Sections'] = (10, new_sections)
    return new_root


def _encode_chunk(name, tid, root):
    comp = zlib.compress(bytes([tid]) + _enc_str(name or '') + _enc_payload(tid, root))
    return struct.pack('>I', len(comp) + 1) + bytes([2]) + comp


def shift_region_dir(save, sub, S, ys, n, stats, dry, only_S=False, poi=False):
    """Shifts every chunk of <save>/<sub>/r.*.mca. Returns the files that have changes.

    Rewrites a file only once and only when some chunk changed. Nothing is written when dry.
    only_S limits the work to chunks (cx, cz) in S. poi selects the POI record shifter.
    """
    changed_files = []
    for path in sorted(glob.glob(os.path.join(save, sub, 'r.*.mca'))):
        if os.path.getsize(path) == 0:
            continue
        parts = os.path.basename(path).split('.')
        rx, rz = int(parts[1]), int(parts[2])
        with open(path, 'rb') as f:
            raw = f.read()
        repl = {}
        for i, off, ln in chunks_of(raw):
            cx, cz = rx * 32 + (i & 31), rz * 32 + (i >> 5)
            if only_S and (cx, cz) not in S:
                continue
            if raw[off + 4] != 2:
                stats['skipped_compression:' + sub] += 1
                continue
            name, tid, root = NBTReader(zlib.decompress(raw[off + 5:off + 4 + ln])).read_tag()
            local = Counter()
            if poi:
                new_root = shift_poi_root(root, S, ys, n, local)
            else:
                new_root = shift_tree(tid, root, S, ys, n, local, prefix=sub + ':')
            if not local:
                continue
            stats.update(local)
            repl[i] = _encode_chunk(name, tid, new_root)
        if repl:
            changed_files.append(path)
            if not dry:
                rewrite(path, raw, set(), repl)
    return changed_files


def _shift_player(player, S, ys, n, stats, prefix):
    """Player compound: Pos only in the overworld, Spawn* only when SpawnDimension is absent or overworld."""
    skip = []
    dim = player['Dimension'][1] if 'Dimension' in player else None
    if dim != OVERWORLD:
        skip.append('Pos')
    if 'SpawnDimension' in player and player['SpawnDimension'][1] != OVERWORLD:
        skip += ['SpawnX', 'SpawnY', 'SpawnZ']
    return shift_tree(10, player, S, ys, n, stats, prefix=prefix, skip_keys=skip)


def _shift_data_root(rel, root, S, ys, n, stats):
    if rel in ('level.dat', 'level.dat_old'):
        data_tid, data = root['Data']
        if 'Player' not in data:
            return shift_tree(10, root, S, ys, n, stats, prefix=rel + ':')
        player_tid, player = data['Player']
        rest_data = {k: v for k, v in data.items() if k != 'Player'}
        rest = dict(root)
        rest['Data'] = (data_tid, rest_data)
        new = shift_tree(10, rest, S, ys, n, stats, prefix=rel + ':')
        new_data = dict(new['Data'][1])
        new_data['Player'] = (player_tid, _shift_player(player, S, ys, n, stats, rel + ':Data/Player'))
        new['Data'] = (data_tid, new_data)
        return new
    if rel.startswith('playerdata/'):
        return _shift_player(root, S, ys, n, stats, rel + ':')
    return shift_tree(10, root, S, ys, n, stats, prefix=rel + ':')


def _data_files(save):
    out = [os.path.join(save, 'level.dat'), os.path.join(save, 'level.dat_old'),
           os.path.join(save, 'kubejs_persistent_data.nbt')]
    out += sorted(glob.glob(os.path.join(save, 'playerdata', '*.dat')))
    out += sorted(glob.glob(os.path.join(save, 'playerdata', '*.dat_old')))
    out += sorted(glob.glob(os.path.join(save, 'data', '*.dat')))
    for dp, _, fns in os.walk(os.path.join(save, 'easy_npc')):
        out += [os.path.join(dp, f) for f in sorted(fns) if f.endswith('.nbt')]
    return [p for p in out if os.path.isfile(p) and os.path.getsize(p) > 0]


def shift_data_files(save, S, ys, n, stats, dry):
    """Shifts the loose NBT files of a save. Returns the files that have changes.

    Gzip files (magic 1f 8b) are written back gzip, the others raw. Unreadable files are counted
    in stats as skipped:<relpath>. Writes are atomic (tmp + os.replace). Nothing is written when dry.
    """
    changed_files = []
    for path in _data_files(save):
        rel = os.path.relpath(path, save).replace(os.sep, '/')
        with open(path, 'rb') as f:
            blob = f.read()
        gz = blob[:2] == b'\x1f\x8b'
        try:
            name, tid, root = NBTReader(gzip.decompress(blob) if gz else blob).read_tag()
            if tid != 10:
                raise ValueError('root is not a compound')
        except Exception:
            stats['skipped:' + rel] += 1
            continue
        local = Counter()
        new_root = _shift_data_root(rel, root, S, ys, n, local)
        if not local:
            continue
        stats.update(local)
        changed_files.append(path)
        if dry:
            continue
        payload = bytes([10]) + _enc_str(name or '') + _enc_payload(10, new_root)
        out = gzip.compress(payload) if gz else payload
        tmp = path + '.tmp'
        with open(tmp, 'wb') as f:
            f.write(out)
        os.replace(tmp, path)
    return changed_files

"""Adds the overhang posts of the vila_npc houses to generated houses already in a save.

Why: towns/overhang_posts.py gives the datapack parts logs under upper storeys that jut over open air
(the supports' wood, at the ends of the outer edge and every 3 blocks). Houses generated before that
change are already in the save, so their chunks get the same posts here.

Usage (from the instance root):
  python3 -I tools/pack_tools/retrofit_posts.py "saves/<save>" [--dry] [--base <git ref>]
--base is the git ref of the parts without the posts (default HEAD). Once the posts are committed,
pass the commit that came before them, or the diff comes out empty.

Method: the posts are the cells where the working tree part is a *_log[axis=y] and the base part was
air or *_support. A save chunk matches a part when, for one of the four rotations, at least 80% of the
part's structural blocks at y71..82 (ground and f1 slices, base ref) are found in the chunk with the same
block name. Air, lawn and plants, and decor or furniture (see IGNORED) are not counted on either side. A chunk is accepted only when every other
matching candidate would place the same posts. Posts go only into cells that are air or *_support now.
Only region/ is written, with heightmaps dropped and isLightOn cleared so the game relights the chunk.
Refuses to write while java runs, unless the save is outside the instance saves/ folder (copies).
"""
import argparse
import collections
import copy
import glob
import json
import os
import subprocess
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
from retrofit_hedges import read_region, write_region, decode, encode  # noqa: E402

ROOT = os.path.abspath(os.path.join(HERE, '..', '..'))
LOST = 'moonlight-global-datapacks/sunlit_towns/data/sunlit/lostcities/'
KIND_Y = {'ground': 71, 'f1': 77, 'top': 83}
MATCH_KINDS = ('ground', 'f1')
MATCH_Y = range(71, 83)
THRESHOLD = 0.8
MIN_KEYS = 40
# Not structure: decor, furniture, ground cover and plants. Only expected (part) names are checked
# against these, so a missing decor or lawn block never counts against a house.
IGNORED = ('door', 'chest', 'barrel', 'sign', 'bed', 'carpet', 'anvil', '_pot', 'lantern', 'cauldron',
           'grindstone', 'smithing', 'table', 'chair', 'shelf', 'cabinet', 'drawer', 'stool', 'bench',
           'couch', 'firewood', 'shutter', 'rail', 'crate', 'lamp', 'grass', 'dirt', 'podzol',
           'fern', 'flower', 'tulip', 'poppy', 'dandelion', 'allium', 'azalea', 'lily', 'sapling',
           'leaves', 'vine', 'moss', 'rooted', 'coarse', 'trapdoor', 'furniture')
AIR = ('minecraft:air', 'minecraft:cave_air', 'minecraft:void_air')
ROTATIONS = {
    'r0': lambda x, z: (x, z),
    'r90': lambda x, z: (15 - z, x),
    'r180': lambda x, z: (15 - x, 15 - z),
    'r270': lambda x, z: (z, 15 - x),
}


def split_block(b):
    """'ns:name[k=v,...]' -> (name, {k: v})."""
    if '[' not in b:
        return b, {}
    name, rest = b[:-1].split('[', 1)
    return name, dict(kv.split('=', 1) for kv in rest.split(',') if '=' in kv)


def base_name(b):
    if not b:
        return None
    n = split_block(b)[0]
    return None if n in AIR else n


def ignored(name):
    return any(w in name for w in IGNORED)


def load(rel, ref):
    """JSON at a git ref (ref=None reads the working tree); None when missing."""
    if ref is None:
        p = os.path.join(ROOT, rel)
        return json.load(open(p, encoding='utf-8')) if os.path.exists(p) else None
    r = subprocess.run(['git', '-C', ROOT, 'show', f'{ref}:{rel}'], capture_output=True, text=True)
    return json.loads(r.stdout) if r.returncode == 0 else None


def palmap(part, ref):
    rel = LOST + 'palettes/' + part['refpalette'].split(':', 1)[1] + '.json'
    d = load(rel, ref) or {}
    p = d.get('palette', d) if isinstance(d, dict) else d
    return {e['char']: e.get('block') for e in p if 'char' in e}


def cells(part, pal):
    for y, sl in enumerate(part['slices']):
        for z, row in enumerate(sl):
            for x, ch in enumerate(row):
                yield y, x, z, pal.get(ch)


def load_pairs(base):
    """(house, rotation prefix) -> {'match': [(x, z, y, name)], 'posts': [(x, z, y, block)]}, local coords."""
    pairs = {}
    for path in sorted(glob.glob(os.path.join(ROOT, LOST, 'parts', 'vila_npc_*', 'r*_*.json'))):
        house = os.path.basename(os.path.dirname(path))
        prefix, kind = os.path.basename(path)[:-5].split('_', 1)
        rel = os.path.relpath(path, ROOT)
        head, work = load(rel, base), load(rel, None)
        if head is None or work is None or kind not in KIND_Y:
            continue
        hp, wp = palmap(head, base), palmap(work, None)
        pr = pairs.setdefault((house, prefix), {'match': [], 'posts': []})
        y0 = KIND_Y[kind]
        for (y, x, z, hb), (_, _, _, wb) in zip(cells(head, hp), cells(work, wp)):
            hn = base_name(hb)
            if kind in MATCH_KINDS and hn and not ignored(hn):
                pr['match'].append((x, z, y0 + y, hn))
            if wb != hb and wb and base_name(wb) and base_name(wb).endswith('_log'):
                if split_block(wb)[1].get('axis') == 'y' and (hn is None or hn.endswith('_support')):
                    pr['posts'].append((x, z, y0 + y, wb))
    return {k: v for k, v in pairs.items() if v['match'] and len(v['match']) >= MIN_KEYS}


def name_of(p):
    d = p[1] if isinstance(p, tuple) else p
    return d['Name'][1]


def chunk_keys(root):
    """Set of (x, y, z, name) for the non-air blocks of the chunk at MATCH_Y (local x, z)."""
    keys = set()
    for s in root.get('sections', (9, (10, [])))[1][1]:
        if 'block_states' not in s:
            continue
        sy = s['Y'][1] * 16
        if sy > max(MATCH_Y) or sy + 15 < min(MATCH_Y):
            continue
        pal, idx = decode(s['block_states'][1])
        names = [name_of(p) for p in pal]
        for p, v in enumerate(idx):
            y = sy + (p >> 8)
            if y in MATCH_Y and names[v] not in AIR:
                keys.add((p & 15, y, (p >> 4) & 15, names[v]))
    return keys


def candidates(pairs):
    cand = []
    for key, pr in pairs.items():
        for tname, tf in ROTATIONS.items():
            ks = frozenset((tf(x, z)[0], y, tf(x, z)[1], n) for x, z, y, n in pr['match'])
            cand.append((key, tname, tf, ks, len(pr['match'])))
    return cand


def post_world(key, tf, pairs):
    return frozenset((tf(x, z)[0], y, tf(x, z)[1], b) for x, z, y, b in pairs[key]['posts'])


def find_or_add(pal, name, props):
    for i, p in enumerate(pal):
        d = p[1] if isinstance(p, tuple) else p
        have = {k: v[1] for k, v in d.get('Properties', (10, {}))[1].items()}
        if d['Name'][1] == name and have == props:
            return i
    d = {'Name': (8, name)}
    if props:
        d['Properties'] = (10, {k: (8, v) for k, v in props.items()})
    pal.append((10, d) if isinstance(pal[0], tuple) else d)
    return len(pal) - 1


def place(root, posts):
    """posts: (x, y, z, block) local. Returns (placed, skipped); edits root in place."""
    secs = {s['Y'][1]: s for s in root['sections'][1][1] if 'block_states' in s}
    placed = skipped = 0
    by_sec = collections.defaultdict(list)
    for x, y, z, blk in posts:
        if y >> 4 in secs:
            by_sec[y >> 4].append((x, y, z, blk))
        else:
            skipped += 1
    for sy, items in by_sec.items():
        s = secs[sy]
        pal, idx = decode(s['block_states'][1])
        pal, changed = list(pal), False
        for x, y, z, blk in items:
            p = ((y & 15) * 16 + z) * 16 + x
            cur = name_of(pal[idx[p]])
            if cur not in AIR and not cur.endswith('_support'):
                skipped += 1
                continue
            name, props = split_block(blk)
            idx[p] = find_or_add(pal, name, props)
            placed += 1
            changed = True
        if changed:
            s['block_states'] = (10, encode(pal, idx))
    return placed, skipped


def game_running():
    return subprocess.run(['pgrep', '-x', 'java'], capture_output=True).returncode == 0


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument('save')
    ap.add_argument('--dry', action='store_true')
    ap.add_argument('--base', default='HEAD')
    args = ap.parse_args()
    save = os.path.abspath(args.save)
    saves = os.path.join(ROOT, 'saves') + os.sep
    if not args.dry and game_running() and save.startswith(saves):
        sys.exit('refused: java is running and the save is inside saves/ (close the game or use a copy)')

    pairs = load_pairs(args.base)
    cand = candidates(pairs)
    print(f'parts with posts or match keys: {len(pairs)} houses-rotations, {len(cand)} candidates')
    regions = {}
    matched, ambiguous, unmatched = [], 0, 0
    for path in sorted(glob.glob(os.path.join(save, 'region', 'r.*.*.mca'))):
        rx, rz = (int(v) for v in os.path.basename(path).split('.')[1:3])
        raw, out = read_region(path)
        regions[path] = (raw, out)
        for i, root in out.items():
            cx, cz = rx * 32 + (i & 31), rz * 32 + (i >> 5)
            W = chunk_keys(root)
            if len(W) < MIN_KEYS:
                continue
            scored = []
            for key, tname, tf, ks, denom in cand:
                m = len(ks & W) / denom
                if m >= THRESHOLD:
                    scored.append((m, key, tname, tf))
            if not scored:
                unmatched += 1
                continue
            scored.sort(key=lambda s: -s[0])
            m, key, tname, tf = scored[0]
            best_posts = post_world(key, tf, pairs)
            if any(post_world(k, f, pairs) != best_posts for _, k, _, f in scored[1:]):
                ambiguous += 1
                print(f'ambiguous chunk {cx},{cz}: skipped')
                continue
            matched.append((path, i, cx, cz, key, tname, tf, m, root))
    print(f'matched chunks: {len(matched)}, unmatched with data: {unmatched}, ambiguous: {ambiguous}')

    total_placed = total_skipped = 0
    touched = collections.defaultdict(dict)
    for path, i, cx, cz, key, tname, tf, m, root in matched:
        posts = [(X, y, Z, b) for X, y, Z, b in post_world(key, tf, pairs)]
        # dry run edits a deep copy, so the counts equal a real run
        p, s = place(copy.deepcopy(root) if args.dry else root, posts)
        if not args.dry and p:
            root.pop('Heightmaps', None)
            root['isLightOn'] = (1, 0)
            touched[path][i] = root
        total_placed += p
        total_skipped += s
        print(f'{key[0]} {key[1]} {tname} chunk {cx},{cz} match {m:.2f}: posts placed {p}, skipped {s}')
    print(f'houses: {len({k[0] for _, _, _, _, k, *_ in matched})}, posts placed: {total_placed}, skipped: {total_skipped}')

    if args.dry:
        print('dry run: nothing written')
        return
    for path, changed in touched.items():
        write_region(path, regions[path][0], changed)
    print(f'written regions: {len(touched)}')


if __name__ == '__main__':
    main()

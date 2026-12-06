#!/usr/bin/env python3
"""Adds wooden posts under upper-storey overhangs of the NPC houses (vila_npc_*).

Works on the committed datapack parts, not on a regenerated house, and is idempotent:
a second run changes nothing. Run after the towns pipeline (see README):

    python3 overhang_posts.py [--dry]

Rules (2026-12-06, owner decision: posts instead of closing the ground floor):
- An overhang is an upper floor cell (y >= 6) with a full-block floor material, something
  above it, outside the ground-floor walls, and only air/supports/lanterns/posts below it.
- Only overhangs at least MIN_DEPTH blocks deep (measured from the ground-floor wall) get posts.
- Posts stand only on the outer row of the overhang: run ends (corners) and at most
  SPACING blocks apart. Never in front of doors, paths, stairs or gates.
- The post log is the wood of the house supports, else the house's most used log.
"""
import collections
import glob
import json
import os
import re
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__)))))
LC = os.path.join(ROOT, 'moonlight-global-datapacks', 'sunlit_towns', 'data', 'sunlit', 'lostcities')
REGISTRY = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'registry.json')

AIR = 'minecraft:air'
W = 16
MIN_DEPTH = 3
MAX_POSTS = 12      # sanity gate: more posts per rotation than this is suspicious
SPACING = 3
DIRS = ((1, 0), (-1, 0), (0, 1), (0, -1))
ACCESS = re.compile(r'_door|_stairs|trapdoor|_path|_fence_gate')
SUPPORT = re.compile(r'_support$')
DECOR = re.compile(r'lantern|chain|flower_pot|short_grass|tall_grass|fern|dandelion|poppy|tulip|bluet|daisy|cornflower|allium|orchid')
DEFAULT_LOG = 'minecraft:spruce_log[axis=y]'
POT = re.compile(r'lantern|flower_pot')
FLOOR = re.compile(r'(planks|_log|_wood|bricks|limestone|_beam|_stone|cobblestone|_wool)$')
SUPPORT_WOOD = re.compile(r'decorative_blocks:(\w+)_support$')
LOG_WOOD = re.compile(r'minecraft:(?:stripped_)?(\w+?)_log$')


def bare(b):
    return b.split('[', 1)[0]


def is_air(b):
    return b is None or bare(b) in (AIR, 'minecraft:cave_air')


def is_support(b):
    return SUPPORT.search(bare(b)) is not None


def is_post(b, post):
    return bare(b) == bare(post)


def is_decor(b):
    return DECOR.search(bare(b)) is not None


def passable(b, post):
    """Blocks that may sit under an overhang: air, supports, decor, posts."""
    return is_air(b) or is_support(b) or is_decor(b) or is_post(b, post)


def pick_log(g):
    """Wood of the house supports, else the most used log of the house."""
    sup, logs = collections.Counter(), collections.Counter()
    for layer in g:
        for row in layer:
            for b in row:
                m = SUPPORT_WOOD.match(bare(b))
                if m:
                    sup[m.group(1)] += 1
                m = LOG_WOOD.match(bare(b))
                if m:
                    logs[m.group(1)] += 1
    for counter in (sup, logs):
        for wood, _ in counter.most_common():
            if f'minecraft:{wood}_log' in REG:
                return f'minecraft:{wood}_log[axis=y]'
    return DEFAULT_LOG


def runs(cells):
    """Splits a set of (x, z) cells into straight-or-connected groups, sorted along the edge."""
    left, out = set(cells), []
    while left:
        start = min(left)
        group, stack = [], [start]
        left.discard(start)
        while stack:
            c = stack.pop()
            group.append(c)
            for dx, dz in DIRS:
                n = (c[0] + dx, c[1] + dz)
                if n in left:
                    left.discard(n)
                    stack.append(n)
        out.append(sorted(group))
    return out


def is_floor(b):
    """Full floor cell: planks, logs, stone, slabs (top, bottom or double) and stairs."""
    name = bare(b)
    if FLOOR.search(name):
        return True
    if name.endswith('_slab'):
        return 'type=top' in b or 'type=bottom' in b or 'type=double' in b
    return name.endswith('_stairs')


def post_column(g, x, z, h, post):
    """Post cells under the overhang cell (x, z, h), from slice 2 up to h-1, or None to skip."""
    H = len(g)
    cells = []
    for yy in range(2, h):
        b = g[yy][z][x]
        if POT.search(bare(b)):
            return None
        if is_post(b, post) or not passable(b, post):
            if not is_post(b, post):
                return None
            continue
        cells.append((x, yy, z))
    for dx, dz in ((0, 0),) + DIRS:
        nx, nz = x + dx, z + dz
        if 0 <= nx < W and 0 <= nz < W:
            for yy in range(1, min(5, H)):
                if ACCESS.search(bare(g[yy][nz][nx])):
                    return None
    return cells


def plan(g, post):
    """Finds overhangs and post cells for a stacked house grid g[y][z][x] (block ids).

    Candidates: floor cells at height h >= 5 with passable cells from h-1 down to 2 and
    solid ground at slice 1 (or 0). Outer edge cells are candidates with a horizontal
    neighbour outside the house (passable from slice 1 up to h and not a candidate).
    Depth of an edge cell is the number of contiguous candidates counted from it in the
    opposite direction. An edge run qualifies when its max depth reaches MIN_DEPTH; posts
    go at both ends of the run and every SPACING blocks between.
    """
    H = len(g)
    result = {'overhangs': [], 'cells': [], 'columns': 0, 'sample_z': None}

    def open_side(x, z, h):
        if not (0 <= x < W and 0 <= z < W):
            return True
        return all(passable(g[y][z][x], post) for y in range(1, h + 1) if y < H)

    for h in range(5, H):
        cand = set()
        for x in range(W):
            for z in range(W):
                if not is_floor(g[h][z][x]):
                    continue
                if not all(passable(g[y][z][x], post) for y in range(2, h)):
                    continue
                if passable(g[1][z][x], post) and passable(g[0][z][x], post):
                    continue
                cand.add((x, z))
        if not cand:
            continue
        edges = []
        for c in cand:
            for dx, dz in DIRS:
                n = (c[0] + dx, c[1] + dz)
                if n in cand or not open_side(n[0], n[1], h):
                    continue
                k, cur = 0, c
                while cur in cand:
                    k += 1
                    cur = (cur[0] - dx, cur[1] - dz)
                edges.append((c, (dx, dz), k))
        # straight segments: same outward direction, same line, consecutive along the edge
        lines = {}
        for c, (dx, dz), k in edges:
            key = ((dx, dz), c[0] if dz else c[1])
            lines.setdefault(key, []).append((c[1] if dz else c[0], c, k))
        segments = []
        for key, items in lines.items():
            items.sort()
            seg = [items[0]]
            for it in items[1:]:
                if it[0] == seg[-1][0] + 1:
                    seg.append(it)
                else:
                    segments.append(seg)
                    seg = [it]
            segments.append(seg)
        outer = [c for c, _, _ in edges]
        if not outer:
            continue
        depth = max(k for _, _, k in edges)
        result['overhangs'].append((depth, len(outer), h))
        for seg in segments:
            run_depth = max(k for _, _, k in seg)
            if run_depth < MIN_DEPTH:
                continue
            run = [c for _, c, _ in seg]
            picks = sorted(set(range(0, len(run), SPACING)) | {len(run) - 1})
            for i in picks:
                x, z = run[i]
                col = post_column(g, x, z, h, post)
                if col is None:
                    continue
                result['columns'] += 1
                if result['sample_z'] is None:
                    result['sample_z'] = z
                result['cells'] += col
    return result


def elevation(g, z, post):
    """ASCII side elevation of one z row (top row first)."""
    lines = []
    for y in range(len(g) - 1, -1, -1):
        row = ''
        for x in range(W):
            b = g[y][z][x]
            if is_air(b):
                row += '.'
            elif is_post(b, post):
                row += 'L'
            elif is_support(b):
                row += 's'
            elif FLOOR.search(bare(b)):
                row += 'F'
            else:
                row += '#'
        lines.append(f'y{y:02d} {row}')
    return '\n'.join(lines)


def load_rotation(bfile):
    b = json.load(open(bfile, encoding='utf-8'))
    parts, oy = [], 0
    for p in b['parts']:
        name = p['part'].split(':', 1)[1]
        path = os.path.join(LC, 'parts', name + '.json')
        doc = json.load(open(path, encoding='utf-8'))
        palpath = os.path.join(LC, 'palettes', doc['refpalette'].split(':', 1)[1] + '.json')
        pal = json.load(open(palpath, encoding='utf-8'))
        parts.append({'path': path, 'doc': doc, 'palpath': palpath, 'pal': pal, 'oy': oy,
                      'dirty': False, 'pal_dirty': False})
        oy += len(doc['slices'])
    return parts


def resolve(parts):
    g = []
    for p in parts:
        cmap = {e['char']: e['block'] for e in p['pal']['palette']}
        for sl in p['doc']['slices']:
            layer = []
            for row in sl:
                layer.append([AIR if ch == ' ' else cmap[ch] for ch in row])
            g.append(layer)
    return g


def char_for(p, post):
    for e in p['pal']['palette']:
        if e['block'] == post:
            return e['char']
    used = {e['char'] for e in p['pal']['palette']} | {' ', '"', '\\'}
    for code in range(33, 127):
        ch = chr(code)
        if ch not in used:
            p['pal']['palette'].append({'char': ch, 'block': post})
            p['pal_dirty'] = True
            return ch
    # palette full: reuse an entry whose char no slice of this part uses anymore
    used_in_slices = {c for row in (r for sl in p['doc']['slices'] for r in sl) for c in row}
    for e in p['pal']['palette']:
        if e['char'] not in used_in_slices:
            e['block'] = post
            p['pal_dirty'] = True
            return e['char']
    raise RuntimeError('no free palette char')


def write(parts, cells, post):
    for x, y, z in cells:
        p = next(q for q in reversed(parts) if q['oy'] <= y)
        yy = y - p['oy']
        ch = char_for(p, post)
        row = p['doc']['slices'][yy][z]
        p['doc']['slices'][yy][z] = row[:x] + ch + row[x + 1:]
        p['dirty'] = True


def save(parts):
    for p in parts:
        if p['dirty']:
            with open(p['path'], 'w', encoding='utf-8') as f:
                json.dump(p['doc'], f)
        if p['pal_dirty']:
            with open(p['palpath'], 'w', encoding='utf-8') as f:
                json.dump(p['pal'], f)


REG = set(json.load(open(REGISTRY, encoding='utf-8'))['blocks'])


def main():
    dry = '--dry' in sys.argv
    files = sorted(glob.glob(os.path.join(LC, 'buildings', 'vila_npc_*', 'r*.json')))
    total = 0
    for bfile in files:
        house = os.path.basename(os.path.dirname(bfile)) + '/' + os.path.basename(bfile)[:-5]
        try:
            parts = load_rotation(bfile)
            g = resolve(parts)
        except (KeyError, StopIteration, OSError) as e:
            print(f'{house}: skipped ({e})')
            continue
        post = pick_log(g)
        res = plan(g, post)
        ovs = ' '.join(f'{d}x{w}@y{y}' for d, w, y in res['overhangs'] if d >= 1) or '-'
        print(f'{house}: overhangs (depth x width) {ovs}; posts {res["columns"]}; log {bare(post)}')
        if res['columns'] > MAX_POSTS:
            print(f'  GATE: {res["columns"]} posts > {MAX_POSTS}, not patched. Elevation:')
            print(elevation(g, res['sample_z'], post))
            continue
        if not res['cells'] or dry:
            continue
        write(parts, res['cells'], post)
        save(parts)
        total += len(res['cells'])
    print(f'blocks written this run: {total}' + (' (dry run)' if dry else ''))


if __name__ == '__main__':
    main()

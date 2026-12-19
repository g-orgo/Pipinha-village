#!/usr/bin/env python3
"""Statistics and top-down PNG of the "Ilhas Flutuantes" layout, from the csv written by
ilhas_check/run.sh (the real density functions of the datapack, for a given seed).

Reports land share, island sizes, void between neighbours, shore columns the surface rules
would leave as bare stone and whether neighbouring islands share a biome. Biomes come from the
installed Terralith table (the TerraBlender regions of BOP and BWG are not simulated; the
climate they read is the same). PNG: islands tinted by biome, spawn in white, void dark.
Usage: python3 tools/pack_tools/ilhas_preview.py CSV OUT.png
"""
import glob, json, math, os, sys, zipfile
from collections import Counter, deque
from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
KEYS = ['temperature', 'humidity', 'continentalness', 'erosion', 'depth', 'weirdness']


def biome_table():
    jar = glob.glob(os.path.join(ROOT, 'mods', 'Terralith_*.jar'))[0]
    with zipfile.ZipFile(jar) as z:
        rows = json.loads(z.read('data/minecraft/dimension/overworld.json'))['generator']['biome_source']['biomes']
    span = lambda v: v if isinstance(v, list) else [v, v]
    return [([span(r['parameters'][k]) for k in KEYS], span(r['parameters'].get('offset', 0))[0], r['biome']) for r in rows]


def main():
    src, png = sys.argv[1:3]
    table, memo = biome_table(), {}

    def biome(t, h, c, e, w):
        t, h, c, e, w = key = tuple(round(v, 2) for v in (t, h, c, e, w))
        if key not in memo:
            def dist(row):
                return row[1] ** 2 + sum(max(lo - v, v - hi, 0) ** 2 for (lo, hi), v in zip(row[0], (t, h, c, e, 0.0, w)))
            memo[key] = min(table, key=dist)[2]
        return memo[key]

    rows, spawn = {}, None
    for line in open(src):
        if line.startswith('#spawn'):
            spawn = tuple(map(int, line.split(',')[1:])); continue
        v = line.split(',')
        rows[int(v[0]), int(v[1])] = (int(v[2]), int(v[3]), int(v[4]), *map(float, v[5:]))
    xs = sorted({x for x, _ in rows}); step = xs[1] - xs[0]
    land = {p: r for p, r in rows.items() if r[0] > -999}
    label, islands = {}, []
    for p in land:
        if p in label: continue
        q, cells = deque([p]), []; label[p] = len(islands)
        while q:
            x, z = q.popleft(); cells.append((x, z))
            for n in ((x + step, z), (x - step, z), (x, z + step), (x, z - step)):
                if n in land and n not in label: label[n] = len(islands); q.append(n)
        islands.append(cells)
    size = lambda c: 2 * math.sqrt(len(c) * step * step / math.pi)
    edge = lambda c: any(x in (xs[0], xs[-1]) or z in (xs[0], xs[-1]) for x, z in c)
    print(f'area {step * len(xs)} blocks, land {100 * len(land) / len(rows):.1f}%, islands {len(islands)}, spawn {spawn}')
    for lo, hi in ((0, 50), (50, 100), (100, 200), (200, 350), (350, 500), (500, 9999)):
        g = [c for c in islands if lo <= size(c) < hi]
        print(f'  diameter {lo}-{hi}: {len(g)} islands, {100 * sum(map(len, g)) / max(1, len(land)):.0f}% of the land')
    if spawn:
        near = min(land, key=lambda p: math.dist(p, spawn))
        print(f'  spawn: {math.dist(near, spawn):.0f} blocks from land, island diameter {size(islands[label[near]]):.0f}')
    main_biome = [Counter(biome(*land[p][3:]) for p in c).most_common(1)[0][0] for c in islands]
    big = [i for i, c in enumerate(islands) if size(c) >= 100]
    coast = {i: [p for p in islands[i] if any((p[0] + a, p[1] + b) not in land for a, b in ((step, 0), (-step, 0), (0, step), (0, -step)))] for i in big}
    gaps, same, pairs = [], 0, 0
    for i in big:
        ds = sorted((min(math.dist(p, q) for p in coast[i][::2] for q in coast[j][::2]), j) for j in big if j != i)[:4]
        if not ds: continue
        if not edge(islands[i]): gaps.append(ds[0][0])
        pairs += len(ds); same += sum(main_biome[i] == main_biome[j] for _, j in ds)
    if gaps: print(f'  void to the nearest island >=100: min {min(gaps):.0f}, median {sorted(gaps)[len(gaps) // 2]:.0f}')
    print(f'  4 nearest neighbours with the same biome: {same}/{pairs}; {len({main_biome[i] for i in big})} biomes in {len(big)} islands')
    print('  ' + ', '.join(f'{b.split(":")[1]} {n}' for b, n in Counter(main_biome[i] for i in big).most_common(12)))
    no_soil = sum(r[2] == -999 for r in land.values())
    print(f'  land columns without preliminary surface (bare stone): {100 * no_soil / len(land):.0f}%')
    img = Image.new('RGB', (len(xs), len(xs)), (12, 18, 40))
    for (x, z), r in land.items():
        h = sum(map(ord, biome(*r[3:]))) * 47 % 360; k = 0.6 + 0.4 * min(1, max(0, (r[0] - 60) / 90))
        img.putpixel(((x - xs[0]) // step, (z - xs[0]) // step),
                     tuple(int(255 * k * (0.55 + 0.45 * math.cos(math.radians(h + o)))) for o in (0, 120, 240)))
    if spawn:
        for d in range(-2, 3):
            for a, b in ((d, 0), (0, d)):
                p = ((spawn[0] - xs[0]) // step + a, (spawn[1] - xs[0]) // step + b)
                if 0 <= p[0] < len(xs) and 0 <= p[1] < len(xs): img.putpixel(p, (255, 255, 255))
    img.resize((len(xs) * 3, len(xs) * 3), Image.NEAREST).save(png); print('png', png)


if __name__ == '__main__':
    main()

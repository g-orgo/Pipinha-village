#!/usr/bin/env python3
"""Top-down preview of the "Ilhas Flutuantes" island mask from gen_ilhas_flutuantes.P/NOISES.

Uses a Perlin noise with Minecraft's octave and normal-noise scaling (other seeds, same
statistics) to check coverage, island sizes, thickness and how many climate cells (a proxy
for biomes) each island crosses. Writes a PNG: islands tinted by climate cell, void dark.
Usage: python3 tools/pack_tools/ilhas_preview.py OUT.png [--res 24] [--px 256] [--seed 1]
"""
import argparse, math, random, sys
from collections import deque
from PIL import Image
sys.path.insert(0, __import__('os').path.dirname(__file__))
from gen_ilhas_flutuantes import BORDERS, BOWL, GRID, NOISES, P, W as WATER, weird_value  # noqa: E402

G = [(1, 1, 0), (-1, 1, 0), (1, -1, 0), (-1, -1, 0), (1, 0, 1), (-1, 0, 1), (1, 0, -1), (-1, 0, -1),
     (0, 1, 1), (0, -1, 1), (0, 1, -1), (0, -1, -1), (1, 1, 0), (0, -1, 1), (-1, 1, 0), (0, -1, -1)]


class Improved:
    def __init__(self, rnd):
        self.o = (rnd.random() * 256, rnd.random() * 256, rnd.random() * 256)
        p = list(range(256)); rnd.shuffle(p); self.p = p + p

    def __call__(self, x, z):
        x += self.o[0]; y = self.o[1]; z += self.o[2]
        xi, yi, zi = math.floor(x), math.floor(y), math.floor(z)
        xf, yf, zf = x - xi, y - yi, z - zi
        p = self.p; xi &= 255; yi &= 255; zi &= 255
        s = lambda t: t * t * t * (t * (t * 6 - 15) + 10)
        u, v, w = s(xf), s(yf), s(zf)
        def g(h, a, b, c):
            q = G[p[h] & 15]; return q[0] * a + q[1] * b + q[2] * c
        a, b = p[xi] + yi, p[xi + 1] + yi
        aa, ab, ba, bb = p[a] + zi, p[a + 1] + zi, p[b] + zi, p[b + 1] + zi
        lerp = lambda t, m, n: m + t * (n - m)
        x1 = lerp(u, g(aa, xf, yf, zf), g(ba, xf - 1, yf, zf)); x2 = lerp(u, g(ab, xf, yf - 1, zf), g(bb, xf - 1, yf - 1, zf))
        x3 = lerp(u, g(aa + 1, xf, yf, zf - 1), g(ba + 1, xf - 1, yf, zf - 1)); x4 = lerp(u, g(ab + 1, xf, yf - 1, zf - 1), g(bb + 1, xf - 1, yf - 1, zf - 1))
        return lerp(w, lerp(v, x1, x2), lerp(v, x3, x4))


class Normal:
    def __init__(self, rnd, octave, amps):
        nz = [i for i, a in enumerate(amps) if a]
        self.vf = (1 / 6) / (0.1 * (1 + 1 / (nz[-1] - nz[0] + 1)))
        self.oct = [[(Improved(rnd), a) for a in amps] for _ in range(2)]
        self.f0, self.v0 = 2.0 ** octave, 2 ** (len(amps) - 1) / (2 ** len(amps) - 1)

    def perlin(self, octs, x, z):
        f, v, t = self.f0, self.v0, 0.0
        for n, a in octs:
            if a: t += a * n(x * f, z * f) * v
            f *= 2; v /= 2
        return t

    def __call__(self, x, z):
        k = 1.0181268882175227
        return (self.perlin(self.oct[0], x, z) + self.perlin(self.oct[1], x * k, z * k)) * self.vf


def spline(x, pts):
    """Minecraft CubicSpline over (location, value, derivative) points."""
    if x <= pts[0][0]: return pts[0][1] + pts[0][2] * (x - pts[0][0])
    if x >= pts[-1][0]: return pts[-1][1] + pts[-1][2] * (x - pts[-1][0])
    for (x0, v0, d0), (x1, v1, d1) in zip(pts, pts[1:]):
        if x <= x1:
            w = x1 - x0; t = (x - x0) / w; a = d0 * w - (v1 - v0); b = -d1 * w + (v1 - v0)
            return v0 + t * (v1 - v0) + t * (1 - t) * (a + t * (b - a))


class World:
    """Python twin of the island density functions (2D: mask, surface, thickness)."""
    def __init__(self, seed):
        rnd = random.Random(seed)
        self.N = {k: Normal(rnd, *v) for k, v in NOISES.items()}
        self.clim = {'temperatura': (Normal(rnd, -10, [1.3, 0, 1, 0, 1, 1]), P['CLIMATE']),
                     'umidade': (Normal(rnd, -9, [0.909, 1, 0, 1, 0, 1]), P['CLIMATE']),
                     'erosao': (Normal(rnd, -10, [1, 1, 0, 1, 1]), P['EROS']),
                     'estranheza': (Normal(rnd, -7, [1, 2, 1, 0, 0, 0]), P['WEIRD'])}
        self.cache = {}

    def mask(self, x, z):
        """(mask, terms, climate cell)."""
        N = self.N; r = N['regiao'](x, z)
        terms = (N['gigantes'](x, z) - P['TG'] + P['KG'] * r, N['medias'](x, z) - P['TM'],
                 N['ilhotas'](x, z) - P['TS'] - P['KS'] * r)
        v = {k: n(x * 0.25 * sc, z * 0.25 * sc) for k, (n, sc) in self.clim.items()}
        v['estranheza'] = weird_value(v['estranheza'])
        v['continente'] = min(1.0, max(-0.05, 0.35 + 0.45 * N['continente'](x, z)))
        pen, c = 0.0, 0
        for k, (bs, d) in BORDERS.items():
            pen += max([0.0] + [1 - abs(v[k] - b) / d for b in bs]); c = c * 16 + sum(v[k] > b for b in bs)
        return max(terms) - P['CH'] * pen, terms, c

    def column(self, x, z):
        """(is land, surface y, thickness) as the noise settings build them."""
        key = (x, z)
        if key in self.cache: return self.cache[key]
        m, terms, _ = self.mask(x, z); N = self.N
        if m <= 0: self.cache[key] = (False, 0, 0); return self.cache[key]
        t = lambda term, e: min(1.0, max(0.0, term * e))
        inside = min(1.0, max(0.0, P['EA'] * m)); rel = N['relevo'](x, z)
        hills = P['HILL'] * rel + P['MOUNT'] * max(rel, 0.0) * t(terms[0], P['EG'])
        top = P['BASE'] + P['ALT'] * N['altitude'](x, z) + inside * hills - 5.0 * (1 - inside)
        top += 8 * 0.3 * N['rocha'](x, z) * inside  # 3D rock noise, read as 2D
        thick = max(P['DG'] * spline(t(terms[0], P['EG']), BOWL), P['DM'] * spline(t(terms[1], P['EM']), BOWL),
                    P['DS'] * spline(t(terms[2], P['ES']), BOWL)) * (1 + 0.35 * N['fundo'](x, z))
        self.cache[key] = (True, math.floor(top), thick)
        return self.cache[key]

    def lake_ok(self, x, z):
        """Surface lake of gen_ilhas_flutuantes, conservative: the water (4 deep, flush with the
        ground at the origin) needs solid rim and floor, so every grid point is land, not lower
        than the origin, and its island bottom lies under the lake floor."""
        land, y0, _ = self.column(x, z)
        if not land: return False
        for dx in GRID:
            for dz in GRID:
                land, y, thick = self.column(x + dx, z + dz)
                if not land or y < y0 or y - thick >= y0 - 5: return False
        return True


def simulate_water(world, W_px, res, rnd):
    """Surface lake origins (block coords) over the preview area, chunk by chunk."""
    half = W_px * res // 2; lakes = []; tries = 0
    for cx in range(-half // 16, half // 16):
        for cz in range(-half // 16, half // 16):
            for chance, n, spread in ((WATER['LAGO'], WATER['LAGO_N'], 8), (WATER['LAGOA'], 1, 0)):
                if rnd.randrange(chance): continue
                x0, z0 = cx * 16 + rnd.randrange(16), cz * 16 + rnd.randrange(16)
                if not world.column(x0, z0)[0] and not world.column(x0 - 8, z0 - 8)[0]: continue
                for _ in range(n):
                    x, z = x0 - rnd.randint(0, spread), z0 - rnd.randint(0, spread); tries += 1
                    if world.lake_ok(x, z): lakes.append((x + 8, z + 8))
    return lakes, tries


def main():
    ap = argparse.ArgumentParser(); ap.add_argument('out'); ap.add_argument('--res', type=int, default=24)
    ap.add_argument('--px', type=int, default=256); ap.add_argument('--seed', type=int, default=1)
    ap.add_argument('--agua', action='store_true', help='simulate surface lakes (slow: ~1 min per 3 km)')
    a = ap.parse_args(); world = World(a.seed)
    W = a.px; mask = [[None] * W for _ in range(W)]; kind = [[0] * W for _ in range(W)]; cell = [[0] * W for _ in range(W)]
    for i in range(W):
        for j in range(W):
            m, terms, c = world.mask((i - W / 2) * a.res, (j - W / 2) * a.res); mask[i][j] = m
            if m > 0: kind[i][j] = terms.index(max(terms)); cell[i][j] = c
    seen = [[False] * W for _ in range(W)]; isl = []; label = [[-1] * W for _ in range(W)]
    for i in range(W):
        for j in range(W):
            if mask[i][j] > 0 and not seen[i][j]:
                q, area, cells, kinds = deque([(i, j)]), 0, set(), set(); seen[i][j] = True
                while q:
                    u, v = q.popleft(); area += 1; cells.add(cell[u][v]); kinds.add(kind[u][v]); label[u][v] = len(isl)
                    for du, dv in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                        y2, x2 = u + du, v + dv
                        if 0 <= y2 < W and 0 <= x2 < W and not seen[y2][x2] and mask[y2][x2] > 0:
                            seen[y2][x2] = True; q.append((y2, x2))
                isl.append((math.sqrt(area) * a.res, len(cells), area))
    land = sum(x[2] for x in isl)
    print(f'area {W * a.res} blocks, land {100 * land / W / W:.1f}%, islands {len(isl)}')
    groups = ((0, 40, 'ilhotas <40'), (40, 160, 'medias 40-160'), (160, 1e9, 'grandes >=160'))
    for lo, hi, name in groups:
        g = [x for x in isl if lo <= x[0] < hi]
        if g: print(f'  {name}: {len(g)}, maior {max(x[0] for x in g):.0f}, climas 1/2/3+: '
                    f'{sum(x[1] == 1 for x in g)}/{sum(x[1] == 2 for x in g)}/{sum(x[1] >= 3 for x in g)}')
    img = Image.new('RGB', (W, W))
    for i in range(W):
        for j in range(W):
            if mask[i][j] <= 0: img.putpixel((i, j), (12, 18, 40)); continue
            h = (cell[i][j] * 37) % 360; k = 0.55 + 0.45 * min(1, mask[i][j] * 4)
            img.putpixel((i, j), tuple(int(k * 255 * (0.5 + 0.5 * math.cos(math.radians(h + o)))) for o in (0, 120, 240)))
    if a.agua:
        lakes, tries = simulate_water(world, W, a.res, random.Random(a.seed + 7))
        per = [0] * len(isl)
        for x, z in lakes:
            i, j = int(x / a.res + W / 2), int(z / a.res + W / 2)
            if 0 <= i < W and 0 <= j < W and label[i][j] >= 0: per[label[i][j]] += 1
            r = max(0, 6 // a.res)  # lake ~12 blocks across
            for u in range(i - r, i + r + 1):
                for v in range(j - r, j + r + 1):
                    if 0 <= u < W and 0 <= v < W: img.putpixel((u, v), (235, 250, 255))
        chunks = land * a.res * a.res / 256
        print(f'agua (biomas nao secos): {len(lakes)} lagos de {tries} tentativas, 1 lago a cada {chunks / max(1, len(lakes)):.0f} chunks de terra')
        for lo, hi, name in groups:
            ids = [k for k, x in enumerate(isl) if lo <= x[0] < hi]
            if ids: print(f'  {name}: {100 * sum(per[k] > 0 for k in ids) / len(ids):.0f}% com lago, '
                          f'media {sum(per[k] for k in ids) / len(ids):.1f} lagos por ilha')
    img.save(a.out); print('png', a.out)


if __name__ == '__main__':
    main()

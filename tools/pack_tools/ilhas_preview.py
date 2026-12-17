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
from gen_ilhas_flutuantes import BORDERS, NOISES, P, weird_value  # noqa: E402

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


def main():
    ap = argparse.ArgumentParser(); ap.add_argument('out'); ap.add_argument('--res', type=int, default=24)
    ap.add_argument('--px', type=int, default=256); ap.add_argument('--seed', type=int, default=1)
    a = ap.parse_args(); rnd = random.Random(a.seed)
    N = {k: Normal(rnd, *v) for k, v in NOISES.items()}
    clim = {'temperatura': (Normal(rnd, -10, [1.3, 0, 1, 0, 1, 1]), P['CLIMATE']),
            'umidade': (Normal(rnd, -9, [0.909, 1, 0, 1, 0, 1]), P['CLIMATE']),
            'erosao': (Normal(rnd, -10, [1, 1, 0, 1, 1]), P['EROS']), 'estranheza': (Normal(rnd, -7, [1, 2, 1, 0, 0, 0]), P['WEIRD'])}
    W = a.px; mask = [[None] * W for _ in range(W)]; kind = [[0] * W for _ in range(W)]; cell = [[0] * W for _ in range(W)]
    for i in range(W):
        for j in range(W):
            x, z = (i - W / 2) * a.res, (j - W / 2) * a.res
            r = N['regiao'](x, z)
            terms = (N['gigantes'](x, z) - P['TG'] + P['KG'] * r, N['medias'](x, z) - P['TM'],
                     N['ilhotas'](x, z) - P['TS'] - P['KS'] * r)
            v = {k: n(x * 0.25 * sc, z * 0.25 * sc) for k, (n, sc) in clim.items()}
            v['estranheza'] = weird_value(v['estranheza'])
            v['continente'] = min(1.0, max(-0.05, 0.35 + 0.45 * N['continente'](x, z)))
            pen, c = 0.0, 0
            for k, (bs, d) in BORDERS.items():
                pen += max([0.0] + [1 - abs(v[k] - b) / d for b in bs]); c = c * 16 + sum(v[k] > b for b in bs)
            m = max(terms) - P['CH'] * pen; mask[i][j] = m
            if m > 0: kind[i][j] = terms.index(max(terms)); cell[i][j] = c
    seen = [[False] * W for _ in range(W)]; isl = []
    for i in range(W):
        for j in range(W):
            if mask[i][j] > 0 and not seen[i][j]:
                q, area, cells, kinds = deque([(i, j)]), 0, set(), set(); seen[i][j] = True
                while q:
                    u, v = q.popleft(); area += 1; cells.add(cell[u][v]); kinds.add(kind[u][v])
                    for du, dv in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                        y2, x2 = u + du, v + dv
                        if 0 <= y2 < W and 0 <= x2 < W and not seen[y2][x2] and mask[y2][x2] > 0:
                            seen[y2][x2] = True; q.append((y2, x2))
                isl.append((math.sqrt(area) * a.res, len(cells), area))
    land = sum(x[2] for x in isl)
    print(f'area {W * a.res} blocks, land {100 * land / W / W:.1f}%, islands {len(isl)}')
    for lo, hi, name in ((0, 40, 'ilhotas <40'), (40, 160, 'medias 40-160'), (160, 1e9, 'grandes >=160')):
        g = [x for x in isl if lo <= x[0] < hi]
        if g: print(f'  {name}: {len(g)}, maior {max(x[0] for x in g):.0f}, climas 1/2/3+: '
                    f'{sum(x[1] == 1 for x in g)}/{sum(x[1] == 2 for x in g)}/{sum(x[1] >= 3 for x in g)}')
    img = Image.new('RGB', (W, W))
    for i in range(W):
        for j in range(W):
            if mask[i][j] <= 0: img.putpixel((i, j), (12, 18, 40)); continue
            h = (cell[i][j] * 37) % 360; k = 0.55 + 0.45 * min(1, mask[i][j] * 4)
            img.putpixel((i, j), tuple(int(k * 255 * (0.5 + 0.5 * math.cos(math.radians(h + o)))) for o in (0, 120, 240)))
    img.save(a.out); print('png', a.out)


if __name__ == '__main__':
    main()

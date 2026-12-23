#!/usr/bin/env python3
"""Keeps the countryside of sunlit:towns almost empty: Lost Cities only builds the big cities.

Lost Cities 8.4.6 (gen/Scattered.java) splits the world into areas of `areasize` x `areasize`
chunks. Each area rolls nextFloat() < chance * scatteredChanceMultiplier (profile), then picks
one entry of `list` by weight (weightnone = nothing) among the entries valid for the biome.
So at most one scattered structure per area.

Policy (owner, 2026-12-22): outside the cities there may be a lone house now and then, never a
group (neighbourhood, cabin cluster, farm with barns, campsite, port, big farm). So:
  - only scattered defs with "buildings" (one 1-chunk building) stay in the list; defs with
    "multibuilding" are dropped (their files stay, unused);
  - areasize AREASIZE, chance CHANCE, weightnone 0.
With sunlit_cozy (multiplier 2.5) that is 37.5% per 384x384 area, ~one house every ~630 blocks;
with pipinha_ilhas (multiplier 1.0) 15% per area, and only when the spot is on an island.

Runs after complexes.py and cozy_expansion.py (both append multibuildings to the list).
Idempotent.

    python3 -I countryside.py          # apply
    python3 -I countryside.py --check  # exit 1 if towns.json breaks the policy
"""
import json
import os
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
LC = os.path.join(HERE, '..', '..', '..', 'moonlight-global-datapacks', 'sunlit_towns', 'data', 'sunlit', 'lostcities')
WORLDSTYLE = os.path.join(LC, 'worldstyles', 'towns.json')
AREASIZE = 24
CHANCE = 0.15


def is_single(name):
    ns, path = name.split(':', 1)
    p = os.path.join(LC, '..', '..', ns, 'lostcities', 'scattered', path + '.json')
    d = json.load(open(os.path.normpath(p), encoding='utf-8'))
    return 'multibuilding' not in d and bool(d.get('buildings') or d.get('building'))


def main():
    check = '--check' in sys.argv
    w = json.load(open(WORLDSTYLE, encoding='utf-8'))
    sc = w['scattered']
    keep = [e for e in sc['list'] if is_single(e['name'])]
    dropped = [e['name'] for e in sc['list'] if e not in keep]
    want = {'areasize': AREASIZE, 'chance': CHANCE, 'weightnone': 0}
    wrong = {k: sc.get(k) for k, v in want.items() if sc.get(k) != v}
    if check:
        for n in dropped:
            print(f'grupo no campo: {n}')
        for k, v in wrong.items():
            print(f'scattered.{k} = {v}, esperado {want[k]}')
        if dropped or wrong:
            raise SystemExit(1)
        print(f'campo OK: {len(keep)} casas soltas, areasize {AREASIZE}, chance {CHANCE}')
        return
    if not keep:
        raise SystemExit('nenhuma casa solta sobrou na lista scattered')
    sc.update(want)
    sc['list'] = keep
    json.dump(w, open(WORLDSTYLE, 'w', encoding='utf-8'))
    print(f'campo: {len(keep)} casas soltas mantidas, {len(dropped)} grupos fora da lista: {", ".join(dropped) or "-"}')


if __name__ == '__main__':
    main()

#!/usr/bin/env python3
"""Makes the floors of scattered buildings reachable in Lost Cities 8.4.6.

Lost Cities generates a scattered building for floors 0..floors-1 (floors picked in
minfloors..maxfloors), and a part with "top": true only where floor >= floors. City
buildings use the opposite rule, so the shared city buildings must keep their originals.
A scattered building whose top part sits at floor T therefore needs minfloors = maxfloors = T+1
and no "top" key, or that top part is never generated and the roof is missing.

A scattered def (D/scattered/*.json) uses one of three keys: "multibuilding" (a
D/multibuildings file), "building" (one D/buildings file) or "buildings" (a list of
D/buildings files). A building is dead when any part has "top": true, or its highest
part floor >= maxfloors. For each dead building T = its minfloors and the copy gets
minfloors = maxfloors = T+1, with these part rules:
  - "top": true part: "top" dropped, "floor" set to T unless it already has one.
  - "top": false part: "top" dropped; if it has no "floor", is not ground:true and not
    cellar:true, it gets "range": "1,T-1" (all the middle floors).
  - ground and cellar parts keep their keys.
Copies are sibling files: D/buildings/<path>.json -> D/buildings/<path>_scat.json, and
ref sunlit:<path> -> sunlit:<path>_scat. A "multibuilding" def copies
D/multibuildings/<mb>.json to <mb>_scat.json with every dead slot repointed, and the
scattered def points to the copy. The originals are never changed.
Idempotent: a second run changes nothing.

    python3 -I scattered_floors.py          # apply
    python3 -I scattered_floors.py --check  # list unreachable floors, exit 1 if any
"""
import glob
import json
import os
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__)))))
LC = os.path.join(ROOT, 'moonlight-global-datapacks', 'sunlit_towns', 'data', 'sunlit', 'lostcities')
NS = 'sunlit:'
KEYS = ('multibuilding', 'building', 'buildings')
SUFFIX = '_scat'


def load(path):
    with open(path, encoding='utf-8') as f:
        return json.load(f)


def dump(path, data):
    text = json.dumps(data, separators=(',', ':'), ensure_ascii=False)
    with open(path, 'w', encoding='utf-8', newline='') as f:
        f.write(text)


def strip_ns(ref):
    return ref.split(':', 1)[1] if ':' in ref else ref


def floor_of(part):
    return part.get('floor', 0)


def is_dead(building):
    """True when the building can never be generated as scattered (top part unreachable)."""
    top = max(floor_of(p) for p in building['parts'])
    return top >= building['maxfloors'] or any(p.get('top') for p in building['parts'])


def fixed_building(building):
    t = building['minfloors']
    building['minfloors'] = t + 1
    building['maxfloors'] = t + 1
    for p in building['parts']:
        is_top = p.pop('top', False)
        if is_top:
            p.setdefault('floor', t)
        elif 'floor' not in p and not p.get('ground') and not p.get('cellar') and t - 1 >= 1:
            p['range'] = '1,%d' % (t - 1)
    return building


def building_path(ref):
    """'sunlit:cx/c22_9' -> buildings/cx/c22_9.json"""
    return os.path.join(LC, 'buildings', strip_ns(ref) + '.json')


def multi_path(ref):
    return os.path.join(LC, 'multibuildings', strip_ns(ref) + '.json')


def scattered_refs():
    """Yields (scattered file, key, value) for every scattered def in the pack."""
    for path in sorted(glob.glob(os.path.join(LC, 'scattered', '*.json'))):
        d = load(path)
        for key in KEYS:
            if key in d:
                yield path, key, d[key]


def rows_of(key, value):
    """Returns (rows of building refs, multibuilding ref or None)."""
    if key == 'multibuilding':
        return load(multi_path(value))['buildings'], value
    if key == 'buildings':
        return [value], None
    return [[value]], None


def check():
    bad = []
    for path, key, value in scattered_refs():
        rows, _ = rows_of(key, value)
        for b in [b for row in rows for b in row]:
            if is_dead(load(building_path(b))):
                bad.append((os.path.basename(path), b))
    for name, b in bad:
        print('UNREACHABLE top part: %s -> %s' % (name, b))
    print('OK: no unreachable scattered floors' if not bad else 'FAIL: %d unreachable' % len(bad))
    return 0 if not bad else 1


def apply():
    changed = []
    for path, key, value in list(scattered_refs()):
        rows, mb_ref = rows_of(key, value)
        new_rows = []
        needs_copy = False
        for row in rows:
            new_row = []
            for b in row:
                if not is_dead(load(building_path(b))):
                    new_row.append(b)
                    continue
                stem = strip_ns(b) + SUFFIX
                new_row.append(NS + stem)
                needs_copy = True
                dst = os.path.join(LC, 'buildings', stem + '.json')
                if not os.path.exists(dst):
                    dump(dst, fixed_building(load(building_path(b))))
                    changed.append(dst)
            new_rows.append(new_row)
        if not needs_copy:
            continue
        scat = load(path)
        if key == 'multibuilding':
            mb_name = strip_ns(mb_ref) + SUFFIX
            mb_out = os.path.join(LC, 'multibuildings', mb_name + '.json')
            out = dict(load(multi_path(mb_ref)))
            out['buildings'] = new_rows
            dump(mb_out, out)
            changed.append(mb_out)
            scat[key] = NS + mb_name
        elif key == 'buildings':
            scat[key] = new_rows[0]
        else:
            scat[key] = new_rows[0][0]
        dump(path, scat)
        changed.append(path)
    for p in changed:
        print('wrote', os.path.relpath(p, ROOT))
    print('OK: %d files written' % len(changed))
    return 0


if __name__ == '__main__':
    sys.exit(check() if '--check' in sys.argv[1:] else apply())

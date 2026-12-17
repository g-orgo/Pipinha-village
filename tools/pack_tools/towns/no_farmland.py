"""No farmland in the towns (owner request, 2026-12-16).

- Single-chunk garden parks (horta, horta_graos, horta_mista, horta_sobrevivencia, vinhedo and their
  rotations) leave the park selectors of every citystyle: those small gardens no longer generate.
- Every other farmland in the palettes (big farm lots, house yards, hotel roofs...) becomes
  minecraft:dirt_path, the block a shovel makes from grass.
- A crop char that only ever sits on farmland becomes air (crops and grape bushes do not survive on a
  path). A plant char also placed on other ground (grape bush on grass slab) is kept.

Run after complexes.py and overhang_posts.py (complexes.py finds lot gardens by their farmland), before
validate.py. Idempotent. --check only reports and exits 1 when something is left.
"""
import glob
import json
import os
import re
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__)))))
LC = os.path.join(ROOT, 'moonlight-global-datapacks', 'sunlit_towns', 'data', 'sunlit', 'lostcities')
PATH_BLOCK = 'minecraft:dirt_path'
REMOVED_PARK = re.compile(r'^sunlit:parks/(horta|horta_graos|horta_mista|horta_sobrevivencia|vinhedo)(_r\d+)?$')
# plants that need farmland (or die on a path); crimson/warped/dripleaf stems are not crops
CROP = re.compile(r'(_crop|eggplants|beetroots|wheat|cabbages|tomatoes|carrots|potatoes|onions'
                  r'|pumpkin_stem|melon_stem|grape_bush)(\[|$)')


def _load(f):
    with open(f, encoding='utf-8') as fh:
        return json.load(fh)


def _dump(f, d):
    # the datapack files are compact (default separators, or ',' ':' without spaces): keep each one's style
    with open(f, encoding='utf-8') as fh:
        old = fh.read()
    seps = (',', ':') if old.startswith('{"') and '": ' not in old[:200] else None
    with open(f, 'w', encoding='utf-8') as fh:
        fh.write(json.dumps(d, separators=seps) if seps else json.dumps(d))


def _states(e):
    return [e['block']] if 'block' in e else [b['block'] for b in e.get('blocks', [])]


def palettes():
    out = {}
    for f in glob.glob(os.path.join(LC, 'palettes', '**', '*.json'), recursive=True):
        out['sunlit:' + os.path.relpath(f, os.path.join(LC, 'palettes'))[:-5].replace(os.sep, '/')] = f
    return out


def crop_support(pal_files):
    """(palette, char) of a crop -> True when every placement sits on farmland (or the char is unused)"""
    chars = {}
    for rl, f in pal_files.items():
        chars[rl] = {e['char']: _states(e) for e in _load(f).get('palette', [])}
    only_farm = {}
    for f in glob.glob(os.path.join(LC, 'parts', '**', '*.json'), recursive=True):
        d = _load(f)
        rl = d.get('refpalette')
        m = chars.get(rl, {})
        sl = d.get('slices', [])
        for y, s in enumerate(sl):
            for z, row in enumerate(s):
                for x, c in enumerate(row):
                    st = m.get(c)
                    if not st or not any(CROP.search(b) for b in st):
                        continue
                    below = m.get(sl[y - 1][z][x], []) if y > 0 else []
                    on_farm = any('farmland' in b for b in below)
                    only_farm[(rl, c)] = only_farm.get((rl, c), True) and on_farm
    return only_farm


def run(check):
    left = []
    changed = 0
    pal_files = palettes()
    support = crop_support(pal_files)
    for rl, f in sorted(pal_files.items()):
        d = _load(f)
        dirty = False
        for e in d.get('palette', []):
            st = _states(e)
            if any('farmland' in b for b in st):
                left.append(f'farmland: {rl} {e["char"]}')
                if 'block' in e:
                    e['block'] = PATH_BLOCK
                else:
                    for b in e['blocks']:
                        if 'farmland' in b['block']:
                            b['block'] = PATH_BLOCK
                dirty = True
            elif st and all(CROP.search(b) for b in st) and support.get((rl, e['char']), True):
                left.append(f'crop: {rl} {e["char"]}')
                e.pop('blocks', None)
                e['block'] = 'minecraft:air'
                dirty = True
        if dirty and not check:
            _dump(f, d)
            changed += 1
    for f in sorted(glob.glob(os.path.join(LC, 'citystyles', '*.json'))):
        d = _load(f)
        parks = d.get('selectors', {}).get('parks')
        if not parks:
            continue
        keep = [p for p in parks if not REMOVED_PARK.match(p.get('value', ''))]
        if len(keep) != len(parks):
            left.append(f'park: {os.path.basename(f)} {len(parks) - len(keep)}')
            d['selectors']['parks'] = keep
            if not check:
                _dump(f, d)
                changed += 1
    return left, changed


if __name__ == '__main__':
    check = '--check' in sys.argv
    left, changed = run(check)
    kinds = {}
    for msg in left:
        kinds[msg.split(':', 1)[0]] = kinds.get(msg.split(':', 1)[0], 0) + 1
    if check:
        print(f'farmland nas cidades: {kinds or "nada"}')
        sys.exit(1 if left else 0)
    print(f'no_farmland: {kinds or "nada a mudar"}, {changed} arquivos gravados')

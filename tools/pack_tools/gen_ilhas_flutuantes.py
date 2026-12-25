#!/usr/bin/env python3
"""Generates the "Ilhas Flutuantes" world type: the global datapack
moonlight-global-datapacks/pipinha_ilhas (world preset, noise settings, island density
functions, structure spawn condition, water features and their biome modifiers) and the
Lost Cities profile pipinha_ilhas.

Needs Lithostitched (cellular, axis and floor density functions). The surface rule is copied
from the installed Terralith overworld noise settings, so rerun this script after updating
Terralith. Island layout parameters live in P, the climates of the islands in ilhas_climas.json and
water chances in W. Check the result with ilhas_check/run.sh (real Minecraft codecs, no game).
Usage: python3 tools/pack_tools/gen_ilhas_flutuantes.py
"""
import glob, json, os, zipfile

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
PACK = os.path.join(ROOT, 'moonlight-global-datapacks', 'pipinha_ilhas')
LC_DIR = os.path.join(ROOT, 'config', 'lostcities', 'profiles')
ID = 'pipinha:ilhas_flutuantes'
SKIP_RE = '^(?!minecraft:(stronghold|fortress|bastion_remnant|nether_fossil|ruined_portal_nether|end_city)$).*'

# noise id -> (firstOctave, amplitudes)
NOISES = {
    'contorno': (-8, [1.0, 0.6, 0.35, 0.2]), 'altitude': (-8, [1.0, 0.5]),
    'relevo': (-7, [1.0, 0.6, 0.35, 0.2]), 'fundo': (-5, [1.0, 0.6, 0.3]),
    'rocha': (-6, [1.0, 0.5, 0.25]), 'contorno_massiva': (-10, [1.0, 0.8, 0.6, 0.3]),
    # Climate of the massive islands, wide enough for biomes of 300 to 1000 blocks.
    'temperatura': (-12, [1.0, 0.5, 0.15]), 'umidade': (-12, [1.0, 0.7, 0.2]), 'continente': (-11, [1.0, 0.5]),
    'erosao': (-11, [1.0, 0.5]), 'estranheza': (-11, [1.0, 0.5]),
}
# Layout, every length in blocks. Two jittered grids (lithostitched:cellular). Each cell of the wide grid
# (REG) is drawn as one massive island (share MASSIVE), an open void (share OPEN) or an archipelago; cells
# with the centre closer than START to 0,0 are always archipelagos, and up to NEAR from 0,0 no island is left out. The home island (radius HOME) is
# always at 0,0: land for the spawn and room for the first city.
# Massive islands: radius MR0 to MR1, MWARP bends the outline, MGAP is the void kept to the cell border.
P = dict(CELL=1150, JIT=0.62, R0=60, R1=200, R2=540, SMALL=0.15, WARP=0.5, GAP=130, GAPN=40,
         SHORE=35, BOWL_W=170, D0=50, D1=55, BASE=84, ALT=26, HILL=10, MOUNT=34,
         REG=4600, RJIT=0.5, MASSIVE=0.42, OPEN=0.24, START=4200, NEAR=1500, HOME=430, MR0=850, MR1=1600, MWARP=0.4, MGAP=300)
# Archipelago: one island per cell of the narrow grid (CELL). Radius grows from R0 to R1 over the first
# SMALL share of the cells (the few small islands) and from R1 to R2 over the rest. WARP bends the outline
# (share of the radius), GAP is the void kept between neighbours. An island only exists when its centre is
# KEEP away from the border of its region and from a massive island, so none is ever cut.
KEEP = 420
# SHORE is the coast ramp, BOWL_W the distance from the coast where the underside reaches full depth (D0..D0+D1).
SALT_CELL, SALT_SEED, SALT_REG = 730127, 730128, 730129
# One climate per archipelago island, [temperature, humidity, continentalness, erosion, weirdness], picked to
# cover every land biome of Terralith, BOP, BWG, Atmospheric, Autumnity and Windswept. The family (snow, sand,
# cold, mild...) comes from the grid position (7x7 pattern shifted by the world seed), so neighbours never share
# it and sand and snow are one island in seven each; the climate inside the family is drawn.
FAMILIES = list(json.load(open(os.path.join(ROOT, 'tools', 'pack_tools', 'ilhas_climas.json'))).values())
CLIMATES = [c for family in FAMILIES for c in family]
PER_FAMILY = len(FAMILIES[0])


def nz(name, xz=1.0, y=0.0):
    return {'type': 'minecraft:noise', 'noise': name, 'xz_scale': xz, 'y_scale': y}


def op(t, a, b):
    return {'type': 'minecraft:' + t, 'argument1': a, 'argument2': b}


def clamp(x, lo, hi):
    if isinstance(x, str):  # the clamp input codec takes no reference by name
        x = op('add', 0.0, x)
    return {'type': 'minecraft:clamp', 'input': x, 'min': lo, 'max': hi}


def c2d(x):
    return {'type': 'minecraft:cache_2d', 'argument': x}


def spline(coord, pts):
    return {'type': 'minecraft:spline', 'spline': {'coordinate': coord, 'points': [
        {'location': l, 'value': v, 'derivative': d} for l, v, d in pts]}}


def df(name):
    return 'pipinha:ilhas/' + name


Y = {'type': 'minecraft:y_clamped_gradient', 'from_y': -64, 'to_y': 320, 'from_value': -64.0, 'to_value': 320.0}
BOWL = [(0.0, 0.0, 2.5), (0.3, 0.62, 1.0), (1.0, 1.0, 0.15)]  # underside profile: round bowl, not a cone
# Continentalness by distance from the coast: inland everywhere, highest on land. It only guides the
# world spawn search (see spawn_target in main), the biome does not change along the ramp.
# Only below Y 8: the spawn search and VacuumBiome read it at Y 0. Above, where the surface biomes are, the
# continentalness is the one of the island climate (swamps and mushroom fields need less than inland).
# VacuumBiome.java (custom-mods/pipinha_skybound) reads this curve to tell the void from the coast: change both.
CONT_PTS = [(-400.0, 0.05, 0.0), (-30.0, 0.34, 0.0), (30.0, 0.56, 0.0)]

SPAWN = [{'temperature': [-2.0, 2.0], 'humidity': [-2.0, 2.0], 'continentalness': [0.555, 2.0], 'erosion': [-2.0, 2.0],
          'weirdness': [-2.0, 2.0], 'depth': 0.0, 'offset': 0.0}]

# Biome of the void, applied by pipinha_skybound when a chunk loads. No weather, no mobs; the temperature
# and the colours are the ones of the plains, so body temperature and crops on ships do not change there.
VACUUM = {'has_precipitation': False, 'temperature': 0.8, 'downfall': 0.4,
          'effects': {'sky_color': 7907327, 'fog_color': 12638463, 'water_color': 4159204, 'water_fog_color': 329011},
          'spawners': {}, 'spawn_costs': {}, 'carvers': {}, 'features': []}


def add(*xs):
    out = xs[0]
    for x in xs[1:]:
        out = op('add', out, x)
    return out


def floor(x):
    return {'type': 'lithostitched:floor', 'argument': x}


def wrap(x, n):
    """Non-negative remainder of an integer valued function."""
    return op('add', x, op('mul', -float(n), floor(op('mul', 1.0 / n, op('add', 0.5, x)))))


def cell(ret, condition=None, region=False):
    out = {'type': 'lithostitched:cellular', 'grid_dimensions': {'horizontal': P['REG' if region else 'CELL'], 'vertical': 0},
           'jitter': P['RJIT' if region else 'JIT'], 'return_type': ret, 'salt': SALT_REG if region else SALT_CELL}
    if condition:
        out['condition'] = condition
    return out


def choice(x, lo, hi, inside, outside):
    return {'type': 'minecraft:range_choice', 'input': x, 'min_inclusive': lo, 'max_exclusive': hi,
            'when_in_range': inside, 'when_out_of_range': outside}


def origin2():
    """Squared distance to 0,0 in km."""
    km = lambda axis: {'type': 'minecraft:square', 'argument': clamp(op('mul', 0.001, {'type': 'lithostitched:axis', 'axis': axis}), -900.0, 900.0)}
    return op('add', km('x'), km('z'))


def region_value():
    """Random value of the region: below MASSIVE a massive island, then open void, then archipelago (the start)."""
    return cell('cell_value', {'function': origin2(), 'range': {
        'min_inclusive': (P['START'] / 1000) ** 2, 'max_inclusive': 1e7}, 'fallback_value': 0.999}, True)


def massive_radius(region):
    return spline(region, [(0.0, P['MR0'], (P['MR1'] - P['MR0']) / P['MASSIVE']), (P['MASSIVE'], P['MR1'], 0.0)])


def room():
    """>= 0 where the centre of an archipelago island may be. One read of the region value: it is a costly function."""
    a, b, far, k = P['MASSIVE'], P['MASSIVE'] + P['OPEN'], 20000.0, 1 + P['MWARP']
    taken = spline(region_value(), [(0.0, k * P['MR0'], k * (P['MR1'] - P['MR0']) / a), (a, k * P['MR1'], 0.0),
                                    (a + 0.001, far, 0.0), (b, far, 0.0), (b + 0.001, -far, 0.0)])
    edge = op('mul', 0.5, clamp(cell('distance_2_sub', None, True), 0.0, 9000.0))
    around = op('add', clamp(cell('distance_1', None, True), 0.0, 9000.0), op('mul', -1.0, taken))
    clear = ((P['HOME'] * 1.4 + P['GAP'] + KEEP) / 1000) ** 2  # no island on top of the home island
    return choice(origin2(), 0.0, clear, -1.0, choice(origin2(), 0.0, (P['NEAR'] / 1000) ** 2, 1.0,
                                                     op('add', -float(KEEP), op('min', edge, around))))


def world_value():
    """Random value of the world seed: one cell so large that every reachable block is in it."""
    return {'type': 'lithostitched:cellular', 'grid_dimensions': {'horizontal': 100000000, 'vertical': 0},
            'jitter': 0.001, 'return_type': 'cell_value', 'salt': SALT_SEED}


def level(kx, kz, shift):
    """Level 0..6 of the island: (kx * cell x + kz * cell z + shift) mod 7, read at the island centre.
    The cellular function only tells whether a condition holds at the centre, so it is read bit by bit."""
    # Density function constants only go up to 1e6, so the clamp comes after the scaling.
    index = lambda axis: floor(clamp(op('mul', 1.0 / P['CELL'], op('add', 0.5, {'type': 'lithostitched:axis', 'axis': axis})), -1e5, 1e5))
    lev = wrap(add(op('mul', float(kx), index('x')), op('mul', float(kz), index('z')), shift), 7)
    bits = []
    for b in range(3):
        bit = wrap(floor(op('mul', 0.5 ** b, op('add', 0.01, lev))), 2)
        on = {'type': 'minecraft:range_choice', 'input': cell('cell_value', {
            'function': bit, 'range': {'min_inclusive': 0.5, 'max_inclusive': 1.5}, 'fallback_value': -1.0}),
            'min_inclusive': -0.5, 'max_exclusive': 2.0, 'when_in_range': float(2 ** b), 'when_out_of_range': 0.0}
        bits.append(on)
    return add(*bits)


def pick(index, values):
    """values[index] for an integer valued function (a spline reads the index only once)."""
    return spline(index, [(float(i), v, 0.0) for i, v in enumerate(values)])


def digit(k, n):
    """Independent draw 0..n-1 of the island, taken from the low digits of its random value."""
    x = op('mul', float(k), df('sorteio'))
    return floor(op('mul', float(n), op('add', x, op('mul', -1.0, floor(x)))))


def flat(x):
    return {'type': 'minecraft:flat_cache', 'argument': x}


def functions():
    n = lambda k: nz('pipinha:ilhas_' + k)
    v = df('sorteio')
    f = {'sorteio': flat(cell('cell_value', {'function': room(), 'range': {'min_inclusive': 0.0, 'max_inclusive': 1e6},
                                             'fallback_value': -1.0}))}  # -1: no island in this cell
    f['regiao'] = flat(region_value())
    # Distance to the coast in blocks: > 0 on the island, < 0 over the void. First the massive island.
    own = op('add', op('mul', massive_radius(df('regiao')), op('add', 1.0, op('mul', P['MWARP'], add(
        n('contorno_massiva'), op('mul', 0.12, n('contorno')))))), op('mul', -1.0, clamp(cell('distance_1', None, True), 0.0, 9000.0)))
    border = add(-float(P['MGAP']), op('mul', 0.5, clamp(cell('distance_2_sub', None, True), 0.0, 9000.0)),
                 op('mul', 200.0, n('contorno_massiva')), op('mul', P['GAPN'], n('contorno')))
    # The home island takes its climate from the same noises as the massive ones. (r^2 - d^2) / 2r is close to r - d.
    r = op('mul', P['HOME'] / 1000, op('add', 1.0, op('mul', P['WARP'], n('contorno'))))
    home = clamp(op('mul', 500 / (P['HOME'] / 1000), op('add', {'type': 'minecraft:square', 'argument': r}, op('mul', -1.0, origin2()))), -3000.0, 3000.0)
    f['mascara_massiva'] = flat(op('max', home, choice(df('regiao'), -1.0, P['MASSIVE'], op('min', own, border), -3000.0)))
    massive = lambda a, b: choice(df('mascara_massiva'), -100.0, 100000.0, a, b)
    family = level(1, 3, floor(op('mul', 7.0, world_value())))
    f['indice'] = flat(op('add', op('mul', float(PER_FAMILY), family), digit(53, PER_FAMILY)))
    wide = lambda k, scale, mid, lo, hi: clamp(op('add', mid, op('mul', scale, n(k))), lo, hi)
    climate = lambda i, noise: flat(massive(noise, pick(df('indice'), [c[i] for c in CLIMATES])))
    f['clima_temperatura'] = climate(0, wide('temperatura', 1.7, 0.0, -0.85, 0.85))
    f['clima_umidade'] = climate(1, wide('umidade', 1.5, 0.0, -0.8, 0.8))
    f['clima_erosao'] = climate(3, wide('erosao', 1.6, 0.05, -0.85, 0.7))
    weird = wide('estranheza', 1.7, 0.0, -0.95, 0.95)  # weirdness near 0 is the river biome, dry up here
    f['clima_estranheza'] = climate(4, choice(weird, -0.1, 0.1, 0.12, weird))
    f['clima_interior'] = climate(2, wide('continente', 1.2, 0.35, 0.02, 0.56))
    small, large = (P['R1'] - P['R0']) / P['SMALL'], (P['R2'] - P['R1']) / (1 - P['SMALL'])
    f['raio'] = flat(spline(op('max', v, 0.0), [(0.0, P['R0'], small), (P['SMALL'], P['R1'], large), (1.0, P['R2'], large)]))
    # Then the archipelago island.
    own = op('add', op('mul', df('raio'), op('add', 1.0, op('mul', P['WARP'], n('contorno')))),
             op('mul', -1.0, clamp(cell('distance_1'), 0.0, 3000.0)))
    border = add(-P['GAP'] / 2, op('mul', 0.5, clamp(cell('distance_2_sub'), 0.0, 3000.0)),
                 op('mul', P['GAPN'], clamp(n('contorno'), -1.0, 0.0)))
    f['mascara'] = flat(op('max', df('mascara_massiva'), choice(v, -0.5, 2.0, op('min', own, border), -3000.0)))
    f['costa'] = flat(spline(df('mascara'), CONT_PTS))
    f['clima_continente'] = choice(Y, -65.0, 8.0, df('costa'), df('clima_interior'))
    t = lambda width: clamp(op('mul', 1.0 / width, df('mascara')), 0.0, 1.0)
    f['interior'] = c2d(t(P['SHORE']))
    f['espessura'] = c2d(op('mul', op('mul', op('add', P['D0'], op('mul', P['D1'], massive(0.8, op('max', v, 0.0)))), spline(t(P['BOWL_W']), BOWL)),
                            op('add', 1.0, op('mul', 0.35, n('fundo')))))
    hills = op('add', op('mul', P['HILL'], n('relevo')),
               op('mul', op('mul', P['MOUNT'], op('max', n('relevo'), 0.0)), t(P['BOWL_W'])))
    f['superficie'] = c2d(op('add', op('add', P['BASE'], op('mul', P['ALT'], n('altitude'))),
                             op('add', op('mul', df('interior'), hills), op('mul', -5.0, op('add', 1.0, op('mul', -1.0, df('interior')))))))
    # Solid between the bottom (surface - thickness) and the surface; 8 blocks per density unit.
    top = op('add', df('superficie'), op('mul', -1.0, Y))
    bottom = op('add', Y, op('add', df('espessura'), op('mul', -1.0, df('superficie'))))
    base = op('add', op('mul', 0.125, op('min', top, bottom)), op('mul', 0.1, clamp(df('mascara'), -40.0, 0.0)))
    f['terreno_base'] = op('min', base, op('mul', 0.125, op('add', Y, 56.0)))  # nothing below y -56
    # Preliminary surface for the surface rules, defined over the void too: a chunk corner over the
    # void without one makes the game skip grass, sand and snow there and the shore stays bare stone.
    f['superficie_previa'] = op('mul', 0.125, top)
    f['terreno'] = {'type': 'minecraft:cache_once', 'argument': op('add', df('terreno_base'), op(
        'mul', op('mul', 0.3, nz('pipinha:ilhas_rocha', 1.0, 1.0)), df('interior')))}
    return f


def router():
    T = df('terreno')
    caves = op('max', op('min', op('min', op('add', op('mul', 4.0, {'type': 'minecraft:square', 'argument': nz('minecraft:cave_layer', 1.0, 8.0)}),
        op('add', clamp(op('add', 0.27, nz('minecraft:cave_cheese', 1.0, 0.6666666666666666)), -1.0, 1.0),
           clamp(op('add', 1.5, op('mul', -0.64, T)), 0.0, 0.5))), 'minecraft:overworld/caves/entrances'),
        op('add', 'minecraft:overworld/caves/spaghetti_2d', 'minecraft:overworld/caves/spaghetti_roughness_function')),
        {'type': 'minecraft:range_choice', 'input': 'minecraft:overworld/caves/pillars', 'min_inclusive': -1000000.0,
         'max_exclusive': 0.03, 'when_in_range': -1000000.0, 'when_out_of_range': 'minecraft:overworld/caves/pillars'})
    choice = {'type': 'minecraft:range_choice', 'input': T, 'min_inclusive': -1000000.0, 'max_exclusive': 1.5625,
              'when_in_range': op('min', T, op('mul', 5.0, 'minecraft:overworld/caves/entrances')), 'when_out_of_range': caves}
    final = op('min', {'type': 'minecraft:squeeze', 'argument': op('mul', 0.64, {'type': 'minecraft:interpolated',
               'argument': op('add', choice, {'type': 'minecraft:beardifier'})})}, 'minecraft:overworld/caves/noodle')
    vein = lambda k2: terralith_json(f'density_function/overworld/noise_router/{k2}.json')  # ore veins as in Terralith
    return {
        'barrier': 0.0, 'fluid_level_floodedness': 0.0, 'fluid_level_spread': 0.0, 'lava': 0.0,
        'temperature': df('clima_temperatura'), 'vegetation': df('clima_umidade'), 'continents': df('clima_continente'),
        'erosion': df('clima_erosao'), 'ridges': df('clima_estranheza'),
        # Biome depth is 0 at the island surface and grows downwards (cave biomes inside islands).
        'depth': op('add', {'type': 'minecraft:y_clamped_gradient', 'from_y': -64, 'to_y': 320, 'from_value': 1.5, 'to_value': -1.5},
                    op('add', -1.0, op('mul', 1 / 128, df('superficie')))),
        'initial_density_without_jaggedness': df('superficie_previa'), 'final_density': final,
        'vein_toggle': vein('vein_toggle'), 'vein_ridged': vein('vein_ridged'), 'vein_gap': vein('vein_gap'),
    }


def terralith_json(rel):
    jar = glob.glob(os.path.join(ROOT, 'mods', 'Terralith_*.jar'))[0]
    with zipfile.ZipFile(jar) as z:
        return json.loads(z.read('data/minecraft/worldgen/' + rel))


def write(rel, data):
    path = os.path.join(PACK, rel)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w', encoding='utf-8') as fh:
        json.dump(data, fh, indent=1 if 'noise_settings' not in rel else None, ensure_ascii=False)
        fh.write('\n')


def main():
    ter = terralith_json('noise_settings/overworld.json')
    write('pack.mcmeta', {'pack': {'pack_format': 48, 'description':
          "Pipinha's Village: tipo de mundo Ilhas Flutuantes (ilhas no vazio com biomas, cavernas e cidades)"}})
    for old in ('noise', 'density_function/ilhas'):  # drop files of shapes that no longer exist
        for path in glob.glob(os.path.join(PACK, 'data/pipinha/worldgen', old, '*.json')):
            os.remove(path)
    for k, (octave, amps) in NOISES.items():
        write(f'data/pipinha/worldgen/noise/ilhas_{k}.json', {'firstOctave': octave, 'amplitudes': amps})
    for k, v in functions().items():
        write(f'data/pipinha/worldgen/density_function/ilhas/{k}.json', v)
    write('data/pipinha/worldgen/noise_settings/ilhas_flutuantes.json', {
        'sea_level': -64, 'disable_mob_generation': False, 'aquifers_enabled': False, 'ore_veins_enabled': True,
        'legacy_random_source': False, 'default_block': {'Name': 'minecraft:stone'},
        'default_fluid': {'Name': 'minecraft:water', 'Properties': {'level': '0'}},
        'noise': {'min_y': -64, 'height': 384, 'size_horizontal': 1, 'size_vertical': 2},
        'noise_router': router(), 'spawn_target': SPAWN, 'surface_rule': ter['surface_rule']})
    vanilla = lambda dim, gen: {'type': 'minecraft:' + dim, 'generator': gen}
    write('data/pipinha/worldgen/world_preset/ilhas_flutuantes.json', {'dimensions': {
        'minecraft:overworld': vanilla('overworld', {'type': 'minecraft:noise', 'settings': ID,
            'biome_source': {'type': 'minecraft:multi_noise', 'preset': 'minecraft:overworld'}}),
        'minecraft:the_nether': vanilla('the_nether', {'type': 'minecraft:noise', 'settings': 'minecraft:nether',
            'biome_source': {'type': 'minecraft:multi_noise', 'preset': 'minecraft:nether'}}),
        'minecraft:the_end': vanilla('the_end', {'type': 'minecraft:noise', 'settings': 'minecraft:end',
            'biome_source': {'type': 'minecraft:the_end'}})}})
    write('data/minecraft/tags/worldgen/world_preset/normal.json', {'replace': False, 'values': [ID]})
    # Structures never start over the void: the surface under the start must exist (y >= -48).
    # Normal worlds always pass (their surface is never below the sea floor). Nether/End
    # structures and the stronghold (End access, placed on fixed rings) are left unwrapped.
    write('data/pipinha/lithostitched/worldgen_modifier/estruturas_sem_vazio.json', {
        'type': 'lithostitched:set_structure_spawn_condition',
        'structures': {'type': 'lithostitched:regex', 'pattern': SKIP_RE},
        'spawn_condition': {'type': 'lithostitched:height_filter', 'range_type': 'absolute',
                            'heightmap': 'WORLD_SURFACE_WG', 'permitted_range': {'min_inclusive': -48, 'max_inclusive': 512}}})
    write('data/pipinha/worldgen/biome/vacuo.json', VACUUM)
    write_water()
    write_lc_profile()
    print('written', PACK)


# Water: lakes, cave pools and springs as features. Aquifers stay off: they fill every empty
# block under their level, so the void under and around the islands would flood. Every
# placement starts with ISLAND_ONLY (y -64 is bedrock in any other overworld and void here),
# so the biome modifiers, valid for every world, only act in this world type. LakeFeature
# aborts when its rim below the water line is not solid, so a lake never opens to the void.
# W: chance 1/N per chunk (lakes, cave pools, cascades) or attempts per chunk (springs).
W = dict(LAGO=16, LAGO_N=3, LAGOA=10, UMIDA=3, CAVERNA=4, BORDA=4, CASCATA=2)
GRID = (0, 5, 10, 15)  # lake footprint is origin..origin+15: ground checked on a 4x4 grid
ISLAND_ONLY = [{'type': 'minecraft:height_range', 'height': {'type': 'minecraft:constant', 'value': {'absolute': -64}}},
               {'type': 'minecraft:block_predicate_filter', 'predicate': {'type': 'minecraft:matching_blocks', 'blocks': 'minecraft:air'}}]
OPEN = ['minecraft:air', 'minecraft:cave_air', 'minecraft:void_air']
TAGS = {  # natural ground: Lost Cities streets, roofs and village paths are left out
    'ilhas_chao': ['#minecraft:dirt', '#minecraft:sand', 'minecraft:gravel', 'minecraft:clay', 'minecraft:snow_block'],
    'ilhas_rocha': ['#minecraft:base_stone_overworld', '#minecraft:dirt', 'minecraft:gravel', 'minecraft:clay',
                    'minecraft:calcite', 'minecraft:dripstone_block', 'minecraft:smooth_basalt'],
    'ilhas_nascente': ['#pipinha:ilhas_rocha', '#minecraft:sand', 'minecraft:sandstone', 'minecraft:red_sandstone',
                       '#minecraft:terracotta', 'minecraft:snow_block', 'minecraft:powder_snow', 'minecraft:packed_ice'],
}


def pf(name, step):
    return {'type': 'minecraft:' + name, **step}


def ground(tag, pts, dys):
    """Every point has the tag at one of the dy offsets: flat, natural ground (no city)."""
    return {'type': 'minecraft:all_of', 'predicates': [{'type': 'minecraft:any_of', 'predicates': [
        {'type': 'minecraft:matching_block_tag', 'tag': 'pipinha:' + tag, 'offset': [dx, dy, dz]} for dy in dys]}
        for dx, dz in pts]}


def check_offsets(node):
    """The game refuses to open ANY world when a predicate offset is beyond 16 blocks."""
    if isinstance(node, dict):
        if any(abs(v) > 16 for v in node.get('offset', [])):
            raise ValueError(f'block predicate offset beyond 16 blocks: {node}')
        node = list(node.values())
    if isinstance(node, list):
        for child in node:
            check_offsets(child)


def at(blocks, dy):
    return {'type': 'minecraft:matching_blocks', 'blocks': blocks, 'offset': [0, dy, 0]}


def water_features():
    uni = lambda lo, hi: {'type': 'minecraft:uniform', 'min_inclusive': lo, 'max_inclusive': hi}
    abs_uni = lambda lo, hi: {'type': 'minecraft:uniform', 'min_inclusive': {'absolute': lo}, 'max_inclusive': {'absolute': hi}}
    filt = lambda p: pf('block_predicate_filter', {'predicate': p})
    shift = lambda dy: pf('random_offset', {'xz_spread': 0, 'y_spread': dy})
    surface = [pf('heightmap', {'heightmap': 'WORLD_SURFACE_WG'}),
               filt(ground('ilhas_chao', [(x, z) for x in GRID for z in GRID], (-2, -1, 0))), pf('biome', {})]
    head = lambda n: [pf('rarity_filter', {'chance': n}), pf('in_square', {})] + ISLAND_ONLY
    scan = lambda d, steps: pf('environment_scan', {
        'direction_of_search': d, 'max_steps': steps, 'allowed_search_condition': {'type': 'minecraft:matching_blocks', 'blocks': OPEN},
        'target_condition': {'type': 'minecraft:not', 'predicate': {'type': 'minecraft:matching_blocks', 'blocks': OPEN}}})
    spring = lambda below: {'type': 'minecraft:spring_feature', 'config': {
        'state': {'Name': 'minecraft:water', 'Properties': {'falling': 'true'}}, 'requires_block_below': below,
        'rock_count': 4, 'hole_count': 1, 'valid_blocks': '#pipinha:ilhas_nascente'}}
    configured = {
        'ilhas_lago': {'type': 'minecraft:lake', 'config': {
            'fluid': {'type': 'minecraft:simple_state_provider', 'state': {'Name': 'minecraft:water', 'Properties': {'level': '0'}}},
            'barrier': {'type': 'minecraft:simple_state_provider', 'state': {'Name': 'minecraft:air'}}}},
        'ilhas_nascente_borda': spring(True), 'ilhas_cascata': spring(False)}
    placed = {
        # Lake: 3 overlapping blobs (up to ~24 blocks); pond: one blob; wet biomes get extra ponds.
        'ilhas_lago': ('ilhas_lago', head(W['LAGO']) + [pf('count', {'count': W['LAGO_N']}),
                       pf('random_offset', {'xz_spread': uni(-8, 0), 'y_spread': 0})] + surface),
        'ilhas_lagoa': ('ilhas_lago', head(W['LAGOA']) + surface),
        'ilhas_lagoa_umida': ('ilhas_lago', head(W['UMIDA']) + surface),
        # Cave pool: from a cave, down to its floor, at least 6 blocks under the island surface.
        'ilhas_lago_caverna': ('ilhas_lago', head(W['CAVERNA']) + [
            pf('height_range', {'height': abs_uni(-40, 150)}), scan('down', 32),
            pf('surface_relative_threshold_filter', {'heightmap': 'OCEAN_FLOOR_WG', 'max_inclusive': -6}),
            filt(ground('ilhas_rocha', [(0, 0), (15, 0), (0, 15), (15, 15), (8, 8)], (-2, -1, 0, 1, 2))), pf('biome', {})]),
        # Spring 3 to 12 blocks under natural ground with one open side: the underside slope at
        # the island rim and steep mountain sides (caves start 12 blocks down). Water runs out
        # and falls over the edge.
        'ilhas_nascente_borda': ('ilhas_nascente_borda', [pf('count', {'count': W['BORDA']}), pf('in_square', {})] + ISLAND_ONLY + [
            pf('heightmap', {'heightmap': 'WORLD_SURFACE_WG'}), filt({'type': 'minecraft:matching_block_tag', 'tag': 'pipinha:ilhas_nascente', 'offset': [0, -1, 0]}),
            pf('random_offset', {'xz_spread': 0, 'y_spread': uni(-12, -3)}), pf('biome', {})]),
        # Cascade: up from the void to the island bottom; open only below, void 20 blocks down.
        # Predicate offsets are capped at 16 blocks, so the check moves 10 down and back.
        'ilhas_cascata': ('ilhas_cascata', head(W['CASCATA']) + [
            pf('height_range', {'height': abs_uni(-50, 140)}), scan('up', 24),
            shift(-10), filt({'type': 'minecraft:all_of', 'predicates': [at(OPEN, 0), at(OPEN, -10)]}), shift(10), pf('biome', {})]),
    }
    return configured, placed


def write_water():
    for k, v in TAGS.items():
        write(f'data/pipinha/tags/block/{k}.json', {'replace': False, 'values': v})
    configured, placed = water_features()
    for k, v in configured.items():
        write(f'data/pipinha/worldgen/configured_feature/{k}.json', v)
    for k, (feat, placement) in placed.items():
        check_offsets(placement)
        write(f'data/pipinha/worldgen/placed_feature/{k}.json', {'feature': 'pipinha:' + feat, 'placement': placement})
    mod = lambda biomes, feats, step: {'type': 'neoforge:add_features', 'biomes': biomes,
                                       'features': ['pipinha:' + f for f in feats], 'step': step}
    write('data/pipinha/neoforge/biome_modifier/ilhas_agua_lagos.json', mod(
        {'type': 'neoforge:and', 'values': ['#minecraft:is_overworld', {'type': 'neoforge:not', 'value': '#c:is_dry/overworld'}]},
        ['ilhas_lago', 'ilhas_lagoa'], 'lakes'))
    write('data/pipinha/neoforge/biome_modifier/ilhas_agua_brejo.json', mod(
        {'type': 'neoforge:and', 'values': ['#minecraft:is_overworld', {'type': 'neoforge:or', 'values': ['#c:is_swamp', '#c:is_wet/overworld']},
                                            {'type': 'neoforge:not', 'value': '#c:is_dry/overworld'}]}, ['ilhas_lagoa_umida'], 'lakes'))
    write('data/pipinha/neoforge/biome_modifier/ilhas_agua_cavernas.json', mod('#minecraft:is_overworld', ['ilhas_lago_caverna'], 'lakes'))
    write('data/pipinha/neoforge/biome_modifier/ilhas_agua_nascentes.json', mod(
        '#minecraft:is_overworld', ['ilhas_nascente_borda', 'ilhas_cascata'], 'fluid_springs'))


def write_lc_profile():
    with open(os.path.join(LC_DIR, 'sunlit_cozy.json'), encoding='utf-8') as fh:
        prof = json.load(fh)
    lc, cities = prof['lostcity'], prof['cities']
    lc.update({'landscapeType': 'floating', 'description': 'Pipinha: cidades raras nas ilhas flutuantes',
               'icon': 'textures/gui/icon_floating.png', 'highwaySupports': False, 'bridgeSupports': False,
               'highwayHubMinimumPotential': 1.0, 'highwayMinimumRouteLength': 4096, 'scatteredChanceMultiplier': 1.0, 'spawnCheckRadius': 400,
               'spawnCheckAttempts': 20000, 'spawnRadiusIncrease': 200, 'seaLevel': -1})
    cities.update({'cityChance': 0.0006, 'cityMinRadius': 60, 'cityMaxRadius': 140, 'cityAvoidVoid': True})
    prof['public'] = True
    # No highways: routes never exceed ~1.42 x highwayMaximumHubDistance, below the 4096 minimum length.
    # Lost Cities does not clamp the profile and crashes on world creation when a value is out of range.
    assert 0 <= lc['highwayHubMinimumPotential'] <= 1 and 0 <= lc['highwayMinimumRouteLength'] <= 4096
    assert lc['highwayMaximumHubDistance'] * 1.5 < lc['highwayMinimumRouteLength']
    with open(os.path.join(LC_DIR, 'pipinha_ilhas.json'), 'w', encoding='utf-8') as fh:
        json.dump(prof, fh, indent=1, ensure_ascii=False)
        fh.write('\n')


if __name__ == '__main__':
    main()

#!/usr/bin/env python3
"""Generates the "Ilhas Flutuantes" world type: the global datapack
moonlight-global-datapacks/pipinha_ilhas (world preset, noise settings, island density
functions, structure spawn condition, water features and their biome modifiers) and the
Lost Cities profile pipinha_ilhas.

The surface rule is copied from the installed Terralith overworld noise settings, so rerun
this script after updating Terralith. Island shape parameters live in P and water chances in
W (ilhas_preview.py renders the shape and, with --agua, simulates the surface lakes). Usage: python3 tools/pack_tools/gen_ilhas_flutuantes.py
"""
import glob, json, os, zipfile

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
PACK = os.path.join(ROOT, 'moonlight-global-datapacks', 'pipinha_ilhas')
LC_DIR = os.path.join(ROOT, 'config', 'lostcities', 'profiles')
ID = 'pipinha:ilhas_flutuantes'
SKIP_RE = '^(?!minecraft:(stronghold|fortress|bastion_remnant|nether_fossil|ruined_portal_nether|end_city)$).*'

# noise id -> (firstOctave, amplitudes)
NOISES = {
    'gigantes': (-9, [1.0, 0.5, 0.25]), 'medias': (-7, [1.0, 0.5, 0.25]),
    'ilhotas': (-5, [1.0, 0.5]), 'regiao': (-10, [1.0, 0.5]), 'altitude': (-8, [1.0, 0.5]),
    'relevo': (-7, [1.0, 0.6, 0.35, 0.2]), 'fundo': (-5, [1.0, 0.6, 0.3]),
    'rocha': (-6, [1.0, 0.5, 0.25]), 'continente': (-10, [1.0, 0.5]),
}
# Island mask: term = noise - threshold (+ region weight); edge = 1/width of the shore ramp.
P = dict(TG=0.20, KG=0.25, EG=3.0, TM=0.38, EM=5.0, TS=0.50, KS=0.30, ES=8.0, EA=5.0,
         DG=90, DM=45, DS=16, BASE=84, ALT=26, HILL=10, MOUNT=34,
         CLIMATE=0.3, EROS=0.3, WEIRD=0.12, WAMP=1.0, CH=0.6)
# Biome borders of the installed parameter lists (Terralith + vanilla bands used by TerraBlender
# regions): the island mask is cut by a void channel of half width DELTA around each one, so an
# island sits inside one climate cell (one biome, two where a TerraBlender region edge crosses it).
BORDERS = {
    'temperatura': ([-0.727, -0.45, -0.155, 0.2, 0.55, 0.77], 0.015),
    'umidade': ([-0.585, -0.35, -0.1, 0.1, 0.3, 0.565], 0.015),
    'erosao': ([-0.78, -0.375, -0.223, 0.05, 0.4, 0.565], 0.015),
    'estranheza': ([-0.933, -0.767, -0.567, -0.4, -0.267, -0.19, 0.19, 0.267, 0.4, 0.567, 0.767, 0.933], 0.013),
    'continente': ([0.3, 0.62], 0.015),
}


def nz(name, xz=1.0, y=0.0):
    return {'type': 'minecraft:noise', 'noise': name, 'xz_scale': xz, 'y_scale': y}


def op(t, a, b):
    return {'type': 'minecraft:' + t, 'argument1': a, 'argument2': b}


def clamp(x, lo, hi):
    return {'type': 'minecraft:clamp', 'input': x, 'min': lo, 'max': hi}


def c2d(x):
    return {'type': 'minecraft:cache_2d', 'argument': x}


def spline(coord, pts):
    return {'type': 'minecraft:spline', 'spline': {'coordinate': coord, 'points': [
        {'location': l, 'value': v, 'derivative': d} for l, v, d in pts]}}


def shifted(noise, xz):
    return {'type': 'minecraft:flat_cache', 'argument': {
        'type': 'minecraft:shifted_noise', 'noise': noise, 'xz_scale': xz, 'y_scale': 0.0,
        'shift_x': 'minecraft:shift_x', 'shift_y': 0.0, 'shift_z': 'minecraft:shift_z'}}


def df(name):
    return 'pipinha:ilhas/' + name


Y = {'type': 'minecraft:y_clamped_gradient', 'from_y': -64, 'to_y': 320, 'from_value': -64.0, 'to_value': 320.0}
BOWL = [(0.0, 0.0, 2.5), (0.3, 0.62, 1.0), (1.0, 1.0, 0.15)]  # underside profile: round bowl, not a cone
AWAY = 0.12  # weirdness kept off 0: no river valleys cutting the islands
WEIRD_PTS = [(-1.0, -1.0, 1 - AWAY), (-0.01, -AWAY - 0.01 * (1 - AWAY), 1 - AWAY),
             (0.01, AWAY + 0.01 * (1 - AWAY), 1 - AWAY), (1.0, 1.0, 1 - AWAY)]


def weird_value(raw):
    """Python twin of the weirdness spline (used by ilhas_preview.py)."""
    w = max(-1.0, min(1.0, raw * P['WAMP']))
    return (AWAY + (1 - AWAY) * abs(w)) * (1 if w >= 0 else -1)


def climate():
    k, e, w = 0.25 * P['CLIMATE'], 0.25 * P['EROS'], 0.25 * P['WEIRD']
    return {'temperatura': shifted('minecraft:temperature', k), 'umidade': shifted('minecraft:vegetation', k),
            'erosao': shifted('minecraft:erosion', e),
            'estranheza': spline(op('mul', P['WAMP'], shifted('minecraft:ridge', w)), WEIRD_PTS),
            'continente': clamp(op('add', 0.35, op('mul', 0.45, nz('pipinha:ilhas_continente'))), -0.05, 1.0)}


def channel(name):
    """1 on a biome border of this climate value, 0 farther than DELTA from every border."""
    borders, d = BORDERS[name]
    pts = [(-1.5, 0.0, 0.0)]
    for b in borders:
        pts += [(b - d, 0.0, 0.0), (b, 1.0, 0.0), (b + d, 0.0, 0.0)]
    return spline(df('clima_' + name), pts + [(1.5, 0.0, 0.0)])


def functions():
    n = lambda k: nz('pipinha:ilhas_' + k)
    f = {
        'termo_gigante': c2d(op('add', n('gigantes'), op('add', -P['TG'], op('mul', P['KG'], n('regiao'))))),
        'termo_media': c2d(op('add', n('medias'), -P['TM'])),
        'termo_ilhota': c2d(op('add', n('ilhotas'), op('add', -P['TS'], op('mul', -P['KS'], n('regiao'))))),
    }
    for k, v in climate().items():
        f['clima_' + k] = v
    pen = channel('temperatura')
    for k in ('umidade', 'erosao', 'estranheza', 'continente'):
        pen = op('add', pen, channel(k))
    f['mascara'] = c2d(op('add', op('max', df('termo_gigante'), op('max', df('termo_media'), df('termo_ilhota'))),
                          op('mul', -P['CH'], pen)))
    t = lambda term, e: clamp(op('mul', e, df(term)), 0.0, 1.0)
    f['interior'] = c2d(clamp(op('mul', P['EA'], df('mascara')), 0.0, 1.0))
    thick = op('max', op('mul', P['DG'], spline(t('termo_gigante', P['EG']), BOWL)),
               op('max', op('mul', P['DM'], spline(t('termo_media', P['EM']), BOWL)),
                  op('mul', P['DS'], spline(t('termo_ilhota', P['ES']), BOWL))))
    f['espessura'] = c2d(op('mul', thick, op('add', 1.0, op('mul', 0.35, n('fundo')))))
    hills = op('add', op('mul', P['HILL'], n('relevo')),
               op('mul', op('mul', P['MOUNT'], op('max', n('relevo'), 0.0)), t('termo_gigante', P['EG'])))
    f['superficie'] = c2d(op('add', op('add', P['BASE'], op('mul', P['ALT'], n('altitude'))),
                             op('add', op('mul', df('interior'), hills), op('mul', -5.0, op('add', 1.0, op('mul', -1.0, df('interior')))))))
    # Solid between the bottom (surface - thickness) and the surface; 8 blocks per density unit.
    top = op('add', df('superficie'), op('mul', -1.0, Y))
    bottom = op('add', Y, op('add', df('espessura'), op('mul', -1.0, df('superficie'))))
    base = op('add', op('mul', 0.125, op('min', top, bottom)), op('mul', 4.0, op('min', df('mascara'), 0.0)))
    f['terreno_base'] = op('min', base, op('mul', 0.125, op('add', Y, 56.0)))  # nothing below y -56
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
        'initial_density_without_jaggedness': df('terreno_base'), 'final_density': final,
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
    for k, (octave, amps) in NOISES.items():
        write(f'data/pipinha/worldgen/noise/ilhas_{k}.json', {'firstOctave': octave, 'amplitudes': amps})
    for k, v in functions().items():
        write(f'data/pipinha/worldgen/density_function/ilhas/{k}.json', v)
    write('data/pipinha/worldgen/noise_settings/ilhas_flutuantes.json', {
        'sea_level': -64, 'disable_mob_generation': False, 'aquifers_enabled': False, 'ore_veins_enabled': True,
        'legacy_random_source': False, 'default_block': {'Name': 'minecraft:stone'},
        'default_fluid': {'Name': 'minecraft:water', 'Properties': {'level': '0'}},
        'noise': {'min_y': -64, 'height': 384, 'size_horizontal': 1, 'size_vertical': 2},
        'noise_router': router(), 'spawn_target': ter['spawn_target'], 'surface_rule': ter['surface_rule']})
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
               'highwayHubMinimumPotential': 2.0, 'scatteredChanceMultiplier': 1.0, 'spawnCheckRadius': 400,
               'spawnCheckAttempts': 20000, 'spawnRadiusIncrease': 200, 'seaLevel': -1})
    cities.update({'cityChance': 0.0006, 'cityMinRadius': 60, 'cityMaxRadius': 140, 'cityAvoidVoid': True})
    prof['public'] = True
    with open(os.path.join(LC_DIR, 'pipinha_ilhas.json'), 'w', encoding='utf-8') as fh:
        json.dump(prof, fh, indent=1, ensure_ascii=False)
        fh.write('\n')


if __name__ == '__main__':
    main()

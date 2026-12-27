#!/usr/bin/env bash
# Tests what the bounty board asks for (bountyObjectives.js and updateBountyBoard.js) and
# what the villagers order (townOrders.js) outside the game,
# on the real Rhino and NBT classes, with the real pools and the stats of a save.
# Usage: tools/pack_tools/js_harness/run_bounty_objectives.sh [save name]. Needs docker, eclipse-temurin:21-jdk.
set -eu
HERE="$(cd "$(dirname "$0")" && pwd)"
ROOT="$(cd "$HERE/../../.." && pwd)"
INSTALL="$HOME/Documentos/curseforge/minecraft/Install"
WORK="$(mktemp -d)"
trap 'rm -rf -- "$WORK"' EXIT
cp "$HERE"/{ItemDataHarness.java,NbtMixinPatcher.java,itemDataStubs.js,bountyObjectivesTests.js,bountyObjectivesChecks.js} "$WORK/"
python3 -I - "$ROOT" "$WORK" "${1:-Floating Islands}" <<'PY'
import json, re, subprocess, sys
from pathlib import Path
root, work, save = Path(sys.argv[1]), Path(sys.argv[2]), sys.argv[3]
data = root / 'kubejs/data'
read = lambda p: (root / 'kubejs' / p).read_text()
def tag(tid):
    ns, path = tid.split(':')
    file, out = data / ns / 'tags/item' / f'{path}.json', []
    for v in json.loads(file.read_text())['values'] if file.exists() else []:
        v = v['id'] if isinstance(v, dict) else v
        out += tag(v[1:]) if v[0] == '#' else [v]
    return out
pools = {f.stem: json.loads(f.read_text())['content'] for f in (data / 'bountiful/bounty_pools/society').glob('*.json')}
decrees = {f.stem: json.loads(f.read_text())['objectives'] for f in (data / 'bountiful/bounty_decrees/society').glob('*.json')}
stats = json.loads(next((root / 'saves' / save / 'stats').glob('*.json')).read_text())['stats']
canonical = dict(re.findall(r'"([a-z0-9_.-]+:[a-z0-9_/.-]+)": "([a-z0-9_.-]+:[a-z0-9_/.-]+)"', read('startup_scripts/globalCanonicalItems.js')))
fishes = [e['content'] for e in pools['fishing_objs'].values()]
values = json.loads(subprocess.run(['node', str(root / 'tools/pack_tools/sell_values.js')], cwd=root, capture_output=True, text=True, check=True).stdout)['trades']
(work / '1_data.js').write_text('var DATA = %s;\n' % json.dumps({
    'pools': pools, 'decrees': decrees, 'canonical': canonical, 'fishes': fishes, 'values': {k: v[0] for k, v in values.items()},
    'tags': {e['content']: tag(e['content']) for p in pools.values() for e in p.values() if e['type'] == 'item_tag'},
    'save': {'crafted': stats.get('minecraft:crafted', {}), 'picked_up': stats.get('minecraft:picked_up', {})}}))
handlers = read('startup_scripts/globalBlockEntityHandlers.js')
nbt = handlers[handlers.index('global.nbtStr ='):handlers.index('// Artisan machine diagnostics')]
demand = read('startup_scripts/professions/demand.js')
demand = demand[demand.index('global.WEEKLY_DEMAND ='):demand.index('// END GENERATED')]
wrap = lambda s: '(function () {\n' + s + '\n})();\n'
(work / '2_scripts.js').write_text(nbt + demand + wrap(read('startup_scripts/professions/bountyObjectives.js')) + wrap(read('startup_scripts/professions/townOrders.js')) + wrap(read('server_scripts/blockEvents/updateBountyBoard.js')))
PY
docker run --rm --security-opt label=disable -v "$WORK":/w -v "$ROOT/mods":/mods:ro -v "$INSTALL/libraries":/opt/libs:ro -w /tmp eclipse-temurin:21-jdk sh -c '
L=/opt/libs
CP=$(ls /mods/rhino-2101*.jar | head -n 1):$(ls $L/net/minecraft/client/1.21.1-*/client-1.21.1-*-srg.jar | head -n 1)
CP=$CP:$(ls $L/net/minecraft/client/1.21.1-*/client-1.21.1-*-extra.jar | head -n 1):$(ls $L/com/mojang/authlib/6.0.54/*.jar | head -n 1)
CP=$CP:$(find $L -name "*.jar" -not -path "*/net/minecraft/*" -not -path "*/neoforged/neoforge/*" -not -path "*/minecraftforge/*" | sort -r | tr "\n" ":")
CP=$CP:$(ls /mods/kubejs-neoforge-2101*.jar | head -n 1)
mkdir -p /tmp/o /tmp/p
javac -nowarn -proc:none -d /tmp/o -cp "$CP" /w/NbtMixinPatcher.java && java -cp "/tmp/o:$CP" NbtMixinPatcher /tmp/p 2>&1 | tail -n 5
javac -nowarn -proc:none -d /tmp/o -cp "/tmp/p:$CP" /w/ItemDataHarness.java 2>&1 | grep -v "^Note" ; java -cp "/tmp/p:/tmp/o:$CP" ItemDataHarness /w/itemDataStubs.js /w/1_data.js /w/bountyObjectivesTests.js /w/2_scripts.js /w/bountyObjectivesChecks.js 2>&1 | tail -n 60'

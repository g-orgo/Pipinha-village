#!/usr/bin/env bash
# Tests the scripts that keep data in items (fish pond, prize machine, plushies, longwing eggs,
# mana fruit, endless entrana, terrasteel, fishing rod) outside the game: the item is created, the
# block is broken and placed again, and every reader is checked.
# Usage: tools/pack_tools/js_harness/run_item_data.sh [git-ref] (a ref tests the scripts of that
# commit instead of the working tree). Needs docker, eclipse-temurin:21-jdk.
set -eu
HERE="$(cd "$(dirname "$0")" && pwd)"
ROOT="$(cd "$HERE/../../.." && pwd)"
INSTALL="$HOME/Documentos/curseforge/minecraft/Install"
WORK="$(mktemp -d)"
trap 'rm -rf -- "$WORK"' EXIT
cp "$HERE/ItemDataHarness.java" "$HERE/NbtMixinPatcher.java" "$HERE/itemDataStubs.js" "$HERE/itemDataTests.js" "$WORK/"
python3 -I - "$ROOT" "$WORK" "${1:-}" <<'PY'
import json, re, subprocess, sys
from pathlib import Path
root, work, ref = Path(sys.argv[1]), Path(sys.argv[2]), sys.argv[3]
def read(path):
    if not ref:
        return (root / path).read_text()
    return subprocess.run(['git', '-C', str(root), 'show', f'{ref}:./{path}'], check=True, capture_output=True, text=True).stdout
S, V = 'kubejs/startup_scripts/', 'kubejs/server_scripts/'
handlers, registry, port = (read(S + f) for f in ('globalBlockEntityHandlers.js', 'globalRegistry.js', 'zz_port_globalServer.js'))
def cut(text, start, end):
    i = text.index(start)
    return text[i:text.index(end, i)] + '\n'
valid = [v if isinstance(v, str) else v['id'] for v in json.loads(read('kubejs/data/quality_food/tags/item/material_whitelist.json'))['values']]
parts = [
    'const successParticles = function () {};\n',
    # Same rule as Utils.isValidItem of Quality Food: food, or an item of the whitelist.
    'const PLUSHIES_VALID = %s;\nglobal.setQualityLevel = function (s, n) { if (s.id.indexOf(":adv_") > 0 && !PLUSHIES_VALID) return false; JavaQuality.set(s, n); return true; };\n' % json.dumps('#society:plushies' in valid),
    cut(handlers, 'global.nbtStr =', '// Artisan machine diagnostics'), cut(handlers, 'let increaseStage', 'const successParticles'),
    cut(handlers, 'global.setBlockEntityData =', '\n};') + '};\n', cut(registry, 'global.longwings = [', '\n];') + '];\n',
    port[port.index('global.getPlushieItemNbt ='):port.index('\n};', port.index('global.setPlushieExtractedPD ='))] + '\n};\n',
    read(S + 'globalTextTranslationUtils.js'),
]
startup = ['globalFurniturePlushies.js', 'fishPondDefinitions.js', 'globalFish.js', 'customMachines/fishPond.js', 'powerfulMachines/fishPondBasket.js', 'powerfulMachines/fishPondQuestManager.js', 'zz_port_server-01.js', 'zz_port_server-03.js',
           'registration/plushieReRegister.js', 'registration/registerJadeData.js', 'entityModification/modifyLongwings.js', 'powerfulMachines/caterpillarBox.js', 'forgeEvents/fishingRodLeveling.js']
for name in startup:
    text = read(S + name)
    # Java helpers of this file need classes of the game that the harness replaces.
    if name == 'zz_port_server-03.js':
        text = 'global.getItemCustomTag = (s) => s.customData;\nglobal.setItemCustomTag = (s, t) => s.setCustomData(t);\n'
    parts.append(text)
for name in ('mining', 'mastery'):
    (work / f'{name}.json').write_text(read(f'kubejs/data/society/puffish_skills/categories/{name}/experience.json'))
(work / '1_startup.js').write_text('\n'.join(parts))
server = ['blockEvents/customBlockEntityBroken.js', 'blockEvents/placeNbtMachine.js', 'blockEvents/checkFishPond.js', 'blockEvents/plushieMechanics.js', 'blockEvents/havestHandling.js',
          'itemEvents/plushieCapsule.js', 'itemEvents/plushieDebug.js', 'itemEvents/smokeTubasmokeStick.js', 'entities/animalSunlitCrystal.js', 'recipes/addToolRecipes.js']
out = ['global.artisanMachineIds = [];']
for name in [V + n for n in server] + ['kubejs/client_scripts/tooltips/addAdvancedTooltips.js']:
    text = read(name)
    if name.endswith('addAdvancedTooltips.js'):
        text = cut(text, 'const insertTooltipLines', '// Sometimes season')
    out.append('(function () {\n' + text + '\n})();')
(work / '2_server.js').write_text('\n'.join(out))
PY
docker run --rm --security-opt label=disable -v "$WORK":/w -v "$ROOT/mods":/mods:ro -v "$INSTALL/libraries":/opt/libs:ro -w /tmp eclipse-temurin:21-jdk sh -c '
L=/opt/libs
CP=$(ls /mods/rhino-2101*.jar | head -n 1):$(ls $L/net/minecraft/client/1.21.1-*/client-1.21.1-*-srg.jar | head -n 1)
CP=$CP:$(ls $L/net/minecraft/client/1.21.1-*/client-1.21.1-*-extra.jar | head -n 1):$(ls $L/com/mojang/authlib/6.0.54/*.jar | head -n 1)
CP=$CP:$(find $L -name "*.jar" -not -path "*/net/minecraft/*" -not -path "*/neoforged/neoforge/*" -not -path "*/minecraftforge/*" | sort -r | tr "\n" ":")
CP=$CP:$(ls /mods/kubejs-neoforge-2101*.jar | head -n 1)
mkdir -p /tmp/o /tmp/p
javac -nowarn -proc:none -d /tmp/o -cp "$CP" /w/NbtMixinPatcher.java && java -cp "/tmp/o:$CP" NbtMixinPatcher /tmp/p 2>&1 | tail -n 5
javac -nowarn -proc:none -d /tmp/o -cp "/tmp/p:$CP" /w/ItemDataHarness.java 2>&1 | grep -v "^Note" ; java -cp "/tmp/p:/tmp/o:$CP" ItemDataHarness /w/itemDataStubs.js /w/1_startup.js /w/2_server.js /w/itemDataTests.js 2>/dev/null'

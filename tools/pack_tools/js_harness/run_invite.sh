#!/usr/bin/env bash
# Tests the villager invitations outside the game: every type sold or crafted is used, its home is
# placed and the villager preset is checked. Runs on the real Rhino and NBT classes.
# Usage: tools/pack_tools/js_harness/run_invite.sh [git-ref]. Needs docker, eclipse-temurin:21-jdk.
set -eu
HERE="$(cd "$(dirname "$0")" && pwd)"
ROOT="$(cd "$HERE/../../.." && pwd)"
INSTALL="$HOME/Documentos/curseforge/minecraft/Install"
WORK="$(mktemp -d)"
trap 'rm -rf -- "$WORK"' EXIT
cp "$HERE/ItemDataHarness.java" "$HERE/NbtMixinPatcher.java" "$HERE/itemDataStubs.js" "$HERE/inviteTests.js" "$WORK/"
python3 -I - "$ROOT" "$WORK" "${1:-}" <<'PY'
import json, re, subprocess, sys
from pathlib import Path
root, work, ref = Path(sys.argv[1]), Path(sys.argv[2]), sys.argv[3]
def read(path):
    if not ref:
        return (root / path).read_text()
    return subprocess.run(['git', '-C', str(root), 'show', f'{ref}:./{path}'], check=True, capture_output=True, text=True).stdout
handlers = read('kubejs/startup_scripts/globalBlockEntityHandlers.js')
def cut(text, start, end):
    i = text.index(start)
    return text[i:text.index(end, i)] + '\n'
presets = root / 'config/easy_npc/preset'
types = set(re.findall(r'"type": "(society:\w+)"', read('kubejs/data/society_trading/shops/invitations.json')))
types |= set(re.findall(r'invitation\[minecraft:custom_data=\{type:"(society:\w+)"', read('kubejs/server_scripts/recipes/addMiscRecipes.js')))
(work / '1_startup.js').write_text(
    cut(handlers, 'global.nbtStr =', '// Artisan machine diagnostics') + cut(handlers, 'global.setBlockEntityData =', '\n};') + '};\n'
    + 'const INVITES = %s;\nconst PRESETS = %s;\n' % (json.dumps(sorted(types)), json.dumps([str(p.relative_to(presets)) for p in presets.rglob('*.nbt')])))
(work / '2_server.js').write_text('\n'.join('(function () {\n' + read('kubejs/server_scripts/npcs/' + n) + '\n})();' for n in ('npcInvite.js', 'villagerHomeMechanics.js')))
PY
docker run --rm --security-opt label=disable -v "$WORK":/w -v "$ROOT/mods":/mods:ro -v "$INSTALL/libraries":/opt/libs:ro -w /tmp eclipse-temurin:21-jdk sh -c '
L=/opt/libs
CP=$(ls /mods/rhino-2101*.jar | head -n 1):$(ls $L/net/minecraft/client/1.21.1-*/client-1.21.1-*-srg.jar | head -n 1)
CP=$CP:$(ls $L/net/minecraft/client/1.21.1-*/client-1.21.1-*-extra.jar | head -n 1):$(ls $L/com/mojang/authlib/6.0.54/*.jar | head -n 1)
CP=$CP:$(find $L -name "*.jar" -not -path "*/net/minecraft/*" -not -path "*/neoforged/neoforge/*" -not -path "*/minecraftforge/*" | sort -r | tr "\n" ":")
CP=$CP:$(ls /mods/kubejs-neoforge-2101*.jar | head -n 1)
mkdir -p /tmp/o /tmp/p
javac -nowarn -proc:none -d /tmp/o -cp "$CP" /w/NbtMixinPatcher.java && java -cp "/tmp/o:$CP" NbtMixinPatcher /tmp/p 2>&1 | tail -n 5
javac -nowarn -proc:none -d /tmp/o -cp "/tmp/p:$CP" /w/ItemDataHarness.java 2>&1 | grep -v "^Note" ; java -cp "/tmp/p:/tmp/o:$CP" ItemDataHarness /w/itemDataStubs.js /w/1_startup.js /w/2_server.js /w/inviteTests.js 2>/dev/null'

#!/usr/bin/env bash
# Runs the winemaker talent handlers (kubejs/startup_scripts/professions/talentsWinemaker.js and the
# real handleBETick, artisanHarvest helpers of globalBlockEntityHandlers.js) in Rhino 2101 outside the
# game. Usage: tools/pack_tools/js_harness/run_talents_winemaker.sh. Needs docker, eclipse-temurin:21-jdk.
set -eu
HERE="$(cd "$(dirname "$0")" && pwd)"
ROOT="$(cd "$HERE/../../.." && pwd)"
INSTALL="$HOME/Documentos/curseforge/minecraft/Install"
WORK="$(mktemp -d)"
trap 'rm -rf -- "$WORK"' EXIT
cp "$HERE/ItemDataHarness.java" "$HERE/NbtMixinPatcher.java" "$HERE/itemDataStubs.js" "$WORK/"
cp "$HERE/talentsWinemakerTests.js" "$WORK/tests.js"
python3 -I - "$ROOT" "$WORK" "$HERE/talentsWinemakerStubs.js" <<'PY'
import sys
from pathlib import Path
root, work, stubs = Path(sys.argv[1]), Path(sys.argv[2]), Path(sys.argv[3])
S = 'kubejs/startup_scripts/'
handlers = (root / S / 'globalBlockEntityHandlers.js').read_text()
def cut(text, start, end):
    i = text.index(start)
    return text[i:text.index(end, i)] + '\n'
parts = [
    stubs.read_text(),
    cut(handlers, 'global.nbtStr =', 'global.artisanHarvest ='),
    cut(handlers, 'global.handleBETick =', 'global.isSameQuality ='),
    (root / S / 'professions' / 'talentsWinemaker.js').read_text(),
]
(work / '1_startup.js').write_text('\n'.join(parts))
(work / '2_server.js').write_text('')
PY
docker run --rm --security-opt label=disable -v "$WORK":/w -v "$ROOT/mods":/mods:ro -v "$INSTALL/libraries":/opt/libs:ro -w /tmp eclipse-temurin:21-jdk sh -c '
L=/opt/libs
CP=$(ls /mods/rhino-2101*.jar | head -n 1):$(ls $L/net/minecraft/client/1.21.1-*/client-1.21.1-*-srg.jar | head -n 1)
CP=$CP:$(ls $L/net/minecraft/client/1.21.1-*/client-1.21.1-*-extra.jar | head -n 1):$(ls $L/com/mojang/authlib/6.0.54/*.jar | head -n 1)
CP=$CP:$(find $L -name "*.jar" -not -path "*/net/minecraft/*" -not -path "*/neoforged/neoforge/*" -not -path "*/minecraftforge/*" | sort -r | tr "\n" ":")
CP=$CP:$(ls /mods/kubejs-neoforge-2101*.jar | head -n 1)
mkdir -p /tmp/o /tmp/p
javac -nowarn -proc:none -d /tmp/o -cp "$CP" /w/NbtMixinPatcher.java && java -cp "/tmp/o:$CP" NbtMixinPatcher /tmp/p 2>&1 | tail -n 5
javac -nowarn -proc:none -d /tmp/o -cp "/tmp/p:$CP" /w/ItemDataHarness.java 2>&1 | grep -v "^Note" ; java -cp "/tmp/p:/tmp/o:$CP" ItemDataHarness /w/itemDataStubs.js /w/1_startup.js /w/2_server.js /w/tests.js 2>&1 | grep -v StatusConsole | tail -n 40'

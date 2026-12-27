#!/usr/bin/env bash
# Runs the profession scripts (talents, pairs, signature, demand, orders, fish hint) outside the game
# with KubeJS's Rhino 2101 and a small fake world. Usage: tools/pack_tools/js_harness/run_profession_talents.sh
# (needs docker, eclipse-temurin:21-jdk; detached container, removed at the end).
set -eu
HERE="$(cd "$(dirname "$0")" && pwd)"
ROOT="$(cd "$HERE/../../.." && pwd)"
WORK="$(mktemp -d)"
trap 'rm -rf -- "$WORK"' EXIT
cp "$ROOT"/mods/rhino-2101*.jar "$WORK/rhino.jar"
cp "$HERE/townLinesHarness.java" "$HERE/professionTalentsStubs.js" "$HERE/professionTalentsTests.js" "$WORK/"
python3 -I - "$ROOT" "$WORK" <<'PY'
import sys
from pathlib import Path
root, work = Path(sys.argv[1]), Path(sys.argv[2])
S, V = root / 'kubejs/startup_scripts', root / 'kubejs/server_scripts'
def wrap(text): return '(function () {\n' + text + '\n})();\n'
def cut(text, start, end):
    i = text.index(start)
    return text[i:text.index(end, i) + len(end)] + '\n'
misc = (S / 'zz_port_globals_misc.js').read_text()
# Petting with the real handlePet; the screen text, the mood and the particles are stubs.
pet = '''const debug = false; const PETTING_AFFECTION = 10; const checkAnimal = () => {};
global.getAnimalIsNotCramped = () => true; global.getOrFetchMood = () => 200; global.giveExperience = () => {};
''' + cut(misc, 'const handlePet = ', '\n};') + cut(misc, 'global.petNeighbour = ', '\n};') + '''
global.handleHusbandryBase = (hand, player, item, target, level, server) => server.scheduleInTicks(1, () => handlePet("n", target.persistentData, 200, global.getDay(level), false, false, { player: player, item: item, target: target, level: level, server: server }));
Object.defineProperty(Tag.prototype, "affection", { set: function (x) { this.v.affection = x; } });
Object.defineProperty(Tag.prototype, "ageLastPet", { set: function (x) { this.v.ageLastPet = x; } });
'''
port = (S / 'zz_port_globalServer.js').read_text()
startup = [pet, cut(port, 'global.calculateCoinsFromValue = ', '\n};'), (S / 'globalFish.js').read_text(), (S / 'globalShippingBinHandlers.js').read_text()]
startup += [(S / 'professions' / f).read_text() for f in ('professionGlobals.js', 'mercantilGlobals.js', 'professionTalents.js', 'demand.js', 'talentsCook.js', 'talentsFarmer.js', 'talentsFisher.js', 'townOrders.js', 'signature.js', 'talentsRancher.js', 'talentsBlacksmith.js', 'talentsScavenger.js')]
(work / '1.js').write_text(''.join(map(wrap, startup)))
server = ['professions/talentsFarmer.js', 'professions/signatureLoot.js', 'professions/talentsBlacksmith.js', 'professions/talentsScavenger.js', 'professions/talentsNotice.js', 'professions/fishHint.js', 'professions/demandBoard.js', 'blockEvents/updateBountyBoard.js', 'npcs/npcInteraction.js']
(work / '2.js').write_text(''.join(wrap((V / f).read_text()) for f in server))
PY
C="$(docker run -d --security-opt label=disable -v "$WORK":/w -w /w eclipse-temurin:21-jdk sh -c \
  'javac -cp rhino.jar townLinesHarness.java && java -cp rhino.jar:. townLinesHarness professionTalentsStubs.js 1.js 2.js professionTalentsTests.js')"
docker wait "$C" >/dev/null
OUTPUT="$(docker logs "$C" 2>&1)"
docker rm "$C" >/dev/null
echo "$OUTPUT" | tail -n 90
echo "$OUTPUT" | grep -q "^failures=0$"

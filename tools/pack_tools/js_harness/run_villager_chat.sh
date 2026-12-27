#!/usr/bin/env bash
# Tests the villager conversations (villagerChat.js, villagerTalks.js) outside the game, on the real
# Rhino and NBT classes: who talks, bonds, friendship texts, what they remember of the player and timing.
# Usage: tools/pack_tools/js_harness/run_villager_chat.sh. Needs docker, eclipse-temurin:21-jdk.
set -eu
HERE="$(cd "$(dirname "$0")" && pwd)"
ROOT="$(cd "$HERE/../../.." && pwd)"
INSTALL="$HOME/Documentos/curseforge/minecraft/Install"
WORK="$(mktemp -d)"
trap 'rm -rf -- "$WORK"' EXIT
cp "$HERE/ItemDataHarness.java" "$HERE/NbtMixinPatcher.java" "$HERE/itemDataStubs.js" "$HERE/villagerChatTests.js" "$WORK/"
python3 -I - "$ROOT" "$WORK" <<'PY'
import json, sys
from pathlib import Path
root, work = Path(sys.argv[1]), Path(sys.argv[2])
kubejs = root / 'kubejs'
handlers = (kubejs / 'startup_scripts/globalBlockEntityHandlers.js').read_text()
start = handlers.index('global.nbtStr =')
npcs = (kubejs / 'startup_scripts/globalNPCHandlers.js').read_text()
langs = {l: json.loads((kubejs / f'assets/society_talk/lang/{l}.json').read_text()) for l in ('en_us', 'pt_br')}
(work / '1_startup.js').write_text(
    # Like KubeJS in the game: fromJson without a signature takes the string as a JsonElement, a literal text
    """
var FROM_JSON = 'fromJson(java.lang.String,net.minecraft.core.HolderLookup$Provider)';
var KubeSerializer = {
  toJson: function (c, r) { return ComponentSerializer.toJson(c, r); },
  fromJson: function (s, r) { return ComponentSerializer[FROM_JSON](JSON.stringify(String(s)), r); }
};
KubeSerializer[FROM_JSON] = function (s, r) { return ComponentSerializer[FROM_JSON](s, r); };
Java.loadClass = function (n) { return n === 'net.minecraft.network.chat.Component$Serializer' ? KubeSerializer : null; };
"""
    + "global.getDay = function (level) { return level.day; };\n"
    + handlers[start:handlers.index('// Artisan machine diagnostics', start)]
    + (kubejs / 'startup_scripts/relationshipTips.js').read_text() + (kubejs / 'startup_scripts/villagerTalks.js').read_text()
    + npcs[npcs.index('// Keeps the last thing'):]
    + '\nglobal.professionIds = ["farmer", "rancher", "fisher", "winemaker", "cook", "blacksmith"];\n'
    + 'global.hasProfession = function (player, id) { return (player.profs || []).indexOf(id) >= 0; };\n'
    + (kubejs / 'startup_scripts/professions/townLines.js').read_text()
    + 'const LANG = %s;\n' % json.dumps(langs)
    + """
var TICK, LOGOUT;
var PlayerEvents = { loggedOut: function (fn) { LOGOUT = fn; } };
ServerEvents.tick = function (fn) { TICK = fn; };
""")
(work / '2_server.js').write_text((kubejs / 'server_scripts/npcs/villagerChat.js').read_text())
PY
docker run --rm --security-opt label=disable -v "$WORK":/w -v "$ROOT/mods":/mods:ro -v "$INSTALL/libraries":/opt/libs:ro -w /tmp eclipse-temurin:21-jdk sh -c '
L=/opt/libs
CP=$(ls /mods/rhino-2101*.jar | head -n 1):$(ls $L/net/minecraft/client/1.21.1-*/client-1.21.1-*-srg.jar | head -n 1)
CP=$CP:$(ls $L/net/minecraft/client/1.21.1-*/client-1.21.1-*-extra.jar | head -n 1):$(ls $L/com/mojang/authlib/6.0.54/*.jar | head -n 1)
CP=$CP:$(find $L -name "*.jar" -not -path "*/net/minecraft/*" -not -path "*/neoforged/neoforge/*" -not -path "*/minecraftforge/*" | sort -r | tr "\n" ":")
CP=$CP:$(ls /mods/kubejs-neoforge-2101*.jar | head -n 1)
mkdir -p /tmp/o /tmp/p
javac -nowarn -proc:none -d /tmp/o -cp "$CP" /w/NbtMixinPatcher.java && java -cp "/tmp/o:$CP" NbtMixinPatcher /tmp/p 2>&1 | tail -n 5
javac -nowarn -proc:none -d /tmp/o -cp "/tmp/p:$CP" /w/ItemDataHarness.java 2>&1 | grep -v "^Note" ; java -cp "/tmp/p:/tmp/o:$CP" ItemDataHarness /w/itemDataStubs.js /w/1_startup.js /w/2_server.js /w/villagerChatTests.js 2>&1' | grep -v 'StatusConsoleListener'

#!/usr/bin/env bash
# Tests loot/emptyContainerLoot.js and forgeEvents/lootFillChunks.js outside the game, in the Rhino of the pack.
# Usage: tools/pack_tools/js_harness/run_loot_fill.sh (needs docker, eclipse-temurin:21-jdk).
set -eu
HERE="$(cd "$(dirname "$0")" && pwd)"
ROOT="$(cd "$HERE/../../.." && pwd)"
WORK="$(mktemp -d)"
NAME="pipinha-loot-fill-$$"
trap 'docker rm -f "$NAME" >/dev/null 2>&1; rm -rf -- "$WORK"' EXIT
cp "$HERE/Rhino2101Harness.java" "$HERE/lootFillTests.js" "$WORK/"
cp "$ROOT/kubejs/startup_scripts/forgeEvents/lootFillChunks.js" "$WORK/startup.js"
cp "$ROOT/kubejs/server_scripts/loot/emptyContainerLoot.js" "$WORK/script.js"
echo 'runTests();' > "$WORK/run.js"
docker run -d --name "$NAME" --security-opt label=disable -v "$WORK":/w:ro -v "$ROOT/mods":/mods:ro -v "$HOME/Documentos/curseforge/minecraft/Install/libraries":/opt/libs:ro -w /tmp eclipse-temurin:21-jdk sh -c '
CP=$(ls /mods/rhino-2101*.jar | head -n 1):$(find /opt/libs -name "*.jar" -not -path "*/net/minecraft/*" -not -path "*/neoforged/neoforge/*" -not -path "*/minecraftforge/*" | sort -r | tr "\n" ":")
mkdir -p /tmp/o && javac -nowarn -proc:none -d /tmp/o -cp "$CP" /w/Rhino2101Harness.java && java -cp "/tmp/o:$CP" Rhino2101Harness /w/lootFillTests.js /w/startup.js /w/script.js /w/run.js' >/dev/null
docker wait "$NAME" >/dev/null
docker logs "$NAME" 2>&1 | tail -n 40

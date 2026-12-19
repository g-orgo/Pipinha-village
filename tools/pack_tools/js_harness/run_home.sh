#!/usr/bin/env bash
# Tests homeCommand.js, treeLeftovers.js and ultimineNoPlants.js outside the game, in the Rhino of
# the pack with the real Minecraft and Sable classes.
# Usage: tools/pack_tools/js_harness/run_home.sh (needs docker, eclipse-temurin:21-jdk).
set -eu
HERE="$(cd "$(dirname "$0")" && pwd)"
ROOT="$(cd "$HERE/../../.." && pwd)"
WORK="$(mktemp -d)"
trap 'rm -rf -- "$WORK"' EXIT
cp "$HERE/HomeHarness.java" "$HERE/homeStubs.js" "$HERE/homeTests.js" "$WORK/"
cp "$ROOT/kubejs/server_scripts/playerEvents/homeCommand.js" "$ROOT/kubejs/server_scripts/tags/ultimineNoPlants.js" \
  "$ROOT/kubejs/startup_scripts/forgeEvents/treeLeftovers.js" "$WORK/"
docker run --rm --security-opt label=disable -v "$WORK":/w:ro -v "$ROOT/mods":/mods:ro -v "$HOME/Documentos/curseforge/minecraft/Install/libraries":/opt/libs:ro -w /tmp eclipse-temurin:21-jdk sh -c '
L=/opt/libs
mkdir -p /tmp/o /tmp/n && (cd /tmp/n && jar xf "$(ls /mods/sable-neoforge*.jar | head -n 1)" META-INF/jarjar)
CP=$(ls /mods/rhino-2101*.jar | head -n 1):$(ls $L/net/minecraft/client/1.21.1-*/client-1.21.1-*-srg.jar | head -n 1)
CP=$CP:$(ls $L/net/minecraft/client/1.21.1-*/client-1.21.1-*-extra.jar | head -n 1):$(ls $L/com/mojang/authlib/6.0.54/*.jar | head -n 1)
CP=$CP:$(ls /mods/sable-neoforge*.jar | head -n 1):$(find /tmp/n -name "*.jar" | tr "\n" ":")
CP=$CP:$(find $L -name "*.jar" -not -path "*/net/minecraft/*" -not -path "*/neoforged/neoforge/*" -not -path "*/minecraftforge/*" | sort -r | tr "\n" ":")
javac -nowarn -proc:none -d /tmp/o -cp "$CP" /w/HomeHarness.java 2>&1 | grep -v "^Note"
java -cp "/tmp/o:$CP" HomeHarness /w/homeStubs.js /w/homeCommand.js /w/treeLeftovers.js /w/ultimineNoPlants.js /w/homeTests.js 2>&1' | tail -n 70

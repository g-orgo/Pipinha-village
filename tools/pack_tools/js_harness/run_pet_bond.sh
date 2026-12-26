#!/usr/bin/env bash
# Tests petBond.js (affection and husbandry experience for living with pets) with the pet wheel scripts, outside the game, in the Rhino of the pack.
# Usage: tools/pack_tools/js_harness/run_pet_bond.sh (needs docker, eclipse-temurin:21-jdk).
set -eu
HERE="$(cd "$(dirname "$0")" && pwd)"
ROOT="$(cd "$HERE/../../.." && pwd)"
WORK="$(mktemp -d)"
NAME="pipinha-pet-bond-$$"
trap 'docker rm -f "$NAME" >/dev/null 2>&1; rm -rf -- "$WORK"' EXIT
cp "$HERE/Rhino2101Harness.java" "$HERE"/petOrders*.js "$HERE"/petBond*.js "$WORK/"
cp "$ROOT/kubejs/startup_scripts/forgeEvents/petModeWheel.js" "$WORK/startup.js"
cp "$ROOT/kubejs/server_scripts/entities/petAssistOwner.js" "$ROOT/kubejs/server_scripts/entities/petModeWheel.js" "$ROOT/kubejs/server_scripts/entities/petBond.js" "$WORK/"
docker run -d --name "$NAME" --security-opt label=disable -v "$WORK":/w:ro -v "$ROOT/mods":/mods:ro -v "$HOME/Documentos/curseforge/minecraft/Install/libraries":/opt/libs:ro -w /tmp eclipse-temurin:21-jdk sh -c '
CP=$(ls /mods/rhino-2101*.jar | head -n 1):$(find /opt/libs -name "*.jar" -not -path "*/net/minecraft/*" -not -path "*/neoforged/neoforge/*" -not -path "*/minecraftforge/*" | sort -r | tr "\n" ":")
mkdir -p /tmp/o && javac -nowarn -proc:none -d /tmp/o -cp "$CP" /w/Rhino2101Harness.java && java -cp "/tmp/o:$CP" Rhino2101Harness /w/petOrdersStubs.js /w/petBondStubs.js /w/startup.js /w/petOrdersFreeze.js /w/petAssistOwner.js /w/petModeWheel.js /w/petBond.js /w/petBondTests.js' >/dev/null
docker wait "$NAME" >/dev/null
docker logs "$NAME" 2>&1 | tail -n 60

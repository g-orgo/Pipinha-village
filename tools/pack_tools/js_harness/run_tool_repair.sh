#!/usr/bin/env bash
# Tests the anvil repair by main material (toolRepairMaterial.js) outside the game.
# Usage: tools/pack_tools/js_harness/run_tool_repair.sh (needs docker, eclipse-temurin:21-jdk).
set -euo pipefail
HERE="$(cd "$(dirname "$0")" && pwd)"
ROOT="$(cd "$HERE/../../.." && pwd)"
WORK="$(mktemp -d)"
trap 'rm -rf -- "$WORK"' EXIT
cp "$HERE/ToolRepairHarness.java" "$HERE/IngredientMixinPatcher.java" "$HERE/toolRepairStubs.js" "$HERE/toolRepairTests.js" "$ROOT/kubejs/startup_scripts/forgeEvents/toolRepairMaterial.js" "$WORK/"
timeout 100 docker run --rm --security-opt label=disable -v "$WORK":/w:ro -v "$ROOT/mods":/mods:ro -v "$HOME/Documentos/curseforge/minecraft/Install/libraries":/opt/libs:ro -w /tmp eclipse-temurin:21-jdk sh -c '
L=/opt/libs
mkdir -p /tmp/o
EXTRA=$(ls $L/net/minecraft/client/1.21.1-*/client-1.21.1-*-extra.jar | head -n 1)
CP=$(ls /mods/rhino-2101*.jar | head -n 1):$(ls $L/net/minecraft/client/1.21.1-*/client-1.21.1-*-srg.jar | head -n 1):$EXTRA:$(ls $L/com/mojang/authlib/6.0.54/*.jar | head -n 1)
CP=$CP:$(find $L -name "*.jar" -not -path "*/net/minecraft/*" -not -path "*/neoforged/neoforge/*" -not -path "*/minecraftforge/*" | sort -r | tr "\n" ":")
javac -nowarn -proc:none -d /tmp/o -cp "$CP" /w/ToolRepairHarness.java /w/IngredientMixinPatcher.java 2>&1 | grep -v "^Note" || true
java -cp "/tmp/o:$CP" IngredientMixinPatcher /tmp/p
java -cp "/tmp/p:/tmp/o:$CP" ToolRepairHarness "$EXTRA" /w/toolRepairStubs.js /w/toolRepairMaterial.js /w/toolRepairTests.js 2>&1'

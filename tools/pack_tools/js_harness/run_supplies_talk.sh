#!/usr/bin/env bash
# Ends every daily talk in the supplies menu with the code of npcInteraction.js and reads it back with SVDialog.
# Usage: tools/pack_tools/js_harness/run_supplies_talk.sh (needs docker, eclipse-temurin:21-jdk).
set -euo pipefail
HERE="$(cd "$(dirname "$0")" && pwd)"
ROOT="$(cd "$HERE/../../.." && pwd)"
WORK="$(mktemp -d)"
trap 'rm -rf -- "$WORK"' EXIT
cp "$HERE/SuppliesTalkHarness.java" "$ROOT/kubejs/server_scripts/npcs/npcInteraction.js" "$WORK/"
mkdir "$WORK/dialogs"
cp -r "$ROOT/kubejs/data/dialog/dialogs/." "$WORK/dialogs/"
NAME="supplies-talk-$$"
docker run -d --name "$NAME" --security-opt label=disable -v "$WORK":/w:ro -v "$ROOT/mods":/mods:ro -v "$HOME/Documentos/curseforge/minecraft/Install/libraries":/opt/libs:ro -w /tmp eclipse-temurin:21-jdk sh -c '
L=/opt/libs
mkdir -p /tmp/o
CP=$(ls /mods/rhino-2101*.jar | head -n 1):$(ls $L/net/minecraft/client/1.21.1-*/client-1.21.1-*-srg.jar | head -n 1)
CP=$CP:$(ls $L/net/minecraft/client/1.21.1-*/client-1.21.1-*-extra.jar | head -n 1):$(ls $L/com/mojang/authlib/6.0.54/*.jar | head -n 1)
CP=$CP:$(ls /mods/SVDialog-*.jar | head -n 1)
CP=$CP:$(find $L -name "*.jar" -not -path "*/net/minecraft/*" -not -path "*/neoforged/neoforge/*" -not -path "*/minecraftforge/*" | sort -r | tr "\n" ":")
javac -nowarn -proc:none -d /tmp/o -cp "$CP" /w/SuppliesTalkHarness.java 2>&1 | grep -v "^Note"
java -cp "/tmp/o:$CP" SuppliesTalkHarness /w/dialogs /w/npcInteraction.js 2>&1' >/dev/null
CODE="$(docker wait "$NAME")"
docker logs "$NAME" 2>&1 | tail -n 40
docker rm "$NAME" >/dev/null
exit "$CODE"

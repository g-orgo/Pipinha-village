#!/usr/bin/env bash
# Reads all NPC dialogs with the real SVDialog classes and runs their shop commands in dialogShopCommand.js.
# Usage: tools/pack_tools/js_harness/run_dialog_shop.sh [git ref of the dialogs] (needs docker, eclipse-temurin:21-jdk).
set -euo pipefail
HERE="$(cd "$(dirname "$0")" && pwd)"
ROOT="$(cd "$HERE/../../.." && pwd)"
WORK="$(mktemp -d)"
trap 'rm -rf -- "$WORK"' EXIT
cp "$HERE/DialogShopHarness.java" "$ROOT/kubejs/server_scripts/npcs/dialogShopCommand.js" "$WORK/"
mkdir "$WORK/dialogs"
if [ $# -gt 0 ]; then
  git -C "$ROOT" archive "$1" kubejs/data/dialog/dialogs | tar -x -C "$WORK/dialogs"
else
  cp -r "$ROOT/kubejs/data/dialog/dialogs/." "$WORK/dialogs/"
fi
docker run --rm --security-opt label=disable -v "$WORK":/w:ro -v "$ROOT/mods":/mods:ro -v "$HOME/Documentos/curseforge/minecraft/Install/libraries":/opt/libs:ro -w /tmp eclipse-temurin:21-jdk sh -c '
L=/opt/libs
mkdir -p /tmp/o
CP=$(ls /mods/rhino-2101*.jar | head -n 1):$(ls $L/net/minecraft/client/1.21.1-*/client-1.21.1-*-srg.jar | head -n 1)
CP=$CP:$(ls $L/net/minecraft/client/1.21.1-*/client-1.21.1-*-extra.jar | head -n 1):$(ls $L/com/mojang/authlib/6.0.54/*.jar | head -n 1)
CP=$CP:$(ls /mods/SVDialog-*.jar | head -n 1)
CP=$CP:$(find $L -name "*.jar" -not -path "*/net/minecraft/*" -not -path "*/neoforged/neoforge/*" -not -path "*/minecraftforge/*" | sort -r | tr "\n" ":")
javac -nowarn -proc:none -d /tmp/o -cp "$CP" /w/DialogShopHarness.java 2>&1 | grep -v "^Note"
java -cp "/tmp/o:$CP" DialogShopHarness /w/dialogs /w/dialogShopCommand.js 2>&1' | tail -n 40

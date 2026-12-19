#!/usr/bin/env bash
# Tests voidFall.js and voidFallGuard.js outside the game with the Rhino jar of the pack.
# Usage: tools/pack_tools/js_harness/run_void_fall.sh (needs docker, eclipse-temurin:21).
set -eu
HERE="$(cd "$(dirname "$0")" && pwd)"
ROOT="$(cd "$HERE/../../.." && pwd)"
WORK="$(mktemp -d)"
trap 'rm -rf -- "$WORK"' EXIT
cp "$(ls "$ROOT"/mods/rhino-2101*.jar | head -1)" "$WORK/rhino.jar"
cp "$HERE/Rhino2101Harness.java" "$HERE/voidFallStubs.js" "$HERE/voidFallTests.js" "$WORK/"
cp "$ROOT/kubejs/startup_scripts/forgeEvents/voidFallGuard.js" "$WORK/guard.js"
cp "$ROOT/kubejs/server_scripts/playerEvents/voidFall.js" "$WORK/server.js"
docker run --rm -v "$WORK":/w -v "$HOME/Documentos/curseforge/minecraft/Install/libraries":/opt/libs:ro -w /w eclipse-temurin:21 sh -c '
CP=rhino.jar:$(find /opt/libs -name "*.jar" | grep -E "gson|commons-lang3|slf4j-api|fastutil|neoforge-21.1.265|client-1.21.1-20240808.144430-srg|datafixerupper|brigadier|joml" | tr "\n" ":").
javac -cp "$CP" Rhino2101Harness.java && java -cp "$CP" Rhino2101Harness voidFallStubs.js guard.js server.js voidFallTests.js'

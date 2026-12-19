#!/usr/bin/env bash
# Tests kubejs/startup_scripts/professions/townLines.js outside the game with KubeJS's Rhino 2101.
# Usage: tools/pack_tools/js_harness/run_town_lines.sh (needs docker, eclipse-temurin:21-jdk).
# Detached containers only: started with docker run -d, read with logs, then removed.
set -u
HERE="$(cd "$(dirname "$0")" && pwd)"
ROOT="$(cd "$HERE/../../.." && pwd)"
WORK="${TMPDIR:-/tmp}/pipinha-town-lines"
mkdir -p "$WORK"
cp "$ROOT/mods/rhino-2101.2.7-build.85.jar" "$WORK/rhino.jar"
cp "$HERE/townLinesHarness.java" "$HERE/townLinesStubs.js" "$HERE/townLinesTests.js" "$WORK/"
cp "$ROOT/kubejs/startup_scripts/professions/townLines.js" "$WORK/town.js"
NAME="town-lines-$$"
docker run -d --name "$NAME" -v "$WORK":/w -w /w eclipse-temurin:21-jdk sh -c \
  'javac -cp rhino.jar townLinesHarness.java && java -cp rhino.jar:. townLinesHarness townLinesStubs.js town.js townLinesTests.js' >/dev/null
docker wait "$NAME" >/dev/null
OUTPUT="$(docker logs "$NAME" 2>&1)"
docker rm "$NAME" >/dev/null
echo "$OUTPUT" | tail -n 60
echo "$OUTPUT" | grep -q "^failures=0$" || exit 1

#!/usr/bin/env sh
# Runs titlesTests.js against the real professions/titles.js scripts in a Rhino context.
# Usage: run_profession_titles.sh  (needs docker; runs detached-safe, removes its own container)
HERE="$(cd "$(dirname "$0")" && pwd)"
ROOT="$(cd "$HERE/../../.." && pwd)"
WORK="${TMPDIR:-/tmp}/sunlit-profession-titles"
mkdir -p "$WORK"
cp "$(ls "$ROOT"/mods/rhino-2101*.jar | head -1)" "$WORK/rhino.jar"
for dep in gson:com/google/code/gson/gson/2.10.1/gson-2.10.1 commons-lang3:org/apache/commons/commons-lang3/3.12.0/commons-lang3-3.12.0; do
  name="${dep%%:*}"
  [ -s "$WORK/$name.jar" ] || curl -sL --max-time 40 -o "$WORK/$name.jar" "https://repo1.maven.org/maven2/${dep#*:}.jar"
done
cp "$HERE/titlesRunner.java" "$HERE/titlesStubs.js" "$HERE/titlesTests.js" "$WORK/"
cp "$ROOT/kubejs/startup_scripts/professions/professionGlobals.js" "$WORK/professionGlobals.js"
cp "$ROOT/kubejs/startup_scripts/professions/professionTalents.js" "$WORK/professionTalents.js"
cp "$ROOT/kubejs/startup_scripts/professions/titles.js" "$WORK/startupTitles.js"
cp "$ROOT/kubejs/server_scripts/professions/titles.js" "$WORK/serverTitles.js"
awk '/^global.(nbtNum|playerTicks) = /{p=1} p{print} p&&/^};/{p=0}' "$ROOT/kubejs/startup_scripts/globalBlockEntityHandlers.js" > "$WORK/helpers.js"
docker run --rm -v "$WORK":/w -w /w eclipse-temurin:25-jdk sh -c \
  'javac -cp rhino.jar titlesRunner.java && java -cp rhino.jar:gson.jar:commons-lang3.jar:. titlesRunner titlesStubs.js professionGlobals.js professionTalents.js helpers.js startupTitles.js serverTitles.js titlesTests.js'

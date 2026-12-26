#!/usr/bin/env bash
# Tests what affection gives to the animals (attribute perks, owner effects, daily finds, toretoise ore) outside the game, in the Rhino of the pack.
# Usage: tools/pack_tools/js_harness/run_pet_progress.sh (needs docker, eclipse-temurin:21-jdk).
set -eu
HERE="$(cd "$(dirname "$0")" && pwd)"
ROOT="$(cd "$HERE/../../.." && pwd)"
WORK="$(mktemp -d)"
NAME="pipinha-pet-progress-$$"
trap 'docker rm -f "$NAME" >/dev/null 2>&1; rm -rf -- "$WORK"' EXIT
cp "$HERE/Rhino2101Harness.java" "$HERE"/petProgress*.js "$WORK/"
# Only the block of applyAffectionPerks: the rest of the file needs the whole game.
awk '/^\(function \(\) \{/{buf="";on=1} on{buf=buf $0 "\n"} /^\}\)\(\);/{if(buf ~ /PERK_GROUPS/) printf "%s",buf; on=0}' "$ROOT/kubejs/startup_scripts/zz_port_globals_misc.js" > "$WORK/perks.js"
cp "$ROOT/kubejs/startup_scripts/husbandryDefinitions.js" "$ROOT/kubejs/startup_scripts/petTraits.js" "$ROOT/kubejs/server_scripts/entities/petAuras.js" "$WORK/"
docker run -d --name "$NAME" --security-opt label=disable -v "$WORK":/w:ro -v "$ROOT/mods":/mods:ro -v "$HOME/Documentos/curseforge/minecraft/Install/libraries":/opt/libs:ro -w /tmp eclipse-temurin:21-jdk sh -c '
CP=$(ls /mods/rhino-2101*.jar | head -n 1):$(find /opt/libs -name "*.jar" -not -path "*/net/minecraft/*" -not -path "*/neoforged/neoforge/*" -not -path "*/minecraftforge/*" | sort -r | tr "\n" ":")
mkdir -p /tmp/o && javac -nowarn -proc:none -d /tmp/o -cp "$CP" /w/Rhino2101Harness.java && java -cp "/tmp/o:$CP" Rhino2101Harness /w/petProgressStubs.js /w/perks.js /w/husbandryDefinitions.js /w/petTraits.js /w/petAuras.js /w/petProgressTests.js' >/dev/null
docker wait "$NAME" >/dev/null
docker logs "$NAME" 2>&1 | tail -n 60

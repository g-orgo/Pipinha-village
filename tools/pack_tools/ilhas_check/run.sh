#!/bin/sh
# Loads the pipinha_ilhas worldgen with the real Minecraft codecs inside a detached JDK 21
# container (no game, no mod loader) and samples the layout to a csv for ilhas_preview.py.
# Usage: sh run.sh OUT_DIR [SEED] [HALF_SIZE] [STEP]
set -eu
HERE=$(cd "$(dirname "$0")" && pwd)
INST=$(cd "$HERE/../../.." && pwd)
LIB=/var/home/Orgo/Documentos/curseforge/minecraft/Install/libraries
OUT=$(cd "$1" && pwd)
NAME=ilhas_check_$$
trap 'docker rm -f "$NAME" >/dev/null 2>&1 || true' EXIT
docker run -d --name "$NAME" --security-opt label=disable -v "$HERE":/src:ro -v "$OUT":/out -v "$LIB":/opt/libs:ro \
    -v "$INST/mods":/mods:ro -v "$INST/moonlight-global-datapacks/pipinha_ilhas":/pack:ro eclipse-temurin:21-jdk sleep 900 >/dev/null
docker exec -u "$(id -u):$(id -g)" -w /tmp "$NAME" sh -c '
set -eu
L=/opt/libs
CP=$(ls /mods/lithostitched-*.jar | head -n 1)
CP=$CP:$(ls $L/net/minecraft/client/1.21.1-*/client-1.21.1-*-srg.jar | head -n 1)
CP=$CP:$(ls $L/net/minecraft/client/1.21.1-*/client-1.21.1-*-extra.jar | head -n 1)
CP=$CP:$(ls $L/com/mojang/authlib/6.0.54/*.jar | head -n 1)
CP=$CP:$(find $L -name "*.jar" -not -path "*/net/minecraft/*" -not -path "*/neoforged/neoforge/*" -not -path "*/minecraftforge/*" | sort -r | tr "\n" ":")
mkdir -p /tmp/o; javac -nowarn -proc:none -d /tmp/o -cp "$CP" /src/IlhasCheck.java
java -Xmx1500m -cp "/tmp/o:$CP" IlhasCheck /pack "$1" "$2" "$3" "/out/ilhas_$1.csv"
' sh "${2:-1}" "${3:-3000}" "${4:-24}"

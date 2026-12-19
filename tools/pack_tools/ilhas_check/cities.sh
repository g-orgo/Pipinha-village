#!/bin/sh
# Cities of the Ilhas Flutuantes in several seeds, without the game: how many are born, size, distances,
# first city to the start boat and time to choose each center (CitiesCheck.java). Takes the city numbers from
# the pipinha_ilhas profile and from config/pipinha_cityspacing.properties.
# Usage: sh cities.sh [SEEDS] [CELLS_AROUND_0_0]
set -eu
HERE=$(cd "$(dirname "$0")" && pwd)
INST=$(cd "$HERE/../../.." && pwd)
LIB=/var/home/Orgo/Documentos/curseforge/minecraft/Install/libraries
NAME=cities_check_$$
ARGS=$(python3 -I -c '
import json, sys
c = json.load(open(sys.argv[1]))["cities"]
print(c["cityMinRadius"], c["cityMaxRadius"], c["cityThreshold"], c["cityMinHeight"], c["cityMaxHeight"])' "$INST/config/lostcities/profiles/pipinha_ilhas.json")
trap 'docker rm -f "$NAME" >/dev/null 2>&1 || true' EXIT
docker run -d --name "$NAME" -v "$HERE":/src:ro -v "$LIB":/opt/libs:ro -v "$INST/mods":/mods:ro -v "$INST/config":/config:ro \
    -v "$INST/custom-mods/pipinha_cityspacing/src":/mod:ro -v "$INST/moonlight-global-datapacks/pipinha_ilhas":/pack:ro \
    eclipse-temurin:21-jdk sleep 1800 >/dev/null
docker exec -u "$(id -u):$(id -g)" -w /tmp "$NAME" sh -c '
set -eu
L=/opt/libs
CP=$(ls /mods/lithostitched-*.jar | head -n 1)
CP=$CP:$(ls $L/net/minecraft/client/1.21.1-*/client-1.21.1-*-srg.jar | head -n 1)
CP=$CP:$(ls $L/net/minecraft/client/1.21.1-*/client-1.21.1-*-extra.jar | head -n 1)
CP=$CP:$(ls $L/com/mojang/authlib/6.0.54/*.jar | head -n 1)
CP=$CP:$(find $L -name "*.jar" -not -path "*/net/minecraft/*" -not -path "*/neoforged/neoforge/*" -not -path "*/minecraftforge/*" | sort -r | tr "\n" ":")
mkdir -p /tmp/o
javac -nowarn -proc:none -d /tmp/o -cp "$CP" /src/IlhasCheck.java /src/CitiesCheck.java /mod/com/pipinha/cityspacing/CityGrid.java /mod/com/pipinha/cityspacing/IslandCities.java
java -Xmx2g -cp "/tmp/o:$CP" CitiesCheck /pack "$@" /config/pipinha_cityspacing.properties
' sh "${1:-10}" "${2:-2}" $ARGS

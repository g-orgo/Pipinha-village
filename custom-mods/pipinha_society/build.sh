#!/bin/sh
# Builds pipinha_society-1.0.0.jar inside a detached JDK 21 container (no local JDK needed)
# and copies it to the instance mods folder. Usage: sh build.sh
# Gives the KubeJS "society" namespace a display name, and holds the hostile spawn guard, the town palette check, the season plan, the morning report the memory watch ([ramWatch] in the log) and the speed watch ([perfWatch]).
set -eu

MOD_NAME=pipinha_society
MOD_DIR=$(cd "$(dirname "$0")" && pwd)
INST=$(cd "$MOD_DIR/../.." && pwd)
LIB=/var/home/Orgo/Documentos/curseforge/minecraft/Install/libraries
IMAGE=eclipse-temurin:21
NAME=${MOD_NAME}_build_$$

cleanup() {
    docker rm -f "$NAME" >/dev/null 2>&1 || true
    rm -rf -- "$MOD_DIR/out"
}
trap cleanup EXIT

rm -rf -- "$MOD_DIR/out"
mkdir -p "$MOD_DIR/out"

docker run -d --name "$NAME" \
    -v "$MOD_DIR":/src \
    -v "$LIB":/opt/libs:ro \
    -v "$INST/mods":/mods:ro \
    "$IMAGE" sleep 600 >/dev/null

docker exec -u "$(id -u):$(id -g)" -w /src "$NAME" sh -c '
set -eu
MOD_NAME=$1
CP=/opt/libs/net/neoforged/neoforge/21.1.265/neoforge-21.1.265-client.jar
CP=$CP:/opt/libs/net/minecraft/client/1.21.1-20240808.144430/client-1.21.1-20240808.144430-srg.jar
CP=$CP:/opt/libs/net/neoforged/neoforge/21.1.265/neoforge-21.1.265-universal.jar
CP=$CP:/opt/libs/net/fabricmc/sponge-mixin/0.16.4+mixin.0.8.7/sponge-mixin-0.16.4+mixin.0.8.7.jar
CP=$CP:/mods/kubejs-neoforge-2101.7.2-build.381.jar:/mods/rhino-2101.2.7-build.85.jar
mkdir -p /src/out/lib && (cd /src/out/lib && jar xf /opt/libs/net/neoforged/neoforge/21.1.265/neoforge-21.1.265-universal.jar META-INF/jarjar/mixinextras-neoforge-0.5.5.jar)
CP=$CP:/src/out/lib/META-INF/jarjar/mixinextras-neoforge-0.5.5.jar
CP=$CP:/mods/SereneSeasons-neoforge-1.21.1-10.1.0.3.jar:/mods/GlitchCore-neoforge-1.21.1-2.1.0.2.jar
CP=$CP:/mods/seasonhud-neoforge-1.21.1-2.0.11.jar:/mods/legendarysurvivaloverhaul-1.21.1-2.4.7.2.jar
CP=$CP:/mods/society_trading-1.2.12-1.21.1.jar
CP=$CP:/mods/seamlesssleep-neoforge-1.21-2.5.3.jar
CP=$CP:/mods/emi-1.1.24+1.21.1+neoforge.jar:/mods/modernfix-neoforge-5.27.27+mc1.21.1.jar
CP=$CP:/mods/geckolib-neoforge-1.21.1-4.9.3.jar:/mods/punchy-3.2a-neoforge-1.21.1.jar
CP=$CP:/mods/dew_drop_daily_weather-1.1.1-1.21.1.jar:/mods/ftb-chunks-neoforge-2101.1.23.jar:/mods/ftb-library-neoforge-2101.1.39.jar
CP=$CP:/mods/kambrik-neoforge-8.0.0-beta.2.jar:/mods/bountiful-neoforge-8.0.0-beta.2.jar:/mods/particlerain-4.0.3-1.21.1-neoforge.jar:/mods/punchy-moves-1.0.8-neoforge-1.21.1.jar
CP=$CP:$(find /opt/libs -name "*.jar" | while read -r j; do jar tf "$j" >/dev/null 2>&1 && printf "%s:" "$j"; done)
mkdir -p /src/out/classes
javac -proc:none --release 21 -d /src/out/classes -cp "$CP" $(find src -name "*.java")
cp -r res/. /src/out/classes/
jar --create --file "/src/out/$MOD_NAME-1.0.0.jar" -C /src/out/classes .
' sh "$MOD_NAME"

# Swapped with mv: overwriting in place truncates the jar a running game has open.
cp -- "$MOD_DIR/out/$MOD_NAME-1.0.0.jar" "$INST/mods/$MOD_NAME-1.0.0.jar.new"
mv -f -- "$INST/mods/$MOD_NAME-1.0.0.jar.new" "$INST/mods/$MOD_NAME-1.0.0.jar"
echo "built $INST/mods/$MOD_NAME-1.0.0.jar"

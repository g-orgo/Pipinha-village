#!/bin/sh
# Builds pipinha_skybound-1.0.0.jar inside a detached JDK 21 container (no local JDK needed)
# and copies it to the instance mods folder. Usage: sh build.sh
# Compiles against the NeoForge, Minecraft client, Sable, Create, Create Aeronautics, ParCool, Paraglider, ReHooked, Distant Horizons, Easy NPC, Punchy Moves, ServerCore, Serene Seasons, GlitchCore, Legendary Survival Overhaul, Iris, Falling Trees, Create Aeronautics: FTB Chunks, FTB Chunks and FTB Library jars (mods/), so rebuild after updating them.
set -eu

MOD_NAME=pipinha_skybound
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
mkdir -p /src/out/nested
(cd /src/out/nested && jar xf /mods/sable-neoforge-1.21.1-2.0.6.jar META-INF/jarjar)
(cd /src/out/nested && jar xf /mods/create-1.21.1-6.0.10.jar META-INF/jarjar)
(cd /src/out/nested && jar xf /mods/create-aeronautics-bundled-1.21.1-1.3.3.jar META-INF/jarjar)
(cd /src/out/nested && jar xf /opt/libs/net/neoforged/neoforge/21.1.265/neoforge-21.1.265-universal.jar META-INF/jarjar/mixinextras-neoforge-0.5.5.jar)
CP=$CP:/mods/create-1.21.1-6.0.10.jar
CP=$CP:/mods/ParCool-1.21.1-4.0.2.0.jar
CP=$CP:/mods/Paraglider-neoforge-21.1.5.jar
CP=$CP:/mods/rehooked-1.9.4-1.21.1.jar
# The jar may be turned off in the pack (.jar.disabled); javac needs the plain name.
cp /mods/DistantHorizons-3.3.3-1.21.1-fabric-neoforge.jar* /src/out/nested/dh.jar
CP=$CP:/mods/easy_npc-neoforge-1.21.1-7.18.0.jar
CP=$CP:/mods/punchy-moves-1.0.8-neoforge-1.21.1.jar
CP=$CP:/mods/servercore-neoforge-1.5.19+1.21.1.jar
CP=$CP:/mods/SereneSeasons-neoforge-1.21.1-10.1.0.3.jar:/mods/GlitchCore-neoforge-1.21.1-2.1.0.2.jar
CP=$CP:/mods/legendarysurvivaloverhaul-1.21.1-2.4.7.2.jar
CP=$CP:/mods/iris-neoforge-1.8.14-beta.1+mc1.21.1.jar
CP=$CP:/mods/fallingtrees-neoforge-1.21.1-0.14.0.jar
CP=$CP:/mods/create_aeronautics_ftb_chunks-1.21.1-NeoForge-1.2.1.jar:/mods/ftb-chunks-neoforge-2101.1.23.jar:/mods/ftb-library-neoforge-2101.1.39.jar
CP=$CP:/mods/sable-neoforge-1.21.1-2.0.6.jar:$(find /src/out/nested -name "*.jar" | tr "\n" ":")
# Runtime NeoForge loads datafixerupper 8.0.16 (DataResult is an interface);
# /opt/libs also has 6.0.8 (class), so it must never win the classpath.
CP=/opt/libs/com/mojang/datafixerupper/8.0.16/datafixerupper-8.0.16.jar:$CP
CP=$CP:$(find /opt/libs -name "*.jar" ! -path "*/datafixerupper/6.0.8/*" | while read -r j; do jar tf "$j" >/dev/null 2>&1 && printf "%s:" "$j"; done)
mkdir -p /src/out/classes
javac -proc:none --release 21 -d /src/out/classes -cp "$CP" $(find src -name "*.java")
cp -r res/. /src/out/classes/
jar --create --file "/src/out/$MOD_NAME-1.0.0.jar" -C /src/out/classes .
' sh "$MOD_NAME"

# Swapped with mv: overwriting in place truncates the jar a running game has open.
cp -- "$MOD_DIR/out/$MOD_NAME-1.0.0.jar" "$INST/mods/$MOD_NAME-1.0.0.jar.new"
mv -f -- "$INST/mods/$MOD_NAME-1.0.0.jar.new" "$INST/mods/$MOD_NAME-1.0.0.jar"
echo "built $INST/mods/$MOD_NAME-1.0.0.jar"

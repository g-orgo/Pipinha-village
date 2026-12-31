#!/bin/sh
# Builds pipinha_freelook-1.0.0.jar inside a detached JDK 21 container (no local JDK needed)
# and copies it to the instance mods folder. Usage: sh build.sh
# Compiles against the NeoForge, Minecraft client, Shoulder Surfing, Freecam, ParCool, Create, ReHooked and Sable jars (mods/), so rebuild after updating them.
set -eu

MOD_NAME=pipinha_freelook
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
CP=$CP:/mods/ShoulderSurfing-NeoForge-1.21.1-5.3.1.jar
CP=$CP:$(ls /mods/freecam-neoforge-*.jar | head -n 1):$(ls /mods/ParCool-1.21.1-*.jar | head -n 1):$(ls /mods/create-1.21.1-*.jar | head -n 1)
CP=$CP:$(ls /mods/rehooked-*.jar | head -n 1):$(ls /mods/sable-neoforge-*.jar | head -n 1)
CP=$CP:$(find /opt/libs -name "*.jar" | while read -r j; do jar tf "$j" >/dev/null 2>&1 && printf "%s:" "$j"; done)
mkdir -p /src/out/lib && (cd /src/out/lib && jar xf /opt/libs/net/neoforged/neoforge/21.1.265/neoforge-21.1.265-universal.jar META-INF/jarjar/mixinextras-neoforge-0.5.5.jar)
CP=$CP:/src/out/lib/META-INF/jarjar/mixinextras-neoforge-0.5.5.jar
# Freecam bundles Cloth Config, which its config classes extend.
(cd /src/out/lib && jar xf $(ls /mods/freecam-neoforge-*.jar | head -n 1) META-INF/jars)
CP=$CP:$(ls /src/out/lib/META-INF/jars/cloth-config-*.jar)
# Sable bundles the library its poses come from.
(cd /src/out/lib && jar xf $(ls /mods/sable-neoforge-*.jar | head -n 1) META-INF/jarjar)
mkdir -p /src/out/create && (cd /src/out/create && jar xf $(ls /mods/create-1.21.1-*.jar | head -n 1) META-INF/jarjar)
CP=$CP:$(ls /src/out/create/META-INF/jarjar/ponder-*.jar)
CP=$CP:$(ls /src/out/lib/META-INF/jarjar/sable-companion-*.jar)
mkdir -p /src/out/classes
javac -proc:none --release 21 -d /src/out/classes -cp "$CP" $(find src -name "*.java")
cp -r res/. /src/out/classes/
jar --create --file "/src/out/$MOD_NAME-1.0.0.jar" -C /src/out/classes .
' sh "$MOD_NAME"

# Swapped with a rename: copying over the jar would truncate it under a running game.
cp -- "$MOD_DIR/out/$MOD_NAME-1.0.0.jar" "$INST/mods/$MOD_NAME-1.0.0.jar.new"
mv -f -- "$INST/mods/$MOD_NAME-1.0.0.jar.new" "$INST/mods/$MOD_NAME-1.0.0.jar"
echo "built $INST/mods/$MOD_NAME-1.0.0.jar"

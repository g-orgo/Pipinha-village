#!/usr/bin/env bash
# Runs every script that gives a written note paper (candlelight:note_paper_written) outside the
# game and reads the papers like the screen of the mod does, in the 4 languages of the pack.
# Usage: tools/pack_tools/js_harness/run_note_papers.sh [lang...] (needs docker, eclipse-temurin:21-jdk).
set -eu
HERE="$(cd "$(dirname "$0")" && pwd)"
ROOT="$(cd "$HERE/../../.." && pwd)"
INSTALL="$HOME/Documentos/curseforge/minecraft/Install"
WORK="$(mktemp -d)"
trap 'rm -rf -- "$WORK"' EXIT
[ $# -gt 0 ] || set -- en_us pt_br zh_cn ko_kr
cp "$HERE/NotePaperHarness.java" "$WORK/"
cp "$HERE/notePaperStubs.js" "$WORK/stubs.js"
cp "$HERE/notePaperTests.js" "$WORK/tests.js"
cp "$ROOT/kubejs/startup_scripts/globalTextTranslationUtils.js" "$WORK/utils.js"
cp "$ROOT/kubejs/startup_scripts/zz_port_globalServer.js" "$WORK/fee.js"
cp "$ROOT/kubejs/startup_scripts/globalShippingBinHandlers.js" "$WORK/bin.js"
cp "$ROOT/kubejs/server_scripts/handleDebt.js" "$WORK/debt.js"
cp "$ROOT/kubejs/server_scripts/playerEvents/addQuestbook.js" "$WORK/questbook.js"
cp "$ROOT/kubejs/server_scripts/blockEvents/skullTeleporter.js" "$WORK/skull.js"
cp "$ROOT/kubejs/server_scripts/playerEvents/startingKit.js" "$WORK/startkit.js"
mkdir "$WORK/lang"
for ns in society pipinha; do
  for f in "$ROOT/kubejs/assets/$ns/lang/"*.json; do cp "$f" "$WORK/lang/${ns}_$(basename "$f")"; done
done
# Vanilla texts (book.byAuthor) of the other languages come from the launcher assets.
python3 -I - "$INSTALL/assets" "$WORK/lang" <<'PY'
import json, shutil, sys
from pathlib import Path
assets, out = Path(sys.argv[1]), Path(sys.argv[2])
index = json.loads((assets / 'indexes/17.json').read_text())['objects']
for lang in ('pt_br', 'zh_cn', 'ko_kr', 'es_es', 'fr_fr'):
    digest = index[f'minecraft/lang/{lang}.json']['hash']
    shutil.copy(assets / 'objects' / digest[:2] / digest, out / f'mc_{lang}.json')
PY
docker run --rm --security-opt label=disable -v "$WORK":/w -v "$ROOT/mods":/mods:ro -v "$INSTALL/libraries":/opt/libs:ro -w /w eclipse-temurin:21-jdk sh -c '
L=/opt/libs
CP=$(ls /mods/rhino-2101*.jar | head -n 1):$(ls $L/net/minecraft/client/1.21.1-*/client-1.21.1-*-srg.jar | head -n 1)
CP=$CP:$(ls $L/net/minecraft/client/1.21.1-*/client-1.21.1-*-extra.jar | head -n 1):$(ls $L/com/mojang/authlib/6.0.54/*.jar | head -n 1)
CP=$CP:$(find $L -name "*.jar" -not -path "*/net/minecraft/*" -not -path "*/neoforged/neoforge/*" -not -path "*/minecraftforge/*" | sort -r | tr "\n" ":")
mkdir -p /tmp/o && cd /tmp/o && unzip -qp "$(ls $L/net/minecraft/client/1.21.1-*/client-1.21.1-*-extra.jar | head -n 1)" assets/minecraft/lang/en_us.json > /w/lang/mc_en_us.json 2>/dev/null ||
  (jar xf "$(ls $L/net/minecraft/client/1.21.1-*/client-1.21.1-*-extra.jar | head -n 1)" assets/minecraft/lang/en_us.json && cp assets/minecraft/lang/en_us.json /w/lang/mc_en_us.json)
javac -nowarn -proc:none -d /tmp/o -cp "$CP" /w/NotePaperHarness.java && java -cp "/tmp/o:$CP" NotePaperHarness /w "$@"' sh "$@"

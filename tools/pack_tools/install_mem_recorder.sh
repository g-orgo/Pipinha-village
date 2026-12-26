#!/usr/bin/env bash
# Keeps mem_recorder.py always on as a user service, so every game session is recorded in logs/mem/.
# Usage: tools/pack_tools/install_mem_recorder.sh   Undo: systemctl --user disable --now pipinha-mem-recorder
set -eu
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
UNIT="$HOME/.config/systemd/user/pipinha-mem-recorder.service"
mkdir -p "$(dirname "$UNIT")"
cat > "$UNIT" <<UNIT_END
[Unit]
Description=Records where the memory of the game goes (Pipinha's Village)

[Service]
ExecStart=/usr/bin/python3 -I "$ROOT/tools/pack_tools/mem_recorder.py" "$ROOT"
Restart=always
RestartSec=10
Nice=10
MemoryMax=300M

[Install]
WantedBy=default.target
UNIT_END
systemctl --user daemon-reload
systemctl --user enable pipinha-mem-recorder.service
systemctl --user restart pipinha-mem-recorder.service

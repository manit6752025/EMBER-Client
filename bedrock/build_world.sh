#!/usr/bin/env bash
set -Eeuo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
WORK_DIR="${1:-$ROOT_DIR/.bedrock-build}"
OUTPUT_FILE="${2:-$ROOT_DIR/dist/EMBER-BedWars-Practice.mcworld}"
SERVER_DIR="$WORK_DIR/server"
SERVER_LOG="$WORK_DIR/bedrock-server.log"
FIFO="$WORK_DIR/server-input"

mkdir -p "$WORK_DIR" "$(dirname "$OUTPUT_FILE")"
rm -rf "$SERVER_DIR" "$FIFO"
mkdir -p "$SERVER_DIR"

echo "Resolving the current stable Bedrock Dedicated Server download..."
METADATA="$(curl --fail --silent --show-error --location --retry 3 \
  https://net-secondary.web.minecraft-services.net/api/v1.0/download/links)"
DOWNLOAD_URL="$(printf '%s' "$METADATA" | python3 -c '
import json, sys
data = json.load(sys.stdin)
links = data.get("result", {}).get("links", [])
matches = [x.get("downloadUrl") for x in links if x.get("downloadType") == "serverBedrockLinux"]
if len(matches) != 1 or not matches[0]:
    raise SystemExit("Official metadata did not return exactly one Linux Bedrock server URL")
print(matches[0])
')"

echo "Downloading official Bedrock Dedicated Server..."
curl --fail --silent --show-error --location --retry 3 --retry-all-errors \
  --user-agent "Mozilla/5.0 EMBER-Client-Release" \
  "$DOWNLOAD_URL" --output "$WORK_DIR/bedrock-server.zip"
unzip -q "$WORK_DIR/bedrock-server.zip" -d "$SERVER_DIR"
test -f "$SERVER_DIR/bedrock_server"
chmod +x "$SERVER_DIR/bedrock_server"

cat > "$SERVER_DIR/server.properties" <<'PROPERTIES'
server-name=EMBER BedWars Practice
gamemode=creative
force-gamemode=true
difficulty=peaceful
allow-cheats=true
max-players=1
online-mode=false
allow-list=false
server-port=19132
server-portv6=19133
enable-lan-visibility=false
level-name=EMBER-BedWars-Practice
level-seed=20261222
level-type=DEFAULT
view-distance=8
tick-distance=4
player-idle-timeout=30
default-player-permission-level=operator
texturepack-required=false
content-log-file-enabled=false
compression-threshold=1
transport=nethernet
PROPERTIES

# Let BDS create the world and its LevelDB itself. Do not synthesize level.dat
# or database files: an actual server save is required for an importable world.
mkfifo "$FIFO"
exec 3<>"$FIFO"
(
  cd "$SERVER_DIR"
  LD_LIBRARY_PATH="$SERVER_DIR" ./bedrock_server <&3 > "$SERVER_LOG" 2>&1
) &
SERVER_PID=$!

cleanup() {
  if kill -0 "$SERVER_PID" 2>/dev/null; then
    printf 'stop\n' >&3 || true
    for _ in $(seq 1 30); do
      kill -0 "$SERVER_PID" 2>/dev/null || break
      sleep 1
    done
    kill "$SERVER_PID" 2>/dev/null || true
  fi
  exec 3>&- || true
}
trap cleanup EXIT

echo "Waiting for Bedrock Dedicated Server to finish world startup..."
READY=false
for _ in $(seq 1 180); do
  if grep -Eqi 'Server started\.|IPv4 supported, port|IPv6 supported, port' "$SERVER_LOG"; then
    READY=true
    break
  fi
  if ! kill -0 "$SERVER_PID" 2>/dev/null; then
    cat "$SERVER_LOG"
    echo "::error::Bedrock Dedicated Server exited before world startup"
    exit 1
  fi
  sleep 1
done
if [[ "$READY" != true ]]; then
  cat "$SERVER_LOG"
  echo "::error::Timed out waiting for Bedrock world startup"
  exit 1
fi

send_command() {
  printf '%s\n' "$1" >&3
  sleep 0.4
}

echo "Building the EMBER BedWars practice arena..."
send_command "gamerule showcoordinates true"
send_command "gamerule keepinventory true"
send_command "gamerule doimmediaterespawn true"
send_command "time set day"
send_command "weather clear"
send_command "setworldspawn 0 66 0"

# Arena foundation and safe perimeter.
send_command "fill -20 63 -20 20 63 20 bedrock"
send_command "fill -19 64 -19 19 64 19 smooth_stone"
send_command "fill -20 65 -20 20 68 -20 blackstone"
send_command "fill -20 65 20 20 68 20 blackstone"
send_command "fill -20 65 -19 -20 68 19 blackstone"
send_command "fill 20 65 -19 20 68 19 blackstone"
send_command "fill -4 65 -4 4 65 4 quartz_block"
send_command "fill -2 66 -2 2 66 2 sea_lantern"

# Four team islands, each with a coloured spawn deck and raised marker.
send_command "fill -17 65 -17 -11 65 -11 red_concrete"
send_command "fill -16 66 -16 -12 67 -12 red_wool"
send_command "setblock -14 68 -14 sea_lantern"
send_command "fill 11 65 -17 17 65 -11 blue_concrete"
send_command "fill 12 66 -16 16 67 -12 blue_wool"
send_command "setblock 14 68 -14 sea_lantern"
send_command "fill -17 65 11 -11 65 17 yellow_concrete"
send_command "fill -16 66 12 -12 67 16 yellow_wool"
send_command "setblock -14 68 14 sea_lantern"
send_command "fill 11 65 11 17 65 17 lime_concrete"
send_command "fill 12 66 12 16 67 16 lime_wool"
send_command "setblock 14 68 14 sea_lantern"

# Bridging lanes and a short parkour route around the centre.
send_command "fill -10 65 -2 -5 65 -2 oak_planks"
send_command "fill 5 65 -2 10 65 -2 oak_planks"
send_command "fill -2 65 -10 -2 65 -5 oak_planks"
send_command "fill -2 65 5 -2 65 10 oak_planks"
send_command "setblock -6 66 -6 sea_lantern"
send_command "setblock 6 66 -6 sea_lantern"
send_command "setblock -6 66 6 sea_lantern"
send_command "setblock 6 66 6 sea_lantern"
send_command "setblock 0 67 -13 emerald_block"
send_command "setblock 0 68 -13 sea_lantern"
send_command "setblock 0 67 13 diamond_block"
send_command "setblock 0 68 13 sea_lantern"

# Save the server-created world, then close cleanly.
sleep 8
send_command "save hold"
sleep 2
send_command "save resume"
sleep 2
send_command "stop"
wait "$SERVER_PID"
trap - EXIT
exec 3>&-

WORLD_DIR="$SERVER_DIR/worlds/EMBER-BedWars-Practice"
test -s "$WORLD_DIR/level.dat"
test -d "$WORLD_DIR/db"
test "$(find "$WORLD_DIR/db" -maxdepth 1 -type f | wc -l)" -gt 0

python3 "$ROOT_DIR/bedrock/package_world.py" "$WORLD_DIR" "$OUTPUT_FILE"
python3 - "$OUTPUT_FILE" <<'PY'
from pathlib import Path
from zipfile import ZipFile
import sys

archive = Path(sys.argv[1])
with ZipFile(archive) as world:
    names = world.namelist()
    assert "level.dat" in names, "missing root level.dat"
    assert any(name.startswith("db/") and not name.endswith("/") for name in names), "missing LevelDB files"
    assert "levelname.txt" in names, "missing world display name"
print(f"Validated Bedrock world archive: {archive} ({archive.stat().st_size} bytes)")
PY

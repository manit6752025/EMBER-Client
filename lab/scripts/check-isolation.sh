#!/usr/bin/env bash
set -euo pipefail

cd "$(dirname "$0")/.."
if [[ ! -f .env ]]; then
  echo "Missing lab/.env. Copy .env.example to .env and set EMBER_LAB_WHITELIST." >&2
  exit 1
fi
set -a
# shellcheck disable=SC1091
source .env
set +a
if [[ -z "${EMBER_LAB_WHITELIST:-}" || "$EMBER_LAB_WHITELIST" == "YourMinecraftUsername" ]]; then
  echo "Set a real private test username in lab/.env." >&2
  exit 1
fi

rendered="$(docker compose config)"
if ! grep -Eq '127\.0\.0\.1:25565:25565|host_ip:[[:space:]]*127\.0\.0\.1' <<<"$rendered"; then
  echo "Isolation check failed: server port is not loopback-only." >&2
  exit 1
fi
if ! grep -q 'ONLINE_MODE: "TRUE"' <<<"$rendered" && ! grep -q 'ONLINE_MODE: TRUE' <<<"$rendered"; then
  echo "Isolation check failed: online authentication is not enabled." >&2
  exit 1
fi
if ! grep -q 'ENABLE_WHITELIST: "TRUE"' <<<"$rendered" && ! grep -q 'ENABLE_WHITELIST: TRUE' <<<"$rendered"; then
  echo "Isolation check failed: whitelist is not enabled." >&2
  exit 1
fi
echo "EMBER lab isolation configuration passed."

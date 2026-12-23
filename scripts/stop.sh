#!/usr/bin/env bash
# Stops the services started by dev.sh. The containers are left alone.
set -euo pipefail
cd "$(dirname "$0")/.."
pid="$(cat logs/dev.pid 2>/dev/null || true)"
# The number may have been reused by another program since
if [[ -n "$pid" ]] && grep -qs 'scripts/dev.sh' "/proc/$pid/cmdline"; then
  kill "$pid"
  for _ in $(seq 40); do kill -0 "$pid" 2>/dev/null || break; sleep 0.5; done
  echo "Services stopped"
else
  echo "Services were not running"
fi
rm -f logs/dev.pid

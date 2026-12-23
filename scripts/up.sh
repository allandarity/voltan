#!/usr/bin/env bash
# Runs dev.sh in the background and waits until everything answers.
set -euo pipefail
cd "$(dirname "$0")/.."
mkdir -p logs
if ./scripts/status.sh --quiet; then echo "Voltan is already running"; exit 0; fi
setsid ./scripts/dev.sh > logs/dev.log 2>&1 < /dev/null &
pid=$!
echo "Starting Voltan, about a minute the first time..."
for _ in $(seq 300); do
  if grep -q '^Voltan is' logs/dev.log && ./scripts/status.sh --quiet; then
    grep '^Voltan is' logs/dev.log | sed 's/is starting/is running/'
    exit 0
  fi
  kill -0 "$pid" 2>/dev/null || break
  sleep 1
done
echo "Voltan did not start. The end of logs/dev.log:" >&2
tail -n 20 logs/dev.log >&2
exit 1

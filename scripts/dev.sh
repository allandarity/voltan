#!/usr/bin/env bash
# Starts everything for local development. Ctrl+C stops the services; the containers keep running.
# VOLTAN_PUBLIC_URL can be set on the command line to override .env.
set -euo pipefail
cd "$(dirname "$0")/.."
mkdir -p logs
running="$(cat logs/dev.pid 2>/dev/null || true)"
if [[ -n "$running" ]] && grep -qs 'scripts/dev.sh' "/proc/$running/cmdline"; then
  echo "Voltan is already running or starting. Stop it with: make down" >&2
  exit 1
fi
echo $$ > logs/dev.pid
pids=()
trap 'kill "${pids[@]}" 2>/dev/null || true; wait; rm -f logs/dev.pid' EXIT
./scripts/init-env.sh
override="${VOLTAN_PUBLIC_URL:-}"
set -a; . ./.env; set +a
[[ -n "$override" ]] && export VOLTAN_PUBLIC_URL="$override"
java25="$HOME/.sdkman/candidates/java/$(sed -n 's/^java=//p' .sdkmanrc)"
[[ -d "$java25" ]] && export JAVA_HOME="$java25"

podman-compose up -d
podman exec voltan_postgres_1 /docker-entrypoint-initdb.d/init.sh
[[ -d web/node_modules ]] || npm --prefix web ci
mvn -q -T 4 -DskipTests package

if [[ -n "${MOCK_JELLYFIN_WATCHLIST:-}" && -z "${JELLYFIN_URL:-}" ]]; then
  export JELLYFIN_URL=http://localhost:8096 JELLYFIN_API_KEY=mock-key
  node mock-jellyfin/server.mjs "$MOCK_JELLYFIN_WATCHLIST" > logs/mock-jellyfin.log 2>&1 &
  mock=$!
  pids+=("$mock")
  # library-service reads the catalogue as soon as it starts, so the mock has to be there first
  until curl -sf -o /dev/null http://localhost:8096/System/Info/Public; do
    kill -0 "$mock" 2>/dev/null || { echo "The mock Jellyfin failed:"; tail -n 5 logs/mock-jellyfin.log; exit 1; }
    sleep 0.5
  done
fi

for module in gateway library-service watchlist-service request-service; do
  "${JAVA_HOME:+$JAVA_HOME/bin/}java" -Xmx256m -jar "$module/target/$module-0.1.0-SNAPSHOT.jar" > "logs/$module.log" 2>&1 &
  pids+=($!)
done
(cd web && exec node node_modules/vite/bin/vite.js) > logs/web.log 2>&1 &
pids+=($!)
# The services do not need Keycloak to start, only to sign people in
until curl -sf -o /dev/null http://localhost:8081/auth/realms/voltan; do sleep 1; done
./scripts/sync-keycloak-url.sh
echo "Voltan is starting at $VOLTAN_PUBLIC_URL (logs in ./logs)"
wait

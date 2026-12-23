#!/usr/bin/env bash
# Runs all of Voltan in containers, for the machine that serves the home network. Needs only Podman and podman-compose.
# VOLTAN_PROJECT and VOLTAN_ENV_FILE allow a second, separate copy on one machine.
set -euo pipefail
cd "$(dirname "$0")/.."
export VOLTAN_PROJECT="${VOLTAN_PROJECT:-voltan}" VOLTAN_ENV_FILE="${VOLTAN_ENV_FILE:-.env}"
java_services=(gateway library-service request-service watchlist-service)

load_settings() {
  ./scripts/init-env.sh
  set -a; . "$(realpath "$VOLTAN_ENV_FILE")"; set +a
}
compose() {
  podman-compose -p "$VOLTAN_PROJECT" --env-file "$VOLTAN_ENV_FILE" -f compose.yaml -f compose.server.yaml "$@"
}
healthy() { [[ "$(podman inspect -f '{{.State.Health.Status}}' "${VOLTAN_PROJECT}_$1_1" 2>/dev/null)" == healthy ]]; }
wait_for() { # description, command...
  local what="$1"; shift
  for _ in $(seq 180); do "$@" && return; sleep 1; done
  echo "$what did not start. See: make server-logs" >&2
  exit 1
}
keycloak_answers() { curl -sf -m 3 -o /dev/null "http://localhost:${KEYCLOAK_ADMIN_PORT:-8081}/auth/realms/voltan"; }

build() {
  echo "Building, a few minutes the first time..."
  podman build -q -t localhost/voltan/web web > /dev/null &
  local web=$!
  # One after another: the first compiles everything, the rest reuse it
  for service in "${java_services[@]}"; do
    podman build -q --target "$service" -t "localhost/voltan/$service" . > /dev/null
  done
  wait "$web"
}

up() {
  if [[ "$VOLTAN_PROJECT" == voltan ]] && grep -qs 'scripts/dev.sh' "/proc/$(cat logs/dev.pid 2>/dev/null || echo none)/cmdline"; then
    echo "The development version is running here. Stop it first with: make down" >&2
    exit 1
  fi
  load_settings
  build
  compose up -d postgres keycloak
  wait_for Postgres healthy postgres
  podman exec "${VOLTAN_PROJECT}_postgres_1" /docker-entrypoint-initdb.d/init.sh
  # Recreated every time, because a rebuilt image alone does not replace a running container
  compose up -d --no-deps --force-recreate library-service watchlist-service request-service web gateway
  for service in "${java_services[@]}"; do wait_for "$service" healthy "$service"; done
  wait_for Keycloak keycloak_answers
  ./scripts/sync-keycloak-url.sh
  echo "Voltan is running at $VOLTAN_PUBLIC_URL"
  [[ "$VOLTAN_PUBLIC_URL" != *localhost* ]] ||
    echo "Only this machine can use that address. Set VOLTAN_PUBLIC_URL in $VOLTAN_ENV_FILE for the home network."
}

case "${1:-}" in
  up) up ;;
  down) load_settings; compose down ;;
  status) podman ps -a --filter "label=io.podman.compose.project=$VOLTAN_PROJECT" --format 'table {{.Names}} {{.Status}}' ;;
  logs) load_settings; compose logs -f --tail 40 ${2:+"$2"} ;;
  boot)
    # Rootless containers only start at boot when the user may run things without being logged in
    loginctl enable-linger
    systemctl --user enable podman-restart.service
    echo "Voltan will start with this machine"
    ;;
  *) echo "Usage: $0 up|down|status|logs [service]|boot" >&2; exit 2 ;;
esac

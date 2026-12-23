#!/usr/bin/env bash
# Lists each part and whether it answers. With --quiet, only the exit code: 0 when all are up.
set -uo pipefail
all=0
check() {
  if curl -sf -m 3 -o /dev/null "$2"; then state=up; else state=down; all=1; fi
  [[ "${quiet:-}" ]] || printf '  %-18s %s\n' "$1" "$state"
}
[[ "${1:-}" == --quiet ]] && quiet=1
check gateway           http://localhost:8080/actuator/health
check library-service   http://localhost:8082/actuator/health
check watchlist-service http://localhost:8083/actuator/health
check request-service   http://localhost:8084/actuator/health
check web               http://127.0.0.1:5173/
check keycloak          http://localhost:8081/auth/realms/voltan
[[ "${quiet:-}" ]] && exit "$all"
exit 0

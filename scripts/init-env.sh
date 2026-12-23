#!/usr/bin/env bash
# Fills .env (or VOLTAN_ENV_FILE) with the settings it does not have yet, using random secrets. Never changes a value that is there.
set -euo pipefail
cd "$(dirname "$0")/.."
file="${VOLTAN_ENV_FILE:-.env}"
umask 077
touch "$file"
[[ -z "$(tail -c 1 "$file")" ]] || echo >> "$file"
secret() { openssl rand -hex "${1:-24}"; }
setting() { # name, value, comment
  if grep -q "^$1=" "$file"; then
    # Present but blank, as in a copy of .env.example: fill it in if we have something to put there
    if [[ -n "$2" ]] && grep -q "^$1=$" "$file"; then
      sed -i "s|^$1=$|$1=$2|" "$file"
      echo "Filled in $1 in $file"
    fi
    return
  fi
  [[ -z "${3:-}" ]] || echo "# $3" >> "$file"
  echo "$1=$2" >> "$file"
  echo "Added $1 to $file"
}
setting VOLTAN_PUBLIC_URL http://localhost:8080 "The address people type, on the home network e.g. http://192.168.1.50:8080"
setting POSTGRES_PASSWORD "$(secret)"
setting KEYCLOAK_DB_PASSWORD "$(secret)"
setting LIBRARY_DB_PASSWORD "$(secret)"
setting WATCHLIST_DB_PASSWORD "$(secret)"
setting REQUESTS_DB_PASSWORD "$(secret)"
setting KEYCLOAK_ADMIN_PASSWORD "$(secret)"
setting GATEWAY_CLIENT_SECRET "$(secret)"
setting VOLTAN_ADMIN_PASSWORD "$(secret 8)" "First sign-in for the app itself (username: admin)"
setting JELLYFIN_URL "" "Leave these empty to use sample data"
setting JELLYFIN_API_KEY ""
setting TMDB_TOKEN ""
setting MOCK_JELLYFIN_WATCHLIST "" "Path to a watchlist.csv: starts a mock Jellyfin owning some of its films. Ignored when JELLYFIN_URL is set"

#!/usr/bin/env bash
# The realm file is only imported once. This points an existing realm at the current VOLTAN_PUBLIC_URL.
set -euo pipefail
cd "$(dirname "$0")/.."
url="${VOLTAN_PUBLIC_URL:-$(sed -n 's/^VOLTAN_PUBLIC_URL=//p' "${VOLTAN_ENV_FILE:-.env}")}"
podman exec -i -e URL="$url" "${VOLTAN_PROJECT:-voltan}_keycloak_1" bash -s <<'SH'
set -euo pipefail
kc() { /opt/keycloak/bin/kcadm.sh "$@" --config /tmp/kcadm.config; }
kc config credentials --server http://localhost:8080/auth --realm master \
  --user "$KC_BOOTSTRAP_ADMIN_USERNAME" --password "$KC_BOOTSTRAP_ADMIN_PASSWORD" 2>/dev/null
id=$(kc get clients -r voltan -q clientId=voltan-gateway --fields id --format csv --noquotes)
kc update "clients/$id" -r voltan \
  -s "redirectUris=[\"$URL/login/oauth2/code/keycloak\"]" \
  -s "attributes.\"post.logout.redirect.uris\"=$URL/"
rm -f /tmp/kcadm.config
echo "Keycloak now sends people back to $URL"
SH

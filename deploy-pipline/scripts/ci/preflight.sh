#!/usr/bin/env sh
set -eu
ROOT=$(CDPATH= cd -- "$(dirname -- "$0")/../.." && pwd)
: "${PEACH_ENV_FILE:?Set PEACH_ENV_FILE}"
set -a; . "$PEACH_ENV_FILE"; set +a
docker version >/dev/null
docker compose version >/dev/null
"$ROOT/scripts/bootstrap/verify-infrastructure.sh"
: "${HARBOR_REGISTRY:?}" "${HARBOR_USERNAME:?}" "${HARBOR_PASSWORD:?}"
case "$HARBOR_PASSWORD" in change_me*) echo "Configure Harbor robot credentials" >&2; exit 1;; esac
printf '%s' "$HARBOR_PASSWORD" | docker login "$HARBOR_REGISTRY" --username "$HARBOR_USERNAME" --password-stdin
echo "Pre-started infrastructure is ready; CI will not restart it."

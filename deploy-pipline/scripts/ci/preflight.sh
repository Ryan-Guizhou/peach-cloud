#!/usr/bin/env sh
set -eu
ROOT=$(CDPATH= cd -- "$(dirname -- "$0")/../.." && pwd)
: "${PEACH_ENV_FILE:?Set PEACH_ENV_FILE}"
set -a; . "$PEACH_ENV_FILE"; set +a
docker version >/dev/null
docker compose version >/dev/null
"$ROOT/scripts/bootstrap/verify-infrastructure.sh"
echo "Pre-started infrastructure is ready; CI will not restart it."

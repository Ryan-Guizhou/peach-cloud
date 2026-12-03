#!/usr/bin/env sh
set -eu
ROOT=$(CDPATH= cd -- "$(dirname -- "$0")/../.." && pwd)
: "${PEACH_ENV_FILE:?Set PEACH_ENV_FILE}"
set -a; . "$PEACH_ENV_FILE"; set +a
: "${HARBOR_INSTALL_DIR:?Set official Harbor installation directory}"
cd "$HARBOR_INSTALL_DIR"
[ -f docker-compose.yml ] || { echo "Run official Harbor installer first; see startup guide." >&2; exit 1; }
case "${1:-up}" in
  up)
    docker compose -f docker-compose.yml -f "$ROOT/compose/harbor/docker-compose.yml" config --quiet
    docker compose -f docker-compose.yml -f "$ROOT/compose/harbor/docker-compose.yml" up -d --wait --wait-timeout 300
    ;;
  stop|ps) docker compose -f docker-compose.yml -f "$ROOT/compose/harbor/docker-compose.yml" "$1" ;;
  *) echo "Usage: harbor.sh up|stop|ps" >&2; exit 2 ;;
esac

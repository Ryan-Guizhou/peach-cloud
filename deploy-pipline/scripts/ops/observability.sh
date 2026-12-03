#!/usr/bin/env sh
set -eu
ROOT=$(CDPATH= cd -- "$(dirname -- "$0")/../.." && pwd)
: "${PEACH_ENV_FILE:?Set PEACH_ENV_FILE}"
set -a; . "$PEACH_ENV_FILE"; set +a
file="$ROOT/compose/observability/docker-compose.yml"
compose() { docker compose --env-file "$PEACH_ENV_FILE" -f "$file" --profile full "$@"; }
if docker inspect peach-otel-collector >/dev/null 2>&1; then
  docker update --restart=no peach-otel-collector >/dev/null
  docker stop peach-otel-collector >/dev/null
fi
case "${1:-BASIC}" in
  BASIC|basic) compose stop alloy loki tempo; compose up -d --no-deps prometheus grafana ;;
  FULL|full) compose up -d ;;
  OFF|off) compose stop ;;
  status) compose ps ;;
  *) echo "Usage: observability.sh BASIC|FULL|OFF|status" >&2; exit 2 ;;
esac

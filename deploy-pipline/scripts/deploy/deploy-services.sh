#!/usr/bin/env sh
set -eu
SCRIPT_DIR=$(CDPATH= cd -- "$(dirname -- "$0")" && pwd); ROOT=$(CDPATH= cd -- "$SCRIPT_DIR/../.." && pwd); ENV_FILE=${PEACH_ENV_FILE:-$ROOT/runtime/generated/deploy.env}; tag=${PEACH_IMAGE_TAG:?Set PEACH_IMAGE_TAG}; services=${SELECTED_SERVICES:-}
[ -n "$services" ] || { echo "No application services selected; deployment skipped."; exit 0; }; set -a; . "$ENV_FILE"; set +a
export PEACH_IMAGE_TAG="$tag"; export PEACH_IMAGE_PREFIX=${IMAGE_PREFIX:-${PEACH_IMAGE_PREFIX:-harbor.peachsoft.com:8443/peach-cloud}}; compose="$ROOT/compose/application/docker-compose.yml"
if [ "${PEACH_IMAGES_ALREADY_PULLED:-false}" != true ]; then docker compose --env-file "$ENV_FILE" -f "$compose" pull $services; fi
if [ "${STOP_UNSELECTED:-false}" = "true" ] && [ -n "${UNSELECTED_SERVICES:-}" ]; then docker compose --env-file "$ENV_FILE" -f "$compose" stop $UNSELECTED_SERVICES; fi
docker compose --env-file "$ENV_FILE" -f "$compose" up -d --no-build --no-deps $services
docker compose --env-file "$ENV_FILE" -f "$compose" ps $services

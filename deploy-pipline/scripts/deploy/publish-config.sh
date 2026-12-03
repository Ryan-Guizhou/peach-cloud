#!/usr/bin/env sh
set -eu
ROOT=$(CDPATH= cd -- "$(dirname -- "$0")/../.." && pwd)
: "${PEACH_ENV_FILE:?}" "${PEACH_IMAGE_TAG:?}" "${IMAGE_PREFIX:?}"
tag=$PEACH_IMAGE_TAG
prefix=$IMAGE_PREFIX
set -a; . "$PEACH_ENV_FILE"; set +a
export PEACH_IMAGE_TAG="$tag" PEACH_IMAGE_PREFIX="$prefix"
# All target images must be present before publishing configuration.
if [ -n "${SELECTED_SERVICES:-}" ]; then
  docker compose --env-file "$PEACH_ENV_FILE" -f "$ROOT/compose/application/docker-compose.yml" pull $SELECTED_SERVICES
fi
"$ROOT/scripts/init/init-nacos.sh" --sync

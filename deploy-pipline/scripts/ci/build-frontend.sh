#!/usr/bin/env sh
set -eu
SCRIPT_DIR=$(CDPATH= cd -- "$(dirname -- "$0")" && pwd); ROOT=$(CDPATH= cd -- "$SCRIPT_DIR/../.." && pwd); REPO_ROOT=$(CDPATH= cd -- "$ROOT/.." && pwd)
: "${PEACH_ENV_FILE:?Set PEACH_ENV_FILE}"
set -a; . "$PEACH_ENV_FILE"; set +a
docker run --rm --memory="${CI_FRONT_MEMORY:-3g}" --memory-swap="${CI_FRONT_MEMORY:-3g}" --cpus="${CI_FRONT_CPUS:-4}" -e NODE_OPTIONS=--max-old-space-size=2048 --user "$(id -u):$(id -g)" -e HOME=/tmp -v peach-jenkins-data:/var/jenkins_home -w "$REPO_ROOT/peach-cloud-front" node:22-alpine sh -c 'npm ci && npm run build'
rm -rf "$ROOT/runtime/generated/front-dist"; mkdir -p "$ROOT/runtime/generated/front-dist"; cp -R "$REPO_ROOT/peach-cloud-front/dist/." "$ROOT/runtime/generated/front-dist/"

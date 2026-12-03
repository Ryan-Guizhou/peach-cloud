#!/usr/bin/env sh
set -eu
umask 077
ROOT=$(CDPATH= cd -- "$(dirname -- "$0")/../.." && pwd)
private=${PEACH_ENV_FILE:-$ROOT/env/deploy.env}
command=${1:-status}
case "$command" in
  bootstrap) PEACH_ENV_FILE="$private" exec "$ROOT/scripts/bootstrap/bootstrap.sh" ;;
  status) docker ps -a --format 'table {{.Names}}\t{{.Status}}\t{{.Image}}'; exit ;;
  resources) docker stats --no-stream; exit ;;
esac
mkdir -p "$ROOT/runtime/generated"
PEACH_ENV_FILE=$(mktemp "$ROOT/runtime/generated/ops.XXXXXX.env"); export PEACH_ENV_FILE
trap 'rm -f "$PEACH_ENV_FILE"' EXIT HUP INT TERM
node "$ROOT/scripts/config/render-runtime-env.mjs" --secrets "$private" --output "$PEACH_ENV_FILE" >/dev/null
case "$command" in
  health) "$ROOT/scripts/bootstrap/verify-infrastructure.sh" ;;
  monitor) "$ROOT/scripts/ops/observability.sh" "${2:-BASIC}" ;;
  harbor) "$ROOT/scripts/ops/harbor.sh" "${2:-ps}" ;;
  *) echo "Usage: peach.sh bootstrap|health|status|resources|monitor BASIC|FULL|OFF|harbor up|stop|ps" >&2; exit 2 ;;
esac

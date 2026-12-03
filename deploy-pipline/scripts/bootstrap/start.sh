#!/usr/bin/env sh
set -eu

SCRIPT_DIR=$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)
ROOT=$(CDPATH= cd -- "$SCRIPT_DIR/../.." && pwd)
ENV_FILE=${PEACH_ENV_FILE:-$ROOT/env/deploy.env}
[ -f "$ENV_FILE" ] || { echo "Missing env file: $ENV_FILE" >&2; exit 1; }
set -a; . "$ENV_FILE"; set +a

DEVOPS="$ROOT/compose/devops/docker-compose.yml"

ensure_protected_service() {
  service=$1
  container=$2
  if docker inspect "$container" >/dev/null 2>&1; then
    state=$(docker inspect -f '{{.State.Status}}' "$container" 2>/dev/null || true)
    if [ "${PEACH_RECREATE_DEVOPS:-false}" = true ]; then
      project=$(docker inspect -f '{{index .Config.Labels "com.docker.compose.project"}}' "$container")
      [ "$project" = peach-devops ] || { echo "Existing $container requires manual migration; refusing to recreate" >&2; exit 1; }
      docker compose --env-file "$ENV_FILE" -f "$DEVOPS" up -d --no-deps "$service"
      return 0
    fi
    if [ "$state" != "running" ]; then
      docker start "$container" >/dev/null
      echo "[start] started protected DevOps container: $container"
    else
      echo "[start] preserved protected DevOps container: $container"
    fi
    return 0
  fi
  echo "[start] creating missing DevOps service: $service"
  docker compose --env-file "$ENV_FILE" -f "$DEVOPS" up -d --no-deps "$service"
}

connect_network() {
  network=$1
  container=$2
  docker inspect "$container" >/dev/null 2>&1 || return 0
  if docker network inspect "$network" -f '{{range .Containers}}{{println .Name}}{{end}}' | grep -Fxq "$container"; then
    return 0
  fi
  docker network connect "$network" "$container" >/dev/null
  echo "[start] connected $container to $network"
}

# Legacy standalone registry is no longer managed. Keep its data.
for legacy in local-registry registry-ui; do
  if docker inspect "$legacy" >/dev/null 2>&1; then
    docker update --restart=no "$legacy" >/dev/null
    docker stop "$legacy" >/dev/null
  fi
done
"$ROOT/scripts/ops/harbor.sh" up
ensure_protected_service gitlab gitlab
ensure_protected_service nexus nexus
ensure_protected_service jenkins jenkins
ensure_protected_service nginx peach-devops-nginx
docker exec peach-devops-nginx nginx -t
docker exec peach-devops-nginx nginx -s reload
case "${SONAR_DB_PASSWORD:-}" in ""|change_me*) echo "Configure SONAR_DB_PASSWORD before bootstrap" >&2; exit 1;; esac
docker compose --env-file "$ENV_FILE" -f "$ROOT/compose/quality/docker-compose.yml" up -d

# Runtime middleware and observability services are always reconciled from the
# current Compose definitions. External volumes remain unchanged.
"$SCRIPT_DIR/start-runtime.sh"

connect_network peach-devops jenkins
connect_network peach-cloud-runtime jenkins
connect_network peach-devops peach-devops-nginx
connect_network peach-cloud-runtime peach-devops-nginx

echo "Infrastructure startup completed: protected DevOps containers were preserved and Runtime services were reconciled from current Compose definitions."

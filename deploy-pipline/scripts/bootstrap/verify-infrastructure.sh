#!/usr/bin/env sh
set -eu
SCRIPT_DIR=$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)
: "${PEACH_ENV_FILE:?Set PEACH_ENV_FILE}"
set -a; . "$PEACH_ENV_FILE"; set +a
wait_container() {
  name=$1; i=0
  until [ "$(docker inspect -f '{{.State.Running}}' "$name" 2>/dev/null || true)" = true ]; do
    i=$((i+1)); [ "$i" -lt 120 ] || { echo "Not running: $name" >&2; exit 1; }; sleep 2
  done
}
wait_http() {
  url=$1; i=0
  until docker exec jenkins curl --max-time 5 -fsS "$url" >/dev/null 2>&1; do
    i=$((i+1)); [ "$i" -lt 180 ] || { echo "Not ready: $url" >&2; exit 1; }; sleep 2
  done
}
for service in local-registry registry-ui gitlab jenkins nexus peach-devops-nginx peach-sonar-db peach-sonarqube; do wait_container "$service"; done
wait_http http://gitlab/-/health
wait_http http://jenkins:8080/login
wait_http http://nexus:8081/service/rest/v1/status
wait_http http://registry:5000/v2/
wait_http http://registry-ui/
i=0
until docker exec jenkins curl --max-time 5 -fsS http://sonarqube:9000/api/system/status 2>/dev/null | grep -q '"status"[[:space:]]*:[[:space:]]*"UP"'; do
  i=$((i+1)); [ "$i" -lt 180 ] || { echo "SonarQube not ready" >&2; exit 1; }; sleep 2
done
"$SCRIPT_DIR/verify-middleware.sh"
if [ "${MINIO_ENABLED:-false}" = true ]; then
  wait_container peach-minio
  wait_http http://minio:9000/minio/health/ready
fi
docker network inspect peach-devops >/dev/null
docker network inspect peach-cloud-runtime >/dev/null
echo "Infrastructure verification passed."

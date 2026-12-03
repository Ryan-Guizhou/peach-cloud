#!/usr/bin/env sh
set -eu
: "${PEACH_ENV_FILE:?Set PEACH_ENV_FILE}"
set -a; . "$PEACH_ENV_FILE"; set +a
[ "${MINIO_ENABLED:-false}" = true ] || exit 0
: "${MINIO_ROOT_USER:?}" "${MINIO_ROOT_PASSWORD:?}" "${MINIO_ACCESS_KEY:?}" "${MINIO_SECRET_KEY:?}" "${MINIO_BUCKET:?}"
[ "$MINIO_ROOT_USER" != "$MINIO_ACCESS_KEY" ] || { echo "Use separate app account" >&2; exit 1; }
case "$MINIO_BUCKET" in *[!a-z0-9.-]*|"") exit 2;; esac
docker run --rm --network peach-cloud-runtime --memory=256m --cpus=0.5 \
  -e MINIO_ROOT_USER -e MINIO_ROOT_PASSWORD -e MINIO_ACCESS_KEY -e MINIO_SECRET_KEY -e MINIO_BUCKET \
  --entrypoint /bin/sh "$MINIO_MC_IMAGE" -ec '
    i=0
    until mc alias set local http://minio:9000 "$MINIO_ROOT_USER" "$MINIO_ROOT_PASSWORD" >/dev/null 2>&1 && mc ready local >/dev/null 2>&1; do
      i=$((i+1)); [ "$i" -lt 60 ] || exit 1; sleep 2
    done
    mc mb --ignore-existing "local/$MINIO_BUCKET"
    if ! mc admin user info local "$MINIO_ACCESS_KEY" >/dev/null 2>&1; then
      mc admin user add local "$MINIO_ACCESS_KEY" "$MINIO_SECRET_KEY" >/dev/null
    fi
    printf '"'"'{"Version":"2012-10-17","Statement":[{"Effect":"Allow","Action":["s3:GetBucketLocation","s3:ListBucket","s3:ListBucketMultipartUploads"],"Resource":["arn:aws:s3:::%s"]},{"Effect":"Allow","Action":["s3:GetObject","s3:PutObject","s3:DeleteObject","s3:AbortMultipartUpload","s3:ListMultipartUploadParts"],"Resource":["arn:aws:s3:::%s/*"]}]}'"'"' "$MINIO_BUCKET" "$MINIO_BUCKET" > /tmp/peach-policy.json
    mc admin policy create local peach-cloud-storage /tmp/peach-policy.json >/dev/null
    mc admin policy attach local peach-cloud-storage --user "$MINIO_ACCESS_KEY" >/dev/null
    mc alias set app http://minio:9000 "$MINIO_ACCESS_KEY" "$MINIO_SECRET_KEY" >/dev/null
    mc ls "app/$MINIO_BUCKET" >/dev/null
  '
echo "MinIO bucket and application credentials verified."

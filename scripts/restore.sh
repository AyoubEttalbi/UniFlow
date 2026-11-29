#!/usr/bin/env bash
set -euo pipefail

PROJECT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
SOURCE="${1:-}"
UPLOADS_VOLUME="${COMPOSE_PROJECT_NAME:-uniflow}_uploads"

if [[ ! -d "$SOURCE" || ! -f "$SOURCE/database.dump" || ! -f "$SOURCE/uploads.tar.gz" ]]; then
  echo "Usage: bash scripts/restore.sh backups/<timestamp>" >&2
  exit 1
fi
SOURCE="$(cd "$SOURCE" && pwd)"

if [[ -f "$PROJECT_DIR/.env" ]]; then
  set -a
  source "$PROJECT_DIR/.env"
  set +a
fi

docker compose -f "$PROJECT_DIR/compose.yaml" stop backend
trap 'docker compose -f "$PROJECT_DIR/compose.yaml" start backend' EXIT

docker compose -f "$PROJECT_DIR/compose.yaml" exec -T db \
  pg_restore -U "${POSTGRES_USER:-uniflow}" -d "${POSTGRES_DB:-uniflow}" \
  --clean --if-exists --no-owner < "$SOURCE/database.dump"
docker run --rm \
  -v "$UPLOADS_VOLUME":/data \
  -v "$SOURCE":/backup \
  alpine:3.20 sh -c 'find /data -mindepth 1 -delete && tar xzf /backup/uploads.tar.gz -C /data'

echo "Restored $SOURCE"

#!/usr/bin/env bash
set -euo pipefail

PROJECT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
SOURCE="$1"

if [[ -z "${SOURCE:-}" || ! -f "$SOURCE/database.dump" ]]; then
  echo "Usage: bash scripts/restore.sh backups/<timestamp>" >&2
  exit 1
fi

if [[ -f "$PROJECT_DIR/.env" ]]; then
  set -a
  source "$PROJECT_DIR/.env"
  set +a
fi

docker compose -f "$PROJECT_DIR/compose.yaml" stop backend
docker compose -f "$PROJECT_DIR/compose.yaml" exec -T db \
  pg_restore -U "${POSTGRES_USER:-uniflow}" -d "${POSTGRES_DB:-uniflow}" \
  --clean --if-exists --no-owner < "$SOURCE/database.dump"
docker run --rm \
  -v uniflow_uploads:/data \
  -v "$SOURCE":/backup \
  alpine:3.20 sh -c 'rm -rf /data/* && tar xzf /backup/uploads.tar.gz -C /data'
docker compose -f "$PROJECT_DIR/compose.yaml" start backend

echo "Restored $SOURCE"

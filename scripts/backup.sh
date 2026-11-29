#!/usr/bin/env bash
set -euo pipefail

PROJECT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
BACKUP_ROOT="${1:-$PROJECT_DIR/backups}"
TIMESTAMP="$(date -u +%Y%m%dT%H%M%SZ)"
TARGET="$BACKUP_ROOT/$TIMESTAMP"
UPLOADS_VOLUME="${COMPOSE_PROJECT_NAME:-uniflow}_uploads"

if [[ -f "$PROJECT_DIR/.env" ]]; then
  set -a
  source "$PROJECT_DIR/.env"
  set +a
fi

mkdir -p "$TARGET"
docker compose -f "$PROJECT_DIR/compose.yaml" exec -T db \
  pg_dump -U "${POSTGRES_USER:-uniflow}" -Fc "${POSTGRES_DB:-uniflow}" > "$TARGET/database.dump.tmp"
mv "$TARGET/database.dump.tmp" "$TARGET/database.dump"
docker run --rm \
  -v "$UPLOADS_VOLUME":/data \
  -v "$TARGET":/backup \
  alpine:3.20 tar czf /backup/uploads.tar.gz -C /data .

echo "Backup written to $TARGET"

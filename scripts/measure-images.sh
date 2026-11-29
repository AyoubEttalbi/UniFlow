#!/usr/bin/env bash
set -euo pipefail

PROJECT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"

docker build -f "$PROJECT_DIR/Dockerfile" -t uniflow-backend:measure-optimized "$PROJECT_DIR"
docker build -f "$PROJECT_DIR/docker/Dockerfile.distroless" -t uniflow-backend:measure-distroless "$PROJECT_DIR"

for image in uniflow-backend:measure-optimized uniflow-backend:measure-distroless; do
  bytes="$(docker save "$image" | gzip -1 | wc -c)"
  printf '%s\t%s bytes\t%.1f MiB\n' "$image" "$bytes" "$(awk -v b="$bytes" 'BEGIN { print b / 1048576 }')"
done

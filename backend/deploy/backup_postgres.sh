#!/usr/bin/env bash
# Daily PostgreSQL 16 Backup Script for Raily Production Host
# Cron example (03:30 WIB daily): 30 3 * * * /opt/raily/backend/deploy/backup_postgres.sh
set -euo pipefail

BACKUP_DIR="${BACKUP_DIR:-/var/backups/raily}"
RETENTION_DAYS="${RETENTION_DAYS:-14}"
TIMESTAMP="$(date -u +%Y%m%dT%H%M%SZ)"

mkdir -p "$BACKUP_DIR"
docker compose -f "$(dirname "$0")/../docker-compose.yml" exec -T postgres \
  pg_dump -U raily -d raily --format=custom \
  > "$BACKUP_DIR/raily_${TIMESTAMP}.dump"

find "$BACKUP_DIR" -name "raily_*.dump" -mtime "+${RETENTION_DAYS}" -delete
echo "Backup complete: $BACKUP_DIR/raily_${TIMESTAMP}.dump"

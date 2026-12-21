#!/usr/bin/env bash
set -euo pipefail

# Backup do Postgres em formato custom (restaurável com scripts/restore.sh).
# Uso: DATABASE_URL=postgresql://usuario:senha@host:porta/banco ./scripts/backup.sh [diretorio]
# No Neon, use a connection string direta (não a pooled) e um pg_dump compatível com a versão do servidor.
# Se pg_dump não estiver instalado no host, usa Docker (postgres:16-alpine, --network host).

if [[ -z "${DATABASE_URL:-}" ]]; then
  echo "Erro: defina DATABASE_URL (ex.: postgresql://postgres:senha@localhost:5433/maispapel_db)" >&2
  exit 1
fi

OUT_DIR="${1:-backups}"
mkdir -p "$OUT_DIR"

STAMP="$(date +%Y%m%d_%H%M%S)"
FILE="$OUT_DIR/maispapel_${STAMP}.dump"

if command -v pg_dump >/dev/null 2>&1 && pg_dump --version >/dev/null 2>&1; then
  pg_dump --format=custom --no-owner --no-privileges --file "$FILE" "$DATABASE_URL"
elif command -v docker >/dev/null 2>&1; then
  OUT_ABS="$(cd "$OUT_DIR" && pwd)"
  docker run --rm --network host -e DATABASE_URL -v "$OUT_ABS:/backup" postgres:16-alpine \
    pg_dump --format=custom --no-owner --no-privileges --file "/backup/$(basename "$FILE")" "$DATABASE_URL"
else
  echo "Erro: instale postgresql-client (pg_dump) ou Docker." >&2
  exit 1
fi

echo "Backup criado: $FILE ($(du -h "$FILE" | cut -f1))"

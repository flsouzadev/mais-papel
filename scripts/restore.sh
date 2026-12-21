#!/usr/bin/env bash
set -euo pipefail

# Restaura um backup custom criado por scripts/backup.sh.
# Uso: DATABASE_URL=postgresql://usuario:senha@host:porta/banco ./scripts/restore.sh backups/arquivo.dump

if [[ $# -lt 1 ]]; then
  echo "Uso: DATABASE_URL=... $0 backups/arquivo.dump" >&2
  exit 1
fi

if [[ -z "${DATABASE_URL:-}" ]]; then
  echo "Erro: defina DATABASE_URL" >&2
  exit 1
fi

FILE="$1"
if [[ ! -f "$FILE" ]]; then
  echo "Erro: arquivo não encontrado: $FILE" >&2
  exit 1
fi

if command -v pg_restore >/dev/null 2>&1 && pg_restore --version >/dev/null 2>&1; then
  pg_restore --clean --if-exists --no-owner --no-privileges --dbname "$DATABASE_URL" "$FILE"
elif command -v docker >/dev/null 2>&1; then
  DIR_ABS="$(cd "$(dirname "$FILE")" && pwd)"
  BASE="$(basename "$FILE")"
  docker run --rm --network host -e DATABASE_URL -v "$DIR_ABS:/backup:ro" postgres:16-alpine \
    pg_restore --clean --if-exists --no-owner --no-privileges --dbname "$DATABASE_URL" "/backup/$BASE"
else
  echo "Erro: instale postgresql-client (pg_restore) ou Docker." >&2
  exit 1
fi

echo "Restore concluído a partir de $FILE"

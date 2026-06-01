#!/usr/bin/env bash
# Quick start: convert CSV from exam folder to import/
set -euo pipefail
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
cd "${ROOT}"
chmod +x scripts/convert-import.sh 2>/dev/null || true
exec "${ROOT}/scripts/convert-import.sh" "$@"

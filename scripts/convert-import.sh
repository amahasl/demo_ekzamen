#!/usr/bin/env bash
# Linux: convert exam CSV to import/ folder
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
PROJECT_ROOT="$(cd "${SCRIPT_DIR}/.." && pwd)"
cd "${PROJECT_ROOT}"

PYTHON=""
if command -v python3 >/dev/null 2>&1; then
  PYTHON=python3
elif command -v python >/dev/null 2>&1; then
  PYTHON=python
fi

if [[ -z "${PYTHON}" ]]; then
  echo "ERROR: python3 not found. Install: sudo apt install python3"
  exit 1
fi

exec "${PYTHON}" "${SCRIPT_DIR}/convert-import.py" "$@"

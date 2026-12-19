#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
PYTHON=python3.13

"$PYTHON" - <<'PY'
import sys
if sys.version_info[:2] != (3, 13):
    raise SystemExit("需要 Python 3.13 才能生成与 Chaquopy 运行时匹配的纯 Python wheel。")
PY

mkdir -p "$ROOT/server-android/app/wheels"
SKIP_CYTHON=1 "$PYTHON" -m pip wheel \
  --no-deps \
  --no-binary=pydantic \
  --wheel-dir="$ROOT/server-android/app/wheels" \
  pydantic==1.10.26

echo "纯 Python wheel 已生成在 server-android/app/wheels/"

#!/data/data/com.termux/files/usr/bin/bash
set -eu

SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"
SERVER_DIR="$(cd "$SCRIPT_DIR/.." && pwd)"
cd "$SERVER_DIR"

if ! command -v python >/dev/null 2>&1; then
  echo "未找到 Python。请先在 Termux 中运行：pkg install python"
  exit 1
fi

PYTHON_VERSION="$(python -c 'import sys; print("%d.%d" % sys.version_info[:2])')"
echo "Python $PYTHON_VERSION"

if [ ! -d .venv ]; then
  python -m venv .venv
fi

.venv/bin/python -m pip install --upgrade pip
# Pydantic v1 is pure Python; avoid Cython/native compilation on Android.
SKIP_CYTHON=1 .venv/bin/python -m pip install --no-binary=pydantic -r requirements.txt

export ZHIXING_DATA_DIR="${ZHIXING_DATA_DIR:-$HOME/.zhixingai-server}"
export ZHIXING_HOST="${ZHIXING_HOST:-127.0.0.1}"
export ZHIXING_PORT="${ZHIXING_PORT:-8765}"

echo "数据目录：$ZHIXING_DATA_DIR"
echo "服务地址：http://$ZHIXING_HOST:$ZHIXING_PORT"
echo "首次启动的配对码会显示在下方日志中。"
exec .venv/bin/python -m uvicorn app.main:app --host "$ZHIXING_HOST" --port "$ZHIXING_PORT"

from __future__ import annotations

import json
import socket
import sys
import time
import urllib.error
import urllib.request
from pathlib import Path

import pytest

ROOT = Path(__file__).resolve().parents[2]
sys.path.insert(0, str(ROOT / "server"))
sys.path.insert(0, str(ROOT / "server-android" / "app" / "src" / "main" / "python"))

from server_host import start, stop  # noqa: E402


def unused_local_port() -> int:
    with socket.socket(socket.AF_INET, socket.SOCK_STREAM) as listener:
        listener.bind(("127.0.0.1", 0))
        return int(listener.getsockname()[1])


def test_embedded_host_starts_serves_health_and_stops(tmp_path):
    port = unused_local_port()
    pairing_code = start("127.0.0.1", port, str(tmp_path))

    try:
        assert len(pairing_code) == 6
        assert pairing_code.isdigit()

        with urllib.request.urlopen(
            f"http://127.0.0.1:{port}/healthz", timeout=5
        ) as response:
            payload = json.loads(response.read().decode("utf-8"))

        assert payload["status"] == "ok"
        assert (tmp_path / "zhixingai.sqlite3").exists()
    finally:
        stop()

    with pytest.raises(urllib.error.URLError):
        urllib.request.urlopen(f"http://127.0.0.1:{port}/healthz", timeout=1)

"""Android bridge for the shared FastAPI server.

This module is loaded by Chaquopy inside the Android foreground-service process.
It deliberately imports the repository's server/app package rather than keeping
a second implementation of the API.
"""

from __future__ import annotations

import os
import threading
import time
from pathlib import Path
from typing import Any

_server: Any | None = None
_thread: threading.Thread | None = None
_app: Any | None = None
_pairing_code: str | None = None
_lock = threading.RLock()


def start(
    host: str,
    port: int,
    data_dir: str,
    deepseek_api_key: str = "",
    deepseek_model: str = "deepseek-flash",
) -> str:
    """Start Uvicorn and return the one-time pairing code after bind succeeds."""
    global _server, _thread, _app, _pairing_code

    with _lock:
        if _server is not None and _thread is not None and _thread.is_alive():
            if _server.started and _pairing_code:
                return _pairing_code
            raise RuntimeError("服务器正在启动，请稍后重试")

        target = Path(data_dir)
        target.mkdir(parents=True, exist_ok=True)
        os.environ["ZHIXING_DATA_DIR"] = str(target)

        # Import after setting the private data directory. The shared module also
        # exports create_app so every service start receives a fresh pairing code.
        from app.main import create_app
        import uvicorn

        _app = create_app(
            data_dir=target,
            deepseek_api_key=deepseek_api_key,
            deepseek_model=deepseek_model,
        )
        _pairing_code = str(_app.state.pairing.code)
        config = uvicorn.Config(
            _app,
            host=host,
            port=int(port),
            log_level="warning",
            access_log=False,
            loop="asyncio",
            http="h11",
            ws="none",
            lifespan="on",
        )
        _server = uvicorn.Server(config)
        _thread = threading.Thread(
            target=_server.run,
            name="zhixing-ai-uvicorn",
            daemon=True,
        )
        _thread.start()

    deadline = time.monotonic() + 20.0
    while time.monotonic() < deadline:
        if _server is not None and _server.started:
            return _pairing_code or ""
        if _thread is None or not _thread.is_alive():
            raise RuntimeError("Uvicorn 未能启动，请检查端口是否被占用")
        time.sleep(0.05)

    stop()
    raise TimeoutError("等待服务端口启动超时")


def stop() -> None:
    """Ask Uvicorn to shut down cleanly and wait for the serving thread."""
    global _server, _thread, _app, _pairing_code

    with _lock:
        server = _server
        thread = _thread
        if server is None:
            return
        server.should_exit = True

    if thread is not None and thread.is_alive():
        thread.join(timeout=12.0)

    if thread is not None and thread.is_alive():
        server.force_exit = True
        thread.join(timeout=3.0)

    with _lock:
        if thread is not None and thread.is_alive():
            raise RuntimeError("服务端未能在期限内正常停止")
        _server = None
        _thread = None
        _app = None
        _pairing_code = None

from __future__ import annotations

import hmac
import secrets
import threading
import time


class PairingCode:
    """Single-use in-memory pairing code. A restart always issues a new code."""

    def __init__(self, code: str | None = None, ttl_seconds: int = 300) -> None:
        self.code = code or f"{secrets.randbelow(1_000_000):06d}"
        self.expires_at = time.monotonic() + ttl_seconds
        self._consumed = False
        self._lock = threading.Lock()

    def consume(self, candidate: str) -> bool:
        with self._lock:
            if self._consumed or time.monotonic() >= self.expires_at:
                return False
            if not hmac.compare_digest(self.code, candidate.strip()):
                return False
            self._consumed = True
            return True

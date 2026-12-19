from __future__ import annotations

import hmac
import secrets
import threading
import time


class PairingCode:
    """Single-use in-memory pairing code with expiry and guess limiting."""

    def __init__(
        self,
        code: str | None = None,
        ttl_seconds: int = 300,
        max_attempts: int = 8,
    ) -> None:
        self.code = code or f"{secrets.randbelow(1_000_000):06d}"
        self.expires_at = time.monotonic() + ttl_seconds
        self.max_attempts = max_attempts
        self._attempts = 0
        self._consumed = False
        self._lock = threading.Lock()

    def consume(self, candidate: str) -> bool:
        with self._lock:
            if (
                self._consumed
                or time.monotonic() >= self.expires_at
                or self._attempts >= self.max_attempts
            ):
                return False
            if not hmac.compare_digest(self.code, candidate.strip()):
                self._attempts += 1
                return False
            self._consumed = True
            return True

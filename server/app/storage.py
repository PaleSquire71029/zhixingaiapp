from __future__ import annotations

import json
import sqlite3
import uuid
from contextlib import contextmanager
from datetime import datetime, timezone
from pathlib import Path
from typing import Any, Iterator


def utc_now() -> str:
    return datetime.now(timezone.utc).isoformat()


class Store:
    """Small SQLite repository for the Android-first test server."""

    def __init__(self, database_path: Path) -> None:
        self.database_path = Path(database_path)
        self.database_path.parent.mkdir(parents=True, exist_ok=True)
        self.initialize()

    def connect(self) -> sqlite3.Connection:
        connection = sqlite3.connect(self.database_path, timeout=15)
        connection.row_factory = sqlite3.Row
        connection.execute("PRAGMA foreign_keys = ON")
        connection.execute("PRAGMA busy_timeout = 15000")
        return connection

    @contextmanager
    def session(self) -> Iterator[sqlite3.Connection]:
        connection = self.connect()
        try:
            with connection:
                yield connection
        finally:
            connection.close()

    def initialize(self) -> None:
        with self.session() as connection:
            connection.executescript(
                """
                CREATE TABLE IF NOT EXISTS users (
                    id TEXT PRIMARY KEY,
                    created_at TEXT NOT NULL
                );

                CREATE TABLE IF NOT EXISTS paired_devices (
                    id TEXT PRIMARY KEY,
                    user_id TEXT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
                    token_hash TEXT NOT NULL UNIQUE,
                    label TEXT NOT NULL,
                    created_at TEXT NOT NULL,
                    revoked_at TEXT
                );

                CREATE INDEX IF NOT EXISTS idx_devices_token
                    ON paired_devices(token_hash);

                CREATE TABLE IF NOT EXISTS conversations (
                    id TEXT PRIMARY KEY,
                    user_id TEXT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
                    title TEXT NOT NULL,
                    created_at TEXT NOT NULL,
                    updated_at TEXT NOT NULL
                );

                CREATE INDEX IF NOT EXISTS idx_conversations_user_updated
                    ON conversations(user_id, updated_at DESC);

                CREATE TABLE IF NOT EXISTS messages (
                    id TEXT PRIMARY KEY,
                    conversation_id TEXT NOT NULL REFERENCES conversations(id) ON DELETE CASCADE,
                    role TEXT NOT NULL,
                    content TEXT NOT NULL,
                    reasoning_content TEXT NOT NULL DEFAULT '',
                    usage_json TEXT NOT NULL DEFAULT '{}',
                    created_at TEXT NOT NULL
                );

                CREATE INDEX IF NOT EXISTS idx_messages_conversation_created
                    ON messages(conversation_id, created_at);

                CREATE TABLE IF NOT EXISTS service_settings (
                    setting_key TEXT PRIMARY KEY,
                    setting_value TEXT NOT NULL,
                    updated_at TEXT NOT NULL
                );
                """
            )
            # Existing databases are upgraded in place; conversation history stays intact.
            message_columns = {
                row["name"] for row in connection.execute("PRAGMA table_info(messages)")
            }
            if "reasoning_content" not in message_columns:
                connection.execute(
                    "ALTER TABLE messages ADD COLUMN reasoning_content TEXT NOT NULL DEFAULT ''"
                )
            if "usage_json" not in message_columns:
                connection.execute(
                    "ALTER TABLE messages ADD COLUMN usage_json TEXT NOT NULL DEFAULT '{}'"
                )

    def create_device(self, user_id: str, device_id: str, token_hash: str, label: str) -> None:
        now = utc_now()
        with self.session() as connection:
            connection.execute(
                "INSERT INTO users(id, created_at) VALUES (?, ?)",
                (user_id, now),
            )
            connection.execute(
                """INSERT INTO paired_devices
                   (id, user_id, token_hash, label, created_at)
                   VALUES (?, ?, ?, ?, ?)""",
                (device_id, user_id, token_hash, label, now),
            )

    def find_device_by_token_hash(self, token_hash: str) -> dict[str, Any] | None:
        with self.session() as connection:
            row = connection.execute(
                """SELECT id AS device_id, user_id, label
                   FROM paired_devices
                   WHERE token_hash = ? AND revoked_at IS NULL""",
                (token_hash,),
            ).fetchone()
        return dict(row) if row else None

    def list_conversations(self, user_id: str) -> list[dict[str, Any]]:
        with self.session() as connection:
            rows = connection.execute(
                """SELECT id, title, created_at, updated_at
                   FROM conversations WHERE user_id = ?
                   ORDER BY updated_at DESC""",
                (user_id,),
            ).fetchall()
        return [dict(row) for row in rows]

    def create_conversation(self, user_id: str, title: str) -> dict[str, Any]:
        conversation_id = str(uuid.uuid4())
        now = utc_now()
        with self.session() as connection:
            connection.execute(
                """INSERT INTO conversations(id, user_id, title, created_at, updated_at)
                   VALUES (?, ?, ?, ?, ?)""",
                (conversation_id, user_id, title, now, now),
            )
        return {
            "id": conversation_id,
            "title": title,
            "created_at": now,
            "updated_at": now,
        }

    def create_user_message(
        self, user_id: str, conversation_id: str, content: str
    ) -> dict[str, Any] | None:
        """Create a user-authored message only when the conversation belongs to user_id."""
        message_id = str(uuid.uuid4())
        now = utc_now()
        with self.session() as connection:
            owner = connection.execute(
                """UPDATE conversations
                   SET updated_at = ?
                   WHERE id = ? AND user_id = ?""",
                (now, conversation_id, user_id),
            )
            if owner.rowcount == 0:
                return None
            connection.execute(
                """INSERT INTO messages
                   (id, conversation_id, role, content, created_at)
                   VALUES (?, ?, 'user', ?, ?)""",
                (message_id, conversation_id, content, now),
            )
        return {
            "id": message_id,
            "role": "user",
            "content": content,
            "reasoning_content": "",
            "created_at": now,
        }

    def create_assistant_message(
        self,
        user_id: str,
        conversation_id: str,
        content: str,
        reasoning_content: str = "",
        usage: dict[str, Any] | None = None,
    ) -> dict[str, Any] | None:
        """Persist a completed or interrupted assistant response for the owner."""
        message_id = str(uuid.uuid4())
        now = utc_now()
        with self.session() as connection:
            owner = connection.execute(
                """UPDATE conversations
                   SET updated_at = ?
                   WHERE id = ? AND user_id = ?""",
                (now, conversation_id, user_id),
            )
            if owner.rowcount == 0:
                return None
            connection.execute(
                """INSERT INTO messages
                   (id, conversation_id, role, content, reasoning_content, usage_json, created_at)
                   VALUES (?, ?, 'assistant', ?, ?, ?, ?)""",
                (
                    message_id,
                    conversation_id,
                    content,
                    reasoning_content,
                    json.dumps(usage or {}, ensure_ascii=False, separators=(",", ":")),
                    now,
                ),
            )
        return {
            "id": message_id,
            "role": "assistant",
            "content": content,
            "reasoning_content": reasoning_content,
            "usage": usage,
            "created_at": now,
        }

    def get_messages(self, user_id: str, conversation_id: str) -> list[dict[str, Any]] | None:
        with self.session() as connection:
            owner = connection.execute(
                "SELECT id FROM conversations WHERE id = ? AND user_id = ?",
                (conversation_id, user_id),
            ).fetchone()
            if owner is None:
                return None
            rows = connection.execute(
                """SELECT id, role, content, reasoning_content, usage_json, created_at
                   FROM messages WHERE conversation_id = ?
                   ORDER BY created_at ASC""",
                (conversation_id,),
            ).fetchall()
        messages: list[dict[str, Any]] = []
        for row in rows:
            item = dict(row)
            raw_usage = item.pop("usage_json", "{}")
            try:
                parsed_usage = json.loads(raw_usage or "{}")
            except (TypeError, json.JSONDecodeError):
                parsed_usage = {}
            if isinstance(parsed_usage, dict) and parsed_usage:
                item["usage"] = parsed_usage
            messages.append(item)
        return messages

    def search_messages(
        self, user_id: str, query: str, limit: int = 50
    ) -> list[dict[str, Any]]:
        """Search message bodies owned by user_id; never expose reasoning or foreign conversations."""
        needle = (query or "").strip()
        if not needle:
            return []
        bounded_limit = max(1, min(int(limit), 50))
        with self.session() as connection:
            rows = connection.execute(
                """SELECT m.id AS message_id,
                          m.conversation_id,
                          c.title AS conversation_title,
                          m.role,
                          m.content,
                          m.created_at
                   FROM messages AS m
                   INNER JOIN conversations AS c
                       ON c.id = m.conversation_id
                   WHERE c.user_id = ?
                     AND instr(lower(m.content), lower(?)) > 0
                     AND m.role IN ('user', 'assistant')
                   ORDER BY m.created_at DESC, m.id DESC
                   LIMIT ?""",
                (user_id, needle, bounded_limit),
            ).fetchall()

        results: list[dict[str, Any]] = []
        folded_needle = needle.casefold()
        for row in rows:
            item = dict(row)
            content = str(item.pop("content", ""))
            folded_content = content.casefold()
            match_at = folded_content.find(folded_needle)
            if match_at < 0:
                match_at = 0
            start = max(0, match_at - 64)
            end = min(len(content), match_at + len(needle) + 96)
            snippet = content[start:end].replace("\\n", " ").replace("\\r", " ").strip()
            if start > 0:
                snippet = "…" + snippet
            if end < len(content):
                snippet += "…"
            item["snippet"] = snippet[:220]
            results.append(item)
        return results

    def get_setting(self, key: str, default: str = "") -> str:
        with self.session() as connection:
            row = connection.execute(
                "SELECT setting_value FROM service_settings WHERE setting_key = ?",
                (key,),
            ).fetchone()
        return str(row["setting_value"]) if row else default

    def set_setting(self, key: str, value: str) -> None:
        now = utc_now()
        with self.session() as connection:
            connection.execute(
                """INSERT INTO service_settings(setting_key, setting_value, updated_at)
                   VALUES (?, ?, ?)
                   ON CONFLICT(setting_key) DO UPDATE SET
                       setting_value = excluded.setting_value,
                       updated_at = excluded.updated_at""",
                (key, value, now),
            )

    def get_admin_overview(self) -> dict[str, Any]:
        """Return aggregate operational data only; never return messages or secrets."""
        with self.session() as connection:
            devices = connection.execute(
                "SELECT COUNT(*) AS value FROM paired_devices WHERE revoked_at IS NULL"
            ).fetchone()["value"]
            conversations = connection.execute(
                "SELECT COUNT(*) AS value FROM conversations"
            ).fetchone()["value"]
            messages = connection.execute(
                "SELECT COUNT(*) AS value FROM messages"
            ).fetchone()["value"]
            replies = connection.execute(
                """SELECT created_at, usage_json FROM messages
                   WHERE role = 'assistant'
                   ORDER BY created_at DESC LIMIT 20"""
            ).fetchall()
            reply_count = connection.execute(
                "SELECT COUNT(*) AS value FROM messages WHERE role = 'assistant'"
            ).fetchone()["value"]

        totals = {
            "input_tokens": 0,
            "output_tokens": 0,
            "total_tokens": 0,
            "cached_input_tokens": 0,
            "thinking_tokens": 0,
            "search_requests": 0,
            "fetch_requests": 0,
        }
        recent: list[dict[str, Any]] = []
        for row in replies:
            try:
                usage = json.loads(row["usage_json"] or "{}")
            except (TypeError, json.JSONDecodeError):
                usage = {}
            if not isinstance(usage, dict):
                usage = {}
            normalized: dict[str, int] = {}
            for key in totals:
                value = usage.get(key, 0)
                normalized[key] = value if isinstance(value, int) and value >= 0 else 0
                totals[key] += normalized[key]
            recent.append({
                "created_at": row["created_at"],
                "usage": normalized if any(normalized.values()) else None,
            })

        try:
            database_size = self.database_path.stat().st_size
        except OSError:
            database_size = 0

        return {
            "active_devices": int(devices),
            "conversations": int(conversations),
            "messages": int(messages),
            "assistant_replies": int(reply_count),
            "usage": totals,
            "recent_replies": recent,
            "database_size_bytes": database_size,
        }

    def delete_conversation(self, user_id: str, conversation_id: str) -> bool:
        with self.session() as connection:
            cursor = connection.execute(
                "DELETE FROM conversations WHERE id = ? AND user_id = ?",
                (conversation_id, user_id),
            )
        return cursor.rowcount > 0

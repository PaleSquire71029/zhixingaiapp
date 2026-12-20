import sqlite3

from app.storage import Store


def test_existing_database_migrates_reasoning_column_without_losing_history(tmp_path):
    database = tmp_path / "legacy.sqlite3"
    with sqlite3.connect(database) as connection:
        connection.executescript(
            """
            CREATE TABLE users (
                id TEXT PRIMARY KEY,
                created_at TEXT NOT NULL
            );
            CREATE TABLE paired_devices (
                id TEXT PRIMARY KEY,
                user_id TEXT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
                token_hash TEXT NOT NULL UNIQUE,
                label TEXT NOT NULL,
                created_at TEXT NOT NULL,
                revoked_at TEXT
            );
            CREATE TABLE conversations (
                id TEXT PRIMARY KEY,
                user_id TEXT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
                title TEXT NOT NULL,
                created_at TEXT NOT NULL,
                updated_at TEXT NOT NULL
            );
            CREATE TABLE messages (
                id TEXT PRIMARY KEY,
                conversation_id TEXT NOT NULL REFERENCES conversations(id) ON DELETE CASCADE,
                role TEXT NOT NULL,
                content TEXT NOT NULL,
                created_at TEXT NOT NULL
            );
            INSERT INTO users VALUES ('user-1', 'now');
            INSERT INTO conversations VALUES ('conversation-1', 'user-1', '旧会话', '2000-01-01T00:00:00+00:00', '2000-01-01T00:00:00+00:00');
            INSERT INTO messages VALUES ('message-1', 'conversation-1', 'assistant', '旧回答', '2000-01-01T00:00:00+00:00');
            """
        )

    store = Store(database)
    history = store.get_messages("user-1", "conversation-1")
    assert history is not None
    assert history[0]["content"] == "旧回答"
    assert history[0]["reasoning_content"] == ""

    saved = store.create_assistant_message(
        "user-1",
        "conversation-1",
        "新回答",
        "新思考内容",
    )
    assert saved is not None
    assert saved["reasoning_content"] == "新思考内容"

    history = store.get_messages("user-1", "conversation-1")
    assert history is not None
    assert history[-1]["content"] == "新回答"
    assert history[-1]["reasoning_content"] == "新思考内容"
    assert history[-1]["usage"] is None

    usage = {
        "input_tokens": 120,
        "output_tokens": 32,
        "total_tokens": 152,
        "cached_input_tokens": 40,
        "thinking_tokens": 6,
        "search_requests": 0,
        "fetch_requests": 0,
    }
    saved_with_usage = store.create_assistant_message(
        "user-1",
        "conversation-1",
        "带用量的回答",
        usage=usage,
    )
    assert saved_with_usage is not None
    assert saved_with_usage["usage"] == usage
    restored = store.get_messages("user-1", "conversation-1")
    assert restored is not None
    assert restored[-1]["usage"] == usage

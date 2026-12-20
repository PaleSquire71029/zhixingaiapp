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
    assert "usage" not in history[-1]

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



def test_admin_overview_counts_and_usage_are_aggregated_without_content(tmp_path):
    store = Store(tmp_path / "overview.sqlite3")
    store.create_device("user-1", "device-1", "token-digest", "phone")
    conversation = store.create_conversation("user-1", "会话")
    store.create_user_message("user-1", conversation["id"], "秘密用户内容")
    store.create_assistant_message(
        "user-1",
        conversation["id"],
        "秘密助手内容",
        usage={
            "input_tokens": 100,
            "output_tokens": 20,
            "total_tokens": 120,
            "cached_input_tokens": 10,
            "thinking_tokens": 5,
            "search_requests": 2,
            "fetch_requests": 1,
        },
    )

    overview = store.get_admin_overview()
    assert overview["active_devices"] == 1
    assert overview["conversations"] == 1
    assert overview["messages"] == 2
    assert overview["assistant_replies"] == 1
    assert overview["usage"]["total_tokens"] == 120
    assert overview["usage"]["input_tokens"] == 100
    assert overview["recent_replies"][0]["usage"]["output_tokens"] == 20
    assert "content" not in overview["recent_replies"][0]
    assert overview["database_size_bytes"] > 0


def test_service_prompt_settings_survive_store_restart(tmp_path):
    database = tmp_path / "settings.sqlite3"
    first = Store(database)
    assert first.get_setting("chat_additional_prompt") == ""
    first.set_setting("chat_additional_prompt", "回答先给结论")
    first.set_setting("agent_additional_prompt", "优先简洁")
    second = Store(database)
    assert second.get_setting("chat_additional_prompt") == "回答先给结论"
    assert second.get_setting("agent_additional_prompt") == "优先简洁"


def test_search_messages_is_user_scoped_and_matches_literal_wildcards(tmp_path):
    store = Store(tmp_path / "search.sqlite3")
    store.create_device("user-1", "device-1", "digest-1", "phone")
    store.create_device("user-2", "device-2", "digest-2", "tablet")

    first = store.create_conversation("user-1", "数学讨论")
    second = store.create_conversation("user-2", "私人对话")
    store.create_user_message(
        "user-1", first["id"], "我认为 100% 的结果需要精确匹配。"
    )
    store.create_assistant_message(
        "user-1", first["id"], "这里是包含搜索关键词的助手回答。"
    )
    store.create_user_message(
        "user-2", second["id"], "user-1 的数据库中不应出现这段秘密内容。"
    )

    results = store.search_messages("user-1", "搜索关键词")
    assert len(results) == 1
    assert results[0]["conversation_id"] == first["id"]
    assert results[0]["conversation_title"] == "数学讨论"
    assert results[0]["role"] == "assistant"
    assert "搜索关键词" in results[0]["snippet"]
    assert "reasoning_content" not in results[0]

    wildcard = store.search_messages("user-1", "%")
    assert len(wildcard) == 1
    assert "100%" in wildcard[0]["snippet"]
    assert store.search_messages("user-1", "秘密内容") == []
    assert store.search_messages("user-1", "  ") == []

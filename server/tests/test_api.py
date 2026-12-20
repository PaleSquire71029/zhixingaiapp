import httpx
import json
from fastapi.testclient import TestClient

from app.main import create_app


def make_client(tmp_path, **kwargs):
    app = create_app(data_dir=tmp_path, pairing_code="482913", **kwargs)
    return TestClient(app, base_url="http://127.0.0.1", client=("127.0.0.1", 43123))


def pair(client, code="482913"):
    response = client.post(
        "/api/v1/mobile/pair",
        json={"code": code, "device_name": "test-device"},
    )
    assert response.status_code == 200
    return response.json()["access_token"]


def test_health_is_public(tmp_path):
    with make_client(tmp_path) as client:
        response = client.get("/healthz")
        assert response.status_code == 200
        assert response.json()["status"] == "ok"



def test_pairing_rejects_non_six_digit_numeric_code(tmp_path):
    with make_client(tmp_path) as client:
        response = client.post(
            "/api/v1/mobile/pair",
            json={"code": "ABC123", "device_name": "test-device"},
        )
        assert response.status_code == 422

def test_pairing_code_is_single_use(tmp_path):
    with make_client(tmp_path) as client:
        token = pair(client)
        assert token
        second = client.post(
            "/api/v1/mobile/pair",
            json={"code": "482913", "device_name": "second-device"},
        )
        assert second.status_code == 401


def test_models_endpoint_requires_bearer_and_returns_only_active_model(tmp_path):
    with make_client(
        tmp_path,
        deepseek_api_key="server-secret",
        deepseek_model="deepseek-flash",
    ) as client:
        denied = client.get("/api/v1/models")
        assert denied.status_code == 401

        token = pair(client)
        response = client.get(
            "/api/v1/models",
            headers={"Authorization": f"Bearer {token}"},
        )

        assert response.status_code == 200
        assert response.json() == {
            "items": [
                {
                    "id": "deepseek-flash",
                    "name": "DeepSeek Flash",
                    "provider": "DeepSeek",
                    "selected": True,
                    "context_window_tokens": 1_000_000,
                }
            ],
            "selection_supported": False,
        }
        assert "server-secret" not in response.text


def test_chat_date_time_uses_device_clock_without_provider_key(tmp_path):
    from datetime import datetime, timezone
    import app.local_tools as local_tools

    fixed_now = datetime(2026, 12, 20, 14, 43, 0, tzinfo=timezone.utc)
    with make_client(tmp_path, deepseek_api_key="") as client:
        token = pair(client)
        headers = {"Authorization": f"Bearer {token}"}
        conversation = client.post(
            "/api/v1/conversations",
            headers=headers,
            json={"title": "普通聊天日期工具"},
        ).json()
        original_datetime = local_tools.datetime

        class FixedDateTime:
            @staticmethod
            def now():
                return fixed_now

        local_tools.datetime = FixedDateTime
        try:
            response = client.post(
                f"/api/v1/conversations/{conversation['id']}/chat/stream",
                headers=headers,
                json={"content": "今天几号？"},
            )
        finally:
            local_tools.datetime = original_datetime

        assert response.status_code == 200
        events = [
            json.loads(line[6:])
            for line in response.text.splitlines()
            if line.startswith("data:")
        ]
        answer = "".join(
            event.get("content", "")
            for event in events
            if event.get("type") == "delta"
        )
        assert any(event.get("kind") == "date_time" for event in events)
        assert "2026 年 12 月 20 日" in answer
        assert "星期日" in answer
        history = client.get(
            f"/api/v1/conversations/{conversation['id']}/messages",
            headers=headers,
        ).json()["items"]
        assert history[-1]["content"] == answer


def test_agent_date_time_uses_device_clock_without_provider_key(tmp_path):
    from datetime import datetime, timezone
    import app.local_tools as local_tools

    fixed_now = datetime(2026, 12, 20, 14, 43, 0, tzinfo=timezone.utc)

    with make_client(tmp_path, deepseek_api_key="") as client:
        token = pair(client)
        headers = {"Authorization": f"Bearer {token}"}
        conversation = client.post(
            "/api/v1/conversations",
            headers=headers,
            json={"title": "本地日期工具"},
        ).json()

        original_datetime = local_tools.datetime
        class FixedDateTime:
            @staticmethod
            def now():
                return fixed_now
        local_tools.datetime = FixedDateTime
        try:
            response = client.post(
                f"/api/v1/conversations/{conversation['id']}/agent/stream",
                headers=headers,
                json={"content": "今天几号？"},
            )
        finally:
            local_tools.datetime = original_datetime

        assert response.status_code == 200
        events = [
            json.loads(line[6:])
            for line in response.text.splitlines()
            if line.startswith("data:")
        ]
        assert any(event.get("kind") == "date_time" for event in events)
        answer = "".join(
            event.get("content", "")
            for event in events
            if event.get("type") == "delta"
        )
        assert "2026 年 12 月 20 日" in answer
        assert "星期日" in answer
        history = client.get(
            f"/api/v1/conversations/{conversation['id']}/messages",
            headers=headers,
        ).json()["items"]
        assert history[-1]["content"] == answer


def test_models_endpoint_returns_custom_server_model_name(tmp_path):
    with make_client(tmp_path, deepseek_model="deepseek-custom") as client:
        token = pair(client)
        response = client.get(
            "/api/v1/models",
            headers={"Authorization": f"Bearer {token}"},
        )
        assert response.status_code == 200
        assert response.json()["items"][0]["id"] == "deepseek-custom"
        assert response.json()["items"][0]["name"] == "deepseek-custom"


def test_conversations_require_pairing_and_persist(tmp_path):
    with make_client(tmp_path) as client:
        denied = client.get("/api/v1/conversations")
        assert denied.status_code == 401

        token = pair(client)
        headers = {"Authorization": f"Bearer {token}"}
        created = client.post(
            "/api/v1/conversations",
            headers=headers,
            json={"title": "第一条测试会话"},
        )
        assert created.status_code == 201
        conversation_id = created.json()["id"]

        listed = client.get("/api/v1/conversations", headers=headers)
        assert listed.status_code == 200
        assert listed.json()["items"][0]["id"] == conversation_id

        messages = client.get(
            f"/api/v1/conversations/{conversation_id}/messages",
            headers=headers,
        )
        assert messages.status_code == 200
        assert messages.json()["items"] == []


def test_message_search_requires_pairing_and_is_user_scoped(tmp_path):
    with make_client(tmp_path) as client:
        denied = client.get("/api/v1/search/messages", params={"q": "关键词"})
        assert denied.status_code == 401

        token = pair(client)
        headers = {"Authorization": f"Bearer {token}"}
        store = client.app.state.store
        own = store.create_conversation("user-id-placeholder", "占位")
        # Use the paired device's owner id rather than relying on a fixed test UUID.
        owner = store.find_device_by_token_hash(
            __import__("hashlib").sha256(token.encode("utf-8")).hexdigest()
        )
        assert owner is not None
        store.delete_conversation(owner["user_id"], own["id"])

        conversation = store.create_conversation(owner["user_id"], "全文搜索测试")
        store.create_user_message(
            owner["user_id"], conversation["id"], "我需要查找这段关键内容。"
        )
        store.create_assistant_message(
            owner["user_id"], conversation["id"], "这是另外一条回答，包含关键内容。"
        )

        store.create_device("foreign-user", "foreign-device", "foreign-digest", "other")
        foreign = store.create_conversation("foreign-user", "不应泄露")
        store.create_user_message(
            "foreign-user", foreign["id"], "关键内容属于另一个用户"
        )

        response = client.get(
            "/api/v1/search/messages",
            headers=headers,
            params={"q": "关键内容"},
        )
        assert response.status_code == 200
        payload = response.json()
        assert payload["query"] == "关键内容"
        assert len(payload["items"]) == 2
        assert all(item["conversation_id"] == conversation["id"] for item in payload["items"])
        assert all("关键内容" in item["snippet"] for item in payload["items"])
        assert all("reasoning_content" not in item for item in payload["items"])

        too_short = client.get(
            "/api/v1/search/messages",
            headers=headers,
            params={"q": "a"},
        )
        assert too_short.status_code == 422


def test_device_cannot_read_unknown_conversation(tmp_path):
    with make_client(tmp_path) as client:
        token = pair(client)
        headers = {"Authorization": f"Bearer {token}"}
        response = client.get(
            "/api/v1/conversations/not-a-real-id/messages",
            headers=headers,
        )
        assert response.status_code == 404


def test_history_survives_restart_and_is_user_scoped(tmp_path):
    first_app = create_app(data_dir=tmp_path, pairing_code="111222")
    with TestClient(first_app) as first:
        first_token = pair(first, "111222")
        first_headers = {"Authorization": f"Bearer {first_token}"}
        created = first.post(
            "/api/v1/conversations",
            headers=first_headers,
            json={"title": "跨重启保留"},
        )
        conversation_id = created.json()["id"]

    second_app = create_app(data_dir=tmp_path, pairing_code="333444")
    with TestClient(second_app) as second:
        restored = second.get(
            "/api/v1/conversations",
            headers={"Authorization": f"Bearer {first_token}"},
        )
        assert restored.status_code == 200
        assert restored.json()["items"][0]["id"] == conversation_id

        other_token = pair(second, "333444")
        isolated = second.get(
            "/api/v1/conversations",
            headers={"Authorization": f"Bearer {other_token}"},
        )
        assert isolated.status_code == 200
        assert isolated.json()["items"] == []


def test_pairing_locks_after_repeated_wrong_codes(tmp_path):
    with make_client(tmp_path) as client:
        for _ in range(8):
            denied = client.post(
                "/api/v1/mobile/pair",
                json={"code": "000000", "device_name": "test-device"},
            )
            assert denied.status_code == 401

        correct_but_locked = client.post(
            "/api/v1/mobile/pair",
            json={"code": "482913", "device_name": "test-device"},
        )
        assert correct_but_locked.status_code == 401


def test_user_message_can_be_created_and_read_back(tmp_path):
    with make_client(tmp_path) as client:
        token = pair(client)
        headers = {"Authorization": f"Bearer {token}"}
        conversation = client.post(
            "/api/v1/conversations",
            headers=headers,
            json={"title": "消息写入测试"},
        ).json()

        created = client.post(
            f"/api/v1/conversations/{conversation['id']}/messages",
            headers=headers,
            json={"content": "这是一条用户消息"},
        )
        assert created.status_code == 201
        message = created.json()
        assert message["role"] == "user"
        assert message["content"] == "这是一条用户消息"
        assert message["id"]
        assert message["created_at"]

        history = client.get(
            f"/api/v1/conversations/{conversation['id']}/messages",
            headers=headers,
        )
        assert history.status_code == 200
        assert history.json()["items"] == [message]

        updated_conversation = client.get(
            "/api/v1/conversations",
            headers=headers,
        ).json()["items"][0]
        assert updated_conversation["updated_at"] >= conversation["updated_at"]


def test_create_message_requires_device_token(tmp_path):
    with make_client(tmp_path) as client:
        response = client.post(
            "/api/v1/conversations/not-real/messages",
            json={"content": "unauthorized"},
        )
        assert response.status_code == 401


def test_create_message_hides_foreign_conversation(tmp_path):
    with make_client(tmp_path) as owner_client, TestClient(
        create_app(data_dir=tmp_path / "other", pairing_code="135790")
    ) as other_client:
        owner_token = pair(owner_client)
        owner_headers = {"Authorization": f"Bearer {owner_token}"}
        conversation = owner_client.post(
            "/api/v1/conversations",
            headers=owner_headers,
            json={"title": "私有会话"},
        ).json()

        other_token = pair(other_client, "135790")
        other_headers = {"Authorization": f"Bearer {other_token}"}
        response = other_client.post(
            f"/api/v1/conversations/{conversation['id']}/messages",
            headers=other_headers,
            json={"content": "不应写入"},
        )
        assert response.status_code == 404


def test_create_message_rejects_blank_text_and_client_role(tmp_path):
    with make_client(tmp_path) as client:
        token = pair(client)
        headers = {"Authorization": f"Bearer {token}"}
        conversation = client.post(
            "/api/v1/conversations",
            headers=headers,
            json={"title": "输入校验"},
        ).json()
        url = f"/api/v1/conversations/{conversation['id']}/messages"

        blank = client.post(url, headers=headers, json={"content": "   \n"})
        assert blank.status_code == 422

        forged_role = client.post(
            url,
            headers=headers,
            json={"content": "我不能伪装角色", "role": "assistant"},
        )
        assert forged_role.status_code == 422


def test_create_message_rejects_utf8_payload_over_32_kib(tmp_path):
    with make_client(tmp_path) as client:
        token = pair(client)
        headers = {"Authorization": f"Bearer {token}"}
        conversation = client.post(
            "/api/v1/conversations",
            headers=headers,
            json={"title": "长度限制"},
        ).json()
        oversized = "界" * 10923  # 32,769 UTF-8 bytes
        response = client.post(
            f"/api/v1/conversations/{conversation['id']}/messages",
            headers=headers,
            json={"content": oversized},
        )
        assert response.status_code == 413


def test_stream_chat_persists_user_and_assistant_messages(tmp_path):
    provider_requests = []

    def provider(request):
        provider_requests.append(request)
        return httpx.Response(
            200,
            headers={"content-type": "text/event-stream"},
            content=(
                'data: {"choices":[{"delta":{"reasoning_content":"先分析一下。"}}]}\n\n'
                'data: {"choices":[{"delta":{"content":"你好"}}]}\n\n'
                'data: {"choices":[{"delta":{"content":"，世界！"}}]}\n\n'
                'data: {"choices":[],"usage":{"prompt_tokens":12,"completion_tokens":3,"total_tokens":15,"prompt_tokens_details":{"cached_tokens":4},"completion_tokens_details":{"reasoning_tokens":1}}}\n\n'
                'data: [DONE]\n\n'
            ).encode("utf-8"),
        )

    transport = httpx.MockTransport(provider)
    with make_client(
        tmp_path,
        deepseek_api_key="mock-deepseek-secret",
        deepseek_transport=transport,
    ) as client:
        token = pair(client)
        headers = {"Authorization": f"Bearer {token}"}
        conversation = client.post(
            "/api/v1/conversations",
            headers=headers,
            json={"title": "AI 对话"},
        ).json()

        response = client.post(
            f"/api/v1/conversations/{conversation['id']}/chat/stream",
            headers=headers,
            json={"content": "你好"},
        )

        assert response.status_code == 200
        assert response.headers["content-type"].startswith("text/event-stream")
        assert '"type":"user_message"' in response.text
        assert '"type":"reasoning_delta","content":"先分析一下。"' in response.text
        assert '"type":"delta","content":"你好"' in response.text
        assert '"type":"delta","content":"，世界！"' in response.text
        assert '"type":"completed"' in response.text

        history = client.get(
            f"/api/v1/conversations/{conversation['id']}/messages",
            headers=headers,
        ).json()["items"]
        assert [item["role"] for item in history] == ["user", "assistant"]
        assert history[0]["content"] == "你好"
        assert history[1]["content"] == "你好，世界！"
        assert history[1]["reasoning_content"] == "先分析一下。"
        assert history[1]["usage"] == {
            "input_tokens": 12,
            "output_tokens": 3,
            "total_tokens": 15,
            "cached_input_tokens": 4,
            "thinking_tokens": 1,
            "search_requests": 0,
            "fetch_requests": 0,
        }
        assert b"mock-deepseek-secret" not in (tmp_path / "zhixingai.sqlite3").read_bytes()

    request = provider_requests[0]
    assert request.url.path == "/chat/completions"
    assert request.headers["authorization"] == "Bearer mock-deepseek-secret"
    payload = json.loads(request.content.decode('utf-8'))
    assert payload["model"] == "deepseek-flash"
    assert payload["stream"] is True
    assert payload["thinking"] == {"type": "enabled"}
    assert payload["messages"][-1] == {"role": "user", "content": "你好"}


def test_stream_chat_can_disable_thinking_per_request(tmp_path):
    requests = []

    def provider(request):
        requests.append(request)
        return httpx.Response(
            200,
            headers={"content-type": "text/event-stream"},
            content=b'data: [DONE]\n\n',
        )

    with make_client(
        tmp_path,
        deepseek_api_key="test-key",
        deepseek_transport=httpx.MockTransport(provider),
    ) as client:
        token = pair(client)
        headers = {"Authorization": f"Bearer {token}"}
        conversation = client.post(
            "/api/v1/conversations",
            headers=headers,
            json={"title": "关闭深度思考"},
        ).json()
        response = client.post(
            f"/api/v1/conversations/{conversation['id']}/chat/stream",
            headers=headers,
            json={"content": "只需简短回答", "thinking": False},
        )

        assert response.status_code == 200
        payload = json.loads(requests[0].content.decode("utf-8"))
        assert payload["thinking"] == {"type": "disabled"}


def test_stream_chat_requires_server_side_api_key_and_does_not_save_message(tmp_path):
    with make_client(tmp_path) as client:
        token = pair(client)
        headers = {"Authorization": f"Bearer {token}"}
        conversation = client.post(
            "/api/v1/conversations",
            headers=headers,
            json={"title": "未配置模型"},
        ).json()

        response = client.post(
            f"/api/v1/conversations/{conversation['id']}/chat/stream",
            headers=headers,
            json={"content": "你好"},
        )

        assert response.status_code == 503
        assert "API Key" in response.json()["detail"]
        history = client.get(
            f"/api/v1/conversations/{conversation['id']}/messages",
            headers=headers,
        ).json()["items"]
        assert history == []

        # A different device must not learn whether a foreign conversation exists,
        # even when the service has no configured provider key.
        other_app = create_app(data_dir=tmp_path / "other", pairing_code="975310")
        with TestClient(other_app) as other_client:
            other_token = pair(other_client, "975310")
            foreign = other_client.post(
                f"/api/v1/conversations/{conversation['id']}/chat/stream",
                headers={"Authorization": f"Bearer {other_token}"},
                json={"content": "不能访问"},
            )
            assert foreign.status_code == 404


def test_stream_chat_does_not_leak_provider_error_body_or_secret(tmp_path):
    secret = "mock-deepseek-secret"

    def provider(_request):
        return httpx.Response(
            401,
            json={"error": {"message": f"bad credential {secret}"}},
        )

    with make_client(
        tmp_path,
        deepseek_api_key=secret,
        deepseek_transport=httpx.MockTransport(provider),
    ) as client:
        token = pair(client)
        headers = {"Authorization": f"Bearer {token}"}
        conversation = client.post(
            "/api/v1/conversations",
            headers=headers,
            json={"title": "上游鉴权失败"},
        ).json()

        response = client.post(
            f"/api/v1/conversations/{conversation['id']}/chat/stream",
            headers=headers,
            json={"content": "你好"},
        )

        assert response.status_code == 502
        assert secret not in response.text
        assert "API Key 无效" in response.text
        history = client.get(
            f"/api/v1/conversations/{conversation['id']}/messages",
            headers=headers,
        ).json()["items"]
        assert history == []


def test_stream_chat_requires_bearer_and_rejects_extra_fields(tmp_path):
    transport = httpx.MockTransport(
        lambda _request: httpx.Response(200, content=b"data: [DONE]\n\n")
    )
    with make_client(
        tmp_path,
        deepseek_api_key="test-key",
        deepseek_transport=transport,
    ) as client:
        token = pair(client)
        headers = {"Authorization": f"Bearer {token}"}
        conversation = client.post(
            "/api/v1/conversations",
            headers=headers,
            json={"title": "请求校验"},
        ).json()
        url = f"/api/v1/conversations/{conversation['id']}/chat/stream"

        unauthorized = client.post(url, json={"content": "你好"})
        assert unauthorized.status_code == 401

        forged = client.post(
            url,
            headers=headers,
            json={"content": "你好", "model": "evil-model"},
        )
        assert forged.status_code == 422


def test_stream_chat_hides_foreign_conversation(tmp_path):
    provider_called = False

    def provider(_request):
        nonlocal provider_called
        provider_called = True
        return httpx.Response(200, content=b"data: [DONE]\n\n")

    with make_client(
        tmp_path,
        deepseek_api_key="owner-key",
        deepseek_transport=httpx.MockTransport(provider),
    ) as owner_client, TestClient(
        create_app(
            data_dir=tmp_path / "other",
            pairing_code="135790",
            deepseek_api_key="other-key",
            deepseek_transport=httpx.MockTransport(provider),
        )
    ) as other_client:
        owner_token = pair(owner_client)
        owner_headers = {"Authorization": f"Bearer {owner_token}"}
        conversation = owner_client.post(
            "/api/v1/conversations",
            headers=owner_headers,
            json={"title": "私有会话"},
        ).json()

        other_token = pair(other_client, "135790")
        response = other_client.post(
            f"/api/v1/conversations/{conversation['id']}/chat/stream",
            headers={"Authorization": f"Bearer {other_token}"},
            json={"content": "不得访问"},
        )
        assert response.status_code == 404
        assert provider_called is False


def test_stream_chat_rejects_blank_and_oversized_content_without_provider_call(tmp_path):
    provider_called = False

    def provider(_request):
        nonlocal provider_called
        provider_called = True
        return httpx.Response(200, content=b"data: [DONE]\n\n")

    with make_client(
        tmp_path,
        deepseek_api_key="test-key",
        deepseek_transport=httpx.MockTransport(provider),
    ) as client:
        token = pair(client)
        headers = {"Authorization": f"Bearer {token}"}
        conversation = client.post(
            "/api/v1/conversations",
            headers=headers,
            json={"title": "边界校验"},
        ).json()
        url = f"/api/v1/conversations/{conversation['id']}/chat/stream"

        blank = client.post(url, headers=headers, json={"content": "   "})
        assert blank.status_code == 422

        oversized = client.post(
            url,
            headers=headers,
            json={"content": "界" * 10923},
        )
        assert oversized.status_code == 413
        assert provider_called is False


def test_stream_chat_persists_partial_reply_when_upstream_ends_early(tmp_path):
    def provider(_request):
        return httpx.Response(
            200,
            headers={"content-type": "text/event-stream"},
            content=(
                'data: {"choices":[{"delta":{"reasoning_content":"中断前思考"}}]}\n\n'
                'data: {"choices":[{"delta":{"content":"部分回答"}}]}\n\n'
            ).encode("utf-8"),
        )

    with make_client(
        tmp_path,
        deepseek_api_key="test-key",
        deepseek_transport=httpx.MockTransport(provider),
    ) as client:
        token = pair(client)
        headers = {"Authorization": f"Bearer {token}"}
        conversation = client.post(
            "/api/v1/conversations",
            headers=headers,
            json={"title": "中断恢复"},
        ).json()
        response = client.post(
            f"/api/v1/conversations/{conversation['id']}/chat/stream",
            headers=headers,
            json={"content": "请开始回答"},
        )

        assert response.status_code == 200
        assert "流式连接意外结束" in response.text
        history = client.get(
            f"/api/v1/conversations/{conversation['id']}/messages",
            headers=headers,
        ).json()["items"]
        assert [item["role"] for item in history] == ["user", "assistant"]
        assert history[-1]["content"] == "部分回答"
        assert history[-1]["reasoning_content"] == "中断前思考"



def test_agent_stream_uses_read_only_web_tools_and_persists_citations(tmp_path):
    provider_requests = []
    secret = "mock-agent-secret"
    source_url = "https://example.com/reference"

    def provider(request):
        provider_requests.append(request)
        stream = (
            'event: content_block_start\n'
            'data: {"type":"content_block_start","index":0,"content_block":{"type":"server_tool_use","id":"tool-1","name":"deepseek_web_search","input":{"action":"search","queries":["测试主题"]}}}\n\n'
            'event: content_block_start\n'
            'data: {"type":"content_block_start","index":1,"content_block":{"type":"web_search_tool_result","content":[{"url":"https://example.com/result"}]}}\n\n'
            'event: content_block_delta\n'
            'data: {"type":"content_block_delta","index":2,"delta":{"type":"text_delta","text":"已检索并整理。"}}\n\n'
            'event: content_block_delta\n'
            'data: {"type":"content_block_delta","index":2,"delta":{"type":"citations_delta","citation":{"type":"web_search_result_location","url":"'
            + source_url
            + '","title":"参考来源"}}}\n\n'
            'event: message_stop\n'
            'data: {"type":"message_stop"}\n\n'
        )
        return httpx.Response(
            200,
            headers={"content-type": "text/event-stream"},
            content=stream.encode("utf-8"),
        )

    with make_client(
        tmp_path,
        deepseek_api_key=secret,
        deepseek_transport=httpx.MockTransport(provider),
    ) as client:
        token = pair(client)
        headers = {"Authorization": f"Bearer {token}"}
        conversation = client.post(
            "/api/v1/conversations",
            headers=headers,
            json={"title": "Agent 联网检索"},
        ).json()

        response = client.post(
            f"/api/v1/conversations/{conversation['id']}/agent/stream",
            headers=headers,
            json={"content": "请查询测试主题并给出来源"},
        )

        assert response.status_code == 200
        assert response.headers["content-type"].startswith("text/event-stream")
        assert '"type":"user_message"' in response.text
        assert "正在联网搜索：测试主题" in response.text
        assert "已获取 1 条搜索结果" in response.text
        assert '"type":"delta","content":"已检索并整理。"' in response.text
        assert '"type":"completed"' in response.text
        assert source_url in response.text

        history = client.get(
            f"/api/v1/conversations/{conversation['id']}/messages",
            headers=headers,
        ).json()["items"]
        assert [item["role"] for item in history] == ["user", "assistant"]
        assert "已检索并整理。" in history[-1]["content"]
        assert f"[参考来源](<{source_url}>)" in history[-1]["content"]
        assert secret.encode("utf-8") not in (
            tmp_path / "zhixingai.sqlite3"
        ).read_bytes()

    request = provider_requests[0]
    assert request.url.path == "/anthropic/v1/messages"
    assert request.headers["x-api-key"] == secret
    assert request.headers["anthropic-version"] == "2023-06-01"
    payload = json.loads(request.content.decode("utf-8"))
    assert payload["model"] == "deepseek-flash"
    assert payload["stream"] is True
    assert payload["thinking"] == {"type": "disabled"}
    assert payload["max_tokens"] == 4096
    assert payload["safety_check"] == {"level": "high"}
    assert len(payload["tools"]) == 2
    assert {tool["type"] for tool in payload["tools"]} == {
        "deepseek_web_search",
        "deepseek_read_url",
    }
    assert payload["messages"][-1] == {
        "role": "user",
        "content": "请查询测试主题并给出来源",
    }


def test_agent_stream_requires_auth_key_and_owned_conversation(tmp_path):
    with make_client(tmp_path) as client:
        conversation_token = pair(client)
        headers = {"Authorization": f"Bearer {conversation_token}"}
        conversation = client.post(
            "/api/v1/conversations",
            headers=headers,
            json={"title": "Agent 请求校验"},
        ).json()
        url = f"/api/v1/conversations/{conversation['id']}/agent/stream"

        unauthenticated = client.post(url, json={"content": "你好"})
        assert unauthenticated.status_code == 401

        oversized = client.post(
            url,
            headers=headers,
            json={"content": "界" * 10923},
        )
        assert oversized.status_code == 413

        no_key = client.post(
            url,
            headers=headers,
            json={"content": "尝试联网"},
        )
        assert no_key.status_code == 503
        history = client.get(
            f"/api/v1/conversations/{conversation['id']}/messages",
            headers=headers,
        ).json()["items"]
        assert history == []

    other_app = create_app(
        data_dir=tmp_path / "foreign",
        pairing_code="864209",
        deepseek_api_key="another-key",
        deepseek_transport=httpx.MockTransport(
            lambda _request: httpx.Response(200, content=b"")
        ),
    )
    with TestClient(other_app) as other_client:
        other_token = pair(other_client, "864209")
        foreign = other_client.post(
            url,
            headers={"Authorization": f"Bearer {other_token}"},
            json={"content": "不能读取别人的会话"},
        )
        assert foreign.status_code == 404


def test_agent_stream_sanitizes_provider_errors_and_saves_partial_reply(tmp_path):
    secret = "private-agent-key"

    def provider(_request):
        stream = (
            'event: content_block_delta\n'
            'data: {"type":"content_block_delta","delta":{"type":"text_delta","text":"部分回答"}}\n\n'
            'event: error\n'
            'data: {"type":"error","error":{"message":"'
            + secret
            + '"}}\n\n'
        )
        return httpx.Response(
            200,
            headers={"content-type": "text/event-stream"},
            content=stream.encode("utf-8"),
        )

    with make_client(
        tmp_path,
        deepseek_api_key=secret,
        deepseek_transport=httpx.MockTransport(provider),
    ) as client:
        token = pair(client)
        headers = {"Authorization": f"Bearer {token}"}
        conversation = client.post(
            "/api/v1/conversations",
            headers=headers,
            json={"title": "Agent 失败安全"},
        ).json()
        response = client.post(
            f"/api/v1/conversations/{conversation['id']}/agent/stream",
            headers=headers,
            json={"content": "请检索"},
        )

        assert response.status_code == 200
        assert secret not in response.text
        assert "Agent 执行失败" in response.text
        history = client.get(
            f"/api/v1/conversations/{conversation['id']}/messages",
            headers=headers,
        ).json()["items"]
        assert [item["role"] for item in history] == ["user", "assistant"]
        assert history[-1]["content"] == "部分回答"



def test_server_overview_is_loopback_only_and_contains_aggregate_stats(tmp_path):
    with make_client(tmp_path, deepseek_api_key="server-secret") as client:
        token = pair(client)
        headers = {"Authorization": f"Bearer {token}"}
        conversation = client.post(
            "/api/v1/conversations",
            headers=headers,
            json={"title": "统计测试"},
        ).json()
        client.post(
            f"/api/v1/conversations/{conversation['id']}/messages",
            headers=headers,
            json={"content": "private message content"},
        )
        store = client.app.state.store
        # Create an assistant reply using the paired device owner from SQLite.
        owner = store.connect()
        try:
            user_id = owner.execute("SELECT user_id FROM conversations WHERE id = ?", (conversation["id"],)).fetchone()["user_id"]
        finally:
            owner.close()
        store.create_assistant_message(
            user_id,
            conversation["id"],
            "private assistant content",
            usage={
                "input_tokens": 32,
                "output_tokens": 8,
                "total_tokens": 40,
                "cached_input_tokens": 4,
                "thinking_tokens": 2,
                "search_requests": 0,
                "fetch_requests": 0,
            },
        )

        response = client.get("/api/v1/server/overview")
        assert response.status_code == 200
        data = response.json()
        assert data["active_devices"] == 1
        assert data["conversations"] == 1
        assert data["messages"] == 2
        assert data["assistant_replies"] == 1
        assert data["usage"]["total_tokens"] == 40
        assert data["provider"]["name"] == "DeepSeek"
        assert data["provider"]["model"] == "deepseek-flash"
        assert data["provider"]["api_key_configured"] is True
        assert "server-secret" not in data["provider"]
        assert "private message content" not in response.text
        assert "server-secret" not in response.text


def test_server_prompt_settings_are_saved_and_used_only_as_additional_rules(tmp_path):
    from app.deepseek import build_chat_messages

    with make_client(tmp_path) as client:
        initial = client.get("/api/v1/server/prompts")
        assert initial.status_code == 200
        assert initial.json() == {
            "chat_additional_prompt": "",
            "agent_additional_prompt": "",
        }

        saved = client.put(
            "/api/v1/server/prompts",
            json={
                "chat_additional_prompt": "先给出结论",
                "agent_additional_prompt": "优先使用中文",
            },
        )
        assert saved.status_code == 200
        assert saved.json()["chat_additional_prompt"] == "先给出结论"
        assert saved.json()["agent_additional_prompt"] == "优先使用中文"

        restored = client.get("/api/v1/server/prompts").json()
        assert restored == saved.json()
        # The editable text augments, but does not replace, the immutable baseline.
        system_text = "你是知行 AI，一个通用 AI 助手。\n用户补充规则：" + restored["chat_additional_prompt"]
        built = build_chat_messages([], "你好", system_text)
        assert "你是知行 AI" in built[0]["content"]
        assert "先给出结论" in built[0]["content"]


def test_admin_endpoints_reject_non_loopback_clients(tmp_path):
    app = create_app(data_dir=tmp_path, pairing_code="482913")
    remote = TestClient(app, base_url="http://127.0.0.1", client=("192.0.2.10", 43123))
    assert remote.get("/api/v1/server/overview").status_code == 403
    assert remote.get("/api/v1/server/prompts").status_code == 403
    assert remote.put(
        "/api/v1/server/prompts",
        json={"chat_additional_prompt": "unsafe", "agent_additional_prompt": ""},
    ).status_code == 403


def test_local_search_query_requires_explicit_local_search_wording():
    from app.local_search import resolve_local_search_query

    assert resolve_local_search_query("请用本地搜索 Rust Android") == "Rust Android"
    assert resolve_local_search_query("本地搜索：SearchMob API") == "SearchMob API"
    assert resolve_local_search_query("SearchMob search: Android Rust") == "Android Rust"
    # Generic web-search wording must stay on the normal Agent route.
    assert resolve_local_search_query("帮我查一下明天天气") is None
    assert resolve_local_search_query("搜一下 Android Rust") is None
    assert resolve_local_search_query("联网搜索最新 AI 新闻") is None
    assert resolve_local_search_query("今天几号？") is None
    assert resolve_local_search_query("帮我解释一下二次函数") is None


def test_searchmob_result_normalization_rejects_unsafe_urls():
    from app.local_search import normalize_search_results

    results = normalize_search_results({
        "results": [
            {"title": "Safe", "url": "https://example.com/a", "snippet": "ok"},
            {"title": "Private", "url": "https://user:pass@example.com/"},
            {"title": "Local", "url": "file:///etc/passwd"},
            {"title": "Duplicate", "url": "https://example.com/a"},
        ]
    })
    assert len(results) == 1
    assert results[0]["title"] == "Safe"
    assert results[0]["url"] == "https://example.com/a"


def test_searchmob_health_is_loopback_and_reports_running(tmp_path):
    async def handler(request):
        assert request.url.host == "127.0.0.1"
        assert request.url.port == 8787
        if request.url.path == "/healthz":
            return httpx.Response(200, text="ok")
        return httpx.Response(404)

    transport = httpx.MockTransport(handler)
    with make_client(tmp_path, searchmob_transport=transport) as client:
        response = client.get("/api/v1/server/tools/status")
        assert response.status_code == 200
        payload = response.json()
        assert payload["searchmob"]["available"] is True
        assert payload["searchmob"]["endpoint"] == "http://127.0.0.1:8787"
        assert payload["date_time"]["available"] is True
        assert payload["cloud_search"]["execution"] == "deepseek_managed"


def test_agent_local_search_uses_searchmob_without_provider_key_or_cloud_fallback(tmp_path):
    async def handler(request):
        assert request.url.host == "127.0.0.1"
        if request.url.path == "/api/search":
            assert request.url.params["q"] == "Android Rust"
            return httpx.Response(
                200,
                json={
                    "query": "Android Rust",
                    "results": [
                        {
                            "title": "Rust on Android",
                            "url": "https://example.org/rust-android",
                            "snippet": "Native Android target details.",
                            "engine": "Mojeek",
                        }
                    ],
                },
            )
        if request.url.path == "/healthz":
            return httpx.Response(200, text="ok")
        return httpx.Response(404)

    with make_client(
        tmp_path,
        deepseek_api_key="",
        searchmob_transport=httpx.MockTransport(handler),
    ) as client:
        token = pair(client)
        headers = {"Authorization": f"Bearer {token}"}
        conversation = client.post(
            "/api/v1/conversations",
            headers=headers,
            json={"title": "本地 SearchMob 测试"},
        ).json()
        response = client.post(
            f"/api/v1/conversations/{conversation['id']}/agent/stream",
            headers=headers,
            json={"content": "请用本地搜索 Android Rust"},
        )
        assert response.status_code == 200
        events = [
            json.loads(line[6:])
            for line in response.text.splitlines()
            if line.startswith("data:")
        ]
        assert any(event.get("kind") == "local_search" for event in events)
        answer = "".join(
            event.get("content", "")
            for event in events
            if event.get("type") == "delta"
        )
        assert "Rust on Android" in answer
        assert "https://example.org/rust-android" in answer
        assert "未调用 DeepSeek 云端搜索" in answer
        history = client.get(
            f"/api/v1/conversations/{conversation['id']}/messages",
            headers=headers,
        ).json()["items"]
        assert history[-1]["content"] == answer


def test_agent_local_search_does_not_fallback_when_searchmob_is_unavailable(tmp_path):
    async def handler(request):
        raise httpx.ConnectError("SearchMob is not running")

    with make_client(
        tmp_path,
        deepseek_api_key="server-secret",
        searchmob_transport=httpx.MockTransport(handler),
    ) as client:
        token = pair(client)
        headers = {"Authorization": f"Bearer {token}"}
        conversation = client.post(
            "/api/v1/conversations",
            headers=headers,
            json={"title": "本地搜索不可用测试"},
        ).json()
        response = client.post(
            f"/api/v1/conversations/{conversation['id']}/agent/stream",
            headers=headers,
            json={"content": "本地搜索 OpenAI API"},
        )
        assert response.status_code == 200
        events = [
            json.loads(line[6:])
            for line in response.text.splitlines()
            if line.startswith("data:")
        ]
        failure = next(event for event in events if event.get("type") == "error")
        assert "不会回退到 DeepSeek 云端搜索" in failure["detail"]


def test_tools_status_rejects_non_loopback_clients(tmp_path):
    app = create_app(data_dir=tmp_path, pairing_code="482913")
    remote = TestClient(app, base_url="http://127.0.0.1", client=("192.0.2.10", 43123))
    assert remote.get("/api/v1/server/tools/status").status_code == 403

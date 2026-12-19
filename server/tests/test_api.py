from fastapi.testclient import TestClient

from app.main import create_app


def make_client(tmp_path):
    app = create_app(data_dir=tmp_path, pairing_code="482913")
    return TestClient(app)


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

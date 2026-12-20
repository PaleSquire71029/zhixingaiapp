from app.agent import (
    AGENT_TOOLS,
    append_citations,
    build_agent_messages,
    normalize_citation,
    parse_agent_provider_event,
)


def test_agent_messages_are_bounded_and_roles_come_from_server_history():
    history = [
        {"role": "system", "content": "ignored"},
        *[
            {"role": "user", "content": f"message-{index}"}
            for index in range(45)
        ],
        {"role": "tool", "content": "ignored"},
    ]
    messages = build_agent_messages(history, "latest")
    assert len(messages) == 40
    assert messages[0] == {"role": "user", "content": "message-6"}
    assert messages[-1] == {"role": "user", "content": "latest"}


def test_agent_tools_are_read_only_deepseek_hosted_tools():
    assert {tool["type"] for tool in AGENT_TOOLS} == {
        "deepseek_web_search",
        "deepseek_read_url",
    }


def test_citations_reject_non_http_urls_and_deduplicate():
    assert normalize_citation({"url": "file:///etc/passwd"}) is None
    assert normalize_citation({"url": "https://user:pass@example.com"}) is None
    assert normalize_citation({"url": "https://example.com/a b"}) is None
    hostile = normalize_citation({
        "url": "https://example.com/safe",
        "title": "title]\n<img src=x onerror=alert(1)>",
    })
    assert hostile is not None
    assert "\\]" in hostile["title"]
    assert "\n" not in hostile["title"]
    assert "&lt;img" in hostile["title"]
    assert "<img" not in hostile["title"]
    citations = [
        {"url": "https://example.com/a", "title": "来源 A"},
        {"url": "https://example.com/a", "title": "重复"},
        {"url": "javascript:alert(1)", "title": "不安全"},
    ]
    answer = append_citations("结论", citations)
    assert answer.count("https://example.com/a") == 1
    assert "javascript:" not in answer


def test_provider_events_are_converted_to_progress_and_text():
    stage = parse_agent_provider_event(
        "content_block_start",
        {
            "type": "content_block_start",
            "content_block": {
                "type": "server_tool_use",
                "name": "deepseek_web_search",
                "input": {"action": "search", "queries": ["最新消息"]},
            },
        },
    )
    delta = parse_agent_provider_event(
        "content_block_delta",
        {
            "type": "content_block_delta",
            "delta": {"type": "text_delta", "text": "已整理"},
        },
    )
    citation = parse_agent_provider_event(
        "content_block_delta",
        {
            "type": "content_block_delta",
            "delta": {
                "type": "citations_delta",
                "citation": {
                    "type": "web_search_result_location",
                    "url": "https://example.com/article",
                    "title": "文章",
                },
            },
        },
    )
    assert stage == [{
        "type": "stage",
        "message": "正在联网搜索：最新消息",
        "kind": "search",
        "title": "搜索网页",
        "detail": "最新消息",
        "status": "running",
    }]
    assert delta == [{"type": "delta", "content": "已整理"}]
    assert citation[0]["type"] == "citation"
    assert citation[0]["citation"]["url"] == "https://example.com/article"

def test_agent_message_delta_exposes_real_usage_and_tool_counts():
    updates = parse_agent_provider_event(
        "message_delta",
        {
            "type": "message_delta",
            "usage": {
                "input_tokens": 120,
                "cache_read_input_tokens": 30,
                "output_tokens": 45,
                "output_tokens_details": {"thinking_tokens": 8},
                "server_tool_use": {
                    "web_search_requests": 2,
                    "web_fetch_requests": 1,
                },
            },
        },
    )
    assert updates == [{
        "type": "usage",
        "usage": {
            "input_tokens": 150,
            "output_tokens": 45,
            "total_tokens": 195,
            "cached_input_tokens": 30,
            "thinking_tokens": 8,
            "search_requests": 2,
            "fetch_requests": 1,
        },
    }]

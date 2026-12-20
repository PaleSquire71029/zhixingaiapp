from __future__ import annotations

import json
from typing import Any


SYSTEM_PROMPT = (
    "你是知行 AI，一个通用 AI 助手。请准确、清晰、自然地回答用户的问题；"
    "优先给出直接结论，并根据问题复杂度提供必要解释。"
)

DEFAULT_MODEL = "deepseek-flash"
DEFAULT_BASE_URL = "https://api.deepseek.com"
MAX_HISTORY_MESSAGES = 40


def build_chat_messages(
    history: list[dict[str, Any]],
    latest_content: str,
    system_prompt: str = SYSTEM_PROMPT,
) -> list[dict[str, str]]:
    """Build a bounded OpenAI-compatible conversation without client-supplied roles."""
    messages: list[dict[str, str]] = [
        {"role": "system", "content": system_prompt}
    ]
    for item in history[-MAX_HISTORY_MESSAGES:]:
        role = item.get("role")
        content = item.get("content")
        if role in {"user", "assistant"} and isinstance(content, str) and content:
            messages.append({"role": role, "content": content})
    messages.append({"role": "user", "content": latest_content})
    return messages


def encode_sse(payload: dict[str, Any]) -> str:
    return f"data: {json.dumps(payload, ensure_ascii=False, separators=(',', ':'))}\n\n"


def extract_delta(payload: dict[str, Any]) -> str:
    choices = payload.get("choices")
    if not isinstance(choices, list) or not choices:
        return ""
    delta = choices[0].get("delta") if isinstance(choices[0], dict) else None
    if not isinstance(delta, dict):
        return ""
    content = delta.get("content")
    return content if isinstance(content, str) else ""


def extract_reasoning_delta(payload: dict[str, Any]) -> str:
    """Read DeepSeek's streamed reasoning_content without mixing it into the answer."""
    choices = payload.get("choices")
    if not isinstance(choices, list) or not choices:
        return ""
    delta = choices[0].get("delta") if isinstance(choices[0], dict) else None
    if not isinstance(delta, dict):
        return ""
    reasoning = delta.get("reasoning_content")
    return reasoning if isinstance(reasoning, str) else ""


def normalize_chat_usage(value: Any) -> dict[str, int] | None:
    """Normalize DeepSeek Chat Completions usage without estimating missing counts."""
    if not isinstance(value, dict):
        return None
    prompt = value.get("prompt_tokens")
    completion = value.get("completion_tokens")
    total = value.get("total_tokens")
    if not all(isinstance(item, int) and item >= 0 for item in (prompt, completion, total)):
        return None
    prompt_details = value.get("prompt_tokens_details")
    completion_details = value.get("completion_tokens_details")
    cached = prompt_details.get("cached_tokens", 0) if isinstance(prompt_details, dict) else 0
    reasoning = completion_details.get("reasoning_tokens", 0) if isinstance(completion_details, dict) else 0
    return {
        "input_tokens": prompt,
        "output_tokens": completion,
        "total_tokens": total,
        "cached_input_tokens": cached if isinstance(cached, int) and cached >= 0 else 0,
        "thinking_tokens": reasoning if isinstance(reasoning, int) and reasoning >= 0 else 0,
        "search_requests": 0,
        "fetch_requests": 0,
    }


def safe_upstream_error(status_code: int) -> str:
    """Return a safe user-facing summary; never echo the upstream response body."""
    if status_code == 401:
        return "DeepSeek API Key 无效，请检查服务端密钥配置。"
    if status_code in {402, 403}:
        return "DeepSeek 服务拒绝了请求，请检查账户额度和 API 权限。"
    if status_code == 429:
        return "DeepSeek 请求过于频繁或额度暂不可用，请稍后重试。"
    if status_code >= 500:
        return "DeepSeek 服务暂时不可用，请稍后重试。"
    return f"DeepSeek 请求未被接受（HTTP {status_code}）。"

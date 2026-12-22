from __future__ import annotations

import asyncio
import json
from typing import Any
from urllib.parse import urlparse

MAX_SEARCH_QUERY_LENGTH = 512
MAX_RESULTS = 8
MAX_RESPONSE_BYTES = 128 * 1024
ENGINE_NAME = "SearchMob metasearch core"


class LocalSearchUnavailable(RuntimeError):
    """Raised when the embedded on-device metasearch runtime is unavailable."""


def resolve_local_search_query(message: str) -> str | None:
    cleaned = " ".join((message or "").strip().split())
    folded = cleaned.casefold()
    # Only an explicit local-engine choice may divert a request away from the
    # normal cloud Agent. Generic wording such as "帮我查一下" must not hijack
    # ordinary search intent.
    prefixes = (
        "请帮我使用本地搜索", "请帮我用本地搜索",
        "请使用本地搜索", "请用本地搜索", "使用本地搜索", "用本地搜索", "本地搜索",
        "请使用本机搜索", "请用本机搜索", "使用本机搜索", "用本机搜索", "本机搜索",
        "searchmob搜索", "searchmob search:", "local search:",
    )
    for prefix in prefixes:
        if folded.startswith(prefix.casefold()):
            query = cleaned[len(prefix):].strip(" ：:，,。！？!?")
            return query[:MAX_SEARCH_QUERY_LENGTH] or None
    return None


def _resolve_bridge(bridge: Any = None) -> Any | None:
    if bridge is not None:
        return bridge
    # Chaquopy exposes Java classes through the `java` package. On desktop/server
    # unit tests that package is absent; callers inject a fake bridge instead.
    try:
        from java import jclass  # type: ignore[import-not-found]

        return jclass("us.zhixing.ai.server.LocalSearchBridge")
    except Exception:
        return None


def _safe_http_url(value: Any) -> str | None:
    if not isinstance(value, str) or len(value) > 4096:
        return None
    try:
        parsed = urlparse(value)
    except ValueError:
        return None
    if (
        parsed.scheme not in {"http", "https"}
        or not parsed.hostname
        or parsed.username
        or parsed.password
        or any(char.isspace() or char in "<>" for char in value)
    ):
        return None
    return value


def normalize_search_results(payload: Any) -> list[dict[str, str]]:
    if not isinstance(payload, dict) or not isinstance(payload.get("results"), list):
        raise LocalSearchUnavailable("知行内置搜索引擎返回的数据格式无效。")
    normalized: list[dict[str, str]] = []
    seen: set[str] = set()
    for item in payload["results"]:
        if not isinstance(item, dict):
            continue
        url = _safe_http_url(item.get("url"))
        if not url or url in seen:
            continue
        seen.add(url)
        title = item.get("title")
        snippet = item.get("snippet")
        engine = item.get("engine")
        normalized.append({
            "title": (title.strip() if isinstance(title, str) and title.strip() else url)[:240],
            "url": url,
            "snippet": (snippet.strip() if isinstance(snippet, str) else "")[:1200],
            "engine": (engine.strip() if isinstance(engine, str) else "")[:80],
        })
        if len(normalized) >= MAX_RESULTS:
            break
    return normalized


async def searchmob_health(bridge: Any = None) -> dict[str, Any]:
    current = _resolve_bridge(bridge)
    if current is None:
        return {
            "available": False,
            "execution": "in_process_android_service",
            "engine": ENGINE_NAME,
            "engines": ["DuckDuckGo", "Mojeek", "Marginalia", "Mwmbl", "Wikipedia"],
            "detail": "未检测到知行内置搜索运行时。请先启动图形化服务端。",
        }
    try:
        payload = json.loads(str(current.healthJson()))
        if not isinstance(payload, dict):
            raise ValueError("health payload must be an object")
        return {
            "available": bool(payload.get("available")),
            "execution": "in_process_android_service",
            "engine": str(payload.get("engine") or ENGINE_NAME)[:120],
            "upstream_revision": str(payload.get("upstream_revision") or "")[:64],
            "engines": [
                str(item)[:80]
                for item in payload.get("engines", [])
                if isinstance(item, str)
            ][:12],
            "detail": str(payload.get("detail") or "没有收到内置搜索状态。")[:240],
        }
    except Exception as error:
        return {
            "available": False,
            "execution": "in_process_android_service",
            "engine": ENGINE_NAME,
            "engines": [],
            "detail": f"读取知行内置搜索状态失败：{type(error).__name__}",
        }


async def searchmob_search(query: str, bridge: Any = None) -> list[dict[str, str]]:
    cleaned = " ".join((query or "").split())[:MAX_SEARCH_QUERY_LENGTH]
    if not cleaned:
        raise LocalSearchUnavailable("本地搜索关键词不能为空。")
    current = _resolve_bridge(bridge)
    if current is None:
        raise LocalSearchUnavailable(
            "知行内置搜索引擎未启动；请先启动图形化服务端。本次不会回退到 DeepSeek 云端搜索。"
        )
    try:
        raw = await asyncio.to_thread(current.searchJson, cleaned)
        raw_text = str(raw)
        if len(raw_text.encode("utf-8")) > MAX_RESPONSE_BYTES:
            raise LocalSearchUnavailable("知行内置搜索返回内容超过安全大小限制。")
        payload = json.loads(raw_text)
    except LocalSearchUnavailable:
        raise
    except Exception as error:
        raise LocalSearchUnavailable(
            "知行内置搜索执行失败；本次不会回退到 DeepSeek 云端搜索。"
        ) from error
    return normalize_search_results(payload)


def format_local_search_answer(query: str, results: list[dict[str, str]]) -> str:
    if not results:
        return (
            f"知行本机内置搜索已执行，但没有找到“{query}”的结果。"
            "本次未调用 DeepSeek 云端搜索。"
        )
    lines = [f"以下是通过知行服务端内置搜索引擎（SearchMob 核心）搜索“{query}”得到的结果：", ""]
    for index, item in enumerate(results, start=1):
        lines.append(f"{index}. [{item['title']}](<{item['url']}>)")
        if item["snippet"]:
            lines.append(f"   {item['snippet']}")
        if item["engine"]:
            lines.append(f"   来源引擎：{item['engine']}")
        lines.append("")
    lines.append("以上结果由知行本机内置搜索引擎聚合；本次未调用 DeepSeek 云端搜索。")
    return "\n".join(lines).strip()

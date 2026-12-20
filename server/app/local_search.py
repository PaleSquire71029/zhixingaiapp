from __future__ import annotations

from typing import Any
from urllib.parse import urlparse

import httpx

SEARCHMOB_BASE_URL = "http://127.0.0.1:8787"
SEARCHMOB_RELEASE_URL = "https://github.com/FlintWave/SearchMob/releases/tag/v26.11.02"
MAX_SEARCH_QUERY_LENGTH = 512
MAX_RESULTS = 8
MAX_RESPONSE_BYTES = 128 * 1024


class LocalSearchUnavailable(RuntimeError):
    """Raised when the optional on-device SearchMob companion is not reachable."""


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
        raise LocalSearchUnavailable("SearchMob 返回的数据格式无效。")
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


async def _get_client(transport: httpx.AsyncBaseTransport | None) -> httpx.AsyncClient:
    return httpx.AsyncClient(
        timeout=httpx.Timeout(connect=1.5, read=5.0, write=3.0, pool=1.5),
        transport=transport,
        follow_redirects=False,
    )


async def searchmob_health(
    transport: httpx.AsyncBaseTransport | None = None,
) -> dict[str, Any]:
    try:
        async with await _get_client(transport) as client:
            response = await client.get(f"{SEARCHMOB_BASE_URL}/healthz")
            if response.status_code != 200 or response.text.strip().lower() != "ok":
                return {
                    "available": False,
                    "endpoint": SEARCHMOB_BASE_URL,
                    "release_url": SEARCHMOB_RELEASE_URL,
                    "detail": f"本机 SearchMob 健康检查失败（HTTP {response.status_code}）。",
                }
        return {
            "available": True,
            "endpoint": SEARCHMOB_BASE_URL,
            "release_url": SEARCHMOB_RELEASE_URL,
            "detail": "SearchMob 本机搜索服务运行正常。",
        }
    except (httpx.HTTPError, OSError):
        return {
            "available": False,
            "endpoint": SEARCHMOB_BASE_URL,
            "release_url": SEARCHMOB_RELEASE_URL,
            "detail": "未检测到 SearchMob。请在同一台手机安装并启动 SearchMob 服务。",
        }


async def searchmob_search(
    query: str,
    transport: httpx.AsyncBaseTransport | None = None,
) -> list[dict[str, str]]:
    cleaned = " ".join((query or "").split())[:MAX_SEARCH_QUERY_LENGTH]
    if not cleaned:
        raise LocalSearchUnavailable("本地搜索关键词不能为空。")
    try:
        async with await _get_client(transport) as client:
            response = await client.get(
                f"{SEARCHMOB_BASE_URL}/api/search",
                params={"q": cleaned},
            )
            response.raise_for_status()
            if len(response.content) > MAX_RESPONSE_BYTES:
                raise LocalSearchUnavailable("SearchMob 返回内容超过安全大小限制。")
            payload = response.json()
    except LocalSearchUnavailable:
        raise
    except (httpx.HTTPError, OSError, ValueError) as error:
        raise LocalSearchUnavailable(
            "本机 SearchMob 搜索服务不可用。请先安装并启动 SearchMob；本次不会回退到 DeepSeek 云端搜索。"
        ) from error
    return normalize_search_results(payload)


def format_local_search_answer(query: str, results: list[dict[str, str]]) -> str:
    if not results:
        return (
            f"SearchMob 本机搜索已执行，但没有找到“{query}”的结果。"
            "本次未调用 DeepSeek 云端搜索。"
        )
    lines = [f"以下是通过手机本机 SearchMob 搜索“{query}”得到的结果：", ""]
    for index, item in enumerate(results, start=1):
        lines.append(f"{index}. [{item['title']}](<{item['url']}>)")
        if item["snippet"]:
            lines.append(f"   {item['snippet']}")
        if item["engine"]:
            lines.append(f"   来源引擎：{item['engine']}")
        lines.append("")
    lines.append("以上结果由本机 SearchMob 聚合；本次未调用 DeepSeek 云端搜索。")
    return "\n".join(lines).strip()

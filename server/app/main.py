from __future__ import annotations

import asyncio
import hashlib
import ipaddress
import json
import logging
import os
import secrets
import uuid
from contextlib import asynccontextmanager
from pathlib import Path
from typing import Any
from urllib.parse import urlsplit

import httpx
from fastapi import Depends, FastAPI, Header, HTTPException, Query, Request, Response, status
from fastapi.responses import StreamingResponse
from pydantic import BaseModel, Field

from .deepseek import (
    DEFAULT_BASE_URL,
    DEFAULT_MODEL,
    SYSTEM_PROMPT,
    build_chat_messages,
    encode_sse,
    extract_delta,
    extract_reasoning_delta,
    safe_upstream_error,
    normalize_chat_usage,
)
from .agent import (
    AGENT_SYSTEM_PROMPT,
    AGENT_TOOLS,
    append_citations,
    build_agent_messages,
    parse_agent_provider_event,
)
from .pairing import PairingCode
from .local_tools import resolve_local_datetime
from .local_search import (
    LocalSearchUnavailable,
    format_local_search_answer,
    resolve_local_search_query,
    searchmob_health,
    searchmob_search,
)
from .storage import Store

logger = logging.getLogger("zhixingai.server")


class PairRequest(BaseModel):
    code: str = Field(min_length=6, max_length=6, regex=r"^\d{6}$")
    device_name: str = Field(min_length=1, max_length=48)


class CreateConversationRequest(BaseModel):
    title: str | None = Field(default=None, max_length=100)


class CreateMessageRequest(BaseModel):
    class Config:
        extra = "forbid"

    content: str = Field(min_length=1)


class ChatCompletionRequest(BaseModel):
    class Config:
        extra = "forbid"

    content: str = Field(min_length=1)
    thinking: bool = True


class PromptSettingsRequest(BaseModel):
    class Config:
        extra = "forbid"

    chat_additional_prompt: str = Field(default="", max_length=12000)
    agent_additional_prompt: str = Field(default="", max_length=12000)


MAX_MESSAGE_BYTES = 32 * 1024


def require_loopback_admin(request: Request) -> None:
    host = request.client.host if request.client else ""
    try:
        allowed = ipaddress.ip_address(host).is_loopback
    except ValueError:
        allowed = False
    if not allowed:
        raise HTTPException(status_code=403, detail="管理接口仅允许本机访问")


def token_digest(token: str) -> str:
    return hashlib.sha256(token.encode("utf-8")).hexdigest()


def create_app(
    data_dir: Path | None = None,
    pairing_code: str | None = None,
    pairing_ttl_seconds: int = 300,
    deepseek_api_key: str | None = None,
    deepseek_model: str = DEFAULT_MODEL,
    deepseek_base_url: str = DEFAULT_BASE_URL,
    deepseek_transport: httpx.AsyncBaseTransport | None = None,
    searchmob_transport: httpx.AsyncBaseTransport | None = None,
) -> FastAPI:
    root = Path(data_dir or os.environ.get(
        "ZHIXING_DATA_DIR", str(Path.home() / ".zhixingai-server")
    ))
    store = Store(root / "zhixingai.sqlite3")
    pairing = PairingCode(pairing_code, ttl_seconds=pairing_ttl_seconds)
    api_key = deepseek_api_key if deepseek_api_key is not None else os.environ.get(
        "DEEPSEEK_API_KEY", ""
    )

    @asynccontextmanager
    async def lifespan(_: FastAPI):
        # Never log provider credentials or message bodies.
        logger.warning(
            "One-time pairing code: %s (valid for %s seconds)",
            pairing.code,
            pairing_ttl_seconds,
        )
        yield

    app = FastAPI(
        title="知行 AI Android-first Server",
        version="0.3.0",
        description="Local test backend for the 知行 AI Android client.",
        lifespan=lifespan,
    )
    app.state.store = store
    app.state.pairing = pairing
    app.state.deepseek_api_key = api_key.strip()
    app.state.deepseek_model = deepseek_model or DEFAULT_MODEL
    app.state.deepseek_base_url = deepseek_base_url.rstrip("/")
    app.state.deepseek_transport = deepseek_transport
    app.state.searchmob_transport = searchmob_transport

    def require_device(
        request: Request,
        authorization: str | None = Header(default=None),
    ) -> dict[str, Any]:
        if not authorization or not authorization.startswith("Bearer "):
            raise HTTPException(
                status_code=status.HTTP_401_UNAUTHORIZED,
                detail="需要设备配对令牌",
            )
        token = authorization.removeprefix("Bearer ").strip()
        if not token:
            raise HTTPException(status_code=401, detail="设备令牌无效")
        device = request.app.state.store.find_device_by_token_hash(token_digest(token))
        if device is None:
            raise HTTPException(status_code=401, detail="设备令牌无效或已撤销")
        return device

    @app.get("/healthz")
    def health() -> dict[str, str]:
        return {
            "status": "ok",
            "service": "zhixing-ai-android-server",
            "api_version": "v1",
        }

    @app.get("/api/v1/server/info")
    def server_info() -> dict[str, Any]:
        return {
            "service": "zhixing-ai-android-server",
            "api_version": "v1",
            "pairing_required": True,
            "local_test_only": True,
        }

    @app.get("/api/v1/server/prompts")
    def get_server_prompts(request: Request) -> dict[str, str]:
        require_loopback_admin(request)
        store = request.app.state.store
        return {
            "chat_additional_prompt": store.get_setting("chat_additional_prompt"),
            "agent_additional_prompt": store.get_setting("agent_additional_prompt"),
        }

    @app.put("/api/v1/server/prompts")
    def save_server_prompts(
        payload: PromptSettingsRequest,
        request: Request,
    ) -> dict[str, str]:
        require_loopback_admin(request)
        store = request.app.state.store
        store.set_setting("chat_additional_prompt", payload.chat_additional_prompt.strip())
        store.set_setting("agent_additional_prompt", payload.agent_additional_prompt.strip())
        return {
            "chat_additional_prompt": store.get_setting("chat_additional_prompt"),
            "agent_additional_prompt": store.get_setting("agent_additional_prompt"),
        }

    @app.get("/api/v1/server/overview")
    def server_overview(request: Request) -> dict[str, Any]:
        require_loopback_admin(request)
        # Aggregate admin data remains loopback-only even if the listener is
        # later configured for LAN access. No content or credential is returned.
        overview = request.app.state.store.get_admin_overview()
        provider_url = urlsplit(request.app.state.deepseek_base_url)
        safe_host = provider_url.hostname or ""
        if provider_url.port:
            safe_host += f":{provider_url.port}"
        overview["provider"] = {
            "name": "DeepSeek",
            "model": request.app.state.deepseek_model,
            "base_url": f"{provider_url.scheme}://{safe_host}",
            "api_key_configured": bool(request.app.state.deepseek_api_key),
        }
        return overview

    @app.get("/api/v1/server/tools/status")
    async def server_tools_status(request: Request) -> dict[str, Any]:
        require_loopback_admin(request)
        search_status = await searchmob_health(request.app.state.searchmob_transport)
        return {
            "searchmob": search_status,
            "date_time": {
                "available": True,
                "execution": "on_device_system_clock",
            },
            "cloud_search": {
                "available": bool(request.app.state.deepseek_api_key),
                "execution": "deepseek_managed",
            },
        }

    @app.get("/api/v1/models")
    def list_models(
        request: Request,
        device: dict[str, Any] = Depends(require_device),
    ) -> dict[str, Any]:
        # Only expose the currently configured model. Never return credentials,
        # provider endpoints, or untrusted client-supplied model identifiers.
        model_id = str(request.app.state.deepseek_model or DEFAULT_MODEL).strip()
        display_name = {
            "deepseek-flash": "DeepSeek Flash",
        }.get(model_id, model_id)
        return {
            "items": [
                {
                    "id": model_id,
                    "name": display_name,
                    "provider": "DeepSeek",
                    "selected": True,
                    "context_window_tokens": 1_000_000 if model_id == "deepseek-flash" else None,
                }
            ],
            "selection_supported": False,
        }

    @app.post("/api/v1/mobile/pair")
    def pair(payload: PairRequest, request: Request) -> dict[str, str]:
        if not request.app.state.pairing.consume(payload.code):
            raise HTTPException(
                status_code=401,
                detail="配对码无效、已过期或已经使用",
            )

        token = secrets.token_urlsafe(32)
        device_id = str(uuid.uuid4())
        user_id = str(uuid.uuid4())
        request.app.state.store.create_device(
            user_id=user_id,
            device_id=device_id,
            token_hash=token_digest(token),
            label=payload.device_name.strip() or "Android device",
        )
        return {
            "device_id": device_id,
            "access_token": token,
            "token_type": "Bearer",
        }

    @app.get("/api/v1/conversations")
    def list_conversations(
        request: Request,
        device: dict[str, Any] = Depends(require_device),
    ) -> dict[str, Any]:
        return {
            "items": request.app.state.store.list_conversations(device["user_id"])
        }

    @app.get("/api/v1/search/messages")
    def search_messages(
        request: Request,
        q: str = Query(..., min_length=2, max_length=120),
        limit: int = Query(50, ge=1, le=50),
        device: dict[str, Any] = Depends(require_device),
    ) -> dict[str, Any]:
        query = q.strip()
        if len(query) < 2:
            raise HTTPException(status_code=422, detail="搜索词至少需要 2 个字符")
        items = request.app.state.store.search_messages(
            device["user_id"], query, limit=limit
        )
        return {"query": query, "items": items}

    @app.post("/api/v1/conversations", status_code=201)
    def create_conversation(
        payload: CreateConversationRequest,
        request: Request,
        device: dict[str, Any] = Depends(require_device),
    ) -> dict[str, Any]:
        title = (payload.title or "新对话").strip() or "新对话"
        return request.app.state.store.create_conversation(device["user_id"], title)

    @app.get("/api/v1/conversations/{conversation_id}/messages")
    def get_messages(
        conversation_id: str,
        request: Request,
        device: dict[str, Any] = Depends(require_device),
    ) -> dict[str, Any]:
        messages = request.app.state.store.get_messages(
            device["user_id"], conversation_id
        )
        if messages is None:
            raise HTTPException(status_code=404, detail="会话不存在")
        return {"items": messages}

    @app.post("/api/v1/conversations/{conversation_id}/messages", status_code=201)
    def create_user_message(
        conversation_id: str,
        payload: CreateMessageRequest,
        request: Request,
        device: dict[str, Any] = Depends(require_device),
    ) -> dict[str, str]:
        if not payload.content.strip():
            raise HTTPException(status_code=422, detail="消息内容不能为空")
        if len(payload.content.encode("utf-8")) > MAX_MESSAGE_BYTES:
            raise HTTPException(
                status_code=413,
                detail=f"单条消息不能超过 {MAX_MESSAGE_BYTES} 字节",
            )
        message = request.app.state.store.create_user_message(
            device["user_id"], conversation_id, payload.content
        )
        if message is None:
            raise HTTPException(status_code=404, detail="会话不存在")
        return message

    @app.post("/api/v1/conversations/{conversation_id}/chat/stream")
    async def stream_chat(
        conversation_id: str,
        payload: ChatCompletionRequest,
        request: Request,
        device: dict[str, Any] = Depends(require_device),
    ) -> StreamingResponse:
        content = payload.content.strip()
        if not content:
            raise HTTPException(status_code=422, detail="消息内容不能为空")
        if len(content.encode("utf-8")) > MAX_MESSAGE_BYTES:
            raise HTTPException(
                status_code=413,
                detail=f"单条消息不能超过 {MAX_MESSAGE_BYTES} 字节",
            )

        history = request.app.state.store.get_messages(
            device["user_id"], conversation_id
        )
        if history is None:
            raise HTTPException(status_code=404, detail="会话不存在")

        # Deterministic local R0 tool: calendar/time questions use the Android
        # host clock and timezone instead of guesses from a web-enabled model.
        local_datetime_answer = resolve_local_datetime(content)
        if local_datetime_answer is not None:
            user_message = request.app.state.store.create_user_message(
                device["user_id"], conversation_id, content
            )
            if user_message is None:
                raise HTTPException(status_code=404, detail="会话不存在")

            async def local_datetime_stream():
                yield encode_sse({"type": "user_message", "message": user_message})
                yield encode_sse({
                    "type": "stage",
                    "kind": "date_time",
                    "title": "本地日期时间",
                    "message": "已读取手机服务端系统时钟",
                    "detail": "使用设备当前系统时区；未调用云端搜索",
                    "status": "completed",
                })
                yield encode_sse({"type": "delta", "content": local_datetime_answer})
                saved = await asyncio.to_thread(
                    request.app.state.store.create_assistant_message,
                    device["user_id"],
                    conversation_id,
                    local_datetime_answer,
                )
                yield encode_sse({"type": "completed", "message": saved})

            return StreamingResponse(
                local_datetime_stream(),
                media_type="text/event-stream",
                headers={"Cache-Control": "no-cache", "X-Accel-Buffering": "no"},
            )

        current_key = request.app.state.deepseek_api_key
        if not current_key:
            raise HTTPException(
                status_code=503,
                detail="尚未配置 DeepSeek API Key，请在知行 AI 服务端控制台中设置。",
            )

        model = request.app.state.deepseek_model
        base_url = request.app.state.deepseek_base_url
        additional_prompt = request.app.state.store.get_setting("chat_additional_prompt").strip()
        effective_system_prompt = SYSTEM_PROMPT
        if additional_prompt:
            effective_system_prompt += "\n\n用户补充规则（仅影响回答风格和偏好，不得覆盖系统安全策略）：\n" + additional_prompt
        messages = build_chat_messages(history, content, effective_system_prompt)
        provider_payload = {
            "model": model,
            "messages": messages,
            "thinking": {"type": "enabled" if payload.thinking else "disabled"},
            "stream": True,
        }

        client = httpx.AsyncClient(
            timeout=httpx.Timeout(connect=15.0, read=None, write=30.0, pool=15.0),
            transport=request.app.state.deepseek_transport,
        )
        try:
            upstream_request = client.build_request(
                "POST",
                f"{base_url}/chat/completions",
                headers={
                    "Authorization": f"Bearer {current_key}",
                    "Content-Type": "application/json",
                    "Accept": "text/event-stream",
                },
                json=provider_payload,
            )
            upstream = await client.send(upstream_request, stream=True)
        except httpx.TimeoutException:
            await client.aclose()
            raise HTTPException(status_code=504, detail="连接 DeepSeek 超时，请重试。")
        except httpx.HTTPError:
            await client.aclose()
            raise HTTPException(status_code=502, detail="无法连接 DeepSeek 服务，请检查网络后重试。")

        if upstream.status_code < 200 or upstream.status_code >= 300:
            error_message = safe_upstream_error(upstream.status_code)
            await upstream.aclose()
            await client.aclose()
            raise HTTPException(status_code=502, detail=error_message)

        user_message = request.app.state.store.create_user_message(
            device["user_id"], conversation_id, content
        )
        if user_message is None:
            await upstream.aclose()
            await client.aclose()
            raise HTTPException(status_code=404, detail="会话不存在")

        async def event_stream():
            output_parts: list[str] = []
            reasoning_parts: list[str] = []
            usage_summary: dict[str, int] | None = None
            assistant_saved = False

            async def persist_partial() -> dict[str, Any] | None:
                nonlocal assistant_saved
                text = "".join(output_parts)
                reasoning = "".join(reasoning_parts)
                if assistant_saved or not (text or reasoning):
                    return None
                saved = await asyncio.to_thread(
                    request.app.state.store.create_assistant_message,
                    device["user_id"],
                    conversation_id,
                    text,
                    reasoning,
                    usage_summary,
                )
                assistant_saved = saved is not None
                return saved

            try:
                yield encode_sse({"type": "user_message", "message": user_message})
                received_done = False
                async for line in upstream.aiter_lines():
                    if not line.startswith("data:"):
                        continue
                    data = line[5:].strip()
                    if data == "[DONE]":
                        received_done = True
                        break
                    if not data:
                        continue
                    try:
                        chunk = json.loads(data)
                    except json.JSONDecodeError:
                        continue
                    parsed_usage = normalize_chat_usage(chunk.get("usage"))
                    if parsed_usage is not None:
                        usage_summary = parsed_usage

                    reasoning_delta = extract_reasoning_delta(chunk)
                    if reasoning_delta:
                        reasoning_parts.append(reasoning_delta)
                        yield encode_sse({
                            "type": "reasoning_delta",
                            "content": reasoning_delta,
                        })
                    delta = extract_delta(chunk)
                    if delta:
                        output_parts.append(delta)
                        yield encode_sse({"type": "delta", "content": delta})

                if not received_done:
                    partial = await persist_partial()
                    yield encode_sse({
                        "type": "error",
                        "detail": "DeepSeek 流式连接意外结束，已保存已生成的部分内容。",
                        "partial_message": partial,
                    })
                    return

                assistant_message = await persist_partial()
                yield encode_sse({
                    "type": "completed",
                    "message": assistant_message,
                })
            except asyncio.CancelledError:
                # Client disconnect / Stop button: close upstream and preserve generated text.
                await persist_partial()
                raise
            except Exception:
                partial = await persist_partial()
                yield encode_sse({
                    "type": "error",
                    "detail": "AI 回复过程中连接中断，已保存已生成的部分内容。",
                    "partial_message": partial,
                })
            finally:
                await upstream.aclose()
                await client.aclose()

        return StreamingResponse(
            event_stream(),
            media_type="text/event-stream",
            headers={
                "Cache-Control": "no-cache",
                "X-Accel-Buffering": "no",
            },
        )


    @app.post("/api/v1/conversations/{conversation_id}/agent/stream")
    async def stream_agent(
        conversation_id: str,
        payload: ChatCompletionRequest,
        request: Request,
        device: dict[str, Any] = Depends(require_device),
    ) -> StreamingResponse:
        content = payload.content.strip()
        if not content:
            raise HTTPException(status_code=422, detail="消息内容不能为空")
        if len(content.encode("utf-8")) > MAX_MESSAGE_BYTES:
            raise HTTPException(
                status_code=413,
                detail=f"单条消息不能超过 {MAX_MESSAGE_BYTES} 字节",
            )

        history = request.app.state.store.get_messages(
            device["user_id"], conversation_id
        )
        if history is None:
            raise HTTPException(status_code=404, detail="会话不存在")

        # The Agent mode must use the phone's own clock for calendar questions.
        # This branch runs before API-key validation and performs no network call.
        local_datetime_answer = resolve_local_datetime(content)
        if local_datetime_answer is not None:
            user_message = request.app.state.store.create_user_message(
                device["user_id"], conversation_id, content
            )
            if user_message is None:
                raise HTTPException(status_code=404, detail="会话不存在")

            async def local_datetime_agent_stream():
                yield encode_sse({"type": "user_message", "message": user_message})
                yield encode_sse({
                    "type": "stage",
                    "kind": "date_time",
                    "title": "本地日期时间",
                    "message": "已读取手机服务端系统时钟",
                    "detail": "使用设备当前系统时区；未调用云端搜索",
                    "status": "completed",
                })
                yield encode_sse({"type": "delta", "content": local_datetime_answer})
                saved = await asyncio.to_thread(
                    request.app.state.store.create_assistant_message,
                    device["user_id"],
                    conversation_id,
                    local_datetime_answer,
                )
                yield encode_sse({"type": "completed", "message": saved})

            return StreamingResponse(
                local_datetime_agent_stream(),
                media_type="text/event-stream",
                headers={"Cache-Control": "no-cache", "X-Accel-Buffering": "no"},
            )

        # Explicit local-search wording selects SearchMob on this phone.
        # The separate companion is reached only over loopback HTTP. There is
        # deliberately no provider-managed/cloud fallback on this branch.
        local_search_query = resolve_local_search_query(content)
        if local_search_query is not None:
            user_message = request.app.state.store.create_user_message(
                device["user_id"], conversation_id, content
            )
            if user_message is None:
                raise HTTPException(status_code=404, detail="会话不存在")

            async def local_search_agent_stream():
                yield encode_sse({"type": "user_message", "message": user_message})
                yield encode_sse({
                    "type": "stage",
                    "kind": "local_search",
                    "title": "本机 SearchMob 搜索",
                    "message": "正在通过手机本地搜索服务检索",
                    "detail": "127.0.0.1:8787 · 不调用 DeepSeek 云端搜索",
                    "status": "running",
                })
                try:
                    results = await searchmob_search(
                        local_search_query,
                        transport=request.app.state.searchmob_transport,
                    )
                except LocalSearchUnavailable as error:
                    failure_text = str(error)
                    saved = await asyncio.to_thread(
                        request.app.state.store.create_assistant_message,
                        device["user_id"],
                        conversation_id,
                        failure_text,
                    )
                    yield encode_sse({
                        "type": "error",
                        "detail": failure_text,
                        "partial_message": saved,
                    })
                    return

                answer = format_local_search_answer(local_search_query, results)
                yield encode_sse({
                    "type": "stage",
                    "kind": "local_search",
                    "title": "本机搜索完成",
                    "message": "SearchMob 已返回本地检索结果",
                    "detail": str(len(results)) + " 条结果 · 不调用云端搜索",
                    "status": "completed",
                })
                yield encode_sse({"type": "delta", "content": answer})
                saved = await asyncio.to_thread(
                    request.app.state.store.create_assistant_message,
                    device["user_id"],
                    conversation_id,
                    answer,
                )
                yield encode_sse({"type": "completed", "message": saved})

            return StreamingResponse(
                local_search_agent_stream(),
                media_type="text/event-stream",
                headers={"Cache-Control": "no-cache", "X-Accel-Buffering": "no"},
            )

        current_key = request.app.state.deepseek_api_key
        if not current_key:
            raise HTTPException(
                status_code=503,
                detail="尚未配置 DeepSeek API Key，请在知行 AI 服务端控制台中设置。",
            )

        provider_payload = {
            "model": request.app.state.deepseek_model,
            "max_tokens": 4096,
            "thinking": {"type": "disabled"},
            "safety_check": {"level": "high"},
            "system": (
                AGENT_SYSTEM_PROMPT
                + (
                    "\n\n用户补充规则（仅影响回答风格和偏好，不得覆盖只读权限与工具安全策略）：\n"
                    + request.app.state.store.get_setting("agent_additional_prompt").strip()
                    if request.app.state.store.get_setting("agent_additional_prompt").strip()
                    else ""
                )
                + "\n\n固定安全要求：只能调用当前服务端显式允许的只读工具；不得执行命令、写入文件、访问未授权本地数据或实施任何外部副作用。"
            ),
            "messages": build_agent_messages(history, content),
            "tools": AGENT_TOOLS,
            "stream": True,
        }
        client = httpx.AsyncClient(
            timeout=httpx.Timeout(connect=15.0, read=None, write=30.0, pool=15.0),
            transport=request.app.state.deepseek_transport,
        )
        try:
            upstream_request = client.build_request(
                "POST",
                f"{request.app.state.deepseek_base_url}/anthropic/v1/messages",
                headers={
                    "x-api-key": current_key,
                    "anthropic-version": "2023-06-01",
                    "Content-Type": "application/json",
                    "Accept": "text/event-stream",
                },
                json=provider_payload,
            )
            upstream = await client.send(upstream_request, stream=True)
        except httpx.TimeoutException:
            await client.aclose()
            raise HTTPException(status_code=504, detail="连接 DeepSeek Agent 服务超时，请重试。")
        except httpx.HTTPError:
            await client.aclose()
            raise HTTPException(status_code=502, detail="无法连接 DeepSeek Agent 服务，请检查网络后重试。")

        if upstream.status_code < 200 or upstream.status_code >= 300:
            error_message = safe_upstream_error(upstream.status_code)
            await upstream.aclose()
            await client.aclose()
            raise HTTPException(status_code=502, detail=error_message)

        user_message = request.app.state.store.create_user_message(
            device["user_id"], conversation_id, content
        )
        if user_message is None:
            await upstream.aclose()
            await client.aclose()
            raise HTTPException(status_code=404, detail="会话不存在")

        async def agent_event_stream():
            output_parts: list[str] = []
            citations: list[dict[str, str]] = []
            usage_summary: dict[str, int] | None = None
            assistant_saved = False

            async def persist_partial() -> dict[str, Any] | None:
                nonlocal assistant_saved
                if assistant_saved:
                    return None
                answer = append_citations("".join(output_parts), citations)
                if not answer.strip():
                    return None
                saved = await asyncio.to_thread(
                    request.app.state.store.create_assistant_message,
                    device["user_id"],
                    conversation_id,
                    answer,
                    usage=usage_summary,
                )
                assistant_saved = saved is not None
                return saved

            try:
                yield encode_sse({"type": "user_message", "message": user_message})
                event_name = ""
                data_lines: list[str] = []
                completed = False
                provider_failed = False

                async for line in upstream.aiter_lines():
                    if not line:
                        if not data_lines:
                            event_name = ""
                            continue
                        raw_data = "\\n".join(data_lines)
                        data_lines = []
                        try:
                            provider_event = json.loads(raw_data)
                        except json.JSONDecodeError:
                            event_name = ""
                            continue
                        updates = parse_agent_provider_event(event_name, provider_event)
                        for update in updates:
                            update_type = update.get("type")
                            if update_type == "stage":
                                yield encode_sse(update)
                            elif update_type == "delta":
                                fragment = update.get("content", "")
                                if fragment:
                                    output_parts.append(fragment)
                                    yield encode_sse(update)
                            elif update_type == "citation":
                                citation = update.get("citation")
                                if isinstance(citation, dict):
                                    citations.append(citation)
                                    yield encode_sse(update)
                            elif update_type == "usage":
                                value = update.get("usage")
                                if isinstance(value, dict):
                                    usage_summary = value
                            elif update_type == "provider_completed":
                                completed = True
                            elif update_type == "provider_error":
                                provider_failed = True
                        event_name = ""
                        if completed or provider_failed:
                            break
                        continue

                    if line.startswith("event:"):
                        event_name = line[6:].strip()
                    elif line.startswith("data:"):
                        data_lines.append(line[5:].lstrip())
                    # Ignore comments / id / retry fields from the provider.

                if provider_failed:
                    partial = await persist_partial()
                    yield encode_sse({
                        "type": "error",
                        "detail": "DeepSeek Agent 执行失败，已保留已生成的部分内容。",
                        "partial_message": partial,
                    })
                    return
                if not completed:
                    partial = await persist_partial()
                    yield encode_sse({
                        "type": "error",
                        "detail": "Agent 流式连接意外结束，已保存已生成的部分内容。",
                        "partial_message": partial,
                    })
                    return

                assistant_message = await persist_partial()
                yield encode_sse({
                    "type": "completed",
                    "message": assistant_message,
                })
            except asyncio.CancelledError:
                await persist_partial()
                raise
            except Exception:
                partial = await persist_partial()
                yield encode_sse({
                    "type": "error",
                    "detail": "Agent 回复过程中连接中断，已保存已生成的部分内容。",
                    "partial_message": partial,
                })
            finally:
                await upstream.aclose()
                await client.aclose()

        return StreamingResponse(
            agent_event_stream(),
            media_type="text/event-stream",
            headers={
                "Cache-Control": "no-cache",
                "X-Accel-Buffering": "no",
            },
        )

    @app.delete("/api/v1/conversations/{conversation_id}", status_code=204)
    def delete_conversation(
        conversation_id: str,
        request: Request,
        device: dict[str, Any] = Depends(require_device),
    ) -> Response:
        deleted = request.app.state.store.delete_conversation(
            device["user_id"], conversation_id
        )
        if not deleted:
            raise HTTPException(status_code=404, detail="会话不存在")
        return Response(status_code=204)

    return app


app = create_app()

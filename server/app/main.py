from __future__ import annotations

import hashlib
import logging
import os
import secrets
import uuid
from contextlib import asynccontextmanager
from pathlib import Path
from typing import Any

from fastapi import Depends, FastAPI, Header, HTTPException, Request, Response, status
from pydantic import BaseModel, ConfigDict, Field

from .pairing import PairingCode
from .storage import Store

logger = logging.getLogger("zhixingai.server")


class PairRequest(BaseModel):
    code: str = Field(min_length=6, max_length=6, pattern=r"^\d{6}$")
    device_name: str = Field(min_length=1, max_length=48)


class CreateConversationRequest(BaseModel):
    title: str | None = Field(default=None, max_length=100)


class CreateMessageRequest(BaseModel):
    model_config = ConfigDict(extra="forbid")
    content: str = Field(min_length=1)


MAX_MESSAGE_BYTES = 32 * 1024


def token_digest(token: str) -> str:
    return hashlib.sha256(token.encode("utf-8")).hexdigest()


def create_app(
    data_dir: Path | None = None,
    pairing_code: str | None = None,
    pairing_ttl_seconds: int = 300,
) -> FastAPI:
    root = Path(data_dir or os.environ.get(
        "ZHIXING_DATA_DIR", str(Path.home() / ".zhixingai-server")
    ))
    store = Store(root / "zhixingai.sqlite3")
    pairing = PairingCode(pairing_code, ttl_seconds=pairing_ttl_seconds)

    @asynccontextmanager
    async def lifespan(_: FastAPI):
        logger.warning(
            "One-time pairing code: %s (valid for %s seconds)",
            pairing.code,
            pairing_ttl_seconds,
        )
        yield

    app = FastAPI(
        title="知行 AI Android-first Server",
        version="0.1.0",
        description="Local test backend for the 知行 AI Android client.",
        lifespan=lifespan,
    )
    app.state.store = store
    app.state.pairing = pairing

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

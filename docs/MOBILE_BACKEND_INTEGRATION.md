# Android 与后端接入契约

> 日期：2026-12-19；当前版本：v1 最小配对 / 会话元数据契约。聊天、Agent 和语音接口将在后续阶段追加。

## 1. 当前测试拓扑

同一台手机：

    Android App → http://127.0.0.1:8765 → Termux FastAPI → SQLite

Pad / 另一台设备（后续联调）：Android App → 可信 Wi-Fi LAN 地址 → Termux FastAPI。

服务端模拟 Worker 的基础职责：验证设备、代理模型请求、保存会话与消息、为 Agent / 语音提供 API。当前尚未接入生产 Worker、Supabase 或 DeepSeek API。

## 2. 基础服务接口

| 方法 | 路径 | 认证 | 当前状态 |
|---|---|---|---|
| GET | /healthz | 无 | 已实现 |
| GET | /api/v1/server/info | 无 | 已实现 |
| POST | /api/v1/mobile/pair | 一次性配对码 | 已实现 |
| GET | /api/v1/conversations | Bearer 设备令牌 | 已实现 |
| POST | /api/v1/conversations | Bearer 设备令牌 | 已实现 |
| GET | /api/v1/conversations/{id}/messages | Bearer 设备令牌 | 已实现，当前返回空消息列表 |
| DELETE | /api/v1/conversations/{id} | Bearer 设备令牌 | 已实现 |

## 3. 配对协议

请求：

    POST /api/v1/mobile/pair
    Content-Type: application/json

    {"code":"终端显示的一次性配对码","device_name":"知行 AI Android"}

成功响应：

    {
      "device_id": "UUID",
      "access_token": "随机设备令牌",
      "token_type": "Bearer"
    }

配对码有效期 5 分钟且单次使用。后续所有受保护请求都使用 Authorization: Bearer 设备令牌。App 必须在 Android Keystore 保护下保存令牌；服务端只保存令牌摘要。不得将令牌写入普通日志。

## 4. 聊天 / Agent / 语音接口（后续版本）

以下是后续规划，不代表当前服务已经提供：

- POST /api/v1/chat：普通聊天，SSE 返回文本增量。
- POST /api/v1/agent/runs：创建 Agent 任务。
- GET /api/v1/agent/runs/{id}/events：Agent 事件 SSE。
- GET /api/v1/agent/runs/{id}：读取运行快照。
- POST /api/v1/agent/runs/{id}/cancel：取消 Agent 任务。
- POST /api/v1/voice/asr：上传音频并代理 DeepSeek ASR。
- POST /api/v1/voice/tts：代理 DeepSeek TTS 音频流。

所有 API 使用稳定的错误结构，不能把 Python 异常、上游密钥或 DeepSeek 原始响应头暴露给客户端。

## 5. 数据模型与隔离

当前 SQLite 建立 users、paired_devices、conversations、messages 基础表。每次首次配对创建独立测试用户；所有会话查询按当前设备 user_id 过滤。消息表已建，写入 API 尚未实现。

测试数据库与生产 Supabase / Worker 完全隔离。测试账号和测试历史不自动上传、不自动合并到生产数据。

## 6. 网络与安全

- 当前默认服务地址为 http://127.0.0.1:8765，只用于 App 与 Termux 同机开发。
- 开放局域网监听必须由用户主动配置，不允许默认绑定所有网卡。
- HTTP 开发链路不用于公网、真实个人数据或生产账号。
- 正式跨设备使用前必须设计 TLS / 证书指纹确认与令牌撤销流程。
- 不把 LAN 地址写死到 Release；服务地址应可配置。
- 当前 HTTP 明文例外必须在 UI / 文档中标明开发测试用途。

## 7. Windows 延后原则

Android / Termux 端到端闭环验收后，再制作 Windows 启动器和部署说明。核心服务端保持标准 Python / FastAPI / SQLite，平台特定代码只放启动、路径、进程和防火墙适配层。Windows 7 兼容性到该阶段单独验证，不影响当前 Android 开发。

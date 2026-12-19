# Android 与后端接入契约

> 日期：2026-12-19；当前版本：v1 最小配对 / 会话元数据契约。聊天、Agent 和语音接口将在后续阶段追加。

## 1. 当前测试拓扑

同一台手机：

    Android 聊天 App → http://127.0.0.1:8765 → 知行 AI 服务端 Android 前台服务 / FastAPI → SQLite

Termux FastAPI 为备用开发 / 排障方式。两种宿主复用同一套 `server/app` 代码和 API 契约。

Pad / 另一台设备（后续联调）：Android App → 可信 Wi-Fi LAN 地址 → 经明确安全设计的服务端部署。当前图形服务端只绑定 127.0.0.1，不开放 LAN。

服务端模拟 Worker 的基础职责：验证设备、代理模型请求、保存会话与消息、为 Agent / 语音提供 API。当前尚未接入生产 Worker、Supabase 或 DeepSeek API。

## 2. 基础服务接口

| 方法 | 路径 | 认证 | 当前状态 |
|---|---|---|---|
| GET | /healthz | 无 | 已实现 |
| GET | /api/v1/server/info | 无 | 已实现 |
| POST | /api/v1/mobile/pair | 一次性配对码 | 已实现 |
| GET | /api/v1/conversations | Bearer 设备令牌 | 已实现 |
| POST | /api/v1/conversations | Bearer 设备令牌 | 已实现 |
| GET | /api/v1/conversations/{id}/messages | Bearer 设备令牌 | 已实现 |
| POST | /api/v1/conversations/{id}/messages | Bearer 设备令牌 | 已实现：仅写用户消息 |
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

## 4. 用户消息写入 API（当前已实现）

请求：

    POST /api/v1/conversations/{conversation_id}/messages
    Authorization: Bearer <device_token>
    Content-Type: application/json

    {"content":"要保存的用户文本"}

成功响应（201）：

    {
      "id": "消息 UUID",
      "role": "user",
      "content": "要保存的用户文本",
      "created_at": "UTC ISO-8601 时间"
    }

约束与错误：

- 服务端固定写入 `role=user`；请求只允许 `content` 字段。客户端传入 `role` 或其他额外字段返回 422。
- 空字符串、纯空白文本返回 422。
- UTF-8 编码后超过 32 KiB 返回 413。
- 未配对或令牌无效返回 401。
- 会话不存在或不属于当前设备用户统一返回 404。
- 成功写入时同步更新会话 `updated_at`。
- GET 同一会话的 messages 接口可读回已保存消息。

此接口只持久化用户输入，不调用模型、不生成 assistant 回复，也不代表聊天闭环完成。

## 5. 聊天 / Agent / 语音接口（后续版本）

以下是后续规划，不代表当前服务已经提供：

- POST /api/v1/chat：普通聊天，SSE 返回文本增量。
- POST /api/v1/agent/runs：创建 Agent 任务。
- GET /api/v1/agent/runs/{id}/events：Agent 事件 SSE。
- GET /api/v1/agent/runs/{id}：读取运行快照。
- POST /api/v1/agent/runs/{id}/cancel：取消 Agent 任务。
- POST /api/v1/voice/asr：上传音频并代理 DeepSeek ASR。
- POST /api/v1/voice/tts：代理 DeepSeek TTS 音频流。

所有 API 使用稳定的错误结构，不能把 Python 异常、上游密钥或 DeepSeek 原始响应头暴露给客户端。

## 6. 数据模型与隔离

当前 SQLite 建立 users、paired_devices、conversations、messages 基础表。每次首次配对创建独立测试用户；所有会话查询按当前设备 user_id 过滤。消息表已建；用户消息写入 API 已实现，assistant 消息生成仍未实现。

测试数据库与生产 Supabase / Worker 完全隔离。测试账号和测试历史不自动上传、不自动合并到生产数据。

## 7. 网络与安全

- 当前默认服务地址为 http://127.0.0.1:8765，只用于同机开发；首选图形化 Android 服务端 App，Termux 为备用宿主。
- 开放局域网监听必须由用户主动配置，不允许默认绑定所有网卡。
- HTTP 开发链路不用于公网、真实个人数据或生产账号。
- 正式跨设备使用前必须设计 TLS / 证书指纹确认与令牌撤销流程。
- 不把 LAN 地址写死到 Release；服务地址应可配置。
- 当前 HTTP 明文例外必须在 UI / 文档中标明开发测试用途。

## 8. Windows 延后原则

Android / Termux 端到端闭环验收后，再制作 Windows 启动器和部署说明。核心服务端保持标准 Python / FastAPI / SQLite，平台特定代码只放启动、路径、进程和防火墙适配层。Windows 7 兼容性到该阶段单独验证，不影响当前 Android 开发。


## 9. Android 客户端当前接入行为（S-007）

- 配对成功后，App 将服务地址保存在应用私有偏好设置中；设备令牌继续使用 Android Keystore + AES-GCM 加密保存。
- App 重启后，如果本机存在设备令牌和服务地址，会直接进入会话列表并重新从服务端读取数据；旧版本未保存地址时回退到 `http://127.0.0.1:8765`。
- 会话列表支持刷新、新建、打开和删除；删除会话由服务端级联删除其消息。
- 会话详情先读取历史；发送操作只向消息写入接口提交 `content`，之后重新读取服务端历史。当前版本没有 assistant 回复，也不调用 DeepSeek。
- 受保护请求统一携带 `Authorization: Bearer <device_token>`。401 显示重新配对入口；404 提示会话不存在；连接异常与超时允许重试。
- S-007 已由用户在目标手机验收：服务启动、配对、消息读写与聊天 App 重启恢复均正常。S-008 新增服务端图形 App 后，需另行进行后台、通知栏停止与锁屏测试。

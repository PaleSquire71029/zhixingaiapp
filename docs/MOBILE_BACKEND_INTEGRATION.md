> **Legacy / Superseded（2026-12-23）**  
> 本文描述旧的客户端 + 独立 Server App / Termux 方案，已由 docs/PROJECT_REARCHITECTURE_PLAN.md 的单客户端 DSH 0.3 架构取代，不再作为新功能开发基线。保留本文仅用于旧实现追溯、迁移和可复用代码参考。  

# Android 与后端接入契约

> 日期：2026-12-20；候选契约：v1 配对 / 会话 + P2 普通聊天 SSE + S-010 Agent SSE + 0.5.9 模型上下文元数据 / 逐条 usage / 本地 date_time + 0.4.3 后台管理接口；main 仍维持 0.5.8 / 0.4.2。语音仍为后续阶段。

## 1. 当前测试拓扑

同一台手机：

    Android 聊天 App → http://127.0.0.1:8765 → 知行 AI 服务端 Android 前台服务 / FastAPI → SQLite

Termux FastAPI 为备用开发 / 排障方式。两种宿主复用同一套 `server/app` 代码和 API 契约。

Pad / 另一台设备（后续联调）：Android App → 可信 Wi-Fi LAN 地址 → 经明确安全设计的服务端部署。当前图形服务端只绑定 127.0.0.1，不开放 LAN。

本机服务端职责：验证设备、代理 DeepSeek 普通聊天和首版只读联网 Agent 请求、保存会话与消息；语音仍在后续阶段。当前使用 DeepSeek 官方 OpenAI-compatible Chat Completions；不接入生产 Worker 或 Supabase。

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
| POST | /api/v1/conversations/{id}/chat/stream | Bearer 设备令牌 | 已实现：DeepSeek SSE 普通文本聊天 |
| POST | /api/v1/conversations/{id}/agent/stream | Bearer 设备令牌 | 已实现：S-010 首版只读联网 Agent SSE |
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

## 5. DeepSeek 普通聊天 SSE API（S-009 已实现并由用户确认可用）

请求：

    POST /api/v1/conversations/{conversation_id}/chat/stream
    Authorization: Bearer <device_token>
    Accept: text/event-stream
    Content-Type: application/json

    {"content":"用户问题","thinking":true}

请求只允许 content 与可选布尔值 thinking（默认 true），拒绝客户端传入 role / model / API Key / user_id 等字段；thinking=false 时关闭思考模式。空白内容 422，UTF-8 超过 32 KiB 返回 413；会话必须归属于当前设备用户，否则 404。未配置服务端 DeepSeek Key 时返回 503，不写入用户消息。

上游固定为 DeepSeek 官方兼容接口：

    https://api.deepseek.com/chat/completions

默认模型为 deepseek-flash，使用 stream=true；thinking=true 转换为上游 `{"type":"enabled"}`，false 转换为 disabled。DeepSeek Flash 当前支持思考模式，默认思考强度采用服务端默认值。客户端不能指定上游 URL 或模型，也不会获得 Key。

服务端配置：
- Key 由独立图形化服务端 App 控制台设置，使用 AndroidKeyStore AES-GCM 加密保存。
- Key 只在服务启动时短暂解密并通过 Python bridge 参数传入服务端进程内存；不进客户端 APK、Git、SQLite、日志或 API 响应。
- Termux 备用宿主从 DEEPSEEK_API_KEY 环境变量读取，不要将 Key 写入仓库或命令历史。
- 修改 Key 前先停止图形服务，再保存并重新启动服务。

服务端向客户端发送 data-only SSE JSON 事件：
- user_message：服务端已保存的用户消息。
- reasoning_delta：独立的思考内容增量，字段 content。
- delta：最终回答文本增量，字段 content。
- completed：完整 assistant 消息对象（role=assistant）；完成后已保存 SQLite。
- error：安全错误摘要；不会回显上游原始响应正文或 Authorization。

用户与 assistant 消息都存入 messages 表，role 分别固定为 user / assistant；assistant 的 reasoning_content 与最终 content 独立持久化，历史读取接口可在重启后恢复。旧 SQLite 数据库在服务初始化时自动补充 reasoning_content 列，旧记录默认空，不清空原历史。请求上下文由服务端读取当前用户会话历史，最近 40 条后追加最新问题。上游连接意外结束或客户端取消时，服务端尽可能同时保存已经生成的思考内容和部分回答；客户端停止后刷新历史，以服务端 SQLite 为准。

常见状态：
- 401：设备令牌缺失或无效。
- 404：会话不存在或不属于当前用户。
- 413 / 422：内容超长或为空。
- 503：服务端未配置 DeepSeek API Key。
- 502 / 504：上游错误或连接超时。

## 6. 首版只读联网 Agent SSE API（S-010 当前版本可用，provider-managed）

请求：

    POST /api/v1/conversations/{conversation_id}/agent/stream
    Authorization: Bearer <device_token>
    Accept: text/event-stream
    Content-Type: application/json

    {"content":"请联网检索某个主题，或阅读本条消息中的公开网页链接"}

请求只接受 `content`；空白内容 422，UTF-8 超过 32 KiB 返回 413；会话不存在或不属于当前设备用户返回 404；未配置服务端 Key 返回 503。服务端从同一会话取最近 40 条 user / assistant 文本，再追加最新用户消息。

上游使用 DeepSeek Anthropic Messages API：

    POST https://api.deepseek.com/anthropic/v1/messages

请求声明 `deepseek-flash`、`deepseek_web_search` 和 `deepseek_read_url`，关闭 thinking，并设置 `safety_check: {"level":"high"}`。Key 通过 `x-api-key` 头从服务端进程内存读取，不返回客户端、不进入日志或 SQLite。

客户端 SSE 事件：

- `user_message`：用户消息已写入 SQLite。
- `stage`：正在搜索、读取网页或整理搜索结果。
- `delta`：assistant 文本增量。
- `citation`：安全验证后的 HTTP(S) 来源 URL / 标题。
- `completed`：assistant 消息完成并保存。
- `error`：安全错误说明和可选的部分回复对象。

用户输入和 assistant 回复沿用已有 messages 表。收到部分文本后发生断流、上游错误或客户端取消时，服务端尽力保存部分回答和已有引用；客户端停止后重新读取历史，以 SQLite 为准。

**首版限制必须明确：**

- 搜索和链接读取是 DeepSeek 服务端托管工具，客户端不执行工具；这是对话型只读联网模式，不是完整本地 Agent Runtime。
- `deepseek_read_url` 只识别本次最新用户消息中的 URL，最多考虑前 10 个不同链接；不会自动从早期聊天内容搜集旧 URL。
- 没有本地 Tool Registry、自定义工具执行循环、AgentRun / Step 持久化、断线恢复或审批队列。
- 不提供用户文件读取、Shell、任意代码执行、文件写入或外部账户操作。
- DeepSeek 官方将托管 Web Tools 定位为 Chatbot 能力；如要在自有 Agent 中进行通用搜索 / 抓取，应改接独立 Search / Fetch API，并按 SSRF / DNS rebinding / 内容大小等要求建立服务端安全层。

Server Tests 最终结果为 26 passed, 1 warning（[Run #50465966687](https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50465966687)）。用户已确认当前联网搜索可用，但搜索 / 网页读取仍由 DeepSeek 服务端执行。S-011 计划替换为手机本地 `web_search` / `web_fetch` 函数；未通过 Android 兼容性与许可证验证前，不切换现有接口。见 `docs/LOCAL_SEARCH_AND_WHITE_UI_PLAN.md`。

## 7. 后续自有 Agent / 语音接口（规划）

以下是后续规划，不代表当前服务已经提供：

- POST /api/v1/chat：普通聊天，SSE 返回文本增量。
- POST /api/v1/agent/runs：创建 Agent 任务。
- GET /api/v1/agent/runs/{id}/events：Agent 事件 SSE。
- GET /api/v1/agent/runs/{id}：读取运行快照。
- POST /api/v1/agent/runs/{id}/cancel：取消 Agent 任务。
- POST /api/v1/voice/asr：上传音频并代理 DeepSeek ASR。
- POST /api/v1/voice/tts：代理 DeepSeek TTS 音频流。

所有 API 使用稳定的错误结构，不能把 Python 异常、上游密钥或 DeepSeek 原始响应头暴露给客户端。

## 8. 数据模型与隔离

当前 SQLite 建立 users、paired_devices、conversations、messages 基础表。每次首次配对创建独立测试用户；所有会话查询按当前设备 user_id 过滤。消息表已建；用户与 assistant 消息都由服务端持久化，assistant 内容可由 S-009 普通聊天和 S-010 只读联网 Agent 接口生成。

测试数据库与生产 Supabase / Worker 完全隔离。测试账号和测试历史不自动上传、不自动合并到生产数据。

## 9. 网络与安全

- 当前默认服务地址为 http://127.0.0.1:8765，只用于同机开发；首选图形化 Android 服务端 App，Termux 为备用宿主。
- 开放局域网监听必须由用户主动配置，不允许默认绑定所有网卡。
- HTTP 开发链路不用于公网、真实个人数据或生产账号。
- 正式跨设备使用前必须设计 TLS / 证书指纹确认与令牌撤销流程。
- 不把 LAN 地址写死到 Release；服务地址应可配置。
- 当前 HTTP 明文例外必须在 UI / 文档中标明开发测试用途。

## 10. Windows 延后原则

Android / Termux 端到端闭环验收后，再制作 Windows 启动器和部署说明。核心服务端保持标准 Python / FastAPI / SQLite，平台特定代码只放启动、路径、进程和防火墙适配层。Windows 7 兼容性到该阶段单独验证，不影响当前 Android 开发。


## 11. Android 客户端接入行为（S-007 / S-009 / S-010）

- 配对成功后，App 将服务地址保存在应用私有偏好设置中；设备令牌继续使用 Android Keystore + AES-GCM 加密保存。
- App 重启后，如果本机存在设备令牌和服务地址，会直接进入会话列表并重新从服务端读取数据；旧版本未保存地址时回退到 `http://127.0.0.1:8765`。
- 会话列表支持刷新、新建、打开和删除；删除会话由服务端级联删除其消息。
- 会话详情读取历史；S-009 通过 SSE 接入普通聊天，实时显示 assistant delta，提供停止按钮；S-010 增加 Agent 模式与 stage / delta 状态显示；生成结束或停止后重新读取服务端历史。
- 受保护请求统一携带 `Authorization: Bearer <device_token>`。401 显示重新配对入口；404 提示会话不存在；连接异常与超时允许重试。
- S-007 已由用户在目标手机验收：服务启动、配对、消息读写与聊天 App 重启恢复均正常。S-008 图形服务端已获用户可用性确认。S-009 普通聊天已由用户确认可用。S-010 用户已反馈联网搜索可用，但搜索 / URL 阅读由 DeepSeek 托管；S-011 目标是把工具执行迁到 Android 服务端本地。

## 12. 认证模型信息接口（服务端 0.4.1）

请求：

    GET /api/v1/models
    Authorization: Bearer <device_token>

成功响应：

    {
      "items": [
        {
          "id": "deepseek-flash",
          "name": "DeepSeek Flash",
          "provider": "DeepSeek",
          "selected": true
        }
      ],
      "selection_supported": false
    }

接口只返回服务端当前配置的模型 ID、显示名和提供方，不返回 API Key、上游 URL 或其他敏感配置。当前服务端只配置一个模型，暂不支持客户端切换；后续接入多模型白名单后再扩展 items 和切换接口。未配对或令牌无效返回 401。

## 13. Assistant 消息 Token usage（客户端 0.5.8 / 服务端 0.4.2）

Assistant 历史消息在有真实 Provider usage 时额外返回：

    {
      "usage": {
        "input_tokens": 120,
        "output_tokens": 32,
        "total_tokens": 152,
        "cached_input_tokens": 40,
        "thinking_tokens": 6,
        "search_requests": 2,
        "fetch_requests": 1
      }
    }

- 普通 DeepSeek Chat Completions：使用最终包含 usage 的流式 chunk，读取 `prompt_tokens`、`completion_tokens`、`total_tokens`、`prompt_tokens_details.cached_tokens` 和 `completion_tokens_details.reasoning_tokens`。
- Agent DeepSeek Messages：以最终 `message_delta.usage` 作为整次请求的累计 usage；`input_tokens + cache_read_input_tokens` 为总输入，`output_tokens` 为输出，`output_tokens_details.thinking_tokens` 为思考 Token，`server_tool_use.web_search_requests / web_fetch_requests` 为工具请求计数。不要再把 `message_start` 初始 usage 加到最终累计值上。
- usage 持久化在 messages 表的 `usage_json` 列；旧 SQLite 启动时添加列，不删除已有数据。
- 未收到合法 usage 时，历史消息不返回 `usage` 字段，客户端不估算 Token 数；用户消息也不附加 usage。
- 逐条用量可在客户端回复下方查看。服务端聚合请求 / 费用 / 延迟趋势尚未实现，管理台显示“暂无统计”。

协议依据：DeepSeek 官方 [Anthropic API Streaming and Token Usage](https://api-docs.deepseek.com/guides/anthropic_api/)、[Web Tools Usage](https://api-docs.deepseek.com/guides/web_tools/) 和 [Messages API reference](https://api-docs.deepseek.com/zh-cn/api/create-message/)。

## 14. 本地日期工具、上下文容量与后台管理 API（候选 0.5.9 / 0.4.3）

### 本地 date_time

- 普通聊天与 Agent 的明确日期 / 时间意图都会先调用服务端 resolve_local_datetime；分支发生在 API Key 校验之前，不向 DeepSeek 发请求。
- 通过设备系统时区返回“今天 / 明天 / 昨天 / 后天 / 星期几 / 当前时间”。
- 普通聊天 / Agent 仍用既有 SSE 事件序列；stage 的 kind=date_time 标明本地时钟执行。
- 非日期意图不接管；“明天天气”仍走现有 Agent 联网流程。

### 模型上下文窗口

GET /api/v1/models 的 item 对 deepseek-flash 附加 context_window_tokens: 1000000。未知模型可返回 null；客户端不得猜测容量。

### 管理 API

- GET /api/v1/server/overview：SQLite 真实设备 / 会话 / 消息 / 回复数、累计 Provider usage、数据库大小、最近回复摘要、Provider 名称 / 模型 / 脱敏 Base URL / Key configured 布尔值。
- GET /api/v1/server/prompts 与 PUT /api/v1/server/prompts：读取 / 保存 chat_additional_prompt 和 agent_additional_prompt，写入 SQLite service_settings，单项最大 12,000 字符。
- 以上后台接口显式要求 request client IP 为 loopback；非本机来源 HTTP 403，即使以后把 Uvicorn listener 改为 LAN 也不开放。
- Provider Base URL 只回传 scheme / hostname / port，不返回 userinfo、密码或 API Key。

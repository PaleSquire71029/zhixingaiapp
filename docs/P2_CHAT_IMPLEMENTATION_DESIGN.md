# P2 普通 AI 聊天 — S-009 实施设计与验收

## 当前上下文

- S-008 图形化 Android 服务端 App 已完成代码、CI、Artifact 上传；用户在 2026-12-19 回复“可以用了”，确认图形服务端已可使用。此次未逐项记录设备锁屏、强制停止和电池管控矩阵，不将其描述为全部专项通过。
- 设计冻结时 Android 客户端基线为本地会话读写；S-009 后已加入 OkHttp SSE 回复展示和停止按钮。
- 设计冻结时服务端只有 SQLite 用户 / 设备 / 会话 / 消息存储；S-009 后已加入 DeepSeek provider、SSE endpoint 和 assistant 持久化。

## 唯一交付：S-009 — DeepSeek 普通文本聊天完整闭环

**最终状态（2026-12-19）：**实现与 Server / Android Client / Android Server App 三类 CI 已通过；用户随后确认普通 AI 聊天“可以用了”，S-009 用户侧验收已关闭。未逐项确认的长时间后台 / 锁屏矩阵不视为专项通过。最新状态见 docs/IMPLEMENTATION_STATUS.md 与 docs/NEXT_SESSION_HANDOFF.md。

目标：用户在 Android 聊天客户端发送消息后，服务端以用户配置的 DeepSeek API Key 调用模型，流式返回 assistant 内容；可停止生成；用户和 assistant 消息都落 SQLite；退出重进后历史完整。

### 产品边界

- 只做普通文本问答，不做工具调用、Agent、多模态图片、网页搜索、ASR / TTS、Pad、Windows。
- 只支持 DeepSeek OpenAI-compatible Chat Completions。
- 默认模型：`deepseek-flash`；UI 展示当前模型名称，第一版不做模型切换。
- 默认 API endpoint：`https://api.deepseek.com/chat/completions`，不允许客户端或普通 API 请求传任意上游 URL。
- 默认关闭 thinking（`thinking.type=disabled`），优先得到直接、及时的普通对话回复；后续另行设计思考模式。
- DeepSeek API Key 仅由独立图形服务端 App 控制台录入，并使用 Android Keystore + AES-GCM 加密保存。Key 不进客户端 APK、Git、SQLite、HTTP API 响应或日志。
- 服务端启动时由图形服务端从 Keystore 解密 Key，并作为参数交给 Python 进程内存；不写入环境变量 / 明文配置文件。更新 Key 后需停止再启动服务，确保新配置生效。
- Termux 备用宿主可从 `DEEPSEEK_API_KEY` 环境变量读取 Key；不得将 Key 写入仓库或启动日志。
- API Key 缺失时服务和旧的本地会话接口仍正常运行，只有聊天请求返回明确的 503 配置提示。
- 不自动代用户申请或购买 API Key；需要用户自行准备 DeepSeek API Key。

### API 契约

新增：
`POST /api/v1/conversations/{conversation_id}/chat/stream`

请求（Bearer 认证）：
`{"content":"用户输入"}`

校验：
- 仅允许 `content` 字段，拒绝客户端伪造 role / model / user_id / API key。
- 不能为空，UTF-8 内容上限 32 KiB。
- 必须归属已认证设备的用户；跨用户和不存在会话均 404。
- API Key 缺失时 503；上游鉴权、配额、限流或不可用错误映射为安全、可理解且不泄漏凭据的错误，不将完整上游响应原样返回。

SSE 数据帧使用 JSON data-only 事件，`type` 区分：
- `user_message`：服务端确认写入的用户消息对象。
- `delta`：增量文本字段 `content`。
- `completed`：最终 assistant 消息对象（若响应为空则 message 可为空）。
- `error`：安全错误摘要。

生成规则：
- 先取得 DeepSeek 成功的上游流响应，再把用户消息写入 SQLite 并向客户端发送 user_message 事件；上游无法接受请求时返回非 2xx，不制造“已发送”假象。
- 每收到一段 delta 就即时转发。
- 正常完成时写入一条 role=assistant 的完整消息，再发送 completed。
- 客户端停止 / 断开时关闭上游连接；若已有部分输出，将其保存为 assistant 消息，避免已生成内容丢失。
- 上游流中途故障时保留已有部分输出，并发送 error；不得保存 API Key、Authorization Header 或上游原始请求头。
- 对话上下文从该用户该会话历史构造，最多取最近 40 条消息，并追加最新用户消息。
- 不把系统提示和服务端配置伪装成客户端消息。

### 服务端 App 配置界面

- 在“知行 AI 服务端”控制台增加 DeepSeek API Key 配置区。
- 输入框为密码样式；显示已配置 / 未配置，不回显明文。
- 保存于 AndroidKeyStore AES-GCM 加密的应用私有偏好存储。
- 清除 Key 操作需要明确提示。
- 服务运行中禁用 Key 编辑；提示先停止服务再修改 / 保存，重新启动后生效。
- 服务器无 Key 时可继续启动和提供配对 / 历史接口，但聊天 API 明确返回模型未配置。

### Android 聊天客户端

新版客户端使用独立包名与旧版并存，不卸载旧版即可体验 SSE。旧版保留现有配对令牌与历史数据；新版初次配对后默认是一个新的用户空间，会话从新空间开始。旧历史继续由旧版客户端访问，服务端数据库已导入时两版可共用同一服务器。

- 在既有会话详情页接入 SSE。
- 用户点击发送后显示连接 / 生成状态，避免重复提交。
- 增量展示 assistant 回复；生成时提供“停止”按钮。
- 停止时取消 OkHttp Call / 关闭网络流，服务端保存已生成部分。
- 完成 / 停止 / 失败后重新读取该会话消息，确保 UI 以 SQLite 历史为准。
- 重启客户端后 assistant 回复与用户消息都能恢复。
- 401、404、模型未配置、上游错误、超时、网络断开有明确提示；API Key 不下发给客户端。

## 技术实现

- Python：将 `httpx` 纳入服务端运行依赖，`AsyncClient.stream` 调用 DeepSeek Chat Completions；FastAPI `StreamingResponse` 输出 SSE。
- 服务端共享 `server/app` 代码，Termux 与 Chaquopy 图形服务端共用同一 API 实现。
- 图形服务端：新增 Keystore-backed secret store；前台服务启动时从密钥存储读取 Key 并传给 `server_host.start`；Python 仅在内存持有。
- Android 客户端：增加 OkHttp streaming client，并保留现有 API methods。
- SQLite：继续使用既有 messages 表（role=user / assistant），不新增敏感 Key 字段，不改变旧数据库格式。

## 完成条件（全部满足才关闭 S-009）

1. 图形服务端 UI 能安全保存 / 清除 DeepSeek API Key；源码、APK、SQLite、日志不含 Key 明文。
2. 缺失 Key 时聊天请求返回可读的 503，旧会话 / 消息管理 API 继续工作。
3. mock provider 自动化测试覆盖流式 delta、user / assistant 持久化、错误、权限隔离、空白和超长内容。
4. Android 客户端可发送文本、实时显示 delta、停止生成并重新读取历史。
5. 正常生成的 assistant 消息退出重进后可恢复；停止生成时已产生的部分回复仍保存。
6. Server Tests、Android Client CI、Android Server App CI 全部通过，并上传新的客户端与服务端 APK Artifacts。
7. 设备验收另列：安装可并存的新版服务端与聊天客户端；从 Termux 数据库导入后确认旧客户端历史仍可读；在新版服务端录入真实 Key；用新版客户端新建会话、发送消息、确认流式返回、停止一条回复、重启聊天页恢复新历史；本地 Key 不出现在聊天客户端 / Git / 日志。

## 不做

- 不新增 S-010 等拆分步骤；如遇到真实依赖阻断，须在日志说明再处理。
- 不实现 Agent / function tools、网页搜索、多模态 / 图片、联网插件、语音、Pad、Windows。
- 不在 CI 或测试中使用真实 DeepSeek Key；所有 provider 测试必须 mock。
- 不把 API Key 放在 Android 聊天客户端或任何 HTTP response。

## 官方接口依据（核对日期：2026-12-19）

- Chat Completions: `POST /chat/completions`，支持 `stream=true`，以 SSE data-only frames 发送增量并使用 `data: [DONE]` 结束。
- OpenAI-compatible base URL：`https://api.deepseek.com`。
- 当前默认模型名：`deepseek-flash`（DeepSeek V4.1 Flash 1214）。


## 验收关闭补记（2026-12-19）

用户在后续开发对话中确认“可以用了”。该反馈对应 S-009 普通 AI 聊天新版，故关闭 S-009 用户侧验收。此前本设计文档记录的真实 Key / 手机联调待办已完成，不再作为当前交接点。当前唯一接续点已转为 S-010 首版只读联网 Agent 设备验收。

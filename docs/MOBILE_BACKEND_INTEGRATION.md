# Android 与后端接入契约

> 日期：2026-12-19；测试阶段契约草案，接口路径需随实现测试固化。

## 1. 测试拓扑

Android 手机 / Pad → 用户局域网中的 zhixingai-server → DeepSeek 官方 API。

LAN 服务负责模拟 Worker 职责：接收 App 请求、验证配对身份、代理模型请求、保存测试账号 / 会话 / 消息 / Agent 运行记录、提供 SSE 和语音代理。DeepSeek 模型推理仍在 DeepSeek 云端进行。

LAN 服务使用独立 SQLite 测试库。不得把生产 Supabase 数据库、生产用户或生产 Worker Secret 混入测试配置。

## 2. DeepSeek 接入

- 官方 API Base URL：https://api.deepseek.com。
- 服务端保存 DEEPSEEK_API_KEY，App 不知道密钥。
- 使用官方当前可用模型 ID，通过环境配置选择，不把易变模型名散落在客户端。
- 优先使用官方工具调用能力；对接 smolagents 时先做请求 / 响应协议适配和回归测试。
- API 错误需映射为客户端稳定错误码，不回显密钥或上游响应头。

DeepSeek 官方文档列有工具调用、JSON 输出和 Responses API。模型 / API 参数随官方版本更新，实施时再次核对兼容表。

## 3. LAN API 草案

- POST /api/mobile/pair：使用服务端屏幕显示的一次性配对码注册设备。
- POST /api/chat：普通聊天请求，SSE 返回文本增量。
- GET /api/conversations：读取当前测试用户会话列表。
- POST /api/conversations：创建会话。
- GET /api/conversations/{id}/messages：读取消息。
- DELETE /api/conversations/{id}：删除会话及关联测试数据。
- POST /api/agent/runs：创建 Agent run。
- GET /api/agent/runs/{id}/events：SSE 事件流，支持 Last-Event-ID。
- GET /api/agent/runs/{id}：读取运行快照。
- POST /api/agent/runs/{id}/cancel：取消运行。
- POST /api/agent/runs/{id}/approvals/{approval_id}：批准 / 拒绝待确认动作。
- POST /api/voice/asr：音频上传并代理 DeepSeek ASR。
- POST /api/voice/tts：文本转语音，代理 DeepSeek TTS 音频流。

以上均为本项目建议路径，不代表现有 Worker 已提供这些 API。测试接口应带 API 版本字段并有 OpenAPI 描述。

## 4. LAN 配对和请求认证

1. 服务端首次启动生成随机配对码，并在本机控制台显示；用户主动输入到 App。
2. 配对成功后服务端为设备生成独立随机 token；支持设备列表、撤销和重新配对。
3. Token 只存 Android Keystore 加密保护的本地存储，服务端仅存哈希。
4. 优先 HTTPS；开发自签证书要提供可信安装 / 指纹核验流程。若临时使用 HTTP，仅允许隔离测试网络并明确显示不安全状态，不用于公网。
5. 默认监听指定 LAN 网卡，拒绝公网网卡；服务端防火墙仅放行信任子网。
6. 配对码短时有效且单次使用；配对、登录、API 请求均限流。

## 5. 历史数据模型

测试库至少包含 users、paired_devices、conversations、messages、agent_runs、agent_steps、tool_calls、approvals。每条记录带 user_id、product_id 和会话关联；所有读写按认证上下文过滤。测试产品 ID 使用独立测试命名空间（例如 zhixing-ai-dev），不得依赖旧 Worker 对未知 ID 的回退逻辑。

未来接生产时再评估 zhixing-ai 账号 / 历史迁移。测试库不自动同步生产历史，也不宣称是云历史。

## 6. SSE 与取消

SSE Parser 需处理 UTF-8 跨 chunk、CRLF / LF、多 data 行、event ID、断流、超时、重复事件和取消。客户端用 sequence 去重，重连时恢复 run 状态。取消操作必须由服务端中断模型流和当前工具请求。

## 7. 语音 API 流程

- App 录制 PCM/WAV 或 Ogg Opus，上传 LAN /api/voice/asr。
- LAN 服务端将文件转发到 DeepSeek /v1/tools/asr，返回识别文本；ASR 是整段上传、整段返回，不支持流式识别。
- 识别文本进入 /api/chat 或 /api/agent/runs。
- 最终答复文本交给 /api/voice/tts，服务端代理 DeepSeek /v1/tools/tts；按音频块流式传回 App。
- 支持停止录音、停止播放、取消当前请求；断流音频不得作为成功结果保留。
- 服务端限制录音时长、上传体积、并发和调用额度；不默认长期保存原始录音。

## 8. 后续生产迁移

LAN API 与旧 Worker 的兼容层应隔离于业务逻辑，采用 Repository / Adapter。未来可把 SQLite Adapter 替换为 Supabase / 云历史 Adapter，把 LAN 配对替换为正式移动端身份认证，把本地模型代理替换为生产 Worker；迁移必须通过同一契约测试。禁止直接把 LAN 地址写死进正式 Release。

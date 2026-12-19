# 局域网测试服务端方案

> 日期：2026-12-19；状态：架构规划，尚未实现。

## 1. 目标

先搭一个在开发电脑 / NAS / 小型主机上运行的 LAN 服务，供 Android 手机和 Pad 连接。它在开发阶段模拟原 Worker 的请求代理、账号 / 会话和云历史能力，同时在服务端本地运行 Agent。这样可以先把 App、Agent、历史和语音端到端跑通，不依赖现有生产 Worker 或 Supabase。

**边界：** 这是本地测试服务，不是真正的云服务。Agent 编排和工具在 LAN 主机执行；DeepSeek 模型推理、ASR、TTS 仍通过互联网请求 DeepSeek 官方 API。

## 2. 推荐技术栈

| 层 | 首选 | 用途 |
|---|---|---|
| HTTP / SSE | Python FastAPI + Uvicorn | API、流式响应、OpenAPI |
| Agent | Hugging Face smolagents ToolCallingAgent | 模型工具调用循环 |
| 工具协议 | 本地 Tool Registry，后续可接 MCP | 白名单工具适配 |
| DeepSeek | 官方 API + OpenAI SDK 兼容适配 / 自定义 Model Adapter | 文本、工具调用、ASR、TTS |
| 测试数据库 | SQLite + SQLAlchemy / SQLModel | 用户、设备、会话、消息、Agent 运行 |
| 迁移 | Alembic | 数据库结构版本管理 |
| 部署 | Docker Compose；另提供 Python venv 启动方式 | 一键本地运行 |
| API 契约 | OpenAPI + pytest | 接口和回归测试 |

smolagents 首选 ToolCallingAgent，不启用 CodeAgent。先用最小 PoC 验证 DeepSeek 当前工具调用格式与框架适配。如果适配成本高或无法可靠恢复，Agent loop 可用少量自有代码实现，保留工具协议和测试。

## 3. 服务模块

- api：pairing、chat、conversations、agent runs、voice。
- auth：一次性配对码、设备 token、撤销与限流。
- chat：DeepSeek 模型适配、消息组装、SSE。
- agent：Agent Runtime、run 状态机、工具策略、事件总线。
- tools：web_search、web_fetch、file_read 等白名单工具。
- storage：SQLite Repository、迁移、数据保留和导出。
- voice：ASR / TTS 代理、音频格式校验与流控。
- config：环境变量配置、启动检查和密钥加载。

## 4. 数据表

users、paired_devices、conversations、messages、agent_runs、agent_steps、tool_calls、approvals。可选 voice_sessions 只保存会话元数据，不保存原始录音。

所有查询按配对设备所属用户隔离；数据库默认只存测试数据。为 SQLite 设置外键、合理索引、迁移版本与可选备份。

## 5. API 行为

参考 MOBILE_BACKEND_INTEGRATION.md 的端点。普通聊天兼容 Worker 式 SSE；会话和历史使用 REST；Agent 通过 run + event stream；语音走独立 ASR / TTS 代理。

API 响应结构需要统一 request_id、error.code、error.message 和可重试标志。客户端不依赖 Python 异常或 DeepSeek 原始错误结构。

## 6. 安全与网络

- 服务默认只绑定 localhost 或明确选择的 LAN IP，不自动监听 0.0.0.0。
- 若启用 LAN 访问，必须使用短时一次性配对码和每设备 token；服务端仅存 token 哈希。
- 优先 HTTPS；开发自签证书要提供可信安装 / 指纹核验流程。不能把“同 Wi-Fi”当作安全认证。
- 不做路由器端口映射、不暴露公网、不把管理面板开放给整个子网。
- DeepSeek Key 通过服务器环境变量注入，配置文件加入 gitignore；启动时检查是否泄漏到日志。
- 配对、聊天、Agent、ASR、TTS 均限流并限制请求体积、音频时长、并发和任务预算。
- Web Fetch 实施 SSRF 防护；文件解析有大小 / 类型 / 解压限制。
- Agent 工具权限由服务端策略决定，不由模型或客户端声明。

## 7. 测试闭环

1. 服务启动并输出 LAN 地址和配对码。
2. 手机 / Pad 输入配对码。
3. 新建会话，完成 DeepSeek 文本对话。
4. 历史写入 SQLite，退出重进后可读取。
5. Agent 触发一个只读工具，App 实时显示步骤。
6. 用户取消 Agent，服务端确实停止运行。
7. 录音经 ASR 转文本，DeepSeek 回复后经 TTS 播放。
8. 服务重启后历史仍在，未完成 run 按中断策略处理。

## 8. 生产迁移原则

业务层不得直接依赖 SQLite、LAN token 或本地 URL。统一 Repository / Model Provider / Auth Provider 接口。后续替换为 Supabase、Worker、正式账号和云端 Agent 服务时，保留相同契约测试，逐步切换 Adapter。测试数据不自动上传或合并到生产云历史。

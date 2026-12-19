# Agent 架构与安全设计

> 日期：2026-12-19；S-010 provider-managed 只读联网模式已实现并由用户确认可用；S-011 本地搜索工具 / 白色 UI 正在规划；自有 Agent Runtime 其余设计仍属后续架构。

## S-010 已交付能力与边界

当前客户端聊天页有独立 Agent 按钮，服务端接口为 `POST /api/v1/conversations/{id}/agent/stream`。首版通过 DeepSeek Anthropic Messages API 的 provider-managed `deepseek_web_search` 和 `deepseek_read_url` 提供对话型只读联网能力，模型自行判断是否搜索 / 阅读；服务端转发进度、回答和来源，保存 user / assistant 消息并支持取消 / 部分回答保留。请求启用 `safety_check.level=high`。

这不是本地 Agent Runtime。DeepSeek 官方说明托管 Web Tools 是面向 Chatbot 的对话工具；通用自有 Agent 应使用单独的 Search / Fetch API。URL 阅读只解析最新 user message 中最多前 10 个不同 URL。当前不具备自有 Tool Registry、AgentRun / Step 记录、用户审批、断线恢复、文件读写、Shell 或任意代码执行。网页结果仍是不可信数据，不能覆盖 system prompt。

S-010：Server Tests 26 passed, 1 warning；Android Client / Android Server App CI success。用户确认当前联网搜索可以用，但搜索 / 抓取由 DeepSeek 托管执行；这不等于本地搜索引擎已实现。下一步按 `docs/LOCAL_SEARCH_AND_WHITE_UI_PLAN.md` 验证 Android 本地引擎候选。

## S-011 目标架构：手机本地搜索工具

S-010 现状与 S-011 目标必须区分：

- S-010 使用 DeepSeek provider-managed `deepseek_web_search` / `deepseek_read_url`；搜索与 URL 读取由 DeepSeek 服务端执行。
- S-011 目标是让搜索引擎、网页读取、来源清洗和工具预算运行在用户自己的 Android 图形化服务端 App 中。DeepSeek 只做模型推理与 function tool selection。
- 优先验证 RustXNG 本地元搜索引擎，目标只绑定 loopback；其 Standard profile 使用公共 API / RSS / JSON 来源，不要求单独 provider API Key。Android ARM64 构建和运行仍未验证。
- RustXNG 是 AGPL-3.0-or-later，合入前必须审核许可证、NOTICE、上游归属和源码提供义务。
- 若 S-011 通过，DeepSeek function tool schema 提供 `web_search` / `web_fetch`；模型返回工具调用后由服务端白名单调度器执行本地函数，再把限长、已清洗的结果以 tool message 回传模型。
- 外网搜索仍会访问搜索来源和网页；“本地”是工具宿主在手机，不代表离线或自带全网索引。

S-011 完整验证条件、回退原则与白色 UI 方向见 `docs/LOCAL_SEARCH_AND_WHITE_UI_PLAN.md`。

## 1. 部署形态

Android App 目前连接同机图形化服务端的 loopback API；未来跨设备访问须另行设计可信 LAN / TLS。服务端包含 API / Worker 兼容层、会话与历史存储、Agent Runtime、工具注册表、本地搜索适配器和 DeepSeek API Adapter。

Agent 编排和本地工具运行在 Android 手机服务端进程体系内；DeepSeek 模型推理仍调用云端官方 API。因此目标架构是“手机本地 Agent / 搜索工具 + 云端模型”，不是完全离线 AI。

## 2. 开源框架选择

后续自有 Agent Runtime 可先评估 Hugging Face smolagents 的 **ToolCallingAgent**，并验证与 DeepSeek 的兼容性；但不要把当前 provider-managed Web Tools 误认为已经接入了 smolagents 或自有 Tool Registry。

**首版不启用 smolagents CodeAgent 或任意 Python 执行。** smolagents 文档明确提醒其 LocalPythonExecutor 不是安全沙箱；即使使用 CodeAgent，也必须使用隔离沙箱。首版使用显式 ToolCallingAgent + 自有 Tool Registry + 参数 Schema + 服务端授权策略。

框架不是安全边界。工具执行、用户审批、预算、运行持久化和审计由本项目的确定性服务层控制。若原型证明 smolagents 不适合恢复 / 事件流，可保留工具定义与协议，自建精简的 tool-calling loop，不为使用框架而牺牲可控性。

## 3. Agent 运行循环

1. LAN API 验证配对令牌、用户、产品 ID、会话归属和预算。
2. 创建持久化 run，并分配幂等 request ID。
3. 将用户输入、允许的历史和工具定义提交给 DeepSeek。
4. 普通文本增量推送给 App。
5. 工具调用意图先经白名单、Schema、权限和预算检查。
6. R0/R1 只读工具按策略执行；有副作用的工具暂停并等待明确批准。
7. 工具结果限制长度、结构化、脱敏后交还模型。
8. 直到完成、取消、超时或预算耗尽。
9. 保存必要运行状态与步骤摘要，允许客户端重连恢复。

## 4. 工具权限等级

| 等级 | 类型 | 默认策略 |
|---|---|---|
| R0 | 模型纯推理 | 直接进行 |
| R1 | 公开网页搜索 / 读取 | 校验目标和响应后可自动执行 |
| R2 | 用户主动选择的附件 | 用户选择并授权后读取 |
| R3 | 写入用户工作区 / 覆盖文件 | 执行前确认 |
| R4 | 对外发送、发布、购买、删除、修改第三方数据 | 必须逐次确认；首版默认禁用 |

批准绑定一次性 approval ID、具体工具调用和参数摘要。参数变化后批准失效。拒绝、取消或超时都不得执行。

## 5. 首批工具

- Web Search：通过服务端工具适配器检索并返回有限结果和来源。
- Web Fetch：仅 HTTP(S)，校验 DNS / 重定向，阻止 localhost、私网、链路本地、云元数据地址和 DNS rebinding；不执行网页脚本。
- User File Read：仅读取用户在当前会话主动选择的文件；校验 MIME、真实文件类型、大小和页数。
- 未来工具必须单独登记权限、参数 Schema、超时、响应上限、调用次数、风险等级和审计方式。

网页、文件和工具结果均是不可信数据，不得覆写系统指令或扩大工具权限。

## 6. 运行与事件模型

AgentRun、AgentStep、ToolInvocation、ApprovalRequest 持久化在 LAN 数据库。SSE 事件包括 run.started、plan.updated、assistant.delta、tool.started、tool.completed、approval.required、run.paused、run.completed、run.failed、run.cancelled、usage.updated。每个事件带 run ID 与递增 sequence，支持断线恢复和去重。

## 7. 安全底线

- DeepSeek API Key 只存在 LAN 服务端环境变量 / Secret 文件，不写入 Android APK、日志或数据库明文。
- LAN 配对令牌随机生成、可撤销、可轮换；不同设备可单独授权。
- 默认只绑定 LAN / localhost，不开放公网监听；防火墙只允许用户信任的子网。
- 即使在家庭 / 测试网络也要鉴权，不能把“在局域网”当作授权。
- 不提供任意命令执行、任意路径读写、任意 Python 执行。
- Web Fetch 防 SSRF，文件解析防路径穿越 / 压缩炸弹 / 伪装 MIME。
- 限制模型轮次、工具次数、并发、超时、Token 和单次任务成本。
- 日志记录必要元数据，避免写入完整语音、文件内容和敏感参数。
- 用户可以取消 run；取消要传播到模型流和工具请求。

## 8. 语音与 Agent 协作

语音识别文本作为普通用户消息进入同一会话 / Agent 管线。语音输出只朗读最终答复或用户选定的步骤摘要，不默认把所有内部工具事件逐条朗读。Agent 执行时语音界面需可见当前阶段，并允许用户语音或触控取消；首版语音控制命令应限制在明确白名单（停止、继续、重复、结束），不能仅凭模糊识别批准高风险操作。

## 9. 数据和恢复

LAN SQLite 用于测试账号、会话、消息、Agent run、步骤、工具调用与审批记录。数据库迁移必须有版本号、索引、外键和备份说明。历史 API 尽量保持 Worker 兼容语义，但测试库与生产 Supabase 完全隔离。

Agent 恢复由 run 状态机实现，不依赖框架进程内存；服务重启后，运行中的任务标记为 interrupted，只有确认可安全重试的步骤才可恢复，禁止自动重复执行非幂等工具。

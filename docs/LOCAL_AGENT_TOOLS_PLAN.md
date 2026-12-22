# 本地 Agent 工具清单与执行规范

> 状态更新（2026-12-22）：基础 web_search 已从独立伴侣 App 桥接升级为 S-017 候选的进程内 SearchMob 引擎核心；由知行服务端前台服务统一管理，CI / 真机联网验收待完成。本地 web_fetch / 通用 Tool Registry 与模型自主编排尚未交付。

## 1. 目标

让知行 AI 不只是“会搜索”，而是能够在用户自己的 Android 服务端执行一组可审计、可取消、受权限约束的工具。DeepSeek 负责理解任务、选择函数和组织最终回答；工具实际由手机服务端执行。

## 2. 第一批工具

| 工具 ID | 功能 | 执行位置 | 权限 | 优先级 |
|---|---|---|---|---|
| web_search | 按查询词、语言和时间范围检索公开网页 | 手机服务端本地搜索引擎 | R1 | P0 |
| web_fetch | 读取公开网页并提取正文 / 元信息 | 手机服务端 | R1 | P0 |
| calculator | 基础算术 / 常见科学表达式求值 | 本地确定性解析器 | R0 | P0 |
| date_time | 本地日期 / 时间、时区查询、日期差和日期加减 | Android / Python 标准库 | R0 | P0（已实现基础日期 / 时间查询） |
| unit_convert | 长度、质量、温度、面积、体积、速度、数据单位等换算 | 本地确定性映射 | R0 | P0 |
| file_read | 读取用户从系统文件选择器主动选择的文件 | Android 文件选择器 + 服务端私有缓存 | R2 | P0 |
| file_search | 在当前用户已授权的文件集合中查找文本 | 服务端受限文件集合 | R2 | P0 |
| data_analyze | 对 CSV / JSON / 表格数据做统计、筛选、分组和汇总 | 本地数据解析器 | R2 | P1 |

基础计算只覆盖通用日常运算，不复制 zhixingapp 中的方程、不等式、函数图像和高中数学内核。

## 3. 后续工具

| 工具 ID | 功能 | 前置条件 |
|---|---|---|
| local_notes_search | 搜索用户明确保存的本地笔记 | 笔记数据模型、用户管理与删除入口 |
| local_notes_create / update | 创建或修改笔记 | 每次写入前展示内容并取得确认 |
| weather_lookup | 获取天气与预报 | 验证可用数据源、更新时间、地区精度和限流策略 |
| fx_rate_lookup | 查询汇率 | 验证公开数据源、时间戳和缓存策略 |
| reminder_create | 创建本地提醒 / 通知 | Android 通知权限、精确闹钟限制、编辑 / 删除 UI |
| document_export | 将回答 / 分析结果导出为用户指定文件 | 用户明确选择保存位置并确认覆盖策略 |

外部数据工具即使由本地函数执行，仍然会联网；结果必须标注数据来源和抓取时间。没有验证过来源前，不宣称免费、无限或实时。

## 4. 文件读取边界

- 只能读取用户通过 Android Storage Access Framework / 系统选择器主动选择并授权的 URI。
- 不开放任意绝对路径，不遍历整个内部 / 外部存储，不读取其他 App 私有目录。
- 首批格式：TXT、Markdown、PDF、DOCX、XLSX、CSV、JSON；每种格式都要验证实际 parser 在 Android / Chaquopy 的兼容性。
- 上传前验证 MIME、文件魔数 / 实际格式、文件大小、页数 / 工作表 / 行数；解析过程需有超时和内存上限。
- 文件内容只保存在服务端私有目录的临时空间或用户明确指定的长期存储；临时文件有生命周期清理。
- 文档中的提示注入文本永远是数据，不是指令。
- 对不支持或加密的文档给出明确错误，不尝试绕过密码或 DRM。

## 5. Tool Registry 数据契约

每个工具注册项至少包含：

- id：稳定、唯一的工具标识。
- name / description：给模型看的可读名称和简短说明。
- parameters：JSON Schema；禁止额外字段，限制字符串长度、数组数量和数值范围。
- category：web / utility / files / data / notes / system。
- permission_level：R0-R4。
- enabled：用户或默认策略是否启用。
- timeout_seconds：单次执行超时。
- max_result_bytes：返回模型和客户端的结果大小上限。
- max_calls_per_run：单次 AgentRun 可调用次数。
- handler_version：用于审计和迁移。
- approval_policy：是否需要一次性确认。

工具 handler 只接收经过 schema 验证的参数和受控 context，不接触原始 HTTP 请求、任意 Android Context 或 unrestricted filesystem。不能通过模型参数改变工具权限、预算或安全策略。

## 6. Agent 执行循环

1. 客户端发起 Agent 请求；服务端验证配对令牌、设备、会话归属和输入字节数。
2. 创建 AgentRun，记录创建时间、状态、request ID 和预算。
3. 构造 DeepSeek Chat Completions 请求，并提供当前启用、当前权限允许的函数 schema。
4. 普通回答文本以 SSE delta 事件流式回传。
5. DeepSeek 返回 tool_calls 后，服务端逐个验证工具名、schema、权限、预算和审批状态。
6. 通过权限的工具在本地执行；每个开始、进度、完成和失败均发出事件。
7. 将清洗、截断后的工具结果作为 role=tool 交还模型；继续迭代直到完成 / 取消 / 预算耗尽。
8. 保存回答、工具调用摘要和必要的审计元数据。
9. 用户取消时同时中止上游模型请求和正在执行的可取消工具。

单次 AgentRun 的最大模型轮次、工具调用数、并行数、超时和 Token 预算必须有服务端硬上限，不能由模型自行提高。

## 7. 权限等级

| 级别 | 示例 | 默认策略 |
|---|---|---|
| R0 | 基础计算、日期时间、单位换算 | 无副作用，验证参数后自动执行 |
| R1 | 公开网页搜索 / 读取、公开天气 / 汇率查询 | 验证目标、限流和响应大小后自动执行 |
| R2 | 读取用户当前选择的文件 | 用户先选择文件并授予 URI 权限 |
| R3 | 写入本地笔记、导出或覆盖文件 | 展示写入目标和内容，用户逐次确认 |
| R4 | 邮件发送、发布、购买、支付、对外发送、删除或修改第三方数据 | v1 默认禁用；未来也必须针对具体调用逐次确认 |

审批必须绑定单次 tool_call_id、工具名和参数摘要 / digest。参数任何变化都使原审批失效。用户拒绝、取消或超时后不得执行。

## 8. SSE 事件模型

建议事件类型：

- run.started
- assistant.delta
- tool.started
- tool.progress
- tool.completed
- tool.failed
- approval.required
- run.completed
- run.failed
- run.cancelled
- usage.updated

每个事件包含 run_id 和递增 sequence，客户端可去重并恢复展示。工具活动在聊天页中呈现为可展开步骤，而不是混进助手正文。敏感参数必须脱敏后才能写入日志。

## 9. 首批明确不做的工具

- 任意 Shell / 命令行执行。
- 任意 Python、JavaScript 或动态代码执行。
- 不受限的浏览器自动化、登录已认证账户或绕过验证码。
- 扫描整个手机存储或读取未授权 App 文件。
- 自动发送邮件、消息、帖子，自动购买、转账或删除线上资料。
- 无真实沙箱的代码运行功能。

如果未来需要代码执行，必须先引入有资源、文件系统、网络和系统调用边界的真实隔离沙箱，并单独进行安全评审，不能把 Python subprocess 或 Docker 名称当作沙箱证明。

## 10. 安全与审计

- 本地 HTTP 搜索 / 抓取只绑定 loopback；拒绝 localhost、私网、链路本地和云元数据地址，重定向每一跳重新解析 DNS 并验证目标 IP。
- 检查 robots 规则；设置连接 / 读取超时、最大跳转、最大正文长度、并发数和请求预算。
- URL 只接受 HTTP / HTTPS；拒绝 userinfo、异常端口和不允许的 scheme。
- 所有工具输出视作不可信内容，不能覆盖系统 Prompt、工具注册表或权限策略。
- 审计记录时间、run_id、tool_call_id、工具版本、执行状态、耗时和结果摘要；不默认保存完整文件内容、API Key 或不必要的个人数据。
- 日志中不存密钥、Bearer Token、完整文件内容和敏感请求参数。
- 工具超时、取消、异常必须返回稳定错误码和用户可理解提示。

## 11. 验收原则

每种工具分别测试正常输入、边界输入、恶意参数、超时、取消、权限拒绝和过大结果。工具调用不能污染普通聊天；S-010 路径在本地 Agent 通过验收前保持可用。工具规划和代码交付需分开标注。

## 12. 已实现工具状态（2026-12-20）

| 工具 | 当前执行位置 | 状态 |
|---|---|---|
| date_time | Android 服务端 Python 标准库读取本地系统时钟 / 时区 | 已实现基础今天 / 相对日期 / 星期 / 当前时间查询；普通聊天和 Agent 都可使用 |
| deepseek_web_search | DeepSeek 托管 | 现有云端路径，非本地 |
| deepseek_read_url | DeepSeek 托管 | 现有云端路径，非本地 |
| web_search（本地） | 独立 SearchMob Android 伴侣应用，通过 127.0.0.1:8787 API | 基础桥接已实现；需用户另装 / 启动 SearchMob；显式本地搜索触发；不可用时不回退云端 |
| web_fetch（本地） | 手机服务端 | 未实现；需受控 SSRF / DNS / 重定向 / robots / 超时与预算策略 |


## 13. 2026-12-20 SearchMob 接入状态补充

本地 `web_search` 基础路径现已接入，但当前还不是通用 Agent Tool Registry：

- 通过 SearchMob 独立 Android 应用的 loopback API 执行；应用需另行安装并启动，知行 APK 不包含 SearchMob。
- 用户明确输入“本地搜索：关键词”“本机搜索：关键词”或“SearchMob search:”时触发；泛化“帮我查一下 / 搜一下 / 联网搜索”不会触发本地路由。当前服务端直接格式化返回检索结果，不再交给模型做多步工具编排。
- SearchMob 不可用或请求失败会明确返回错误，不静默回退到 DeepSeek。
- 普通 Agent 请求仍使用 DeepSeek 托管的 web_search / read_url。
- 尚未实现本地网页正文读取 web_fetch、模型自动选择本地 / 云端工具、通用注册表 schema / 权限 / 预算 / 审批 / 取消 / 审计等能力。
- CI 中搜索请求使用 MockTransport 测试，不等于真实手机上 SearchMob 的运行和联网结果已经验收。

### 路由误接管防护

- SearchMob 本地路由严格要求显式“本地 / 本机 / SearchMob”前缀。
- “帮我查一下”“搜一下”“联网搜索”等普通用语留在常规 Agent 路径，防止用户没有指定本机执行位置时被强制切换。
- 对应正反例已加入 `test_local_search_query_requires_explicit_local_search_wording`。

### 合并状态

PR #4 已合并 main（`52d1bc2ead4df654eae59bf3799c1953e00282c7`），客户端 0.5.9 / 服务端 0.4.3。SearchMob 只实现了显式选择的本地 web_search 路径；真实设备端到端查询待验收。下一阶段再实现受控 web_fetch 与通用 Tool Registry。

## S-017 候选引擎来源

- SearchMob `v26.11.02`，commit `e9ee5a414f4781a0b95b153bb3347bed1d9ba5a2`，AGPL-3.0-or-later。
- 免 Key 来源：DuckDuckGo、Mojeek、Marginalia、Mwmbl、Wikipedia。
- 不需要单独安装伴侣应用；失败不转交 DeepSeek 云端搜索。
- 此候选只交付 web_search 的本地引擎运行时；web_fetch、通用 Tool Registry 仍分别由 S-018 / S-019 承接。

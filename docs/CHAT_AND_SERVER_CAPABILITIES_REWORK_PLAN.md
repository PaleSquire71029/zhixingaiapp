# 知行 AI 客户端与服务端能力重构计划

> 日期：2026-12-20  
> 基线：main `53550c2b86aa999a0bb18a645bcd7c59aa5f1151`；Android 客户端 0.5.9 / versionCode 14；图形化 Android 服务端 0.4.3 / versionCode 7。  
> 目标：解决真机截图暴露的统计面板占位、聊天滚动 / 流式卡顿和 UI 功能不完整问题；将 SearchMob 搜索内核并入知行服务端 APK；把剩余本地工具和服务端管理能力做成可验证、可关闭、可审计的正式功能。

## 1. 现状核对（基于 main 代码）

### 客户端

- `DshWorkspaceScreen.kt` 在 Scaffold 的 `bottomBar` 中无条件渲染 `DshUsageContextPanel`。无论用户是否需要统计，它都会占用输入区下方的大块空间；目前没有关闭入口，也没有持久化显示偏好。
- 流式状态约每 80ms 刷新一次；`LaunchedEffect(streamingLength)` 随每次文字长度变化执行 `scrollToItem`。此外消息数量 / Agent 活动步骤变化时还会触发 `animateScrollToItem`。这使“文字更新”和“列表滚动动画”耦合。
- 消息列表已有稳定 message ID，但没有为消息类型声明 `contentType`；每次状态更新还会重建过滤后的消息列表。
- 最终助手消息使用 `MarkdownText`；流式文本采用轻量显示是正确方向，但尚无 SimpleChat 的大消息分页渲染和更完整的消息交互层。
- 设置卡、抽屉和基础 Markdown 已移植；SimpleChat 的完整消息列表、流式锚点、上下文统计后台计算、大消息阅读等性能设计并未整体采用。

### 服务端 / 本地搜索

- 当前 FastAPI 服务端运行于手机本机 8765；Android `ServerForegroundService` 负责启动、停止、保活和通知。
- 本地搜索目前通过 Python HTTP 客户端请求另一个独立 SearchMob App 的 `127.0.0.1:8787`。两个 App 必须同时安装并启动；这是当前“本地搜索用不了”的主要部署负担。
- 当前搜索路由主要靠用户输入“本地搜索：”前缀触发；普通 Agent 仍使用 DeepSeek 托管的网页搜索 / 读取，不是知行本地工具。
- `agent.py` 尚无通用本地 Tool Registry。日期工具只是一个直接意图分支；计算器、单位换算、本地网页读取、文件 / 数据工具均未形成可扩展的受控工具执行体系。
- 服务端控制台已有总览、模型/API、提示词/Agent、调用记录、安全备份五个分区，但工具设置、运行诊断、搜索引擎配置、调用审计和备份恢复仍不完整。

## 2. 参考项目与复用边界

### SimpleChat

参考：[Pokanshuu/Simple-Chat](https://github.com/Pokanshuu/Simple-Chat)，当前检查的 main 提交 `754c8855fe0d237882b15aaa00a58db2b9431af6`，上游许可证 MIT。

重点复用 / 适配的不是它的 Provider、Room 数据库或账户层，而是：

- 消息列表使用稳定 key 和 contentType，避免无关消息重复布局。
- 流式回答采用稳定列表锚点：流式尾项增高时尽量不移动历史内容；只在用户主动发送、明确回到底部或初次载入时滚动。
- token 增量节流合并；磁盘 checkpoint 和上下文统计放在后台 / 防抖执行，不随每个 token 重复计算。
- 超长消息分段 / 分页渲染，普通消息保持轻量。
- 完整的 Markdown、代码块、引用、来源、文本选择、消息操作和输入区布局。
- 上下文用量作为可查看的信息面板，而不是强制占据聊天底部。

知行继续保留 Android Keystore、自己的配对协议、ServerApi、SSE、服务端 SQLite、DeepSeek Key 保管和会话所有权模型。没有真实服务端能力的附件、编辑、重生成等入口不做成空壳按钮。

### SearchMob

上游：[FlintWave/SearchMob](https://github.com/FlintWave/SearchMob)，固定评估版本 `v26.11.02`，许可证 AGPL-3.0。它包含 Android 本地元搜索内核、多个搜索源适配器和 Ktor loopback HTTP 服务；搜索内核与其独立 App UI / 私有历史库 / 设置页可以分开。

**决定：提取并内置搜索内核，不再依赖用户另外安装 SearchMob。**

- 建立知行自己的 `:local-search` Android library / 内部模块，只提取必要的 engine、adapter、aggregation、query、ranking 和网络层。
- 不复制 SearchMob 的独立 Launcher Activity、独立前台服务、搜索历史 UI、私有设置数据库或应用更新器。
- 由知行现有 `ServerForegroundService` 统一管理 FastAPI（8765）和内置搜索运行时（loopback 8787）的启动、健康状态、停止和失败回滚；不增加第二个常驻 App / 第二条常驻通知。
- 初期只启用无需用户 API Key 的搜索源；每个适配器都要有超时、并发、结果数量限制和真实网络验收。需要自备 Key 的引擎默认关闭，后续由服务端工具设置页管理。
- 对 FastAPI 暴露稳定的本机契约：`GET /healthz`、`GET /api/search?q=...`、`GET /api/fetch?url=...`。服务只绑定 `127.0.0.1`，不开放 LAN / 公网。
- `web_fetch` 必须做 SSRF / DNS rebinding 防护：只接受 HTTP(S)，拒绝 userinfo、私网、回环、链路本地、保留地址和云元数据地址；每一跳重定向重新验证；限制响应大小、内容类型、跳数和读取时间；对 HTML 进行正文提取并剥离脚本 / 样式。
- AGPL-3.0 上游代码必须保留版权和许可证声明，并在知行公开仓库提供对应的修改源码 / 构建材料。若未来要闭源分发或改变仓库公开方式，必须先单独做许可证审查，不能把 AGPL 当作 MIT 使用。

## 3. 新工具执行架构

由服务端维护唯一 Tool Registry。每个工具定义固定的 name、描述、JSON Schema、分类、权限级别、超时、输出上限、单轮最大调用次数和 handler 版本。模型只负责提出调用；服务端验证参数后才执行。

采用 DeepSeek Chat Completions 的 function tool call 格式：assistant 返回 tool_calls 后，服务端逐个校验工具名和 JSON 参数、检查预算 / 权限、运行本地 handler，再以匹配的 tool_call_id 把结果交还模型继续生成。不能直接执行模型生成的 Shell、Python 或任意代码。思考模式下要按 DeepSeek 契约完整保留 / 回传 reasoning 内容。官方格式：[Tool Calls](https://api-docs.deepseek.com/guides/tool_calls/)；参数必须由服务端自行验证：[Chat Completions API](https://api-docs.deepseek.com/api/create-chat-completion/)。

### 工具等级与首批范围

| 等级 | 工具 | 执行策略 |
|---|---|---|
| R0 | date_time 扩展、calculator、unit_convert | 本机确定性执行；无外部副作用；严格参数校验 |
| R1 | web_search、web_fetch | 内置 SearchMob 内核；仅公共网页；超时 / SSRF / 内容大小限制 |
| R2 | file_read、file_search、data_analyze | 仅处理用户主动从 Android 文件选择器授权的文件；不扫描全盘 |
| R3 | local_notes_create/update、document_export、reminder_create | 写入或创建前展示内容 / 目标并逐次征求确认 |
| R4 | 发送消息、购买、转账、删除第三方数据等 | 本阶段不实现；默认禁用 |

首批通用工具：

1. `calculator`：安全表达式解析，不使用 `eval`；覆盖四则、括号、常见百分比与有限的科学表达式。
2. `date_time`：在现有基础上扩展时区、日期加减、日期差、星期 / 节假日数据源状态；纯系统时钟能力与联网节假日查询分开标记。
3. `unit_convert`：长度、质量、时间、面积、体积、速度、温度、数据容量；温度使用独立转换公式。
4. `web_search` / `web_fetch`：本机搜索与受控网页正文读取。
5. `file_read` / `file_search` / `data_analyze`：在明确授权的文件集合内执行，先覆盖 TXT、Markdown、PDF、DOCX、CSV、JSON、XLSX 中经过 Android / Chaquopy 兼容性验证的格式。

### Agent 运行约束

- 每次 AgentRun 有服务端硬上限：模型轮次、工具调用数、并行数、单工具超时、总运行时长、返回字节数和 Token 预算。
- 初始建议：每轮最多 4 次模型工具循环、最多 8 次本地工具调用；搜索并发上限 3；单个网页正文不超过 512 KiB；最终值由压力测试确定。
- 工具结果作为不可信网页 / 文件数据，不允许覆盖系统提示词或安全规则。
- 每次工具调用记录 run_id、tool_call_id、工具名、状态、耗时和脱敏摘要；不存 API Key、Bearer Token 或默认完整文件内容。
- 发送停止事件时同时取消模型请求与可取消的本地工具；旧版云端 Agent 路径在新执行循环通过验收前保留作回退，但本地失败不能伪装为本地成功。

## 4. 聊天界面目标

### 统计与上下文

- 默认隐藏整张用量 / 上下文大卡；用户可从顶栏菜单显式启用，记住偏好。
- 已显示时面板提供直接“隐藏”入口，并支持折叠为紧凑摘要；关闭后完全不占 bottomBar 高度。
- 真实 Provider usage 与上下文估算分开显示；统计面板不参与每次流式 token 的重型计算。
- 上下文统计采用防抖 + `Dispatchers.Default` 后台计算，只提交最终结果。

### 完整聊天能力（以知行已有后端为准）

- 顶栏、会话抽屉、创建 / 切换 / 删除和会话搜索；补全消息全文搜索与结果定位。
- 用户消息气泡、助手阅读式正文、思考折叠、Agent 步骤时间线、来源链接和真实用量摘要。
- Markdown：标题、列表、引用、表格、代码块折叠 / 复制；长消息分段阅读。
- 消息文本选择、复制、分享和导出；后端新增编辑 / 重生成等 API 前不暴露对应按钮。
- Composer：稳定多行输入、发送 / 停止、普通 / Agent 模式、思考控制；附件入口只在服务端文件接口真正可用后显示。
- 手机单栏与宽屏双栏布局；键盘、导航栏 Insets 和展开面板都参与正常布局测量，不允许 Popup 遮挡聊天内容。
- 动效以 160–220ms 的轻量过渡为主；优先保证 60fps 与滚动稳定，不用长时间模糊 / 大面积阴影掩盖布局问题。

## 5. 图形化服务端控制台目标

保留现有五个分区，逐步补全为真正可操作的后台：

- **总览：** 服务运行状态 / uptime、监听地址和端口、CPU / 内存 / 数据库体积、模型连接、工具健康、会话 / 消息数量、真实 Token 用量、请求耗时和错误率。
- **模型/API：** Provider、模型、Base URL、安全的 Key 状态、连接测试、超时和请求参数；绝不回显密钥。
- **提示词/Agent：** 聊天 / Agent 补充提示词、工具策略、Agent 最大轮次 / 调用预算、恢复默认和保存反馈。
- **调用记录：** 请求时间、类型、模型、耗时、Token、错误码、工具调用时间线和结果摘要；支持筛选 / 清理 / 导出，敏感内容默认脱敏。
- **安全备份：** 配对设备查看 / 撤销、数据库备份、校验 / 恢复、旧数据清理、服务诊断；恢复与删除操作必须二次确认。
- **工具管理：** 作为“提示词/Agent”内的独立页面或二级入口，管理搜索源、工具启用状态、权限级别、超时、调用预算、健康检查和测试按钮。
- **服务控制：** 启动 / 停止 / 重启、前台服务通知、WakeLock、自动启动状态和故障诊断；任何网络监听仍默认 loopback。

不新增无真实数据来源的图表；CPU / 内存或请求延迟暂时无法采集时应显示“暂不可用”，不能编造数字。

## 6. 有限实施顺序与验收标准

| 步骤 | 交付 | 验收终点 |
|---|---|---|
| S-014 | 统计面板可关闭 / 持久化 | 默认隐藏；菜单可开关；面板内可直接隐藏；关闭后 bottomBar 不为它留空间；重启后偏好保留 |
| S-015 | 聊天流式与列表性能重构 | 不再每个 SSE 批次执行滚动动画；稳定 key / contentType；用户上滑不被抢回；长消息与长会话压力测试 |
| S-016 | SimpleChat 参考式聊天界面补全 | 消息交互、Markdown、代码 / 表格、搜索定位、Composer、手机 / 宽屏布局均有真实动作；无空壳控件 |
| S-017 | SearchMob 搜索内核内置服务端 | 不安装第二个 App 即可启动 / 搜索；同一个 Foreground Service 管理生命周期；本机 health / search 测试和 Android 真机联网查询通过；许可证通知完备 |
| S-018 | 本地网页读取与检索结果呈现 | web_fetch 正文提取、来源和抓取时间；SSRF / DNS / 重定向 / 内容长度 / 超时测试通过 |
| S-019 | 通用 Tool Registry 与 Agent 工具调用循环 | DeepSeek function tool call → 服务端校验 → 本地执行 → tool result → 最终答案完整闭环；取消、超时、预算和审计通过 |
| S-020 | R0 / R2 工具补全 | calculator、date_time、unit_convert，以及已授权文件读取 / 搜索 / 数据分析的边界测试 |
| S-021 | 服务端控制台功能补全 | 搜索源配置、工具控制、真实调用记录、备份恢复、设备撤销和服务诊断可实际使用 |

## 7. 开发约束与发布策略

- 不把以上全部功能堆进一次提交；按 S-014 → S-021 的有限步骤推进，每一步结束更新日志、状态、路线图和交接。
- 当前优先修复截图中直接可见的统计面板和 UI 性能，再集成本地搜索引擎；不等待所有后端功能完成才处理前端问题。
- 每一步都运行对应 Server Tests / Android Client CI / Android Server App CI；必要时增加 Android instrumentation / 搜索内核单测。
- CI 通过不代表真机通过。搜索真实公网源、Android 前台服务生命周期、键盘 / 滚动和性能必须单独真机验收。
- 保留当前 main 的 0.5.9 / 0.4.3 稳定版本；候选变更通过独立分支和 PR 合并，不覆盖已发布 Artifact。
- 本计划先冻结范围；若后续发现真实依赖或兼容性阻塞，必须在日志中说明并调整步骤，不以增加无限小步骤规避验收。

## 8. 上游资料

- SimpleChat Android（MIT）：https://github.com/Pokanshuu/Simple-Chat
- SearchMob Android（AGPL-3.0）：https://github.com/FlintWave/SearchMob
- DeepSeek Tool Calls：https://api-docs.deepseek.com/guides/tool_calls/
- DeepSeek Chat Completions tool schema：https://api-docs.deepseek.com/api/create-chat-completion/


## S-014 实施记录（2026-12-20）

- 已新增 `ChatUiPreferences`，使用客户端独立 SharedPreferences 保存统计面板显示偏好；默认值为 `false`。
- `DshWorkspaceScreen` 顶栏更多菜单增加显示 / 隐藏开关；偏好变更即时应用并持久化。
- `DshUsageContextPanel` 增加面板内“隐藏”动作；隐藏后条件组合整个面板，bottomBar 不留占位。
- 修改文件：`ChatUiPreferences.kt`、`DshWorkspaceScreen.kt`、`DshMobileUi.kt`。
- 当前状态：已写入候选分支；CI 与目标手机验收待完成。S-014 不宣称解决 S-015 的聊天卡顿。


## S-014 最终验证（2026-12-20）

- PR #5 已 squash merge 至 main（`14735c00b0fc902db9bc6e0d166107e5cd496f56`）。
- Android Client CI #50602746843 success；Artifact ID 17356650816；ZIP SHA-256 `7c926422fd6cddd45040290008d3634c570cbd3556a4358dcb570ed8ba76c567`。
- 统计面板默认隐藏，顶栏菜单 / 面板内均可关闭，偏好保存在本地。
- 真机验收待完成；此步骤不修复聊天流式卡顿。


## S-015 实施记录（2026-12-20）

- `DshWorkspaceScreen.kt` 删除根据 `streamingLength` 每批执行的滚动 effect。
- 流式文本继续按约 80ms 合并更新，但消息增量不再直接触发列表滚动。
- 只有 messages 数量 / Agent activity 步骤数量变化时才触发一次结构性定位；等待下一帧后使用非动画滚动。
- 首次加载历史消息同样改为非动画定位；用户显式点击“回到底部”保留动画。
- LazyColumn item 声明 contentType；消息 ID 作为稳定 key；最终 Agent 答案与过滤后的消息集合使用 remember。
- 当前状态：候选分支代码已提交，Android CI / PR checks 和真机性能验收待完成。

## S-015 最终验证（2026-12-20）

- PR #6 已合并 main（`35f9c475560eb2a42d160c3bf32d569c67b3bc4a`）。
- Android Client CI #50603181025 success；Artifact ID 17355824480；ZIP SHA-256 `58e774902b0ea1594d393a7fd5eb50c05a9bac57eaf79a236cd16d1b9df2128d`。
- 流式增量不再自动触发列表滚动；消息 key / contentType 稳定；结构性变化后一次非动画定位。
- 真实设备长回答性能和触控滚动验收仍待完成。


## S-016 第一批实施记录（2026-12-20）

- 用户 / 助手消息行增加 Android 系统分享动作；用户消息仍需点气泡打开复制 / 分享操作条。
- 助手消息在现有复制按钮旁增加分享按钮；原始消息文本通过 `ACTION_SEND` 交给系统分享面板。
- 超过 18 行的 fenced code block 默认折叠，支持展开 / 收起；复制按钮始终复制完整代码。
- 折叠态只高亮当前可见代码片段，避免长代码块首次展示时执行完整语法高亮。
- 当前状态：候选代码已提交，CI / 真机待验收。会话全文搜索、宽屏双栏与超长 Markdown 分段仍未交付。

## S-016 第一批最终验证（2026-12-20）

- PR #7 已合并 main（`baa38ffbb10497375d64c3e2351085260aecb095`）。
- Android Client CI #50603794769 success；Artifact ID 17356433000，ZIP SHA-256 `db589299a8b8bbc5e10b329570cae17faca6a3e00b30e8b8dbb098f7bb9560d9`。
- 单条用户 / 助手消息可调用系统分享面板；复制动作保留。
- 长 fenced code block 超过 18 行默认折叠，支持展开 / 收起；复制仍返回完整代码。
- 真机验收待完成。S-016 剩余会话全文搜索、宽屏双栏和超长普通 Markdown 分段阅读尚未交付。


## S-016 第二批 — 会话全文搜索实施记录（2026-12-20）

- 服务端新增 `GET /api/v1/search/messages`；按设备配对的 user_id 限定查询，返回消息正文短片段和定位 ID，不包括 reasoning / usage / secrets。
- 搜索 query 限制 2–120 字，返回上限 50 条；SQL 参数化查询，不把输入拼入 SQL。
- 侧栏继续即时筛选会话标题，并增加 320ms 防抖消息正文搜索；旧请求可取消。
- 点击结果后在历史加载完成后定位消息、短暂高亮，并抑制自动跟随，避免跳转目标被滚走。
- 已新增服务端 Store / API 测试与 Android URL 编码 / DTO 解析测试。
- 候选 CI / PR / 真机验收待完成。
- S-016 剩余：宽屏双栏与超长普通 Markdown 消息分段阅读。


## S-016 第二批最终验证（2026-12-20）

- PR #8 合并 main（`4e96ff44e5569bfa7ba14b57eb5f33761f4bc3c1`）。
- Server Tests #50604786160：50 passed；Android Client #50604786182 success；Android Server App #50604786188 success。
- Client Artifact ID 17356994196；Server Artifact ID 17357306997；SHA / download links in README / NEXT_SESSION_HANDOFF.
- 消息全文搜索只返回已认证 user_id 的 user / assistant 正文片段；客户端命中后定位 / 高亮。
- 真机验收仍待完成。S-016 尚余宽屏双栏和超长普通 Markdown 分段阅读。


## 2026-12-23 技术方案变更：DSH 作为唯一 Agent Runtime

此前“由知行自建 Tool Registry + DeepSeek function tool call 循环”的方案不再实施。用户明确选择用 DeepSeek Harness（DSH）构建 Agent。后续 Agent 代码应以 DSH 的 Cordis Agent Loop / Session / Tool Registry 为执行基础；知行只开发自己的业务工具插件、API / SSE 适配、Android 生命周期和权限 allowlist。

- Android Runtime 以 [AndroidDSH v0.2.0](https://github.com/Windmill12/dsh-for-android/releases/tag/v0.2.0) 为打包参考；先验证 DSH 0.2.0-rc.2 + Node 22.23.3 的 SDK JSON-RPC profile。
- SearchMob 内置化后注册为 DSH 本地 `web_search` 工具；模型通过正常提示自主选择，不再要求“本地搜索：”前缀。
- 关闭 DSH 默认 DeepSeek 云端网页搜索，防止本地 / 云端执行混淆。
- 默认不暴露 Shell、任意代码执行、无界文件写入、插件安装和不安全网页读取。
- 继续保留 SimpleChat 风格聊天 UI / 知行配对认证 / SQLite 用户隔离。DSH Session ID 映射到知行 Conversation；客户端显示来自 DSH 真实事件的活动时间线。
- DSH Runtime 由现有 Android Foreground Service 托管，不增加第二个 DSH App。完整架构、资源 / 许可风险、分阶段步骤和验收标准见 `docs/DSH_AGENT_RUNTIME_INTEGRATION_PLAN.md`。
- S-017 真实搜索验收完成前不把 PR #9 合并；之后先完成 S-018.1 SDK Runtime Spike，再实现工具和会话接入。


## DSH 插件兼容补充要求（2026-12-23）

用户明确要求兼容 DSH 插件生态。采用 DSH 原生 Cordis Plugin / Bundle 以及其官方 Plugin Manager，管理能力包含市场 / 目录浏览、元信息、安装、启用 / 禁用、升级、卸载与诊断。模型不得在普通 Agent turn 中任意安装或更新插件；插件部署由用户通过认证服务端管理入口逐次确认，固定版本 / 来源 / integrity 并审计。

Android 兼容性分级和限制见 `docs/DSH_AGENT_RUNTIME_INTEGRATION_PLAN.md` §13。特别注意 AndroidDSH 的 danger-full-access 环境不具备 bubblewrap / Landlock 沙箱隔离，不能把它描述为受限沙箱。SimpleChat UI 保留；DSH Web UI 扩展需要知行 adapter。

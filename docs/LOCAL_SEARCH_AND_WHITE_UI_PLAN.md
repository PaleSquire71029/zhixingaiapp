# 本地搜索、SimpleChat 风格聊天 UI 与服务端体验规划

> 最新状态（2026-12-22）：S-017 候选已将 SearchMob v26.11.02 搜索核心内置到图形化 Android 服务端；不再依赖独立伴侣 App / 8787 loopback 服务。候选 CI 和真机公网搜索验收待完成；本地 web_fetch / 通用 Tool Registry 尚未交付。

> 历史记录（2026-12-19）：客户端 0.5.4 曾以 Pokanshuu/Simple-Chat v1.1.3 作为主聊天视觉基线。后续执行状态以本文件第 10 节和 docs/NEXT_SESSION_HANDOFF.md 为准；下方旧规划不表示本地 web_fetch / Tool Registry 已经交付。

## 1. 目标与范围

本轮方案由三个部分组成：

1. 把联网搜索 / 网页读取的执行位置从 DeepSeek 云端工具迁到用户自己的 Android 服务端，并建立可扩展的本地工具体系。
2. 将客户端聊天页从普通消息列表改为更像 DSH / DeepSeek 的 AI 对话工作区：助手答案是主要阅读内容，工具活动和思考过程可视化。
3. 重做图形化 Android 服务端控制台，参考旧版知行 AI 管理后台的信息架构，补上工具管理和运行统计。

三项工作统一使用白色主题和一套设计令牌。数学学科、作业辅导、拍照搜题和计算器专业能力仍在 PaleSquire71029/zhixingapp，不在本仓库重复开发。

## 2. DSH 聊天界面参考与复用结论

参考项目：[Gnatnaituy/dsh-sidebar-chat](https://github.com/Gnatnaituy/dsh-sidebar-chat)。

该项目是一个 MIT 许可的 DSH 右侧栏聊天插件。它的 README 说明了完整交互设计：用户消息靠右浅蓝气泡、助手正文不套气泡、思考过程折叠、回合 Token / 耗时摘要、模型选择、深度思考 / 联网搜索芯片、会话历史面板、停止生成和滚动回到底部等。

**复用决定：学习交互与视觉，不直接移植代码。** 该插件依赖 DSH 内部组件库、Node / Cordis 宿主、模型流接口和附件接口；它不是通用 Compose 控件库。直接放入 Android 工程既不能运行，也会引入无关运行时。Android 侧将用 Jetpack Compose 原生实现等价体验。不再使用 lovechat 作为首选 UI 依赖，因为目标已经明确为 DSH 风格而不是通用聊天框架。

### 参考布局

- 顶栏：会话标题 / 下拉会话面板 / 新建会话 / 当前模型或模式状态。
- 消息区：统一白色阅读背景；用户消息是靠右浅蓝短气泡；助手消息铺开排版，支持 Markdown、代码、表格、LaTeX 和来源。
- 思考区：单独一行折叠面板，显示正在思考、已思考和耗时；默认折叠，用户可以展开。
- 工具区：工具调用不伪装成普通消息。每次调用显示工具名称、当前状态、简短输入摘要、耗时和结果摘要；多步 Agent 可展开完整步骤。失败显示可恢复原因。
- 回答尾部：显示真实可得的输入 / 输出 Token、回合耗时、复制 / 重新生成等动作；未取得的统计不显示，不估算。
- 底部输入区：独立圆角 composer，支持多行文本、附件入口、深度思考、联网搜索、工具开关 / 选择、模型选择、发送 / 停止。Enter 发送、Shift+Enter 换行。
- 会话面板：可搜索标题和最后一条消息，按今天 / 昨天 / 本周 / 更早分组，允许新建、切换、重命名和删除。
- 滚动体验：用户主动上滑后不自动抢回底部；离开底部时出现“回到底部”浮动入口。

### DSH 风格与知行品牌的结合

不复制第三方 DSH 插件的鲸鱼 Logo 或品牌资产。使用知行自己的简洁标识，保留 DSH 的留白、阅读排版、工具活动和输入区交互逻辑。白色主主题始终保持；品牌蓝只用于发送、选中状态和少量可交互提示。

## 3. 聊天界面设计规范

### 主要视觉令牌

| 用途 | 参考值 | 规则 |
|---|---|---|
| 主背景 | #FFFFFF | 全局白色阅读面 |
| 次级表面 | #F7F8FA | 轻量输入和列表分区 |
| 浅色引用 / 代码 | #F1F3F6 | 代码块、工具摘要和引用区 |
| 用户消息 | #EDF3FE | 靠右浅蓝气泡，22px 圆角 |
| 主文字 | #202938 | 正文高对比 |
| 次文字 | #718096 | 时间、来源域名、说明 |
| 分割线 | #E1E7F0 | 仅在需要分组时使用 |
| 品牌交互蓝 | #3964FE | 发送键和已选中的功能芯片 |
| 输入卡片 | #FFFFFF | 24px 圆角、细描边、低存在感阴影 |
| 工具芯片 | #FFFFFF / 蓝色选中态 | 18px 圆角，选中与未选中差异明确 |

用户消息不使用大面积深色底。助手内容不要包进连续的卡片气泡；代码、引用、工具结果等局部内容可使用浅灰背景。

### 响应式侧栏实现基线（S-011）

- 宽屏 / 平板（当前断点 760dp）：固定 292dp 左侧会话栏，聊天区占据剩余空间；菜单按钮隐藏，避免出现无效入口。
- 手机：Material 3 ModalNavigationDrawer，顶栏菜单按钮打开；选择历史会话或新建后自动关闭抽屉，同时保留边缘滑动手势。
- 侧栏内提供新建、按标题搜索、会话切换 / 删除、刷新和连接设置；当前搜索仅匹配会话标题，不假装搜索消息全文。
- 聊天区使用白色背景、浅蓝用户气泡、无气泡助手正文；底部 composer 通过 IME / navigation bar insets 避让软键盘。
- 2026-12-19 已提交初版；Android CI Run #50472030329 通过，Debug APK Artifact ID 17303188425（9,706,046 bytes）；目标手机视觉 / 键盘验收仍待完成。

### 关键动效

- 消息 / 步骤出现：轻量淡入 + 4–8dp 位移；约 160–220ms。
- 思考折叠：高度与透明度同步过渡，不做夸张弹跳。
- 工具活动：状态切换使用淡入 / 小型进度指示；完成后显示摘要，不让图标永久闪烁。
- 流式文字：按网络真实增量显示；不能为了“打字动画”而人为延迟模型回答。
- 输入区：跟随 IME 使用 spring，安全区和键盘变化不遮挡消息。
- 会话切换：约 180–240ms 淡入 + 小幅水平过渡。
- 用户上滑后停止自动跟随；不在阅读历史时突然滚动。
- 尊重 Android animator duration scale / reduced motion；低性能模式关闭非必要装饰动画。

## 4. Android 服务端管理台的 UI 方向

旧版知行 AI 后端管理页面来自 calculator 仓库的 ai-admin.html。它的结构比目前简化的 Android 启停页面更完整，包含总览、模型/API、提示词、调用记录、图表、安全与备份。

新控制台在旧版信息架构上新增“工具”分区，拆成六类：

1. **总览：**服务运行状态、运行时长、监听地址 / 端口、模型 Key 状态、工具健康状态、设备 / 会话 / 消息数量、数据库占用，以及真实采集到的请求数 / Token / 延迟。没有后端数据时显示“暂无记录”，不编造图表。
2. **模型 / API：**DeepSeek API 地址、模型标识、Key 是否已加密保存、更新 / 清除 Key、连接测试、当前模型参数。Key 不回显，不提供明文查看。
3. **工具：**工具开关、工具说明、R0-R4 权限级别、健康状态、超时 / 次数 / 结果大小上限、最近调用与失败信息。危险工具默认禁用。
4. **提示词 / Agent：**普通聊天和 Agent 系统提示词、工具策略说明、恢复默认、导入 / 导出和版本记录。提示词不得覆盖服务端权限策略。
5. **调用记录：**模型请求和工具调用日志，按时间 / 状态 / 模型 / 工具筛选；展示实际可得的 Token、延迟和错误码；支持 CSV 导出。
6. **安全 / 备份：**API Key 加密状态、配对设备撤销、数据库导出 / 导入、备份校验、loopback 监听与 WakeLock 设置。

手机布局采用底部四个主入口：总览、模型、工具、管理；“管理”内部再进入提示词 / 调用记录 / 安全备份。宽屏设备可改为左侧导航栏 + 内容面板。切换使用轻量淡入和选中指示滑动，避免把六项直接压进狭窄底栏。

**行为保留：**现有服务启动 / 停止、端口编辑、Key 加密保存、可选 CPU WakeLock、Termux SQLite 导入等能力必须保留并回归测试。新的统计、提示词和工具页面只有在后端数据接口完成后才显示真实内容。

## 5. 本地搜索引擎项目评估

### 首选验证候选：RustXNG

仓库：[RustXNG/RustXNG](https://github.com/RustXNG/RustXNG)。

- Rust 自托管元搜索和网页提取服务，提供 JSON HTTP API。
- Standard profile 宣称可使用多个公共 API / RSS / JSON 来源，不需单独申请每个来源的 API Key。
- 有 search / scrape / crawl / extract 等能力。
- 具备 robots 检查和公网地址验证方向，适合作为本地搜索候选。
- 需要 Rust 1.89+ 和 C 构建工具链；没有现成 Android APK 组件。必须验证 Android NDK aarch64-linux-android 构建和进程内 / sidecar 运行方式。
- 许可证为 AGPL-3.0-or-later。引入前必须审查应用分发、源码提供和网络使用条款；许可证若不适合就不打包。

“本地”表示搜索引擎和执行逻辑运行在手机服务端，并不意味着离线；外部搜索源和网页仍由手机联网访问。

### 备选参考：Websift

仓库：[HuyPP03/websift](https://github.com/HuyPP03/websift)，MIT。提供搜索 / 网页提取和 SSRF 防护参考。但它依赖 ddgs，而 ddgs 依赖 primp / lxml；当前 Chaquopy / Android ARM64 wheel 兼容性未证明，不直接假定可以 pip 安装。

SearXNG 部署与容器成本较高，不适合作为当前手机内嵌第一方案。任何候选均须通过真实搜索测试，不只看健康检查。

## 6. 本地 Agent 工具体系

本地工具不应散落在 Agent 路由的 if / else 中，而应由服务端统一 Tool Registry 管理。具体类别、schema、权限和验收标准见 [LOCAL_AGENT_TOOLS_PLAN.md](LOCAL_AGENT_TOOLS_PLAN.md)。

首批工具目标：

- web_search / web_fetch：本地检索和受控网页读取。
- calculator：安全表达式解析的基础运算，不使用 eval。
- date_time：本地日期 / 时间、时区与日期间隔运算。
- unit_convert：常见单位换算。
- file_read / file_search：仅处理用户通过 Android 文件选择器主动选中的文件。
- data_analyze：读取 CSV / JSON / XLSX 并生成结构化统计结果。

后续再加入本地笔记、提醒，以及有明确数据来源的天气 / 汇率适配器。不要首版开放任意 Shell、任意 Python、全盘文件扫描和未经确认的外部副作用。

## 7. 现有路径与迁移边界

- S-010 provider-managed Agent 当前仍可用，作为已验证的旧路径。
- 新本地工具链先在独立接口和测试中验证；不直接覆盖旧接口。
- 正式切换需要由 DeepSeek Chat Completions Tool Calls 输出工具调用，由服务端校验 schema / 权限 / 预算并执行本地 handler，再把限长工具结果作为 tool message 返回模型。
- 本地路径不可用时明确报告，不得静默回退到 provider-managed web search。
- 保留普通聊天，不因 Agent / 本地工具异常影响基础文本对话。

## 8. 唯一下一步：S-011 — 本地工具和 UI 基线验证

S-011 验证 RustXNG Android 兼容性 / 许可证，冻结 Tool Registry 和首批工具协议，确定 DSH 风格 Compose UI 与管理台页面方案。它不代表搜索引擎、工具或 UI 已经交付。具体验收见 docs/NEXT_SESSION_HANDOFF.md。

## 9. 上游项目

- DSH 风格聊天参考：[Gnatnaituy/dsh-sidebar-chat](https://github.com/Gnatnaituy/dsh-sidebar-chat)（MIT；仅参考交互，运行时专属于 DSH）。
- 本地搜索候选：[RustXNG/RustXNG](https://github.com/RustXNG/RustXNG)。
- 搜索备选：[HuyPP03/websift](https://github.com/HuyPP03/websift)（MIT）。
- 官方模型工具调用协议：[DeepSeek Tool Calls](https://api-docs.deepseek.com/guides/tool_calls/)。
- 当前旧版知行 AI 管理台参考：PaleSquire71029/calculator 仓库中的 ai-admin.html。

## 10. 2026-12-20 执行状态更新

- 本地 date_time：普通聊天 / Agent 对明确日期 / 时间问题读取手机服务端系统时钟与系统时区，不请求云端模型。
- 本地 `web_search`：已通过独立 SearchMob 伴侣应用实现基础桥接；知行服务端访问 `http://127.0.0.1:8787/healthz` 和 `/api/search?q=`。Android 管理台可检测服务并打开已安装的 SearchMob。
- Agent 只有在用户明确写出“本地搜索：关键词”“本机搜索：关键词”或“SearchMob search:”等明确本地搜索前缀时才走 SearchMob；泛化的“帮我查一下 / 搜一下 / 联网搜索”继续走普通 Agent，不会被本地路由接管。结果经过数量 / 字符长度 / URL scheme / userinfo / 去重校验后返回。SearchMob 不可用时明确失败，不调用 DeepSeek 云端搜索。普通 Agent 问题仍使用原 DeepSeek 托管搜索 / 读取。
- SearchMob 上游：[FlintWave/SearchMob v26.11.02](https://github.com/FlintWave/SearchMob/releases/tag/v26.11.02)，包名 `org.searchmob`，AGPL-3.0。它是独立应用，不包含在知行 APK 中，需用户另行安装并启动。其运行时搜索引擎在手机上，但检索公开搜索源仍需联网，不是离线搜索。
- RustXNG v0.41.0：Android ARM64 NDK 交叉编译探针 [#50595466811](https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50595466811) success，产出 Android aarch64 ELF（37,757,792 bytes）。这是编译可行性探针，不是当前集成方案；AGPL 许可证未完成审查，不分发该二进制。
- 本地 `web_fetch` / 网页正文读取、通用 Tool Registry、AgentRun / AgentStep 工具编排、模型自主触发 SearchMob 均未交付。
- PR #4 最终验证：Server Tests #50600351976（48 passed）、Android Client CI #50600351974、Android Server App CI #50600351911 均 success；客户端 0.5.9 Artifact 17355152872，服务端 0.4.3 Artifact 17356125093。PR 已合并 main，合并提交 `52d1bc2ead4df654eae59bf3799c1953e00282c7`。
- 本地搜索真实公网查询与目标手机端到端验收仍待完成。

### S-013 回归边界补充

本地 SearchMob 路由只接受显式“本地 / 本机 / SearchMob”前缀。已移除“帮我查一下”“搜一下”“联网搜索”等泛化前缀，防止普通查询被本机路径误接管；对应回归测试已加入 `server/tests/test_api.py`，需以 PR #4 的最新 Server Tests 为准。

### PR #4 合并后的真机验收

本地日期、SearchMob 显式本地搜索桥接、Token / 上下文面板和服务端五区管理台已在 PR #4 合并到 main。代码 / CI 验证完成不代表真机完成。用户需要另装 SearchMob v26.11.02 并启动服务，再通过知行服务端的工具状态检测确认可用，发送“本地搜索：关键词”验证真实搜索结果。

## S-017 候选实现状态（2026-12-22）

- SearchMob 的五个免 Key web_search 适配器及聚合核心已复制到 Android 服务端工程，固定上游提交并保留 AGPL-3.0-or-later 许可。
- 由同一 `ServerForegroundService` 启动 / 停止，无第二个 App / 通知 / loopback 端口。
- Agent 仍要求用户显式输入“本地搜索：关键词”；搜索失败不会回退到云端。
- 候选 Android Server App 版本 0.4.4 / versionCode 8；CI / 真机验收尚未完成。

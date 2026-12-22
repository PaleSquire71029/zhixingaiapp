# 知行 AI Android

独立的 Android 原生通用 AI、Agent 与语音助手。数学学习、学科讲解、拍照搜题、作业辅导、学习版和计算器内 AI 继续留在原仓库 PaleSquire71029/zhixingapp，本项目不重复开发这些专业学习功能。

> 仓库：PaleSquire71029/zhixingaiapp
> 客户端：Kotlin + Jetpack Compose。服务端：独立图形化 Android Server App + Chaquopy + FastAPI + SQLite；Termux 为备用方式。

## 当前版本

- **main 当前客户端：0.5.9 / versionCode 14；图形化 Android 服务端：0.4.3 / versionCode 7。**
- PR #4 [feat: add local SearchMob search and finish 0.5.9 / 0.4.3 candidate](https://github.com/PaleSquire71029/zhixingaiapp/pull/4) 已于 2026-12-20 squash merge。
- main 合并提交：`52d1bc2ead4df654eae59bf3799c1953e00282c7`。
- PR 最终提交 `61b4d0c43dcc271532d463dcd59f95fe4b7b02d2` 的 Server Tests [#50600351976](https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50600351976)：**success，48 passed**。
- Android Client CI [#50600351974](https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50600351974)：**success**，`:app:testDebugUnitTest` 与 `:app:assembleDebug` 均通过。
- Android Server App CI [#50600351911](https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50600351911)：**success**，Chaquopy / Uvicorn bridge、服务端 APK Gradle 单测与构建均通过。
- 客户端 Artifact：ID `17355152872`，16,782,373 bytes；ZIP SHA-256 `2640c701932b29387ab4034e7634c3bdd41b0cc431a4a07e96755d1a43c4d7d1`。
- 服务端 Artifact：ID `17356125093`，29,957,007 bytes；ZIP SHA-256 `95759effe6d790bc8cb3a3913fe740a7a6e6ea790b887c4606f0c56359ebeb94`。
- [下载 0.5.9 客户端 APK Artifact ZIP](https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50600351974/artifacts/17355152872)
- [下载 0.4.3 服务端 APK Artifact ZIP](https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50600351911/artifacts/17356125093)
- 两个 Artifact 当前预计保留至 **2026-12-27 UTC**，以 GitHub 页面显示为准。
- main 合并提交的 push 复核：Server Tests [#50600521762](https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50600521762)、Android Client [#50600521790](https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50600521790)、Android Server App [#50600521799](https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50600521799) 均 success；额外 RustXNG 探针 [#50600521789](https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50600521789) 仍在运行。
- **目标手机验收仍未完成**；CI 成功不等于设备上已验证。

## 本地搜索状态（2026-12-20）

- `web_search` 基础本地路径已实现：知行 Android 服务端通过 `http://127.0.0.1:8787` 调用独立 SearchMob 伴侣应用的 `/healthz` 与 `/api/search?q=`。
- SearchMob 不随知行 APK 打包；需要另行安装并启动：[SearchMob v26.11.02 发布页](https://github.com/FlintWave/SearchMob/releases/tag/v26.11.02)。包名为 `org.searchmob`，上游许可证 AGPL-3.0。
- 在知行 Agent 中使用明确前缀，例如“本地搜索：Android 本地 AI”或“SearchMob search: Android”，会走 SearchMob，并将结果直接展示。泛化的“帮我查一下 / 搜一下 / 联网搜索”不会被本地搜索接管。服务不可用、请求失败或没有结果时明确反馈，**不会自动回退到 DeepSeek 云端搜索**。
- 非明确指定本地搜索的普通 Agent 请求仍可使用原来的 DeepSeek 托管搜索 / 读取工具；其执行位置仍是云端。
- **尚未完成：** 本地 `web_fetch` / 网页正文读取、通用 Tool Registry、模型自动选择并编排本地工具、搜索真实公网源与目标手机端到端验收。SearchMob 自身是本地运行的元搜索服务，但查询仍需联网访问公开搜索源，并非离线搜索。

## 0.5.5 — 修复菜单外观与键盘输入位置

- 更多菜单和模式菜单改用统一 SimpleChat 风格浮层：浅灰白底、18dp 圆角、细描边、柔和阴影与紧凑菜单项。
- 保留 Markdown 导出、删除当前会话、普通对话、联网 Agent 和深度思考的原有动作及状态。
- Activity 明确使用 adjustResize；Composer 底部容器同时处理系统导航栏和 IME inset，键盘弹出时随窗口上移。
- 客户端升级为 0.5.5 / versionCode 10；服务端保持 0.4.0。

## 0.5.4 — 以 SimpleChat Android v1.1.3 为主聊天视觉基线

参考项目：[Pokanshuu/Simple-Chat](https://github.com/Pokanshuu/Simple-Chat)，与你设备 About 页面显示的 1.1.3 (16) 对应。固定源码标签 v1.1.3 / 提交 ce0e5f830794d1708ad38a6c5bb13d748ffa8ce5，MIT License。

- 主题与排版：采用 v1.1.3 的浅色配色、0.925 字体比例和 16sp / 28sp 阅读正文节奏。
- 顶栏：改为 56dp 单行布局，保留知行原有的 Markdown 导出 / 删除当前对话菜单。
- 空态：44dp 对话图标和“一起对话，开始创作吧”单句，移除旧版三张建议卡。
- 输入区：24dp 圆角白色面板、16dp 内边距、多行输入和下方 32dp 设置 / 模式 / 语音 / 发送操作行。
- 用户消息：最大宽度为消息区域的 82%，14dp 水平 / 11dp 垂直内边距，采用 SimpleChat 浅蓝气泡色和不对称下角圆角。
- 知行 Android Keystore、ServerApi、普通 / Agent SSE、服务端 SQLite 历史和模型密钥保管不变。

本轮不是整套 SimpleChat App 直接覆盖。会话抽屉仍保留此前 DSH 风格实现；Markdown / reasoning / Agent 活动内容继续使用知行现有渲染和数据模型。SimpleChat 自己的 Room、Provider API 和本地会话层没有带入项目。

## 历史版本：0.5.3 DSH 核心组件移植

本轮以 DSH Mobile（MIT、Kotlin + Jetpack Compose）上游组件为依据，固定参考提交 5a24137267d4d7b6d426f24f152baa2ef6ccf5b5，把之前自行仿制的几个关键组件改为按上游实现移植并适配知行的数据层：

- 会话抽屉：移植 DSH 的 Drawer Sheet、搜索、新建、会话行和轻量操作布局；知行保留自己的会话 API。
- 聊天消息行：用户消息气泡、助手阅读式正文、复制操作和思考内容展示。
- Composer：紧凑 BasicTextField、圆形发送 / 停止按钮、语音输入；多行输入可扩展，最多 6 行。
- 欢迎页：按 DSH 的品牌区、标题和建议问题排版，并恢复居中布局。
- 小图标按钮：改用上游使用的 Material3 IconButton 实现。
- 滚动：仅在用户仍靠近底部时自动跟随流式输出；主动上滑即暂停跟随，回到底部后恢复；发送新问题时重新跟随。
- 消息区边距调整到上游对应布局。

知行自己的 Android Keystore 配对令牌、ServerApi、普通聊天 / Agent SSE、服务端 SQLite 历史和服务端密钥边界保持不变。由于知行服务端尚无对应 API，不显示虚假的附件上传、单条消息编辑 / 删除 / 重生成、置顶 / 重命名或模型 Provider 管理入口。现在已按上游 usage 展示逐条真实 Token 用量；没有 usage 的旧消息不估算也不显示。

## 已完成里程碑

- **S-007：** Android 配对、会话 / 消息闭环和 App 重启恢复通过目标手机核心验收。
- **S-008：** 独立图形化 Android 服务端 App 已由用户确认可用。
- **S-009：** DeepSeek 普通聊天、SSE 流式输出、停止生成和历史恢复已由用户确认可用。
- **S-010：** 首版只读联网 Agent 已实现；当前搜索仍由 DeepSeek 云端 Web Tools 执行。
- **S-011：** 聊天主界面已转向 SimpleChat Android v1.1.3；0.5.4 已通过 Android CI，目标手机视觉 / 交互验收待完成。

## 还未实现的主要能力

- 本地网页正文读取 web_fetch、通用 Tool Registry 与 Agent 自动编排；SearchMob 本地 web_search 基础路径已接入。
- 通用 Tool Registry、AgentRun / AgentStep 持久化、工具权限 / 审批 / 审计。
- 基础计算、单位换算；date_time 已实现基础本机日期 / 时间查询。
- 用户主动选择文件后的读取 / 搜索，以及 CSV / JSON / XLSX 数据分析。
- 更完整的服务端管理能力：提示词版本、调用记录 / 图表、安全撤销与备份恢复 API、聚合用量统计。当前已实现四页基础管理台（总览 / 模型 / 工具 / 管理），但上述高级数据页和持久化功能仍未完成。
- LaTeX 渲染、多 Provider 模型选择、附件、服务端聚合 Token / 耗时趋势；单条回复的真实 Token 用量已实现。
- DeepSeek ASR / TTS 语音通话、Pad 双栏 / 三栏布局。
- Windows 7 64 位完整服务端部署体验。

**搜索状态特别说明：** 当前既保留 DeepSeek 云端 Agent 搜索，也已接入独立 SearchMob 本机搜索；两条路径有明确执行位置标识。本机搜索需单独安装 SearchMob，输入“本地搜索：关键词”显式触发。未实现的本地网页读取与通用工具编排仍不宣称完成。

## 当前唯一接续点

当前唯一接续点：先创建并合并 0.5.9 / 0.4.3 候选 PR；随后安装客户端 0.5.9、图形化服务端 0.4.3 和 SearchMob，验收 Agent 活动记录、Token / 上下文面板、五区服务端管理台、本地日期与本地搜索真实查询。未完成真机验收前，不标记整体验收通过。

## 跨会话开发入口

每次新会话先阅读以下文件，仓库应当足以恢复项目上下文：

1. README.md
2. docs/DEVELOPMENT_PROTOCOL.md
3. docs/NEXT_SESSION_HANDOFF.md
4. docs/IMPLEMENTATION_STATUS.md
5. docs/IMPLEMENTATION_ROADMAP.md
6. docs/DEVELOPMENT_LOG.md
7. docs/LOCAL_SEARCH_AND_WHITE_UI_PLAN.md
8. docs/LOCAL_AGENT_TOOLS_PLAN.md
9. docs/SERVER_ANDROID_APP_DESIGN.md
10. docs/AGENT_ARCHITECTURE_AND_SAFETY.md
11. docs/MOBILE_BACKEND_INTEGRATION.md

每一步只做一个有限交付。规划、代码提交、CI 与目标手机验收分别记录；完成后先追加 docs/DEVELOPMENT_LOG.md，再更新状态、路线图和交接文档。

## 架构与安全边界

- 服务端默认只绑定 127.0.0.1:8765，不默认开放 LAN / 公网。
- DeepSeek API Key 只保存在服务端 Keystore / 进程内存，不进入客户端 APK、Git、SQLite、日志或 API 响应。
- 本地搜索是“搜索引擎运行在手机服务端”，仍需访问公共搜索源和网页，不等于离线搜索。
- 模型只能提出工具调用；服务端必须通过白名单 Tool Registry 校验 schema、权限和预算后执行。
- 文件读取只处理用户通过 Android 文件选择器主动选中的文件，不扫描整个手机存储。
- 首版不开放任意 Shell、任意 Python / 动态代码执行，也不自动执行邮件发送、购买、发布、删除等外部副作用。
- Windows 7 64 位完整服务端继续延期，先完成 Android 闭环。

## 目录

- server/：FastAPI / SQLite 核心服务端。
- android/：Kotlin + Jetpack Compose Android 客户端。
- server-android/：Chaquopy + Android Foreground Service 图形化服务端 App。
- docs/：产品边界、架构、API、路线图、开发日志和跨会话交接。
- .github/workflows/：Server Tests、Android Client、Android Server App CI。

当前聊天 UI 移植记录：docs/SIMPLECHAT_UI_INTEGRATION.md；历史 DSH 适配记录：docs/DSH_MOBILE_UI_INTEGRATION.md。第三方授权：docs/THIRD_PARTY_NOTICES.md。

## 0.5.5 目标手机反馈（2026-12-20）

用户提供的 0.5.5 真机截图显示：模式菜单虽然已采用 SimpleChat 浮层外观，但菜单展开时会覆盖 Agent 活动卡片区域。该现象不是 CI 能检测的编译问题，而是 Popup 在底部 Composer 锚点上方展开时，与聊天内容视口发生视觉遮挡。当前不标记菜单布局验收通过，也不把现有 0.5.5 APK 当作本轮修复版。下一步应调整模式菜单的呈现位置 / 内容区避让关系，并同时检查键盘弹出状态下 Popup 锚点坐标与窗口 Insets；完成后重新跑 Android 单测和 APK 构建，再由用户真机确认。


## 0.5.6 — 模式菜单参与 Composer 布局（2026-12-20）

- 移除底部模式按钮的独立 `Popup` 窗口，菜单改为 Composer 内部的 `AnimatedVisibility` 内容。
- 菜单展开时增加 bottomBar 实际测量高度，`Scaffold` 同步缩小聊天视口；Agent 活动卡片不会再被菜单作为独立浮层覆盖。
- 菜单左边缘与 32dp 设置按钮后的模式胶囊对齐；保留普通对话、联网 Agent、深度思考三个选项及原有回调。
- 系统返回键收起菜单；输入框重新获得焦点时自动收起菜单。
- 保留 `adjustResize`、`navigationBarsPadding()`、`imePadding()`。Compose Insets padding modifiers 会跟随 IME Insets 动画；不再增加第二套手动键盘偏移。
- Android Client Run #50585349367：success；已通过 :app:testDebugUnitTest、:app:assembleDebug 与 Artifact 上传。
- APK Artifact：ID 17349557205，16,739,671 bytes；SHA-256 2d6b2d79a51282dfb34e500c719dcf018e381842674385d4020c115b2175efe6；到期 2026-12-27T05:21:23Z。
- [下载 0.5.6 客户端 APK Artifact ZIP](https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50585349367/artifacts/17349557205)。
- 真机验收：待用户确认，CI 不等于真机通过。
- 真机验收：待用户安装 0.5.6 后确认。0.5.5 Artifact 仍是复现旧问题的版本。

## 历史 UI 开发：SimpleChat 参考式聊天设置面板（0.5.7 已完成代码）

用户希望把模式按钮展开内容做成参考右图的独立面板：输入卡在上方，设置卡在下方。面板包含普通对话 / 联网 Agent、思考滑杆、模型区域和刷新入口。

知行当前服务端只支持思考开启 / 关闭，模型由服务端统一配置且当前只有一个模型。因此不展示虚假的 high / max 强度或多模型选项。服务端新增设备认证的 `GET /api/v1/models`；客户端 0.5.7 和图形化服务端 0.4.1 均已通过 CI 构建。目标手机视觉与键盘行为验收仍待进行。

## 0.5.8 / 0.4.2 — Agent、Token、滚动性能与服务端管理台（2026-12-20）

- Agent 活动卡：显示 DSH 风格可展开步骤时间线、搜索 / 网页读取状态和实际耗时；最终回答固定排在活动记录之后，完成后不再换位。
- 滚动：用户主动上滑后暂停自动跟随，回到列表底部后恢复；发送新问题会开启新一轮跟随。
- 流式性能：SSE 文本增量缓冲约 80ms 一次更新；生成期间以轻量纯文本显示，完成后再渲染 Markdown。
- Token：从 DeepSeek 最终 usage 读取输入 / 输出 / 缓存 / 思考 Token 和 Agent 搜索 / 读取计数；存入 SQLite `usage_json`，旧数据库自动迁移，缺少 usage 的历史消息不估算、不增加字段。
- 服务端图形控制台：总览、模型、工具、管理四个主页面；保留启动 / 停止、端口 / 配对码、Keystore Key 保存、SQLite 导入、WakeLock 和系统设置入口。
- 服务端聚合趋势、请求成功率、延迟图表、Tool Registry、权限审批尚未实现，界面明确显示暂无统计或未开放，不伪造数据。
- Server Tests #50590211086、Android Client CI #50590597875、Android Server App CI #50590424652 均 success。
- 真机验收待用户安装两端 APK 后完成。

#### main 合并提交的独立 CI 复核

- Server Tests #50591247710：success。
- Android Client CI #50591247681：success。
- Android Server App CI #50591247693：success。
- 三项 workflow 的 head SHA 均为 main 合并提交 `616ad260440b60f4f5f40338ab6d9cc4dd2b21e6`。

## 0.5.9 / 0.4.3 — 已合并 main（2026-12-20）

- PR #4 已 squash merge，main 合并提交 `52d1bc2ead4df654eae59bf3799c1953e00282c7`；客户端版本 0.5.9 / versionCode 14，服务端 0.4.3 / versionCode 7。
- date_time：普通聊天与 Agent 的明确日期问题由服务端本机时钟与系统时区回答。
- Token / 上下文：Composer 下方独立面板展示真实 Provider usage；上下文窗口占用与剩余容量按最近 40 条消息和草稿估算，并明确不含隐藏系统 / 工具提示词。
- 服务端管理台：总览、模型/API、提示词/Agent、调用记录、安全备份五区；提示词持久化到 SQLite；管理 API 仅允许 loopback；Provider 凭据不回传。
- 本地搜索：SearchMob 伴侣应用桥接已进入 main；明确“本地搜索 / 本机搜索 / SearchMob search”触发；普通“帮我查一下 / 搜一下 / 联网搜索”不会误接管；本地失败不回退云端。
- PR 最终 CI：Server Tests 48 passed；Android Client / Server App build 与 Artifact 上传成功。Artifact ID / SHA 与下载链接见顶部当前版本区。
- 真机验收待完成。本地 web_fetch、通用 Tool Registry 与模型自主编排仍未实现。


## 2026-12-20 — 聊天与服务端能力重构

- 完整规划：[docs/CHAT_AND_SERVER_CAPABILITIES_REWORK_PLAN.md](docs/CHAT_AND_SERVER_CAPABILITIES_REWORK_PLAN.md)。
- 开发分支：`feat/chat-server-rework`；当前先修复统计面板强制占位，再处理滚动 / 流式卡顿，随后将 SearchMob 搜索核心内置到图形化服务端并建设 Tool Registry。
- S-014 代码已实现：统计面板默认隐藏、可从更多菜单持久化开关，面板内可隐藏；CI / 真机待验收。
- 本轮候选变更不覆盖 main 的 0.5.9 / 0.4.3 稳定版本。


## 2026-12-20 — S-014 统计面板可关闭

- PR #5 已合并：https://github.com/PaleSquire71029/zhixingaiapp/pull/5；main 合并提交 `14735c00b0fc902db9bc6e0d166107e5cd496f56`。
- 统计 / 上下文面板改为默认隐藏；可从顶栏更多菜单开启 / 关闭，面板内也可隐藏；偏好记在本机。
- Android Client CI #50602746843 success；Artifact ID 17356650816，ZIP SHA-256 `7c926422fd6cddd45040290008d3634c570cbd3556a4358dcb570ed8ba76c567`。
- 真机验收待完成。聊天卡顿属于下一步 S-015，不标记为已解决。


## 2026-12-20 — S-015 聊天流式 / 列表性能重构（开发中）

- 候选分支：`perf/chat-stable-stream-list`。
- 删除每个流式文本批次触发的滚动操作；结构性消息 / Agent 步骤插入后才定位一次。
- LazyColumn 补齐稳定 contentType，使用 message ID key，并缓存过滤后的消息列表。
- Android CI / PR checks 和真机性能验收待完成；不把代码改动直接标记为“卡顿已解决”。


## 2026-12-20 — S-015 聊天流式列表性能重构已合并

- PR #6：https://github.com/PaleSquire71029/zhixingaiapp/pull/6；main 合并提交 `35f9c475560eb2a42d160c3bf32d569c67b3bc4a`。
- 不再对每批流式文本刷新执行滚动；结构性列表更新才定位；LazyColumn 使用稳定 key / contentType。
- Android Client CI #50603181025 success；Artifact ID 17355824480；ZIP SHA-256 `58e774902b0ea1594d393a7fd5eb50c05a9bac57eaf79a236cd16d1b9df2128d`。
- 真机性能验收仍待完成；S-016 下一步补全消息交互、长消息阅读、会话搜索和宽屏布局。


## 2026-12-20 — S-016 聊天界面补全（开发中）

- 候选分支：`feat/chat-message-actions`。
- 新增单条用户 / 助手消息系统分享；长代码块默认折叠，支持展开 / 收起；折叠态只高亮可见代码段。
- Android Client CI / 真机验收待完成。
- 会话全文搜索、宽屏双栏和超长普通 Markdown 分段仍在本阶段范围内。


## 2026-12-20 — S-016 第一批聊天交互补全已合并

- PR #7：https://github.com/PaleSquire71029/zhixingaiapp/pull/7；main 合并提交 `baa38ffbb10497375d64c3e2351085260aecb095`。
- 用户 / 助手消息新增系统分享；长代码块默认折叠并可展开 / 收起；完整复制保留。
- Android Client CI #50603794769 success；Artifact ID 17356433000；ZIP SHA-256 `db589299a8b8bbc5e10b329570cae17faca6a3e00b30e8b8dbb098f7bb9560d9`。
- 真机验收与 S-016 剩余会话搜索 / 宽屏 / 超长 Markdown 阅读仍待完成。


## 2026-12-20 — S-016 会话全文搜索（候选开发）

- 新增设备认证的消息正文搜索 API；仅返回当前用户的正文命中片段，不返回思考内容或用量字段。
- 侧栏搜索可同时匹配会话标题与消息正文；点击命中项定位到对应消息并短暂高亮。
- 候选分支 `feat/conversation-full-text-search`；Server Tests / Android Client CI 待验证。
- S-016 仍未全部完成：宽屏双栏与超长普通 Markdown 分段阅读尚待开发。


## 2026-12-20 — S-016 会话全文搜索已合并

- PR #8：https://github.com/PaleSquire71029/zhixingaiapp/pull/8；main 合并提交 `4e96ff44e5569bfa7ba14b57eb5f33761f4bc3c1`。
- 新增设备认证的跨会话消息正文搜索，严格按当前用户隔离，只返回短片段；侧栏点击命中可定位并高亮消息。
- Server Tests #50604786160：50 passed；Android Client CI #50604786182 success；Android Server App CI #50604786188 success。
- 客户端 Artifact 17356994196；服务端 Artifact 17357306997；下载和 SHA-256 见 handoff。
- 真机搜索验收待完成；S-016 仍余宽屏双栏与超长普通 Markdown 分段。


## 2026-12-23 — Agent Runtime 改用 DSH

- 用户已决定采用 DeepSeek Harness（DSH）作为 Agent Runtime，不再自研 Agent Loop / Tool Registry。
- 计划：在现有图形化 Android 服务端内托管 DSH SDK Runtime；SearchMob 成为模型自主调用的本地 `web_search` 工具；保留知行 SimpleChat 客户端 / 认证 / SQLite。
- 不安装第二个 DSH App；先验证 ARM64 Node + DSH SDK JSON-RPC 与包体积，再实施 Cordis 工具插件。
- 详细计划：[docs/DSH_AGENT_RUNTIME_INTEGRATION_PLAN.md](docs/DSH_AGENT_RUNTIME_INTEGRATION_PLAN.md)。
- S-017 SearchMob 内置服务端仍等待目标手机真实公网搜索验收。


## 2026-12-23 — DSH 插件生态兼容

- 知行将兼容 DSH 原生 Cordis Plugin / Bundle，并复用 DSH Plugin Manager；目标支持插件市场 / 目录查看、安装、启用 / 禁用、升级、卸载和兼容诊断。
- 不承诺所有桌面插件直接运行：native addon、shell / PTY、桌面 OS 和 DSH Web UI 扩展按 Android 能力分别适配。
- 插件安装须用户确认、固定版本、检查来源 / 许可证 / integrity 并留审计；模型不能自行安装第三方代码。
- 完整兼容性和安全策略见 [DSH_AGENT_RUNTIME_INTEGRATION_PLAN.md](docs/DSH_AGENT_RUNTIME_INTEGRATION_PLAN.md) §13。

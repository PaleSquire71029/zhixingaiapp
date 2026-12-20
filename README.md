# 知行 AI Android

独立的 Android 原生通用 AI、Agent 与语音助手。数学学习、学科讲解、拍照搜题、作业辅导、学习版和计算器内 AI 继续留在原仓库 PaleSquire71029/zhixingapp，本项目不重复开发这些专业学习功能。

> 仓库：PaleSquire71029/zhixingaiapp
> 客户端：Kotlin + Jetpack Compose。服务端：独立图形化 Android Server App + Chaquopy + FastAPI + SQLite；Termux 为备用方式。

## 当前版本

- **本轮候选 Android 客户端：0.5.9 / versionCode 14**
- **本轮候选图形化 Android 服务端：0.4.3 / versionCode 7**
- main 基线仍是客户端 0.5.8 / 服务端 0.4.2；本轮尚未合并。
- **PR #3 Server Tests：[#50591057283](https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50591057283)，success。**
- **PR #3 Android Client CI：[#50591057282](https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50591057282)，success。**
- **PR #3 Android Server App CI：[#50591057249](https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50591057249)，success。**
- 客户端 Artifact：ID 17351294481，16,771,348 bytes；ZIP SHA-256 `9714b44e203d07ade9932f5f85ab12a945e406e3fe2bddbebad34185d5dfd667`。
- 服务端 Artifact：ID 17352215254，29,898,074 bytes；ZIP SHA-256 `885618c0cb5f33e926ada112072fcee9acbe4cf455d8bada134c3ba749ce5235`。
- 客户端 APK：17,253,399 bytes；SHA-256 `1fedf329224200f393c4be7fe540091857510628c5de25d08fa4bcee1998403d`。
- 服务端 APK：48,037,105 bytes；SHA-256 `201172a4f5e3b8d737bd800a22342eccb10031c6cf08297c9ac109ecd9c799d9`。
- [下载 0.5.8 客户端 APK Artifact ZIP](https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50591057282/artifacts/17351294481)
- [下载 0.4.2 服务端 APK Artifact ZIP](https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50591057249/artifacts/17352215254)
- PR #3 已于 2026-12-20 合并至 main；合并提交 `616ad260440b60f4f5f40338ab6d9cc4dd2b21e6`。
- 本轮修复 Agent 活动时间线、答案位置跳动、滚动跟随和流式渲染卡顿；新增真实 Token usage 持久化，并完成服务端四页管理台。
- 真机验收仍待用户确认；CI 通过不代表手机上已验收。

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

- 手机服务端本地执行的 web_search / web_fetch 搜索工具。
- 通用 Tool Registry、AgentRun / AgentStep 持久化、工具权限 / 审批 / 审计。
- 基础计算、日期时间、单位换算。
- 用户主动选择文件后的读取 / 搜索，以及 CSV / JSON / XLSX 数据分析。
- 更完整的服务端管理能力：提示词版本、调用记录 / 图表、安全撤销与备份恢复 API、聚合用量统计。当前已实现四页基础管理台（总览 / 模型 / 工具 / 管理），但上述高级数据页和持久化功能仍未完成。
- LaTeX 渲染、多 Provider 模型选择、附件、服务端聚合 Token / 耗时趋势；单条回复的真实 Token 用量已实现。
- DeepSeek ASR / TTS 语音通话、Pad 双栏 / 三栏布局。
- Windows 7 64 位完整服务端部署体验。

**搜索状态特别说明：** 目前 Agent 联网搜索能够使用，但执行位置仍在 DeepSeek 云端，不是手机本地搜索。RustXNG 等候选仍处于兼容性 / 许可证评估阶段，不能视为已集成。本地工具通过验收前保留 S-010 现有路径，不静默伪装成本地搜索。

## 当前唯一接续点

当前唯一接续点：安装客户端 0.5.8 和图形化服务端 0.4.2，检查 Agent 活动记录、回答位置稳定性、上滑阅读时不被拉回、逐条 Token 用量、聊天流畅度以及四页服务端管理台。未完成真机验收前，不标记整体验收通过。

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

## 当前 UI 开发：SimpleChat 参考式聊天设置面板（开发中）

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

## 0.5.9 / 0.4.3 — 本地日期工具、上下文面板与管理后台改版（开发分支）

- 本轮分支：feat/local-date-context-admin-v2；候选版本：Android Client 0.5.9 / versionCode 14，Android Server 0.4.3 / versionCode 7。
- 本地 date_time：普通聊天和 Agent 对明确日期 / 时间问题使用手机服务端系统时钟与系统时区；不请求 DeepSeek、不依赖 API Key；相对日期和星期由本地计算。
- Token / 上下文面板：在输入 Composer 正下方独立展示；Provider usage 显示真实累计输入 / 输出 / 缓存 / 思考 Token；上下文容量由模型元数据提供，DeepSeek Flash 声明 1,000,000 token。当前占用基于最近 40 条消息与草稿估算，并明确注明不含隐藏系统 / 工具提示词。
- 服务端后台：按旧版知行 AI 后端的分区重做为总览、模型/API、提示词/Agent、调用记录、安全备份；总览与调用记录展示 SQLite 真实统计，模型/API 显示安全的 Provider 元数据；提示词可编辑并持久化到 SQLite。
- 管理总览 / 提示词 API 显式仅允许 loopback；即使以后把服务监听改为局域网地址，也不会开放远端管理请求。
- 本地 web_search / web_fetch 仍未实现。当前 deepseek_web_search 与 deepseek_read_url 明确属于 DeepSeek 云端托管工具，不冒充本地搜索。
- RustXNG v0.41.0 Android ARM64 NDK 交叉编译探针：[工作流](https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50594868534) 正在验证；候选许可证为 AGPL-3.0-or-later，未完成许可证评估前不随 APK 分发。
- 本分支尚未完成最终 CI 与 APK 打包，未合并 main；真机验收也未开始。

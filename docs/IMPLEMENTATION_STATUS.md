# 知行 AI：当前实现状态

> 最后更新：2026-12-20。状态只记录已提交代码与已验证事实，不把计划当作完成。

## 已实现并提交

- [x] Termux FastAPI 服务端目录、依赖和启动脚本。
- [x] SQLite 数据表：users、paired_devices、conversations、messages。
- [x] 6 位数字配对码：5 分钟有效、单次使用、8 次错误尝试后锁定。
- [x] 服务端生成设备令牌，只保存 SHA-256 摘要。
- [x] 健康检查、服务信息、配对、会话列表 / 创建 / 删除 / 消息读取接口。
- [x] 受设备令牌保护的用户消息写入 API：只保存 role=user，32 KiB UTF-8 上限。
- [x] 会话归属校验、空白内容和额外字段拒绝。
- [x] SQLite 数据跨服务实例保留与用户隔离测试。
- [x] Kotlin + Jetpack Compose Android 工程与配对界面。
- [x] Android Keystore + AES-GCM 令牌加密存储。
- [x] 配对后服务地址持久化；App 重启后恢复令牌并重新加载会话列表。
- [x] Android 客户端会话列表、创建、打开、删除和刷新。
- [x] Android 客户端消息历史读取、用户文本保存和发送后重新读取历史。
- [x] 受保护请求统一使用 Bearer 令牌；界面处理空历史、401、404、超时和连接失败。
- [x] Android API Mock 单元测试：认证头、响应解析、消息请求体、401 和 DELETE 204。
- [x] Android Debug 构建工作流、Maven 镜像回退、构建重试、测试执行和 APK Artifact 上传。
- [x] 仓库驱动开发协议、开发日志和下一步交接单。

## CI 已验证

| 工作流 | 结果 | 具体记录 |
|---|---|---|
| Server Tests（Python 3.13 纯 Python 安装） | 成功 | **12 passed, 1 warning**；Run #50456189194 |
| Android 单元测试 | 成功 | `:app:testDebugUnitTest`；4 个 API Mock 测试均通过 |
| Android Debug 构建 | 成功 | `:app:assembleDebug`；Run #50452090812 |
| Android Artifact | 已上传 | `zhixing-ai-debug-apk`，9,119,841 bytes，保留 7 天 |

- Server Tests（Python 3.13 / Termux 纯 Python 安装路径）：https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50456189194
- S-006 原始基线（Python 3.12）：https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50447455363
- Android CI（单元测试、APK 构建和上传）：https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50452090812

注意：测试 Mock 初版曾依赖 Android Kotlin JVM 测试环境不可见的 `com.sun.net.httpserver`，对应 CI 失败后已改用标准 `ServerSocket` Mock；最终 run #50452090812 成功。Actions runner 另有 Node.js 20 / setup-java v4 的弃用提醒，不影响此次成功结果。

## Termux 设备验收阻塞修复（已提交，CI 已验证）

- 用户实测 Termux / Python 3.13 / aarch64 安装旧依赖时，Pydantic 2 的 Rust `pydantic-core` 构建失败。
- 已将 FastAPI 约束为 `>=0.115,<0.126`、Pydantic 固定为 `1.10.26`；请求模型改为 Pydantic v1 配置。
- Termux 启动脚本设置 `SKIP_CYTHON=1` 并使用 `--no-binary=pydantic` 安装纯 Python 包，不需要用户安装 Rust。
- Server Tests 工作流已改为 Python 3.13.18，并按相同纯 Python 安装路径运行；CI 成功生成 `pydantic-1.10.26-py3-none-any.whl`，未编译 Rust / Cython 原生扩展；**12 passed, 1 warning**（Run #50456189194）。

CI 已验证跨平台纯 Python 安装流程；随后用户也在 Android Termux 真机启动并完成配对 / 消息使用，S-007 的核心闭环已验收。

## S-007 真机验收结果

用户已确认在目标手机完成：
- [x] Termux 服务端成功启动。
- [x] Android 客户端连接正常并完成设备配对。
- [x] 会话创建、消息发送与历史读取可用。
- [x] 完全退出并重新启动聊天 App 后，配对状态和历史恢复正常。

**S-007 核心闭环真机验收通过。**服务离线 / 无效令牌 UI 和长时间后台稳定性未纳入本次核心验收，后续按实际需求处理。用户发现 Termux 需保持前台才能满足持续后台服务器的使用目标，因此当前接续点转为 S-008 图形化服务端 App。

## S-008 图形化 Android 服务端 App（代码、CI 与用户可用性确认通过）

已提交的工程与实现：
- [x] 独立 Gradle 工程 `server-android/`，applicationId 为 `us.zhixing.ai.server`。
- [x] Chaquopy 嵌入 Python 3.13；复用仓库 `server/` 源码，不复制另一份 FastAPI。
- [x] Jetpack Compose 图形控制台：启动 / 停止、本机端口、运行状态、配对码和复制操作。
- [x] Android Foreground Service，声明 Android 14+ `specialUse` 类型；通知提供状态、打开控制台和停止操作。
- [x] 可选 PARTIAL_WAKE_LOCK，默认关闭并明确提示耗电。
- [x] 默认只绑定 `127.0.0.1`；SQLite 放在服务端 App 私有目录。
- [x] Python bridge lifecycle integration test：验证 Uvicorn 启动、健康检查、SQLite 创建和优雅停止。
- [x] CI 已通过共享依赖安装、Pydantic 纯 Python wheel 生成、Python 语法检查和 Uvicorn 生命周期测试。
- [x] Android Server App Gradle 构建通过并上传独立 APK Artifact：最终包含数据库导入 UI 的 run #50458811790 success，Artifact 29,406,315 bytes。
- [x] 用户在目标手机确认图形化服务端 App 已可正常使用。
- [ ] 锁屏、长时间运行、强制停止、重启及厂商电池管控的专项边界测试未逐项完成；不作为当前继续开发 P2 的阻塞项。

最终 CI：Android Server App CI run #50458811790 success；Pydantic 纯 Python wheel / Python syntax 检查通过；Python bridge lifecycle test 1 passed in 0.41s；Gradle Build SUCCESSFUL；Artifact `zhixing-ai-server-debug-apk` 29,406,315 bytes，Artifact ID 17298505674，2026-12-26 到期。`:app:testDebugUnitTest` 显示 NO-SOURCE（当前无 Kotlin 单元测试）；Python bridge 集成测试已实际执行。详见 [CI 与下载](https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50458811790)。

设计与边界：`docs/SERVER_ANDROID_APP_DESIGN.md`。图形版使用独立私有 SQLite，但现在提供手动导入 Termux 数据库的功能；停止 Termux 后导出数据库、在图形版停止状态导入，可保留原设备令牌摘要和聊天历史，不需要重新配对。含导入功能的最终 APK 已通过 CI；用户已确认图形化服务端可用。用户未逐项描述极端后台情形的测试结果，仍按 Android 系统和厂商可能中断服务的边界处理。

## S-009 — P2 普通 AI 聊天（已完成并由用户确认可用）

- [x] 服务端 DeepSeek OpenAI-compatible Chat Completions SSE：设备认证、会话隔离、输入上限、错误脱敏。
- [x] user / assistant 消息写入 SQLite；断流 / 停止后保留已生成的部分回答。
- [x] 图形服务端以 AndroidKeyStore AES-GCM 保存 DeepSeek Key，服务启动时只传入服务端进程内存。
- [x] Android 客户端流式展示、停止生成、完成后恢复历史。
- [x] Server Tests、Android Client、Android Server App 三类 CI 均通过。
- [x] 用户于 2026-12-19 确认普通聊天“可以用了”，S-009 验收关闭。
- 注：用户没有逐项报告锁屏、强停、长时间后台等专项矩阵，不据此宣称全部后台边界通过。

历史 CI：Server Tests #50460448214（19 passed）；Android Client #50460853066；Android Server App #50460877658。设计记录见 [P2_CHAT_IMPLEMENTATION_DESIGN.md](P2_CHAT_IMPLEMENTATION_DESIGN.md)。

## S-010 — P3 首版只读联网 Agent（当前版本可用，搜索由 DeepSeek 托管）

### 已实现

- [x] `server/app/agent.py`：Agent 系统约束、限长历史组装、HTTP(S) 来源验证 / 去重、DeepSeek 事件映射。
- [x] `POST /api/v1/conversations/{id}/agent/stream`：复用 Bearer 认证、会话所有权检查、32 KiB 限额和消息历史。
- [x] DeepSeek Messages API 使用 `deepseek-flash`、`deepseek_web_search` / `deepseek_read_url`、禁用 thinking，并启用高等级安全检查。
- [x] SSE 事件映射、来源持久化、停止 / 部分回答保留；客户端提供「Agent」入口。
- [x] 用户反馈当前联网搜索可以使用，但明确指出只能使用 DeepSeek 托管 API，希望改为运行在手机服务端的本地搜索工具。

### 自动化验证

| 工作流 | 结果 | 记录 |
|---|---|---|
| Server Tests | **26 passed, 1 warning** | [Run #50465966687](https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50465966687) |
| Android Client | **success** | [Run #50464802069](https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50464802069)，Artifact `17300177903` |
| Android Server App | **success** | [Run #50465966739](https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50465966739)，Artifact `17301041185` |

新版 0.3.0：client `us.zhixing.ai.next`；server `us.zhixing.ai.server.next`。旧版保留作为回退。

### 能力边界

当前搜索和网页读取是在 DeepSeek 服务端执行，不是用户手机本地执行。它保留作现有版本可用路径 / 回退，后续本地搜索功能通过验收后再切换。现有实现不执行 Shell、任意代码、文件写入或第三方副作用操作。完整历史实现记录见 `docs/DEVELOPMENT_LOG.md`。

## S-011 — DSH 风格响应式聊天工作区与会话侧栏（CI 已验证，真机验收待完成）

用户要求聊天界面增加侧边栏并优先保证手机窄屏体验。本步只改 Android 客户端：

- [x] 白色 Material 3 主题与聊天视觉基线。
- [x] 宽屏 / 平板固定左侧会话栏（292dp）。
- [x] 手机使用抽屉侧栏，顶栏菜单呼出，选择 / 新建后自动关闭。
- [x] 侧栏支持新建、标题搜索、切换、删除、刷新和连接设置。
- [x] 用户消息浅蓝靠右，助手回答直接显示在白色阅读区。
- [x] Composer 适配 IME 和系统导航栏；普通 / Agent 模式继续调用既有接口。
- [x] Android Client CI：:app:testDebugUnitTest 与 :app:assembleDebug 均成功；Run #50472030329。
- [x] Debug APK Artifact 上传成功：zhixing-ai-debug-apk，9,706,046 bytes，Artifact ID 17303188425；链接：https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50472030329。
- [ ] 目标手机竖屏 / 横屏、抽屉手势、键盘与输入区遮挡验收。

代码提交：8ce3af123c832a15361ee244aa8ee65ab714739c。
未修改服务端 API、Agent 工具逻辑或 S-010 provider-managed 搜索。此步不是完整 DSH 聊天体验；折叠思考、工具步骤卡、Markdown / LaTeX、模型选择和真实 Token / 耗时统计仍未实现。

## DSH Mobile UI 与真实思考链路（CI 已通过，真机验收待完成）

- [x] DSH Mobile MIT Markdown block parser、inline formatting、代码高亮和 Compose renderer 已接入。
- [x] Assistant 正文支持标题、段落、列表、引用、分割线、表格、链接和代码块；流式未闭合代码围栏可显示。
- [x] Assistant 品牌标识与复制动作、用户消息气泡和 DSH 风格圆角 Composer 已接入。
- [x] Agent SSE 状态事件以可折叠活动卡展示。
- [x] 普通 DeepSeek 聊天增加真实 reasoning_content 流式事件、独立历史字段和可关闭的“深度思考”开关；思考卡在生成中展开、正文开始后默认折叠。
- [x] SQLite 启动时自动迁移 reasoning_content 列，旧聊天记录保留，历史消息默认空思考字段。
- [x] 原配对认证、服务端 SQLite 历史、普通 / Agent SSE 路由和服务端密钥边界保持不变；Agent 路由仍独立运行，不伪造思考轨迹。
- [x] 修复缺少 Compose `heightIn` 导入后，Android Client CI #50475215528 success：单元测试、Debug APK 构建与 Artifact 上传成功。
- [x] APK Artifact `zhixing-ai-debug-apk`，ID 17304502578，16,593,540 bytes，2026-12-26 UTC 到期。
- [x] Server Tests 修复后 Run #50476033092 success（28 passed，1 warning）。
- [ ] Android Client Run #50475849418 因测试 mock 使用 [DONE]（当前监听器只对 completed 事件触发完成回调）导致新增禁用思考测试超时；已修正 mock 事件并提交，等待重新验证。
- [ ] Android Server App Run #50476033046 正在执行 Python bridge / Gradle 构建，Artifact 尚待上传。
- [x] 普通聊天真实思考内容链路代码与三类 CI 已通过；旧 SQLite 自动迁移测试通过。
- [ ] 目标手机竖屏 / 横屏、抽屉、键盘避让、深度思考开关、思考卡折叠 / 历史恢复验收尚未进行。

### 0.4.0 APK Artifact

| 应用 | CI | Artifact | 大小 | 下载 |
|---|---|---|---:|---|
| 知行 AI 客户端 | [#50476175297](https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50476175297) | 17304774247 | 16,600,491 bytes | [下载 Artifact ZIP](https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50476175297/artifacts/17304774247) |
| 知行 AI 服务端 | [#50476033046](https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50476033046) | 17305111658 | 29,880,498 bytes | [下载 Artifact ZIP](https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50476033046/artifacts/17305111658) |

两个 Artifact 保留至 2026-12-26 UTC。下载 ZIP 后解压，分别安装其中的 app-debug.apk。客户端与服务端必须配套升级到 0.4.0；无需清空服务端 SQLite 数据或重新配对。

## 尚未实现

- [ ] LaTeX 数学公式渲染、真实 Token / 耗时统计、模型选择。
- [ ] 附件上传和单条消息编辑 / 删除 / 重新生成；当前接口尚不支持这些操作。
- [ ] 本地搜索引擎与本地执行的 web_search / web_fetch。
- [ ] 通用服务端 Tool Registry、AgentRun / AgentStep / ToolInvocation 持久化、权限审批和审计。
- [ ] 基础计算、日期时间、单位换算等非搜索工具。
- [ ] 用户主动选择文件后的文件读取 / 搜索，以及 CSV / JSON / XLSX 数据分析。
- [ ] 参考旧版知行 AI 管理台重做 Android 服务端控制台。
- [ ] 本地笔记、提醒、天气 / 汇率适配器。
- [ ] DeepSeek ASR / TTS 语音通话、Pad 双栏 / 三栏布局。
- [ ] Windows 7 64 位完整服务端部署体验。

## 当前唯一接续点

**S-011 — DSH 风格响应式聊天工作区、DSH Mobile UI 移植与真实 thinking 链路。** Server Tests、Android Client、Android Server App 三类 CI 均通过；0.4.0 双 APK 已上传。当前仅剩目标手机的视觉 / 键盘 / 思考历史验收。

## 维护规则

每次只执行一个有限、可验收的交付步骤。完成后必须先追加 `docs/DEVELOPMENT_LOG.md`，再更新本文件、`docs/IMPLEMENTATION_ROADMAP.md` 和 `docs/NEXT_SESSION_HANDOFF.md`。详细规则见 `docs/DEVELOPMENT_PROTOCOL.md`。


## S-011 当前最新状态 — 完整 DSH 工作区整体接入（Android CI 通过）

本节是对前文“第一批 DSH 组件移植”状态的最新覆盖说明。上一次只把 Markdown、消息局部组件和 Composer 接入旧聊天页面，整体结构仍由旧版 ConversationHomeScreen / ConversationDetailScreen 自绘，用户反馈视觉差异不够。本次按用户明确要求改为 DSH 工作区作为主界面。

- [x] 新增 android/app/src/main/java/us/zhixing/ai/DshWorkspaceScreen.kt，配对成功后作为实际主入口。
- [x] DSH 风格顶栏、ModalNavigationDrawer 会话抽屉、品牌区、新建、标题搜索、最近会话、删除和设置入口。
- [x] DSH 风格欢迎页、阅读式消息列表、用户 / Assistant 排版、历史与实时 reasoning 卡、Agent 活动卡。
- [x] DSH Composer：普通 / 联网 Agent 模式、深度思考开关、发送 / 停止按钮。
- [x] DSH 风格设置页：分组卡片、连接检测、服务端地址、配对安全和关于信息。
- [x] 主流程与主题色调整；客户端升为 0.5.0 / versionCode 5。
- [x] 配对令牌、Android Keystore、ServerApi、普通 / Agent SSE、服务端 SQLite 历史保持不变；本步没有改服务端代码或 API 契约。
- [x] Android Client CI Run #50478998875 success；单元测试、Debug APK 构建、Artifact 上传均通过。
- [x] Artifact：zhixing-ai-debug-apk，ID 17306127235，16,692,490 bytes；到期 2026-12-26T10:59:15Z。
- [ ] 目标手机验收：窄屏抽屉、键盘避让、会话操作、Markdown / 思考区、Agent 模式、设置页与横屏布局。

### 本次刻意不移植的 DSH 功能

当前知行后端未提供对应契约，因此不启用模型 / Provider 直连配置、客户端 API Key 输入、附件上传、单条消息编辑 / 删除 / 重新生成、重命名 / 置顶、真实 Token / 耗时统计、LaTeX 与 HTML 工具预览。不绕过 ServerApi、设备认证与服务端 Key 边界，也不显示无效控件。

### 0.5.0 客户端 Artifact

- CI：https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50478998875
- Artifact：https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50478998875/artifacts/17306127235
- 只需更新 Android 客户端；0.4.0 图形化服务端继续兼容，本步不要求重配对或清理 SQLite。


## 0.5.1 — DSH 视觉一致性修正（代码已提交，Android CI 进行中）

用户提供 0.5.0 真机截图并指出界面“全是原生组件”。复核结论：DSH Mobile 上游本身就是 Kotlin / Jetpack Compose 原生应用，因此不能通过改成 WebView 解决；真正欠缺的是把 DSH 上游定制主题和界面组件忠实移植，而不是继续用默认 Material 组件拼出相似结构。

本轮已提交：
- 新增 `ui/theme/ZhixingDshTheme.kt`：采用 DSH 固定浅色配色与 typography，避免 OEM Material You 动态颜色改变观感，并设置浅色系统栏。
- 新增 `ui/components/DshCommon.kt`：移植紧凑图标按钮、模式胶囊、打字点和轻呼吸动效。
- 重做 `DshComposer`：由默认 FilterChip + 大块按钮改为 DSH 紧凑输入器布局、圆角输入面、圆形发送 / 停止按钮；普通 / Agent / 深度思考选项使用定制 capsule。
- 调整主顶栏按钮、会话抽屉、欢迎页、用户气泡、Assistant 正文和 reasoning 卡，使其与上游 DSH 对应组件一致。
- 客户端版本升至 0.5.1 / versionCode 6；服务端 API、配对、SQLite、SSE 均未修改。

验证：Android CI Run #50488598955 正在执行 `:app:testDebugUnitTest` 与 `:app:assembleDebug`，当前尚未完成；Artifact 尚未上传。本轮不把代码提交视为构建成功，不提供 0.5.1 下载链接。


## 0.5.1 DSH 视觉一致性修正 — CI 已通过，真机验收待完成

对 0.5.0 真机截图的复核确认：旧实现虽然换了工作区结构，但关键控件仍是默认 Material 3 外观。上游 DSH Mobile 本身是 Compose 原生应用；本轮改为适配其真实的固定主题与自定义组件，而不是改为 WebView。

- [x] 固定 DSH Light 色板、Typography、状态栏 / 导航栏样式（`ui/theme/ZhixingDshTheme.kt`）。
- [x] 紧凑图标按钮、模式 capsule、打字点 / 呼吸动效（`ui/components/DshCommon.kt`）。
- [x] Composer 改为紧凑 BasicTextField 输入面板和圆形发送 / 停止按钮；普通 / Agent / 深度思考改用自定义 capsule，默认 Material FilterChip 已从主 Composer 移除。
- [x] 顶栏按钮、会话抽屉、欢迎页、消息正文、用户气泡和 reasoning 卡按 DSH 上游对应组件调整。
- [x] 客户端升至 0.5.1 / versionCode 6；服务端未修改，0.4.0 服务端继续兼容。
- [x] Android Client CI Run #50488932635 **success**：`:app:testDebugUnitTest`、`:app:assembleDebug`、Artifact 上传成功。
- [x] Artifact：`zhixing-ai-debug-apk`，ID `17309528415`，16,708,558 bytes；到期 `2026-12-26T12:45:54Z`。
- [ ] 目标手机验收：主页面真实视觉、Composer 高度、模式切换、抽屉、键盘避让、消息与 reasoning 样式。

首轮 CI #50488598955 曾因 `DshChatComponents.kt` 漏导入 `androidx.compose.ui.draw.clip` 失败；补齐 import 的提交 `7864a74f2555f2c631632014570d37a840e41192` 后，Run #50488932635 完整通过。不可把首轮失败误记为成功。


## 0.5.2 — 按第二张真机截图继续贴近 DSH 原版布局（CI 进行中）

用户指出 0.5.1 仍有很多组件与 DSH 不一致。复核上游 ChatScreen.kt 和 Composer.kt 后，最明显的差异是知行额外增加了 Composer 上方三枚模式按钮，而 DSH 原版把服务 / 模型选择放在顶栏；上游 Composer 自身只有一个输入行与圆形发送 / 停止按钮。

- [x] 移除 Composer 上方的普通 / Agent / 深度思考胶囊行。
- [x] 把普通聊天 / 联网 Agent / 深度思考选择移到顶栏标题副标题的 DSH 下拉菜单。
- [x] Composer 改为上游对应的单行输入布局，保留知行现有 Agent 占位文案与发送 / 停止逻辑，并支持 IME Send。
- [x] 欢迎页删除重复“新建对话”文字按钮，采用 DSH 原版欢迎内容布局。
- [x] 设置页返回控件、连接测试操作与分组容器进一步向 DSH SmallIconButton / TextButton / Section 靠拢。
- [x] 客户端升为 0.5.2 / versionCode 7；服务端不改。
- [ ] Android Client CI Run #50494476555：正在执行，待单测 / assemble / Artifact 上传最终结果。
- [ ] 目标手机验收：等待 0.5.2 Artifact 与新截图。

本轮只修正截图能直接证明的可见差异；不把所有底层 Compose / Material3 primitives 去掉，因为 DSH 上游本身也使用 Compose Material3 TopAppBar、DropdownMenu 等。重点在于完整复用上游的版式、尺寸、控件样式和布局结构。


### 0.5.2 最终验证结果

- [x] Android Client CI [Run #50494760698](https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50494760698) **success**。
- [x] `:app:testDebugUnitTest`、`:app:assembleDebug`、Artifact 上传及 CI cleanup 全部通过。
- [x] Artifact：`zhixing-ai-debug-apk`，ID `17312293348`，16,709,661 bytes；到期 `2026-12-26T13:46:43Z`。
- [x] [下载 0.5.2 APK Artifact ZIP](https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50494760698/artifacts/17312293348)。
- [ ] 目标手机视觉验收尚未进行；需用户安装后提供新截图。
- 首轮 #50494476555 因旧 `MainActivity.kt` 页面仍使用旧 Composer 参数失败；修复提交 `cd605a4881536a0f7e4f1e217d6570b4688d3cd7` 后，Run #50494760698 全部通过。


---

## S-011 最新状态覆盖 — 0.5.3 DSH 核心组件移植（CI 通过，真机待验收）

> 本节覆盖本文件中早期 0.5.0 / 0.5.1 / 0.5.2 的“当前接续点”描述；历史记录保留用于追溯。

- [x] 新增 android/app/src/main/java/us/zhixing/ai/DshMobileUi.kt，按 DSH Mobile 上游组件实现适配知行数据模型：会话抽屉、Composer、消息行、欢迎页。
- [x] DshWorkspaceScreen.kt 主流程已切换为调用上述组件；旧手写 Drawer / Welcome 克隆不再作为主页面实现。
- [x] DshCommon.kt 的小图标按钮改为上游实际使用的 Material3 IconButton 组件。
- [x] Composer 支持多行高度增长（24dp 到 144dp，最多 6 行），语音输入使用 Android 系统识别 Activity，并将识别结果作为草稿。
- [x] 欢迎页居中和 DSH 聊天内容留白已对齐。
- [x] 滚动行为改为仅在用户仍靠近底部时跟随流式输出；上滑阅读期间不因每个 token 强制拉回，并提供“回到底部”入口。
- [x] 客户端升级为 0.5.3 / versionCode 8；图形化服务端保持 0.4.0。
- [x] Android Client CI #50496969675 success：:app:testDebugUnitTest、:app:assembleDebug、Artifact 上传和 cleanup 全部通过。
- [x] APK Artifact：zhixing-ai-debug-apk，ID 17312944190，16,729,333 bytes；SHA-256 8c7885ce2430887076c1b409375529636935e95818b0d2de080cd413844408b1；到期 2026-12-26 UTC。
- [x] 仅客户端 UI / 滚动逻辑变化；配对、Android Keystore、ServerApi、SSE、服务端 SQLite 和模型 Key 边界未修改。
- [ ] 目标手机验收：欢迎页、抽屉、消息区、Composer 多行、语音、软键盘、流式滚动 / 回到底部、深度思考、Agent 和设置页。
- [ ] 根据真实截图决定是否需要小范围视觉修复；设备验收结束前不标记 S-011 关闭。

### 本轮 CI 编译修复记录

- 初轮提交 d9dee2be87749b5f237e0ebda2df28e583fcad3a 漏掉 Icons.Outlined.AutoAwesome 导入。
- 清理未用 import 时又误删了抽屉新建按钮需要的 Icons.Outlined.Add。
- Android Client CI #50496564631 / #50496615470 / #50496912925 因这两个图标导入缺失失败，Artifact 未生成。
- 修复提交 282c816c6a3ceb0c7213fd719e780684b0d97dd4 补齐两个导入；Run #50496969675 完整通过并上传 0.5.3 Artifact。


---

## S-011 最新状态覆盖 — 0.5.4 SimpleChat v1.1.3 主聊天视觉基线（CI 通过，真机待验收）

> 本节覆盖早期 0.5.0–0.5.3 的当前 UI 接续描述；旧版本记录保留用于追溯。

- [x] 核实用户 About 页面：SimpleChat 1.1.3 (16)，包名 com.simplechat.app，项目地址 Pokanshuu/Simple-Chat。
- [x] 固定上游源码标签 v1.1.3 / commit ce0e5f830794d1708ad38a6c5bb13d748ffa8ce5；MIT 许可证已记录在 THIRD_PARTY_NOTICES。
- [x] 采用 v1.1.3 浅色主题、0.925 字体比例与正文排版。
- [x] 主顶栏改为 56dp 单行布局；保留知行原有 Markdown 导出 / 删除当前对话操作。
- [x] 空态改为 44dp 对话图标和“一起对话，开始创作吧”单句；删除旧版三张建议卡。
- [x] 输入区改为 24dp 圆角白色面板、16dp 内边距、轻描边 / 阴影，多行输入在上、32dp 控件行在下。
- [x] 控件行使用设置入口、图标 + 箭头模式胶囊、语音和发送 / 停止；不显示后端未实现的附件 / 上下文统计入口。
- [x] 用户气泡采用 82% 最大宽度、14dp 横向 / 11dp 纵向内边距、#DCE6FF 浅蓝底和 SimpleChat 非对称底角圆角。
- [x] Android Client CI #50504042488 success：:app:testDebugUnitTest、:app:assembleDebug、Artifact 上传和 cleanup 全部通过。
- [x] 客户端升级到 0.5.4 / versionCode 9；图形化服务端保持 0.4.0，配对 / API / SQLite / SSE 均未改变。
- [x] APK Artifact：zhixing-ai-debug-apk，ID 17316156899，16,732,864 bytes；SHA-256 92df9e4543e9b7761314b2d20ec7c4b81eaa76d7d2915748dae1fddc0fcd4de8；到期 2026-12-26 UTC。
- [ ] 目标手机验收：首页空态、顶栏、消息气泡、助手 Markdown、输入面板、模式 / 语音 / 发送、键盘避让、抽屉和设置页。
- [ ] 目标手机验收前不标记整个聊天 UI 已完成；会话抽屉和 Markdown / reasoning 渲染仍有后续适配空间。

### 0.5.4 CI 过程记录

- Run #50502923904 / #50502969034：主题入口与旧字体兼容符号遗漏，失败。
- Run #50503442411 / #50503556658：Composer 形状 / 颜色导入与 BoxWithConstraints maxWidth 作用域有误，失败。
- Run #50503681765 / #50503738381：中间修复提交仍有缺失导入，失败。
- 提交 60011121a875a7e861f64b8701a03f13dd790317 补齐 SimpleChatPalette 导入后，Run #50504042488 完整通过。


---

## S-011 后续修复 — 0.5.5 菜单与 IME 输入位置（CI 通过，真机待验收）

- [x] 右上角更多菜单改为共享 SimpleChatPopupCard / SimpleChatPopupItem，不再使用 Material3 默认 DropdownMenu 的大灰色背景与宽松行距。
- [x] 底部普通对话 / Agent / 深度思考菜单使用同一自定义浮层，浅灰白背景、18dp 圆角、描边和柔和阴影。
- [x] 更多菜单保留 Markdown 导出禁用状态与删除当前会话；现有删除确认逻辑没有改变。
- [x] 模式选择逻辑和状态不变；Popup 设置为 focusable，可通过返回键和点击外部关闭。
- [x] MainActivity 的 Activity 配置 windowSoftInputMode=adjustResize。
- [x] Composer 容器追加 imePadding()，与 navigationBarsPadding() 一起处理键盘和系统导航栏 insets。
- [x] 客户端升级为 0.5.5 / versionCode 10；服务端保持 0.4.0。
- [x] Android Client Run #50505688066 success：:app:testDebugUnitTest、:app:assembleDebug、Artifact 上传和 CI cleanup 全部通过。
- [x] APK Artifact：zhixing-ai-debug-apk，ID 17316512899，16,738,880 bytes；SHA-256 8b7231caafefc42ee8dae0b11b6ce547cf2396461bb90588bde484964ef3e6dc；到期 2026-12-26 UTC。
- [ ] 目标手机验收：两个菜单外观 / 锚点、输入法弹出和收起时输入栏位置、多行输入与键盘交互。
- [ ] 未收到真实设备截图前，不宣称 IME 位移在目标手机已经验收。

## 0.5.5 真机截图反馈 — 模式 Popup 遮挡 Agent 活动卡片（2026-12-20）

- [x] 已取得并检查用户提供的 0.5.5 实际聊天截图。
- [x] 确认模式浮层外观已应用，但展开后覆盖 Agent 活动卡片，实际内容可见区域不足。
- [x] 定位到 `DshMobileComposer` 的 `Popup(alignment = Alignment.BottomStart)`：浮层在底部模式胶囊上方展开，Popup 不参与 `Scaffold` bottomBar 的布局测量，因而不会为聊天列表预留空间。
- [x] 由 0.5.6 修正模式菜单与聊天内容的空间关系；没有隐藏 Agent 活动卡片或移除模式选项。
- [x] 复核软键盘 / 系统导航栏 Insets；保留 adjustResize 与 Compose imePadding / navigationBarsPadding 自动处理。
- [x] 0.5.6 已通过 Android 单测、Debug APK 构建和 Artifact 上传。真机验证仍待用户确认。
- [ ] 用户目标手机验收；CI 通过不等于真机验收。

当前 0.5.5 APK Artifact #50505688066 / ID 17316512899 是问题复现版本，不能标记为本轮修复版。


## S-011 后续修复 — 0.5.6 模式菜单布局与 IME 协调（已合并 main，CI 通过，真机待验收）

- [x] 根据 0.5.5 真机截图确认模式 Popup 覆盖 Agent 活动卡片。
- [x] 移除 Composer 模式菜单的独立 `Popup`，改为 Composer 内部参与测量的 `AnimatedVisibility` 行。
- [x] 菜单展开时 bottomBar 实际增高，Scaffold 为聊天内容缩小视口；不隐藏 Agent 活动卡片、不删减菜单项。
- [x] 保留普通对话、联网 Agent、深度思考三种选项和既有回调。
- [x] 加入返回键关闭菜单；输入框获得焦点时关闭菜单。
- [x] 复核 Insets 路径：Manifest 继续使用 `adjustResize`，bottomBar 继续使用 `navigationBarsPadding().imePadding()`；不叠加手动 IME 高度偏移。
- [x] 客户端版本升级为 0.5.6 / versionCode 11；服务端保持 0.4.0。
- [x] Android Client Run #50585349367 success：:app:testDebugUnitTest、:app:assembleDebug 和 Artifact 上传均通过。
- [x] APK Artifact：ID 17349557205，16,739,671 bytes；SHA-256 2d6b2d79a51282dfb34e500c719dcf018e381842674385d4020c115b2175efe6；[下载 0.5.6 APK ZIP](https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50585349367/artifacts/17349557205)。
- [ ] 用户在目标 Android 手机上验收菜单不遮挡 Agent / 输入框，以及键盘开合时输入栏位置。
- [ ] 真机确认通过前，不将 S-011 聊天 UI 整体验收为完成；不提前启动本地搜索 / Tool Registry 新主题。

- [x] PR #1 已于 2026-12-20 squash merge 到 main，合并提交 e2e4aa1be70d7559090e3881e8d5c2ebf15a3a81。

## S-011 UI 适配 — SimpleChat 参考式聊天设置面板（代码已合并 main，CI 通过，真机待验收）

- [x] 根据用户提供的左右截图确认目标：独立输入卡 + 下方展开式聊天设置卡。
- [x] 核对旧服务端能力边界：普通聊天只支持 thinking 布尔值；后端固定一个服务端模型；没有多模型切换 API。
- [x] 设计真实能力映射：模式选择、思考关闭 / 开启、当前模型显示；不伪造 high / max 档位和多模型清单。
- [x] Composer 输入卡与设置卡分离；设置卡使用展开 / 收起动画并参与 Scaffold bottomBar 测量。
- [x] 模式面板打开时主动收起 IME 并清除输入焦点，输入框重新获得焦点时自动收起面板。
- [x] 新增客户端模型 DTO 与 Bearer 认证 GET /api/v1/models。
- [x] Android Client 目标版本升至 0.5.7 / versionCode 12；图形化服务端目标版本升至 0.4.1 / versionCode 5。
- [x] Server Tests Run #50587912376：success。
- [x] Android Client Run #50587966858：success；单测 / Debug APK / Artifact 上传通过。
- [x] Android Server App Run #50587912406：success；Python bridge / Uvicorn 生命周期 / Gradle Build / Artifact 上传通过。
- [x] 客户端 Artifact ID 17350841100；APK SHA-256 `aa4312bfaad375cb4650169885d19d191706e80d8a5531d03bd6a313009934af`；[下载客户端 ZIP](https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50587966858/artifacts/17350841100)。
- [x] 服务端 Artifact ID 17350391650；APK SHA-256 `b5793debb241adf18d471cdf1e3c5c5bb6fdb1e780636a92ccdba7a0436eed77`；[下载服务端 ZIP](https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50587912406/artifacts/17350391650)。
- [ ] 目标手机验收；需安装客户端 0.5.7 和服务端 0.4.1。旧服务端 0.4.0 会提示模型接口不支持，但普通聊天不受影响。

- [x] PR #2 已于 2026-12-20 squash merge 到 main，合并提交 `8b2fd9068b2be6c324c3b59f0972982cfbe6c60f`。

## 0.5.8 / 0.4.2 — Agent 记录、Token usage、滚动 / 性能与服务端管理台（CI 已通过，真机待验收）

### 客户端

- [x] Agent 活动记录改为 DSH 风格可展开步骤时间线，区分搜索 / 网页读取和开始 / 完成状态，显示实际运行耗时。
- [x] Agent 最终回答在活动时间线后固定渲染，完成后不再从流式区域跳回活动卡片上方。
- [x] 用户手动上滑时暂停自动跟随，回到最底部后恢复；提交新问题时重新跟随。
- [x] SSE 增量以约 80ms 缓冲刷新；流式期间使用轻量纯文本，完成后再渲染 Markdown。
- [x] 从回复消息的真实 usage 显示输入 / 输出 / 缓存 / 思考 Token；没有 usage 的历史消息不估算。

### 服务端与存储

- [x] 读取 DeepSeek Chat Completions 最终 usage 和 Messages API 最终 message_delta usage。
- [x] 将逐条 usage 持久化至 SQLite `usage_json`，旧数据库启动时自动加列，不清空会话 / 消息历史。
- [x] Agent SSE 传递结构化活动元数据与实际用量；消息历史返回真实 usage 字段。
- [x] 旧消息或没有 usage 的消息不下发 `usage: null`，保持原消息 JSON 形状。
- [x] 服务端图形控制台改为总览 / 模型 / 工具 / 管理四个页面，保留服务生命周期、端口 / 配对码、Keystore Key、Termux 数据库导入、WakeLock 和系统设置。
- [x] 未实现的聚合用量、延迟趋势、工具注册表和审批仍明确标记暂无 / 未开放，不伪造图表。

### 自动化验证

- [x] Server Tests #50590211086：success。
- [x] Android Client CI #50590597875：success。
- [x] Android Server App CI #50590424652：success。
- [x] 客户端 0.5.8 / versionCode 13；服务端 0.4.2 / versionCode 6。
- [x] 客户端 APK SHA-256：`50d0f020e62dae7b6cdf9c321ac914c26506106f300818d4d6534a1107cb130c`；Artifact ID 17352040083。
- [x] 服务端 APK SHA-256：`6920357ad498a145bfef845d8e593bcec49eb1a1699d14f3fb5a214d2a18be25`；Artifact ID 17351780721。
- [ ] 用户目标手机验收：活动时间线、答案位置、上滑不被拉回、流式流畅度、Token 显示和四页服务端 UI。

- [x] PR #3 已于 2026-12-20 squash merge 至 main；合并提交 `616ad260440b60f4f5f40338ab6d9cc4dd2b21e6`。
- [x] PR 最终提交 `cc2ce97c4aef2ed7f58fd155e4a52df1cf70adf4` 的 Server Tests、Android Client CI、Android Server App CI 均 success。
- [x] 最终 PR Artifact：客户端 17351294481（ZIP SHA `9714b44e203d07ade9932f5f85ab12a945e406e3fe2bddbebad34185d5dfd667`）、服务端 17352215254（ZIP SHA `885618c0cb5f33e926ada112072fcee9acbe4cf455d8bada134c3ba749ce5235`）。
- [x] main 合并提交的独立 workflow 复核：Server Tests #50591247710、Android Client CI #50591247681、Android Server App CI #50591247693 均 success。
- [ ] 目标手机真机验收；CI 成功不等于设备通过。

## 0.5.9 / 0.4.3 实现（已合并 main；真机待验收）

- [x] 普通聊天和 Agent 的日期 / 时间问题使用手机服务端本地系统时钟与时区；在 API Key 检查前执行。
- [x] 新增 date_time 单测和 Agent API 测试；普通聊天日期 API 测试通过 PR #4 Server Tests（48 passed）。
- [x] DeepSeek Flash 模型元数据声明 1,000,000 token 上下文容量；自定义未知模型不猜值。
- [x] Composer 下方独立 Token / 上下文面板：真实 usage 累计、输入 / 输出 / 缓存 / 思考、最近 40 条上下文占用估算、预计剩余容量。
- [x] 服务端管理台改为总览 / 模型API / 提示词Agent / 调用记录 / 安全备份五分区。
- [x] 普通聊天与 Agent 补充提示词通过本机管理 API 存储在 SQLite，后续请求使用。
- [x] 管理 API loopback guard + 远端 403 测试；Provider Base URL 不返回 userinfo / 密码 / Key。
- [x] SearchMob 独立伴侣应用桥接：loopback health / query、显式本地搜索触发、无云端回退测试；SearchMob 另行安装，AGPL-3.0 上游不打包进知行 APK。
- [x] RustXNG v0.41.0 Android ARM64 NDK 编译探针；只证明可编译，不代表集成。许可证评估未完成，不打包 RustXNG。
- [x] PR #4 最终 Server Tests #50600351976（48 passed）、Android Client CI #50600351974、Android Server App CI #50600351911 均 success；客户端 Artifact 17355152872，服务端 Artifact 17356125093。
- [x] PR #4 已 squash merge 到 main，合并提交 `52d1bc2ead4df654eae59bf3799c1953e00282c7`。
- [ ] 目标手机真机验收；CI 不等于视觉 / 性能验收。


## S-013 — SearchMob 本地搜索桥接与候选验收（2026-12-20）

- [x] 本机 `web_search`：通过独立 SearchMob 应用的 `127.0.0.1:8787` loopback API；显式“本地搜索：”前缀触发。
- [x] 健康检查 / 搜索路由 / SearchMob 结果标准化 / 不回退云端测试。
- [x] Android 服务端管理 UI 检测 SearchMob，可打开已安装应用或发布页面。
- [x] Server Tests 48 passed；Client / Server App CI 与 RustXNG ARM64 编译探针通过。
- [ ] 本地 `web_fetch`、通用 Tool Registry、模型自主编排与目标手机真实联网查询验收。
- [x] PR #4 / main 合并（`52d1bc2ead4df654eae59bf3799c1953e00282c7`）。
- [ ] 用户安装后真机验收。

## PR #4 合并状态（2026-12-20）

- [x] main 包含客户端 0.5.9 / versionCode 14 和服务端 0.4.3 / versionCode 7。
- [x] Server Tests #50600351976：48 passed；Client #50600351974、Server App #50600351911 均 success。
- [x] 客户端 Artifact 17355152872；服务端 Artifact 17356125093；链接与 SHA-256 见 README。
- [x] 合并后 main push 的 Server Tests #50600521762、Android Client #50600521790、Android Server App #50600521799 均 success；额外 RustXNG 兼容性探针 #50600521789 仍在运行。
- [ ] 目标手机端到端验收；本地 web_fetch、通用 Tool Registry 和模型自主编排仍未实现。


## S-014 — 统计 / 上下文面板开关（开发分支，CI 待验证）

- [x] 面板默认隐藏；新安装与没有旧偏好的设备不再占据聊天底部空间。
- [x] 顶栏更多菜单新增“用量与上下文面板”开关，并显示当前状态。
- [x] 显示状态写入本机 SharedPreferences；不修改服务端数据或会话结构。
- [x] 面板内部提供“隐藏”入口；关闭后整个面板从 bottomBar 移除，不保留占位。
- [ ] Android Client CI / PR checks。
- [ ] 目标手机验收：首次打开默认不显示；开启后显示；菜单关闭和面板内隐藏均生效；重启后偏好保持。
- 下一步：S-015 聊天列表、流式更新和滚动性能重构。


## S-014 — 统计 / 上下文面板可关闭（已合并 main，真机待验收）

- [x] 默认隐藏统计面板；没有本地偏好时不占聊天底部空间。
- [x] 顶栏更多菜单可打开 / 关闭面板并展示当前状态。
- [x] 偏好保存在客户端本地 SharedPreferences；不写入服务端、不改变 SQLite schema。
- [x] 面板内部提供隐藏入口；关闭后整个面板不再组合，不保留空白高度。
- [x] PR #5 已合并 main（`14735c00b0fc902db9bc6e0d166107e5cd496f56`）。
- [x] Android Client CI #50602746843：单元测试、Debug APK 构建及 Artifact 上传 success。
- [ ] 真机验收：默认隐藏、菜单打开 / 关闭、面板内隐藏、App 重启后偏好保持。
- 下一步 S-015：聊天列表 / 流式增量 / 滚动性能重构。


## S-015 — 聊天列表 / 流式更新性能（开发分支，CI 待验证）

- [x] 移除随每个流式文字长度变化触发的 `scrollToItem` effect。
- [x] 只在消息 / Agent 活动结构性新增时定位列表；改用下一帧后的一次非动画定位。
- [x] 首次载入会话历史改为非动画定位；“回到底部”按钮保留明确的动画动作。
- [x] LazyColumn 消息、Agent 活动、流式助手、最终答案和尾项均指定 contentType；消息 key 保留 message ID。
- [x] 缓存过滤后的消息列表，避免流式重组期间反复创建过滤结果。
- [ ] Android Client CI / PR checks。
- [ ] 真机验收：长回答持续生成时视口不抖动；手动上滑不被抢回；回到底部功能正常；列表滚动流畅。
- 遗留：超长 Markdown 消息分页 / 代码块交互与更完整 SimpleChat 消息操作属于 S-016。


## S-015 — SimpleChat 参考式列表 / 流式滚动性能（已合并 main，真机待验收）

- [x] 删除每次流式文本增量触发的滚动 effect；不再对每个约 80ms 批次滚动列表。
- [x] 只有消息或 Agent activity 结构性插入后才定位一次；等待下一帧后非动画定位。
- [x] 消息 ID key / role contentType；Agent、流式、最终答案和尾部 spacer 声明 contentType。
- [x] final Agent answer 与过滤消息集合使用 remember。
- [x] PR #6 已合并 main（`35f9c475560eb2a42d160c3bf32d569c67b3bc4a`）；Android Client CI #50603181025 success。
- [x] Artifact ID 17355824480；ZIP SHA-256 `58e774902b0ea1594d393a7fd5eb50c05a9bac57eaf79a236cd16d1b9df2128d`。
- [ ] 真机长回答 / 多步 Agent / 手动上滑 / 回到底部性能验收。
- 说明：此项消除了已定位的滚动触发源，但不代表所有卡顿来源已通过设备测试。


## S-016 — 聊天消息交互 / 长代码块阅读（候选分支，CI 待验证）

- [x] 用户消息增加系统分享动作；复制动作与时间显示保留。
- [x] 助手回复增加系统分享动作；复制和真实 Provider usage 展示保留。
- [x] Markdown 长代码块超过 18 行时默认折叠；可展开 / 收起。
- [x] 折叠态只对可见代码片段执行语法高亮；“复制代码”仍复制完整内容。
- [ ] Android Client CI / PR checks。
- [ ] 真机验收：用户 / 助手消息分享、复制；长代码块折叠 / 展开 / 完整复制。
- [ ] S-016 后续：会话全文搜索与结果定位、宽屏双栏布局、超长消息分段阅读。


## S-016 第一批 — 消息分享与长代码块折叠（已合并 main，真机待验收）

- [x] 用户消息操作条增加 Android 系统分享按钮；复制保留。
- [x] 助手回复增加 Android 系统分享按钮；复制和真实 usage 保留。
- [x] Markdown fenced code block 超过 18 行默认折叠；支持展开 / 收起。
- [x] 折叠态只高亮可见代码段；完整复制仍复制全部源代码。
- [x] PR #7 已合并 main（`baa38ffbb10497375d64c3e2351085260aecb095`）；Android Client CI #50603794769 success。
- [x] Artifact ID 17356433000；ZIP SHA-256 `db589299a8b8bbc5e10b329570cae17faca6a3e00b30e8b8dbb098f7bb9560d9`。
- [ ] 真机分享 / 复制 / 长代码块展开验收。
- [ ] S-016 剩余：会话全文搜索与定位、宽屏双栏、超长普通 Markdown 分段阅读。


## S-016 第二批 — 会话全文搜索与命中定位（开发分支，CI 待验证）

- [x] 新增设备认证 `GET /api/v1/search/messages`，query 2–120 字，limit 1–50。
- [x] SQLite 查询以配对用户 `user_id` 限定会话，不返回 reasoning_content、用量或配置字段；结果只返回短 snippet。
- [x] 侧栏搜索会话标题（本地）和所有消息正文（服务端 320ms 防抖）；小于 2 字不发请求。
- [x] 搜索结果显示会话标题、角色、时间与命中片段；点击后打开会话、定位并高亮消息。
- [x] 搜索跳转期间抑制自动滚到底部，避免定位被常规跟随行为覆盖。
- [x] 新增 Store / API / Android ServerApi 搜索测试。
- [ ] Server Tests / Android Client CI / PR checks。
- [ ] 真机验收：跨会话搜索、快速输入取消旧请求、点击跳转、历史加载与目标定位。
- [ ] S-016 剩余：宽屏双栏、超长普通 Markdown 分段阅读。


## S-016 第二批 — 会话全文搜索 / 定位（已合并 main，真机待验收）

- [x] 新增设备认证 `GET /api/v1/search/messages`；query 2–120 字，limit 最大 50。
- [x] SQLite 以当前 device user_id 隔离；只搜索 user / assistant 正文，不返回 reasoning / usage / secrets。
- [x] 侧栏支持会话标题本地即时过滤和消息正文服务端 320ms 防抖搜索。
- [x] 命中结果显示会话 / 角色 / 时间 / snippet；点击后打开会话、定位并短暂高亮。
- [x] 搜索跳转期间暂停自动跟随，防止目标位置被滚动逻辑抢走。
- [x] Store 用户隔离 / 通配符、API Bearer、Android URL 编码 / DTO 测试通过。
- [x] PR #8 已合并 main（`4e96ff44e5569bfa7ba14b57eb5f33761f4bc3c1`）；Server Tests 50 passed，Android Client 与 Server App CI success。
- [x] Client Artifact 17356994196；Server Artifact 17357306997；下载和 SHA-256 见 README。
- [ ] 真机跨会话搜索 / 定位验收。
- [ ] S-016 剩余：宽屏双栏、超长普通 Markdown 分段阅读。


## S-017 — SearchMob 核心内置服务端（候选代码已提交，CI / 真机待验收，2026-12-22）

- [x] 固定 SearchMob v26.11.02 上游提交 `e9ee5a414f4781a0b95b153bb3347bed1d9ba5a2`，保留 AGPL-3.0-or-later LICENSE 和来源说明。
- [x] 将 EngineAdapter / EngineRegistry / HttpEngineAdapter、并发 Aggregator、URL 规范化、日期解析、隐私 HTTP 处理和五个免 Key 适配器导入 Android 服务端源码。
- [x] 新增 `LocalSearchBridge`：Chaquopy/Python 通过 Java 静态桥接调用引擎，不启动额外 App / HTTP 端口。
- [x] 现有 `ServerForegroundService` 负责引擎启动、停止、失败回滚与资源释放。
- [x] Python 本地搜索改为进程内桥接，状态 API 输出 `local_search`；显式本地搜索失败继续禁止云端回退。
- [x] 管理台改为显示内置引擎运行状态和五个来源，删除独立 SearchMob 安装 / 打开入口。
- [x] 新增 Python bridge mock tests 与 Android runtime lifecycle tests。
- [x] 服务端候选版本提升到 0.4.4 / versionCode 8。
- [ ] Server Tests 与 Android Server App CI。
- [ ] 目标手机安装候选服务端，验收前台服务重启 / 停止、五个搜索源真实查询、搜索超时和无云端回退。
- [ ] 若真实设备验收通过，合并 PR 并更新稳定版本与 Artifact 记录。

当前唯一接续点：先修正本候选的构建 / 测试失败，再完成 Android 真机联网验收；S-018 web_fetch 暂不提前开始。


## S-017 最新验证状态 — Android CI 与 APK 已通过（2026-12-22）

此前“CI / APK 待完成”的候选状态已被本节覆盖。S-017 候选代码仍在 PR #9 分支，尚未合并 main。

- [x] Server Tests Run #88（ID 51103367461）success。
- [x] Android Server App CI Run #142（ID 51105227780）success；Kotlin 编译、Android 单元测试、Debug APK 构建和 Artifact 上传均通过。
- [x] 修复 Kotlin 2.0.21 与 coroutines 1.11.0 metadata 不兼容：固定 coroutines core / android 为 1.9.0；没有升级 Kotlin / AGP。
- [x] Artifact `zhixing-ai-server-debug-apk`，ID 17565583556；ZIP 31,033,437 bytes，内含 APK 49,194,327 bytes。
- [x] APK SHA-256：`2ec18747dd6eee30333270ae29d5e51883ea5a431b8c3676082ad96c4015f17d`；包含 `arm64-v8a` 原生库。
- [ ] 目标手机覆盖安装 0.4.4 后的配置 / SQLite / 配对保留验收。
- [ ] 五个免 Key 引擎的真实公网查询、普通 Agent 路由、失败不回退和前台服务停止 / 重启验收。
- PR #9 仍为 Draft，真机通过前不合并。详细安装和验收步骤见 [S-017 CI 与 APK 验证记录](S017_EMBEDDED_LOCAL_SEARCH_VALIDATION.md)。

**当前唯一接续点：目标手机安装 0.4.4 候选服务端并执行上述真机验收。**

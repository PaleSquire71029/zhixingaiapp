# 知行 AI：Android 优先实施路线图

## 产品里程碑

| 里程碑 | 验收终点 | 状态 |
|---|---|---|
| P0：项目基础 | 产品边界、Android / 服务端架构、开发协议、CI 建立 | 完成 |
| P1：本地消息存储闭环 | 设备配对、会话、消息写入 / 读取、重启恢复 | 完成；目标手机核心流程通过 |
| P2：普通 AI 聊天 | DeepSeek 对话、流式显示、停止生成、历史恢复 | S-009 完成；用户确认可用 |
| P3：本地 Agent 工具体系 | 服务端 Tool Registry、搜索 / 读取、基础工具、文件 / 数据处理、权限 / 审计 | S-010 云端托管搜索可用；本地工具体系尚未完成 |
| P4：AI 体验与服务端管理台 | DSH / SimpleChat 聊天 UI、Agent 时间线、逐条 Token 和四页服务端基础管理台已实现；聚合统计、工具注册表、语音和 Pad 自适应仍待实现 | 进行中 |
| P5：稳定性与 Windows | Android 服务稳定性、Windows 7 64 位服务端 | Windows 延后 |

## 已完成原子步骤

| 编号 | 结果 | 验证 |
|---|---|---|
| S-001 | 确立 Android 优先路线、手机服务端宿主、Windows 延后 | 文档核对 |
| S-002 | 建立 FastAPI、SQLite、健康检查、配对与会话 API | Server Tests |
| S-003 | 配对码限制、设备令牌摘要、持久化与用户隔离 | 自动化测试 |
| S-004 | Kotlin + Compose Android 客户端配对骨架 | Android CI |
| S-005 | 修复 Maven 依赖限流并上传 Debug APK | Android CI |
| S-006 | 受保护消息写入 API、32 KiB 限制与用户隔离 | Server Tests |
| S-007 | Android 会话 / 消息闭环、Termux Python 3.13 依赖兼容 | Android / Server CI；目标手机核心流程通过 |
| S-008 | 独立图形化 Android 服务端 App、Chaquopy / Foreground Service、SQLite 导入 | Server App CI；用户确认可用 |
| S-009 | DeepSeek 普通聊天 SSE、Keystore Key、停止 / 历史恢复 | Server / Client / Server App CI；用户确认可用 |
| S-010 | 首版 provider-managed 只读联网 Agent：DeepSeek 搜索 / 网页读取、来源、停止和历史 | Server Tests 26 passed；Client / Server App CI success；用户确认搜索可用 |

## S-010 当前能力边界

- 接口：POST /api/v1/conversations/{id}/agent/stream。
- 使用 DeepSeek Messages API 的 provider-managed deepseek_web_search / deepseek_read_url。
- 搜索与网页读取发生在 DeepSeek 服务端，不能称为手机本地搜索。
- S-010 保留为当前已验证可用路径 / 兼容回退；新本地搜索通过真实设备验证前不移除。
- 当前没有本项目自有的通用 Tool Registry、可持久化 AgentRun / AgentStep、逐项审批和工具审计。
- 不提供 Shell、任意代码执行或未经确认的外部副作用操作。

历史验证：
- Server Tests #50465966687：26 passed。
- Android Client #50464802069：success。
- Android Server App #50465966739：success。

## 当前唯一接续点：S-011 — DSH 风格响应式聊天工作区与会话侧栏

### 已提交客户端实现

- 参考 DSH sidebar-chat 的对话信息层级，而不是普通 IM 气泡模板。
- 宽屏（760dp 及以上）固定 292dp 会话侧栏；手机改为 Material 3 抽屉侧栏。
- 侧栏含新建、标题搜索、会话切换 / 删除、刷新和连接设置。
- 用户消息浅蓝靠右；助手回答以白色正文呈现；输入卡适配 IME / 系统导航栏。
- 普通聊天与现有 Agent 模式继续复用 S-009 / S-010 SSE，不改后端。
- 代码提交：8ce3af123c832a15361ee244aa8ee65ab714739c。
- Android CI Run #50472030329 success（:app:testDebugUnitTest、:app:assembleDebug 和 Artifact 上传通过）；Artifact ID 17303188425，9,706,046 bytes。真机验收尚未完成。

### S-011 DSH Mobile 原生组件与真实思考过程（CI 已通过，真机待验收）

- 参考项目：[adgry/dsh-mobile](https://github.com/adgry/dsh-mobile)，MIT 授权；仅复用 UI / Markdown 组件，不替换知行数据层和网络层。
- 移植范围：Markdown block parser、inline formatter、代码高亮和 renderer；用户 / 助手消息区、复制操作、Agent 活动卡、圆角输入 Composer。
- 现有设备配对、Bearer token、SQLite 会话历史、普通聊天 SSE 和 Agent SSE 均保留。
- Agent 活动卡展示当前 Agent SSE 阶段，不等同于 DSH 工具原始 trace。
- 服务端未输出 reasoning_content，因此未实现真实思考轨迹；模型选择、附件、LaTeX、Token / 时间统计暂不显示。
- 首次 Android CI #50474752939 因缺少 `heightIn` 导入失败；提交 `32c8248` 修复后，Android CI #50475215528 **success**（单测 / Debug APK / Artifact 上传均通过）。Artifact ID 17304502578，16,593,540 bytes。真机验收未进行。第三方授权见 docs/THIRD_PARTY_NOTICES.md，接口 / 组件边界见 docs/DSH_MOBILE_UI_INTEGRATION.md。

### S-011 完成定义

- [x] 侧栏基线 Android unit tests 与 Debug APK 构建通过（Run #50472030329）。
- [x] 侧栏基线 APK Artifact 成功上传（ID 17303188425，9,706,046 bytes）。
- [x] DSH Mobile UI 第一批移植 Android CI 成功（Run #50475215528）；Artifact ID 17304502578，16,593,540 bytes。
- 代码审查确认导航与会话操作复用既有 API，原配对 / 历史 / SSE / 停止生成不回归。
- 目标手机完成窄屏抽屉、横屏布局、键盘避让和输入区可达性验收后，单独记录设备状态。
- 完整思考轨迹、原始工具 trace、LaTeX、模型选择、附件与 Token / 耗时仍需真实服务端能力支撑，不能仅靠 UI 假展示。

## 后续方向（暂不编号）

S-011 关闭后，根据兼容性结果分阶段实施本地工具基础、搜索引擎、客户端 DSH UI 和服务端管理台。语音 ASR / TTS、Pad 双栏 / 三栏、提醒和更高级数据分析根据真实使用需求确定。不得提前制造 S-012、S-013 等微步骤。

## 平台与产品约束

- Android 图形化服务端 App 为首选宿主；Termux 为备用；默认只绑定 127.0.0.1:8765。
- Android 客户端保持 Kotlin + Jetpack Compose，不以整页 WebView 替换原生界面。
- DeepSeek Key 只保存在服务端 Keystore / 内存，不进入 APK、Git、SQLite、日志或 API 响应。
- 本地工具由服务端白名单执行；模型提出调用不代表授权。
- 用户主动选择文件才允许读取；首版不扫描全盘。
- 不提供任意 Shell / 任意 Python 执行；外部副作用工具默认关闭。
- Windows 7 64 位完整服务端待 Android 闭环后再规划。
- 数学学习、学科辅导、拍照搜题、作业辅导和计算器 AI 全部留在原 zhixingapp 仓库。
- 严格遵循 docs/DEVELOPMENT_PROTOCOL.md：一次一个有限交付，代码、CI、真机验收分别记录。

## S-011 最新交付：完整 DSH 工作区主界面（CI 已通过，真机待验收）

用户指出上一轮仅移植 Markdown / 消息 / Composer 局部组件，主页面骨架仍沿用旧界面，并明确要求“直接移植界面”。因此本次将 DSH 工作区整体作为主界面入口，而非在旧页面上继续叠加局部样式。

- 主入口：AppRoot() 配对成功后进入 DshWorkspaceScreen；旧 ConversationHomeScreen 不再作为用户主流程入口。
- 界面范围：DSH 风格主聊天顶栏、会话抽屉、标题搜索、新建 / 删除、欢迎页、消息列表、Assistant Markdown / reasoning、Agent 活动卡、Composer、连接设置页和页面转场。
- 后端边界：不改变 ServerApi、Bearer 令牌、Android Keystore、DeepSeek Key 服务端保管、服务端 SQLite、普通聊天 / Agent SSE。没有导入 DSH OpenAiClient、Provider Key 设置或本地会话数据库。
- 未开放 UI：模型切换、附件、单条消息编辑 / 删除 / 重生成、置顶 / 重命名、Token / 耗时统计与 LaTeX 等接口尚不支持的能力。
- 客户端版本：0.5.0 / versionCode 5；服务端无需随本次升级。
- 代码提交：2ba644fa66c7c63ebda2aa6abc5ca7c1417d8739（新增工作区）、48010c91b51f177f8a98c77037e20f5e4475701d（主流程接入）、bfcf3e7f48f2829fb2741690c8a43ceaa680b31e（版本更新）。
- Android Client CI #50478998875 success；:app:testDebugUnitTest、:app:assembleDebug、Artifact upload 均成功。
- Artifact ID 17306127235，16,692,490 bytes，2026-12-26T10:59:15Z 到期。
- 设备实测尚未完成，不把 CI 通过当作真实手机视觉验收。

本步之后，S-011 仍只剩目标手机验收；不新增微小研发编号，也不提前展开本地搜索 / 工具注册表 / 管理台。


## S-011 — DSH UI 视觉一致性修正 0.5.1（CI 已通过）

- 用户对 0.5.0 截图反馈：虽已替换主界面结构，但看起来仍由默认原生 Material 控件构成。
- 上游核对：[adgry/dsh-mobile](https://github.com/adgry/dsh-mobile) 本身是 Compose 原生 Android 应用；应移植的是其实际定制主题和组件细节，不是改成 WebView。
- 0.5.1 已接入固定 DSH 色板 / typography、紧凑输入器、圆形发送 / 停止、小图标按钮、模式 capsule、DSH 风格抽屉 / 欢迎页 / 消息区域。
- CI：Run #50488932635 success；单测、Debug APK 构建、Artifact 上传全部通过。
- Artifact：17309528415，16,708,558 bytes；2026-12-26T12:45:54Z 到期。
- 客户端 0.5.1 / versionCode 6；服务端维持 0.4.0，兼容无需重新配对。
- 尚待用户安装后验收真实设备视觉和键盘避让；CI 不等同于真机验收。


## 0.5.2 — 主聊天页余下视觉差异修正（CI 待完成）

- 真机反馈确认 Composer 模式按钮行不属于 DSH 原版结构；现在移除该行，将模式选择迁到顶栏下拉菜单。
- Composer 回归 DSH 原版单行输入区域 + 圆形发送 / 停止按钮。
- 欢迎页删除额外的新建对话按钮；设置页使用 DSH 风格轻量控件 / Section 背景。
- Android Client CI #50494476555 进行中；CI 通过后才提供 0.5.2 APK。
- 后端及服务端版本保持不变；下一步只做目标手机视觉验收，不跳到无关功能。


### 0.5.2 CI 与 APK 已验证

- Android Client Run #50494760698：**success**，单元测试、Debug APK 构建、Artifact 上传均通过。
- Artifact ID 17312293348，16,709,661 bytes；到期 2026-12-26T13:46:43Z。
- 下载：https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50494760698/artifacts/17312293348
- 仅待目标设备确认新 Composer、顶栏模式菜单、欢迎页和设置页视觉；此项未验收前不开始下一个开发主题。


---

## S-011 最新接续状态 — 0.5.3 DSH 组件移植已通过 CI

0.5.3 已将上一轮仍由知行手写仿制的几个关键 UI 区域改为按 DSH Mobile 上游组件实现适配：DshMobileConversationDrawer、DshMobileComposer、DshMobileMessageItem 和 DshMobileWelcomePane。小图标按钮也改为上游真实的 Material3 IconButton 行为。上游提交固定为 5a24137267d4d7b6d426f24f152baa2ef6ccf5b5，MIT 授权记录见 docs/THIRD_PARTY_NOTICES.md。

- Composer 多行输入由固定 24dp 高度改为 24–144dp、最多 6 行；语音识别结果先进入草稿，不自动发送。
- 欢迎页居中；消息区水平 / 垂直间距调整为更接近上游。
- 流式回答滚动只在用户靠近底部时跟随；用户主动上滑阅读历史时不再每个 token 强拉回，并提供回到底部入口。
- 客户端 0.5.3 / versionCode 8；图形化服务端维持 0.4.0，API / SQLite / 配对无变化。
- Android Client CI #50496969675 success：单元测试、Debug APK 和 Artifact 上传通过。Artifact ID 17312944190，16,729,333 bytes。
- [下载 0.5.3 客户端 Artifact ZIP](https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50496969675/artifacts/17312944190)。
- 之前 #50496564631 / #50496615470 / #50496912925 曾因新组件缺少 Add / AutoAwesome 图标导入失败；提交 282c816c6a3ceb0c7213fd719e780684b0d97dd4 修复后，#50496969675 通过。

**当前唯一下一步仍是目标手机验收，不是继续拆开发微步骤。** 验收通过后才转向手机本地搜索和 Tool Registry；S-010 DeepSeek 云端搜索在本地工具验收通过前继续保留。


---

## S-011 最新接续状态 — 0.5.4 SimpleChat v1.1.3 主聊天视觉基线

用户提供 About 页面后确认参考项目为 Pokanshuu/Simple-Chat，设备版本为 1.1.3 (16)。因此本轮切换主聊天 UI 参考，固定上游 v1.1.3 / commit ce0e5f830794d1708ad38a6c5bb13d748ffa8ce5；不再把 v1.2.6 的设计细节误当成设备安装版。

- 客户端升为 0.5.4 / versionCode 9；服务端 0.4.0 不变。
- 迁移 SimpleChat v1.1.3 Light 主题、0.925 字体缩放、单行顶栏、极简空态、圆角 Composer 面板、32dp 工具行和用户消息气泡几何。
- 设置 / 模式 / 语音 / 发送控件只映射知行当前实际能力；不提供假附件、上下文统计等控件。
- 知行 Android Keystore、ServerApi、SSE、服务端 SQLite、模型 Key 边界保持不变。
- 会话抽屉仍沿用此前 DSH 组件；Markdown、reasoning 和 Agent 活动保留知行现有渲染。
- Android Client Run #50504042488 success：单元测试、Debug APK、Artifact 上传和 cleanup 全部通过。
- Artifact ID 17316156899，16,732,864 bytes；SHA-256 92df9e4543e9b7761314b2d20ec7c4b81eaa76d7d2915748dae1fddc0fcd4de8。
- [下载 0.5.4 APK Artifact ZIP](https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50504042488/artifacts/17316156899)。

**当前唯一接续点：目标手机安装 0.5.4 并验收主聊天页。** 验收后再决定是否继续移植 SimpleChat 会话侧栏、Markdown / reasoning 组件；本地搜索与 Tool Registry 暂不提前推进。


---

## S-011 0.5.5 — 修复两个弹出菜单与键盘输入位置

用户根据 0.5.4 真机截图反馈：
1. 顶部更多菜单仍是 Material3 默认灰色 DropdownMenu 样式。
2. 底部模式菜单同样保留默认 DropdownMenu 外观，尺寸和留白不接近 SimpleChat。
3. 输入时 Composer 没有正确随键盘上移。

0.5.5 完成以下代码修复：

- 新增共享 SimpleChatPopupCard / SimpleChatPopupItem，两个菜单使用浅灰白背景、18dp 圆角、细描边、柔和阴影与紧凑行高。
- 更多菜单：216dp 宽，导出 / 删除保留现有动作与禁用规则。
- 模式菜单：176dp 宽，普通 / Agent / 深度思考动作不变，Popup 支持点击外部与返回键关闭。
- AndroidManifest 为 MainActivity 设置 adjustResize；bottomBar 容器使用 navigationBarsPadding().imePadding()，输入栏跟随软键盘避让。
- 客户端 0.5.5 / versionCode 10，服务端 0.4.0 不变。
- Android Client Run #50505688066 success；单元测试、Debug APK、Artifact 上传和 cleanup 全部通过。
- Artifact ID 17316512899，16,738,880 bytes；SHA-256 8b7231caafefc42ee8dae0b11b6ce547cf2396461bb90588bde484964ef3e6dc。
- [下载 0.5.5 APK Artifact ZIP](https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50505688066/artifacts/17316512899)。

**当前唯一接续点：目标手机安装 0.5.5，检查两个菜单外观和输入栏随键盘移动。** 设备实测通过后再进入 SimpleChat 侧栏 / Markdown 进一步移植或本地搜索规划。

## 0.5.5 真机反馈问题记录（已由 0.5.6 修复，真机验收待完成；2026-12-20）

0.5.5 真机截图复现模式菜单遮挡 Agent 活动卡片。根因是底部 Composer 锚点上的独立 Popup 不参与 Scaffold 测量。该问题已在 0.5.6 通过 Composer 内联展开修复，CI / APK 已通过；剩余唯一验收是目标手机确认菜单不遮挡、输入栏随 IME 正常移动。


## 当前唯一接续点：0.5.6 模式菜单参与布局（2026-12-20）

用户在 0.5.5 真机截图中确认底部模式 Popup 会盖住 Agent 活动卡片。该问题已在分支 `fix/0.5.6-inline-mode-menu` 修复为 Composer 内联展开：菜单高度由 bottomBar 正常测量，Scaffold 缩小聊天视口；菜单项和业务回调不变。返回键可收起菜单，输入框重新获得焦点时自动收起。

- [x] 代码层移除底部模式 Popup；顶部更多菜单 Popup 保留，不属于本次复现问题。
- [x] 菜单参与 Composer 布局，保留 Agent 活动卡片与三个模式选项。
- [x] 复核 `adjustResize` + `navigationBarsPadding()` + `imePadding()`；使用 Compose 自动 IME Insets 动画，不再叠加手动偏移。
- [x] 客户端版本 0.5.6 / versionCode 11。
- [x] Android Client Run #50585349367：单测、Debug APK 构建与 Artifact 上传成功；Artifact ID 17349557205，SHA-256 2d6b2d79a51282dfb34e500c719dcf018e381842674385d4020c115b2175efe6。
- [x] PR #1 已 squash merge 到 main，合并提交 e2e4aa1be70d7559090e3881e8d5c2ebf15a3a81。
- [ ] 目标手机验收：菜单与活动卡片不重叠、输入栏与键盘上下沿同步、横屏及窄屏无溢出。
- 本交付完成并真机确认后，再恢复本地搜索与通用 Agent 工具规划；不拆分无必要的连续微步骤。

## 当前唯一接续点：验收 SimpleChat 参考式聊天设置面板（2026-12-20）

目标采用用户右侧截图的两层结构：输入框保持独立卡片；模式胶囊展开下方设置卡片，布局高度由 Scaffold 测量，不出现覆盖内容的 Popup。

范围：
- 模式：普通对话 / 联网 Agent。
- 思考：真实布尔滑杆（关闭 / 开启）；当前服务端没有可配置 high / max 强度，UI 不展示虚假档位。
- 模型：通过设备认证接口显示服务端当前模型；当前后端只配置一个模型，不提供客户端模型切换。
- 客户端目标版本 0.5.7；图形化服务端目标版本 0.4.1（新模型接口要求更新服务端）。
- [x] Server Tests #50587912376、Android Client CI #50587966858、Android Server App CI #50587912406 均 success。
- [x] 0.5.7 客户端 Artifact 17350841100；[下载客户端 ZIP](https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50587966858/artifacts/17350841100)。
- [x] 0.4.1 服务端 Artifact 17350391650；[下载服务端 ZIP](https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50587912406/artifacts/17350391650)。
- [ ] 真机验收分别核对面板视觉、IME 和功能动作；两端 APK 均需安装。

- [x] PR #2 已合并至 main，合并提交 `8b2fd9068b2be6c324c3b59f0972982cfbe6c60f`；当前仅剩真机验收。

## 当前唯一接续点：0.5.8 / 0.4.2 真机验收（2026-12-20）

代码与 CI 阶段已经完成：
- [x] Agent 活动卡升级为 DSH 风格步骤时间线，并显示实际耗时。
- [x] Agent 最终回答位置保持在活动记录之后，完成时不换位。
- [x] 手动上滑暂停跟随、回到底部恢复；新问题开始新一轮跟随。
- [x] SSE 缓冲刷新与轻量流式正文渲染，减少长回答重复 Markdown 解析。
- [x] DeepSeek 最终 usage 持久化到 SQLite；旧库自动迁移，历史缺失值不估算。
- [x] 服务端 UI 落地总览 / 模型 / 工具 / 管理四个页面。
- [x] Server Tests #50590211086、Client CI #50590597875、Server App CI #50590424652 全部 success。
- [x] 0.5.8 客户端 Artifact 17352040083；[下载 ZIP](https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50590597875/artifacts/17352040083)。
- [x] 0.4.2 服务端 Artifact 17351780721；[下载 ZIP](https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50590424652/artifacts/17351780721)。
- [ ] 真机验收：Agent 多步检索展示、答案不跳位、上滑阅读、长回答流畅度、Token 计数、服务端四页 UI、原配对 / 密钥 / 数据导入回归。

- [x] PR #3 已于 2026-12-20 squash merge 至 main（`616ad260440b60f4f5f40338ab6d9cc4dd2b21e6`）。
- [x] PR 最终提交 Server Tests / Android Client CI / Android Server App CI 均 success；对应 APK Artifacts 已回填 README 与 NEXT_SESSION_HANDOFF。

- [x] main 合并提交 `616ad260440b60f4f5f40338ab6d9cc4dd2b21e6` 的 Server Tests #50591247710、Android Client CI #50591247681、Android Server App CI #50591247693 均 success。

## 0.5.9 / 0.4.3 候选阶段状态（2026-12-20）

- [x] date_time 本地工具：普通聊天 / Agent 对日期时间意图直接读取系统时钟，不走模型猜测。
- [x] Composer 下方独立 Token / 上下文面板；真实 usage 与估算容量明确区分。
- [x] 服务端控制台对齐旧后台信息架构：总览、模型/API、提示词/Agent、调用记录、安全备份。
- [x] 补充提示词 SQLite 持久化与 loopback-only 管理 API。
- [x] 本地网页搜索基础路径：通过独立 SearchMob 伴侣应用桥接 `web_search`，需另行安装 / 启动；本地 web_fetch 与通用 Tool Registry 仍未完成。
- [x] PR #4、PR 专属 CI 与客户端 / 服务端 APK Artifact 已完成并合并 main。
- [ ] 目标手机真机验收。


---

## 2026-12-20 — 0.5.9 / 0.4.3 候选验收与 S-013 本地搜索桥接

- 客户端候选 0.5.9 / versionCode 14；服务端候选 0.4.3 / versionCode 7。
- date_time 本地确定性响应、Composer 下方 Token / 上下文面板、五区管理后台、提示词持久化及 loopback-only 管理 API 已实现。
- SearchMob 伴侣应用桥接已实现：`127.0.0.1:8787/healthz` 和 `/api/search?q=`；明确“本地搜索：关键词”触发；失败不回退云端。SearchMob 不包含在知行 APK，需要单独安装 / 启动。
- 本地 web_fetch、通用 Tool Registry、模型自动编排、真实手机端公网搜索验证仍未完成。
- 验证：Server Tests #50596380199（48 passed）；Android Client CI #50595148318 success；Android Server App CI #50596476614 success；RustXNG Android ARM64 probe #50595466811 success（仅编译探针）。
- APK Artifacts：客户端 17353601546，服务端 17354086246；下载和 SHA-256 见 README / NEXT_SESSION_HANDOFF。
- PR #4 已 squash merge 到 main（`52d1bc2ead4df654eae59bf3799c1953e00282c7`）；PR 专属 checks 已全部成功。目标手机验收仍待用户完成。


## PR #4 / main 合并完成（2026-12-20）

- main 合并提交：`52d1bc2ead4df654eae59bf3799c1953e00282c7`；客户端 0.5.9 / versionCode 14，图形化服务端 0.4.3 / versionCode 7。
- PR #4 checks：Server Tests #50600351976（48 passed）、Android Client CI #50600351974、Android Server App CI #50600351911 均 success。
- 最终 APK Artifact：客户端 17355152872，服务端 17356125093；下载地址与 ZIP SHA-256 见 README。
- SearchMob 桥接现在位于 main；显式本地搜索路由有普通用语不误接管的回归测试。
- 下一阶段重点：用户设备安装、UI / Token / 上下文 / 管理台 / 本地日期与真实搜索验收；之后再做本地 web_fetch 和通用 Tool Registry。
- main 合并后的 Server Tests #50600521762、Android Client #50600521790、Android Server App #50600521799 均 success；RustXNG 可选探针 #50600521789 仍在运行。真机验收仍待用户完成。


---

## 当前重构阶段（2026-12-20）

完整范围见 [CHAT_AND_SERVER_CAPABILITIES_REWORK_PLAN.md](CHAT_AND_SERVER_CAPABILITIES_REWORK_PLAN.md)。

| 步骤 | 交付 | 状态 |
|---|---|---|
| S-014 | 统计面板默认隐藏、持久化开关、面板内隐藏入口 | 代码已在 `feat/chat-server-rework`；CI / 真机待验收 |
| S-015 | SimpleChat 参考式稳定列表锚点、节流 / 后台计算、长消息渲染和滚动性能 | 待开始 |
| S-016 | 聊天交互、Markdown、选择 / 搜索、Composer 和宽屏布局补全 | 规划中 |
| S-017 | 把 SearchMob 搜索核心内置到图形化服务端 APK，统一由现有前台服务管理 | 规划中，AGPL-3.0 源码 / 授权声明须保留 |
| S-018 | 本地网页正文提取与 SSRF 安全 | 规划中 |
| S-019 | DeepSeek Tool Calls 驱动的通用 Tool Registry / Agent 执行循环 | 规划中 |
| S-020 | calculator / date_time / unit_convert / 文件与数据工具 | 规划中 |
| S-021 | 服务端工具控制、调用审计、备份恢复与诊断 | 规划中 |

**当前唯一下一步：完成 S-014 CI / PR，并为真机验收准备明确步骤；随后只进入 S-015。**


## S-014 合并状态（2026-12-20）

- [x] 统计 / 上下文面板默认隐藏；菜单开关；面板内隐藏；本地偏好持久化。
- [x] PR #5 已合并至 main（`14735c00b0fc902db9bc6e0d166107e5cd496f56`）。
- [x] Android Client CI #50602746843 success；Artifact 17356650816。
- [ ] 目标手机验收。
- **当前唯一下一步：S-015 聊天列表与流式渲染性能重构。**


## S-015 候选实施（2026-12-20）

- 已实现：每个流式文本批次不再触发滚动；结构性列表变化才执行一次非动画定位。
- 已实现：消息 / Agent / streaming / final answer / tail 项声明 contentType，消息 key 保留 ID；过滤结果使用 remember。
- 待验证：Android CI / PR checks、目标设备长回答 / 手动滚动 / 回到底部体验。
- 下一步：S-016 聊天交互与长消息渲染补全。


## S-015 合并完成（2026-12-20）

- [x] 流式增量不再每批触发滚动。
- [x] 结构性更新后一次定位；列表 key / contentType 稳定。
- [x] PR #6 已合并 main（`35f9c475560eb2a42d160c3bf32d569c67b3bc4a`），Android Client CI #50603181025 success。
- [ ] 真机性能验收。
- **下一步：S-016 聊天界面补全。**


## S-016 候选实施（2026-12-20）

- 已实现第一批：用户 / 助手消息分享；超长代码块默认折叠与展开 / 收起；折叠态仅高亮可见片段。
- 待验证：Android CI / PR checks 与真机复制 / 分享 / 展开行为。
- 尚未完成：会话全文搜索与结果定位、宽屏双栏布局、超长 Markdown 消息分段。


## S-016 第一批交付（2026-12-20）

- [x] 用户 / 助手消息单条系统分享；原复制动作保留。
- [x] 长代码块超过 18 行默认折叠，支持展开 / 收起；完整复制不截断。
- [x] PR #7 已合并 main（`baa38ffbb10497375d64c3e2351085260aecb095`）；Android Client CI #50603794769 success；Artifact 17356433000。
- [ ] 目标设备验收分享、复制、代码块折叠 / 展开。
- [ ] 会话全文搜索 / 命中定位。
- [ ] 宽屏双栏 / 侧栏自适应。
- [ ] 超长普通 Markdown 消息分段阅读。
- **当前唯一下一步：继续完成 S-016 剩余项目并统一验收。**


## S-016 第二批候选 — 会话正文全文搜索

- 服务端新增设备认证消息搜索 API；结果按当前设备 owner 做用户隔离，最多 50 条，返回短 snippet。
- 侧栏保留标题即时过滤，补充消息正文防抖搜索；点命中后定位并高亮消息。
- 当前候选测试覆盖 Store scope / wildcard / API auth / Android query encoding。
- CI / 真机待验收；后续仅剩宽屏双栏与超长普通 Markdown 分段阅读等 S-016 子项。


## S-016 第二批合并完成（2026-12-20）

- [x] 设备认证、用户范围隔离的消息正文搜索 API。
- [x] 侧栏搜索标题与正文；点击结果打开会话、定位并高亮。
- [x] PR #8 合并 main（`4e96ff44e5569bfa7ba14b57eb5f33761f4bc3c1`）；Server Tests 50 passed；Android Client / Server App CI success。
- [ ] 真机搜索 / 定位体验验收。
- [ ] S-016 余项：宽屏双栏、超长普通 Markdown 分段阅读。
- **下一步唯一入口：S-017 — 将 SearchMob 搜索核心内置到图形化服务端 APK，移除独立伴侣 App 部署依赖。**


## 2026-12-23 路线调整：Agent Runtime 改用 DSH

本节覆盖此前 S-019 “自建通用 Tool Registry / Agent 工具调用循环”的技术方案。用户明确选择采用 DeepSeek Harness（DSH）作为真正的 Agent Runtime，不再另造一套 Loop / Registry。

| 阶段 | 新交付 | 目标 |
|---|---|---|
| S-017 | SearchMob 内置化 | 已通过 Server Tests / Android CI；仅待手机真实公网搜索和服务启停验收；PR #9 Draft |
| S-018.1 | DSH ARM64 SDK Runtime Spike | 验证固定 DSH + Node Android 版本、SDK JSON-RPC、流式事件、内存 / 包体积、服务回收 |
| S-018.2 | 图形化服务端托管 DSH | 在现有 Foreground Service 管理 Node 子进程，不增加第二 App / 通知 |
| S-019.1 | Cordis 知行工具插件 | 将 SearchMob 注册为模型可自主调用的 `web_search`，并接入 date_time / calculator / unit_convert |
| S-019.2 | DSH Session 与知行 API 适配 | 保留现有 Agent API / SSE / 客户端，做会话映射、历史恢复和真实工具活动展示 |
| S-019.3 | 自主调用真机验收 | 正常提问无需前缀，模型能选择本地 SearchMob；无云端搜索旁路 |
| S-020 | 安全 web_fetch 与扩展工具 | 单独实现 SSRF 防护后再开放网页读取、授权文件工具 |
| S-021 | 工具管理与审计 | 服务端配置、限额、运行诊断和脱敏调用记录 |

不直接复制完整 AndroidDSH APK：完整发行包约 277 MB，安装 / 首启解压约需 600 MB；上游完整构建还要求约 40 GB 空闲磁盘。首个 Spike 先评估精简 ARM64 SDK profile，确认原生模块和实际内存表现后再决定最终打包方式。

详细设计、工具 allowlist、凭证边界、Session 映射和验收门槛见 [DSH_AGENT_RUNTIME_INTEGRATION_PLAN.md](DSH_AGENT_RUNTIME_INTEGRATION_PLAN.md)。

**当前唯一接续点：S-017 真机验收；完成后执行 S-018.1。**


## 2026-12-23 — DSH 插件生态兼容要求

用户进一步明确需要兼容 DSH 插件。知行不自建私有插件格式，保留 DSH 原生 Cordis Plugin / Bundle 与官方 Plugin Manager，目标包括插件市场浏览、安装、启用 / 禁用、升级、卸载和兼容性诊断。

- A 级：纯 JS / TS 且使用受支持 DSH / Cordis API，目标直接兼容。
- B 级：普通 npm 依赖，需满足 Node 版本和 Android 文件系统限制。
- C 级：依赖 native addon / shell / PTY / FFI，必须有 Android ARM64 构建或适配，否则不兼容。
- D 级：依赖桌面 OS / IDE / Linux 沙箱等能力，默认不兼容，须独立适配。
- DSH Web UI 插件不自动兼容知行 SimpleChat；工具后端可运行，但 UI 扩展需要知行事件 / Tool Card adapter。
- 插件安装是管理员操作，必须用户确认、锁定版本、核对来源 / 许可证 / integrity 并留审计；普通模型不允许自己安装任意代码。
- AndroidDSH 当前依赖 danger-full-access 运行模式，不能假设桌面 bubblewrap / Landlock 沙箱有效，因此尤其需要插件信任边界和工具 allowlist。

完整规则与验收用例见 [DSH Agent Runtime 集成方案 §13](DSH_AGENT_RUNTIME_INTEGRATION_PLAN.md#13-dsh-插件兼容策略正式需求)。

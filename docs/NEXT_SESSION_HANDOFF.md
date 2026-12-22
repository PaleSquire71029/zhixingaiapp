# 下一步开发交接单

> 当前唯一接续点：S-017 本地搜索引擎内置到图形化 Android 服务端。PR #8 已合并 main，设备认证的跨会话全文搜索已实现并通过 50 项 Server Tests 与两端 APK 构建。S-016 仍待宽屏双栏与超长普通 Markdown 分段阅读的设备验收 / 补齐。

## 仓库与版本

- 仓库：PaleSquire71029/zhixingaiapp，分支 main。
- main 当前 Android 客户端：0.5.9 / versionCode 14。
- main 当前图形化 Android 服务端：0.4.3 / versionCode 7。
- 本轮 Android 客户端：0.5.9 / versionCode 14（PR #4 已合并）。
- 本轮图形化 Android 服务端：0.4.3 / versionCode 7（PR #4 已合并）。
- PR #2：[SimpleChat-style expandable chat settings panel](https://github.com/PaleSquire71029/zhixingaiapp/pull/2)，已于 2026-12-20 squash merge。
- 0.5.6 Popup 修复代码提交（历史）：1af84f2040d8ed06d7ea00b4eb9b5dac6c03dd33。
- PR #2 合并提交：8b2fd9068b2be6c324c3b59f0972982cfbe6c60f。
- SQLite schema、配对协议、Keystore token、普通 / Agent SSE 与 DeepSeek Key 保管边界未变；新增只读设备认证 GET /api/v1/models，不返回 Key 或上游地址。客户端 0.5.7 要显示模型信息需同时安装服务端 0.4.1；无需清库或重新配对。

## 0.5.5 自动化验证与 APK

- Android Client Run #50505688066：**success**。
- 已通过：:app:testDebugUnitTest、:app:assembleDebug、Artifact 上传及 CI cleanup。
- Artifact：zhixing-ai-debug-apk，ID 17316512899，16,738,880 bytes。
- SHA-256：8b7231caafefc42ee8dae0b11b6ce547cf2396461bb90588bde484964ef3e6dc。
- 下载：[0.5.5 客户端 APK Artifact ZIP](https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50505688066/artifacts/17316512899)。
- Artifact 到期：2026-12-26 UTC。

## 本轮修复内容

- 右上角更多菜单：改用共享 SimpleChatPopupCard / SimpleChatPopupItem，浅灰白背景、18dp 圆角、细描边、8dp 阴影和 56dp 菜单行；导出禁用状态、删除动作与确认流程保留。
- 底部模式菜单：使用相同浮层风格，宽 176dp，菜单项 52dp；普通对话、联网 Agent、深度思考动作不变，支持返回键 / 点击外部关闭。
- 输入栏位置：Manifest 为 MainActivity 设置 windowSoftInputMode=adjustResize；Composer 容器采用 navigationBarsPadding().imePadding()，输入法弹出时应将输入栏整体推到键盘上沿。
- 客户端 0.5.5 / versionCode 10；服务端 0.4.0 和数据协议没有改变。

## UI 参考项目与版本锁定

- 项目：[Pokanshuu/Simple-Chat](https://github.com/Pokanshuu/Simple-Chat)。
- 用户设备 About 页面：版本 1.1.3 (16)，包名 com.simplechat.app。
- 源码标签：v1.1.3；固定提交 ce0e5f830794d1708ad38a6c5bb13d748ffa8ce5。
- 授权：MIT；完整声明见 docs/THIRD_PARTY_NOTICES.md。

## 已移植范围与保留边界

- 主聊天顶栏、空态、用户气泡、输入面板和弹出菜单采用 SimpleChat v1.1.3 视觉基线。
- 会话抽屉仍使用此前 DSH 风格 ModalDrawerSheet / NavigationDrawerItem；Markdown / reasoning / Agent 活动继续使用知行现有渲染与数据模型。
- SimpleChat 自己的 Room / DataStore / Provider API / API Key / 本地会话层未引入。
- 附件 API、分支 / 版本树、编辑重生成、上下文 Token 统计不显示；Agent 搜索仍由 DeepSeek 云端 Web Tools 执行。

## 目标手机验收清单

安装 0.5.5 后检查：

1. 更多菜单是否变成浅灰白圆角浮层；空会话下导出项禁用，删除项可正常打开确认框。
2. 模式菜单是否使用同一套浮层，三种模式的状态与点击外部关闭是否正常。
3. 点入输入框后键盘弹出，输入栏应整体停在键盘上方，不能留在屏幕底部或被键盘遮挡。
4. 键盘收起后输入栏回到原底部位置，系统导航条不会覆盖面板。
5. 多行输入、IME Send、语音、发送 / 停止、普通聊天、Agent 和深度思考仍正常。
6. 横屏 / 窄屏没有控件重叠或横向溢出。

只记录真实设备观察结果；CI 成功不等于真机视觉 / 键盘行为验收完成。验收通过后再考虑继续移植 SimpleChat 侧栏 / Markdown 或推进本地搜索。

## 2026-12-20 真机反馈补充：0.5.5 模式菜单遮挡

用户已提供 0.5.5 实际聊天截图。截图确认：模式菜单的 SimpleChat 浮层样式已生效，但展开后覆盖了 Agent 活动卡片，导致活动内容被菜单挡住。此前交接单只把“菜单锚点 / 键盘避让”列为待验收；现在应将“模式菜单遮挡 Agent 活动卡片”提升为已复现的布局问题。

代码定位：
- `DshMobileComposer` 中模式胶囊位于底部 Composer 内部的 `Box`。
- `Popup(alignment = Alignment.BottomStart)` 以胶囊为锚点向上展开。
- 菜单包含普通对话、联网 Agent、分隔线、深度思考，整体高度约 176dp；当聊天内容紧贴 Composer 时会覆盖列表末端的 Agent 活动卡片。
- `DshWorkspaceScreen` 的 `Scaffold` bottomBar 仅为 Composer 预留布局高度；Popup 属于独立浮层，不会自动缩小聊天内容视口。因此这不是单纯提高 z-index 或更换背景色可以解决的问题。

下一步有限交付：修正模式菜单与聊天内容的空间关系，避免展开时遮挡 Agent 活动卡片；同时核对键盘打开时 Popup 的实际锚点与 IME / navigation bar insets。不要通过隐藏 Agent 活动卡片或删除模式项规避问题。修复后运行 `:app:testDebugUnitTest` 与 `:app:assembleDebug`，确认 Artifact 上传成功，再更新版本记录。当前 0.5.5 CI #50505688066 仍是旧版成功构建，不是该问题的修复验证。


## 0.5.6 修复版接续记录（2026-12-20）

- 开发分支：`fix/0.5.6-inline-mode-menu`，已通过 PR #1 squash merge 到 `main`；合并提交：`e2e4aa1be70d7559090e3881e8d5c2ebf15a3a81`。开发基线：`18bc3574f1f7a0dfd0a0ac4ac3a04886bc997e3c`。
- 客户端版本：0.5.6 / versionCode 11；图形化服务端保持 0.4.0。
- 代码修复：删除 `DshMobileComposer` 的模式 `Popup(alignment = Alignment.BottomStart)`，改为 Composer Column 内的 `AnimatedVisibility` 菜单行。展开时真实增加底部栏高度，Scaffold 聊天视口随之缩小，不再以窗口浮层覆盖 Agent 卡片 / 输入编辑区。
- 模式菜单仍包含普通对话、联网 Agent、深度思考；保留原有状态和回调。模式入口可开 / 关切换，系统返回键可关闭；输入框重新获得焦点时关闭菜单。
- Insets 复核：保留 Manifest `adjustResize` 和 bottomBar `navigationBarsPadding().imePadding()`。官方 Compose Insets padding modifiers 会随着 IME Insets 自动动画；不额外叠加手动键盘高度计算。
- Android Client Run #50585349367：success；:app:testDebugUnitTest、:app:assembleDebug、Artifact 上传均通过。
- APK Artifact：zhixing-ai-debug-apk，ID 17349557205，16,739,671 bytes；SHA-256 2d6b2d79a51282dfb34e500c719dcf018e381842674385d4020c115b2175efe6；到期 2026-12-27T05:21:23Z。
- 下载：[0.5.6 客户端 APK Artifact ZIP](https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50585349367/artifacts/17349557205)。
- PR #1：[fix(android): keep mode menu inside measured composer layout](https://github.com/PaleSquire71029/zhixingaiapp/pull/1)，已于 2026-12-20 合并。
- 真机验收清单：
  1. Agent 活动卡片紧贴输入栏时展开模式菜单，确认菜单占据自己的布局高度，不覆盖活动卡片或文本输入框。
  2. 软键盘收起时打开菜单，确认三个选项完整可见且菜单左边缘与模式胶囊对齐。
  3. 软键盘打开时点模式入口，确认输入栏位于键盘上方；切换菜单后键盘没有跳动 / 遮挡。
  4. 从菜单进入输入框，菜单应自动收起；系统返回键也可收起菜单。
  5. 切换三种模式后发送消息，确认原普通聊天 / Agent / 深度思考逻辑正常。
- 当前阶段状态：修复已进入 main；最终 Android 代码提交 1af84f2 的 CI 与 APK 已完成。目标手机验收仍待用户确认；main 合并提交 e2e4aa1 的后续 CI 正在执行。

## SimpleChat 参考式设置面板（2026-12-20）

用户提供两张真机截图，明确要求将模式按钮展开内容改为右图样式：输入卡与下方设置面板分离，设置面板参与 bottomBar 测量，不以 Popup 覆盖聊天内容。

本步范围：
- Composer 输入卡保留独立圆角白色容器。
- 模式胶囊展开 / 收起输入卡下方的独立设置面板，使用纵向展开 / 收起动画。
- 面板提供普通对话 / 联网 Agent 选择、思考开关滑杆、模型区域和刷新入口。
- 思考滑杆只实现服务端现有布尔契约（关闭 / 开启）；提示服务端默认思考强度，不伪造 high / max 档位。
- 新增 Bearer 认证 GET /api/v1/models，仅返回当前服务端配置模型；模型列表当前只有一个条目，selection_supported=false，不伪造 GPT 或多 Provider。
- 图形化服务端目标升至 0.4.1；客户端目标升至 0.5.7。旧服务端 0.4.0 不支持 /api/v1/models，客户端会显示明确升级提示，不影响普通聊天。
- 真机验收：面板确实位于输入卡下方；展开后列表视口缩小；键盘开合时整体布局稳定；普通 / Agent 切换和思考开关真实工作；模型刷新能显示当前服务端配置。

## 0.5.7 / 0.4.1 自动化验证与 APK

- Android Client Run #50587966858：**success**；:app:testDebugUnitTest、:app:assembleDebug、Artifact 上传均通过。
- 客户端 Artifact：zhixing-ai-debug-apk，ID 17350841100，16,756,708 bytes；ZIP SHA-256：`1cc580c914db2fd931466925f35edb2c6e649fdffe097ac1a3efc5ffbfc8035e`。
- 客户端 APK：17,253,399 bytes；SHA-256：`aa4312bfaad375cb4650169885d19d191706e80d8a5531d03bd6a313009934af`。
- 下载：[0.5.7 客户端 APK Artifact ZIP](https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50587966858/artifacts/17350841100)。
- Server Tests Run #50587912376：**success**。
- Android Server App Run #50587912406：**success**；共享 FastAPI/Pydantic wheel、Python 语法、Uvicorn bridge 生命周期和 Gradle 构建均通过。
- 服务端 Artifact：zhixing-ai-server-debug-apk，ID 17350391650，29,882,132 bytes；ZIP SHA-256：`9f96e12a5e1a6c6388ea3416465cda1e253026a3d283eea464dcd3732b0e30ef`。
- 服务端 APK：48,020,797 bytes；SHA-256：`b5793debb241adf18d471cdf1e3c5c5bb6fdb1e780636a92ccdba7a0436eed77`。
- 下载：[0.4.1 服务端 APK Artifact ZIP](https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50587912406/artifacts/17350391650)。
- 两个 Artifact 暂定保留至 2026-12-27 UTC；以 GitHub 页面显示为准。
- 目标手机验收：待用户安装客户端 0.5.7 和服务端 0.4.1 后完成。

## main 合并记录（2026-12-20）

- PR #2 已合并；main 合并提交：`8b2fd9068b2be6c324c3b59f0972982cfbe6c60f`。
- 客户端版本 0.5.7 / versionCode 12；图形化服务端 0.4.1 / versionCode 5。
- 当前唯一待办：目标手机安装两端 APK 后，验收右图式面板布局、IME、模式切换、思考开关及模型刷新。

## 0.5.8 / 0.4.2 本轮交付、最终 Artifact 与 main 合并（2026-12-20）

- PR #3 已 squash merge 到 main；合并提交：`616ad260440b60f4f5f40338ab6d9cc4dd2b21e6`。
- 最终客户端代码提交：`f1496d33907196db6bb26299820ed33893e99696`；PR 最终文档提交：`cc2ce97c4aef2ed7f58fd155e4a52df1cf70adf4`。
- Server Tests #50591057283：success；Android Client CI #50591057282：success；Android Server App CI #50591057249：success。
- 客户端 Artifact ID 17351294481；16,771,348 bytes；ZIP SHA-256：`9714b44e203d07ade9932f5f85ab12a945e406e3fe2bddbebad34185d5dfd667`。
- 客户端 APK：17,253,399 bytes；SHA-256：`1fedf329224200f393c4be7fe540091857510628c5de25d08fa4bcee1998403d`；[下载 0.5.8 客户端 Artifact ZIP](https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50591057282/artifacts/17351294481)。
- 服务端 Artifact ID 17352215254；29,898,074 bytes；ZIP SHA-256：`885618c0cb5f33e926ada112072fcee9acbe4cf455d8bada134c3ba749ce5235`。
- 服务端 APK：48,037,105 bytes；SHA-256：`201172a4f5e3b8d737bd800a22342eccb10031c6cf08297c9ac109ecd9c799d9`；[下载 0.4.2 服务端 Artifact ZIP](https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50591057249/artifacts/17352215254)。
- 合并后 main 的三个 workflow 均已独立通过：Server Tests #50591247710、Android Client CI #50591247681、Android Server App CI #50591247693；三者 head SHA 均为合并提交 `616ad260440b60f4f5f40338ab6d9cc4dd2b21e6`。
- 当前唯一待办：目标手机安装客户端 0.5.8 与服务端 0.4.2 后，验收 Agent 活动时间线、答案位置、手动滚动、Token 用量、长回答流畅度和服务端四页 UI。

## 0.5.9 / 0.4.3 本轮后续交接（2026-12-20）

### 已实现（分支上，未合并）

- server/app/local_tools.py：本地 date_time 解析；普通聊天 / Agent 路由都在 API Key 校验前拦截明确日期 / 时间问题，使用手机服务端本地时区与系统时钟。
- 日期工具覆盖今天、昨天、明天、后天、星期几和当前时间；不确定日期 / 非日期意图不接管。无 API Key 时仍可回答本地日期。
- /api/v1/models 返回 context_window_tokens；deepseek-flash 为 1,000,000，未知模型不猜容量。
- Composer 下方独立 Token / 上下文面板：显示真实 Provider usage 累计输入、输出、缓存、思考 Token；最近 40 条消息 + 草稿的上下文占用为估算值，并注明不含隐藏系统 / 工具提示词；显示预计剩余容量。
- 服务端管理台：五个分区（总览、模型/API、提示词/Agent、调用记录、安全备份），提示词补充规则保存至 SQLite service_settings 并用于后续普通聊天 / Agent；系统身份与工具权限始终由固定代码约束。
- 管理 API 的 GET overview / GET+PUT prompts 只有 loopback 请求可访问；远端返回 403。Provider Base URL 不回传 userinfo / 密码 / API Key。
- 本地网页搜索未实现；S-010 DeepSeek 云端搜索保留并明确标注为云端。

### 候选分支 CI / 探针

- Server Tests #50594868542：success（日期 / usage / SQLite / 管理 API）。
- Android Server App CI #50594868570：success（提示词页面 / 五分区后台，版本随后 bump）。
- Android Client CI #50594754584：success（输入栏下方上下文 / Token 面板）。
- 最新 loopback 403 和版本号变更后的最终 CI 正在重新运行，需以后续 head SHA 对应结果为准。
- RustXNG ARM64 探针 #50594868534：处于 Rust 编译阶段；前一轮 #50594667760 失败是 SDK licenses yes 管道 Broken pipe（不是 Rust 编译不兼容），已修正。
- RustXNG license 是 AGPL-3.0-or-later；不得在许可证审查完成前把它打包进知行 APK。

### 下一步唯一接续点

1. 等候最新分支的 Server Tests / Android Client / Android Server App CI 完成，修复所有真实错误。
2. 确认 RustXNG Android NDK 构建结果；若失败，读取编译日志判断是否缺少 Android 兼容依赖，不能将 Runner SDK 设置失败误判为库不兼容。
3. 完成 README / 状态 / 路线图 / 本日志的最终 CI 与 APK Artifact 回填；开 PR 并在 CI 通过后合并。
4. 目标手机真机验收：日期时间、Composer 下方 Token 与上下文面板、服务端五区后台、提示词真实应用、管理 API loopback 403。


## S-013 — SearchMob 本地搜索桥接、候选 CI 与 APK（2026-12-20）

### 已实现

- `server/app/local_search.py` 通过 `127.0.0.1:8787` 调用 SearchMob：健康检查 `GET /healthz`，查询 `GET /api/search?q=`。
- 知行服务端不内嵌 SearchMob 代码或 APK；Android 管理台可检测服务并打开已安装的 `org.searchmob`，未安装时跳转上游发布页。
- Agent 中“本地搜索：关键词”等明确前缀触发本机检索；结果经 URL / 长度 / 数量校验后返回。请求失败明确报错，不调用 DeepSeek 云端搜索；非本地前缀仍沿用旧的 DeepSeek 托管 Agent。
- SearchMob 是独立伴侣应用，需用户单独安装并启动：[v26.11.02 发布页](https://github.com/FlintWave/SearchMob/releases/tag/v26.11.02)。上游许可证 AGPL-3.0；目前知行仅通过 loopback HTTP 与之通信，未把该项目源码或二进制打入知行 APK。
- 本地搜索当前只覆盖 web_search 和结果展示；本地网页正文读取 web_fetch、通用 Tool Registry、模型自动编排和目标手机真实查询验收尚未完成。

### 候选分支最终 CI / APK

- PR #4 最终 Server Tests [#50600351976](https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50600351976)：success，48 passed，包含普通搜索表达不触发本地路由的回归断言。
- Android Client CI [#50600351974](https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50600351974)：success；客户端 Artifact ID 17355152872，ZIP SHA-256 `2640c701932b29387ab4034e7634c3bdd41b0cc431a4a07e96755d1a43c4d7d1`；[下载 APK ZIP](https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50600351974/artifacts/17355152872)。
- Android Server App CI [#50596476614](https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50596476614)：success；服务端 Artifact ID 17354086246，ZIP SHA-256 `0579de59ad3587257baf4ffd6417a0498a7b29a1f11d7aea51b4ffa92fb13854`；[下载 APK ZIP](https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50596476614/artifacts/17354086246)。
- RustXNG v0.41.0 Android ARM64 探针 [#50595466811](https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50595466811)：success；ELF 64-bit ARM aarch64，Android 24，二进制 37,757,792 bytes。它仅为独立编译探针，不是当前运行时搜索实现，也未随 APK 发布。
- PR #4 已于 2026-12-20 squash merge 至 main；合并提交 `52d1bc2ead4df654eae59bf3799c1953e00282c7`。
- 真机验收：待用户安装客户端 0.5.9、服务端 0.4.3 与 SearchMob 后验证面板布局、Token / 上下文数值、管理台、日期、搜索服务状态及真实搜索查询。CI 测试中的 SearchMob HTTP 是 MockTransport，不等同真实手机端到端验收。

### 下一步唯一接续点

安装客户端 0.5.9、服务端 0.4.3 与 SearchMob v26.11.02，在目标手机验收 UI、Token / 上下文、服务端后台、日期和本地搜索真实查询；本地 web_fetch 和通用 Tool Registry 留作后续独立里程碑。


## PR #4 合并与最终 Artifact（2026-12-20）

- PR #4：[feat: add local SearchMob search and finish 0.5.9 / 0.4.3 candidate](https://github.com/PaleSquire71029/zhixingaiapp/pull/4)，已 squash merge。
- main 合并提交：`52d1bc2ead4df654eae59bf3799c1953e00282c7`；PR head：`61b4d0c43dcc271532d463dcd59f95fe4b7b02d2`。
- PR 最终 Server Tests [#50600351976](https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50600351976)：success，48 passed。
- PR 最终 Android Client CI [#50600351974](https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50600351974)：success；Artifact ID 17355152872，ZIP SHA-256 `2640c701932b29387ab4034e7634c3bdd41b0cc431a4a07e96755d1a43c4d7d1`；[下载客户端 ZIP](https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50600351974/artifacts/17355152872)。
- PR 最终 Android Server App CI [#50600351911](https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50600351911)：success；Artifact ID 17356125093，ZIP SHA-256 `95759effe6d790bc8cb3a3913fe740a7a6e6ea790b887c4606f0c56359ebeb94`；[下载服务端 ZIP](https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50600351911/artifacts/17356125093)。
- main 合并后 push workflows #50600521762 / #50600521790 / #50600521799 / #50600521789 已触发；需以各自最终状态作为 main 独立复核，不替代 PR checks。
- 下一步：安装客户端 0.5.9、服务端 0.4.3 和 SearchMob v26.11.02，在手机上验收聊天 UI、Token / 上下文面板、五区后台、日期工具、本地搜索 health 与真实联网查询。SearchMob HTTP CI 使用 MockTransport，不能代替设备端到端验收。


## 当前重构分支（2026-12-20）

- 主分支稳定基线仍为客户端 0.5.9 / 服务端 0.4.3，合并提交 `52d1bc2ead4df654eae59bf3799c1953e00282c7`；不覆盖该基线。
- 新分支：`feat/chat-server-rework`，从 main 创建；完整规划见 [docs/CHAT_AND_SERVER_CAPABILITIES_REWORK_PLAN.md](CHAT_AND_SERVER_CAPABILITIES_REWORK_PLAN.md)。
- S-014 已写入候选代码：默认不显示统计面板；顶栏更多菜单可开启 / 关闭；偏好保存在本机 SharedPreferences；面板自身有“隐藏”入口；关闭后不再占用 bottomBar 空间。
- 当前 S-014 状态：代码已提交到开发分支，Android CI / PR 检查待执行；真机验收未完成。
- S-015 是下一步：修正每个流式批次都触发列表滚动、列表多余动画和消息类型复用；采用 SimpleChat 的稳定锚点 / contentType / 后台节流思路，保留知行 ServerApi / SSE / SQLite。
- 更大的计划：S-016 聊天 UI 补全、S-017 内置 SearchMob 搜索核心、S-018 web_fetch、S-019 Tool Registry、S-020 本地 R0 / 文件工具、S-021 服务端控制台功能完善。每一步有独立验收，禁止无限拆小步骤。


## S-014 — 统计 / 上下文面板开关已合并（2026-12-20）

- PR #5：[#5 fix(android): make token and context panel optional](https://github.com/PaleSquire71029/zhixingaiapp/pull/5)，已 squash merge。
- main 合并提交：`14735c00b0fc902db9bc6e0d166107e5cd496f56`。
- 候选代码：默认隐藏面板；顶栏更多菜单可切换显示 / 隐藏；面板内可直接隐藏；本机 SharedPreferences 记住状态；关闭后不占 bottomBar 空间。
- Android Client CI [#50602746843](https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50602746843)：success；`:app:testDebugUnitTest`、`:app:assembleDebug`、Artifact 上传通过。
- Artifact ID 17356650816，16,785,113 bytes；ZIP SHA-256 `7c926422fd6cddd45040290008d3634c570cbd3556a4358dcb570ed8ba76c567`；[下载客户端 Debug APK ZIP](https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50602746843/artifacts/17356650816)。
- 真机验收：未完成；需要确认默认隐藏、开关两种路径、重启后偏好保持。当前版本号仍为 0.5.9 / versionCode 14，下一次完整聊天性能版本再统一递增。
- 下一步唯一入口：S-015，修复流式增量每 80ms 触发列表滚动的问题，并移植 SimpleChat 的稳定锚点 / contentType / 长消息性能策略。


## S-015 候选实现（2026-12-20）

- 分支：`perf/chat-stable-stream-list`，基于已合并 S-014 的 main。
- 删除 `LaunchedEffect(streamingLength)`；80ms SSE UI 批次更新不再单独触发 `scrollToItem`。
- 消息 / Agent 活动结构性插入时才在下一帧执行一次非动画定位；首次载入历史亦使用即时定位。
- 用户主动拖动后暂停自动跟随；回到底部后恢复；显式“回到底部”按钮仍使用动画。
- LazyColumn 消息项使用 message ID key + role contentType；Agent、流式助手、最终答案和尾部 spacer 均指定 contentType。
- 缓存最终 Agent 答案剔除后的消息列表，避免每次流式状态重组都重新 filter。
- 当前状态：代码候选已提交；Android CI / PR 检查待验证，真机滚动 / 长回答性能待用户验收。
- 下一步：完成 S-015 CI / PR；再按重构计划 S-016 补全聊天 UI 的搜索、长消息与交互能力。


## S-015 — SimpleChat 参考式流式列表性能重构已合并（2026-12-20）

- PR #6：[#6 perf(android): stabilize chat list during streaming](https://github.com/PaleSquire71029/zhixingaiapp/pull/6)，已 squash merge。
- main 合并提交：`35f9c475560eb2a42d160c3bf32d569c67b3bc4a`。
- 删除按 `streamingLength` 每个约 80ms UI 更新调用的滚动 effect；新消息 / Agent 活动结构性插入才定位一次。
- 初次历史加载与结构性定位改为等待下一帧后的非动画 scrollToItem；用户明确回到底部仍保留动画。
- LazyColumn 消息项使用 message ID key / role contentType；Agent / streaming / final / spacer 项也声明 contentType；过滤后的消息集合使用 remember。
- Android Client CI [#50603181025](https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50603181025)：success；`:app:testDebugUnitTest`、`:app:assembleDebug` 和 Artifact 上传通过。
- Artifact ID 17355824480，16,785,788 bytes；ZIP SHA-256 `58e774902b0ea1594d393a7fd5eb50c05a9bac57eaf79a236cd16d1b9df2128d`；[下载客户端 ZIP](https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50603181025/artifacts/17355824480)。
- 真机性能验收：未完成。需检查长回答、Agent 多步记录、手动上滑、回到底部与长会话。
- **下一步唯一入口：S-016 聊天界面补全**，重点补齐消息操作、长消息 / Markdown 阅读、会话全文搜索与宽屏布局；不添加没有后端 API 支持的空壳功能。


## S-016 候选实现（2026-12-20）

- 分支：`feat/chat-message-actions`。
- 用户消息和助手回复均新增 Android 系统分享入口；用户消息操作行仍保留复制与时间，助手回复保留复制与真实用量。
- Markdown 长代码块超过 18 行时默认显示前 18 行；可点“展开全部 / 收起”；复制动作始终复制完整原代码。
- 代码高亮仅针对当前可见代码段计算；展开后才高亮完整代码块。
- Markdown 标题 / 列表 / 引用 / 表格 / 行内样式 / fenced code 原实现保留。
- 当前状态：候选代码已提交；Android CI / PR 检查待验证。
- S-016 尚未全部完成：会话全文搜索 / 命中定位、宽屏双栏、更多消息操作与长消息分页仍需后续交付。


## S-016 第一批 — 消息分享与长代码块折叠已合并（2026-12-20）

- PR #7：[#7 feat(android): complete message actions and long code reading](https://github.com/PaleSquire71029/zhixingaiapp/pull/7)，已 squash merge。
- main 合并提交：`baa38ffbb10497375d64c3e2351085260aecb095`。
- 用户消息 / 助手回复新增系统分享入口；复制仍保留。
- 超过 18 行的 Markdown fenced code block 默认折叠，可展开 / 收起；折叠态只高亮可见片段，复制仍返回完整代码。
- PR Android Client CI [#50603794769](https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50603794769)：success；`:app:testDebugUnitTest`、`:app:assembleDebug` 和 Artifact 上传通过。
- Artifact ID 17356433000，16,792,509 bytes；ZIP SHA-256 `db589299a8b8bbc5e10b329570cae17faca6a3e00b30e8b8dbb098f7bb9560d9`；[下载客户端 Debug APK ZIP](https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50603794769/artifacts/17356433000)。
- 真机验收：未完成；需检查用户 / 助手单条分享、复制、长代码块折叠 / 展开与完整复制。
- S-016 尚未全部结束：会话全文搜索与结果定位、宽屏双栏、超长普通 Markdown 分段阅读仍待实现。
- 下一步唯一入口：继续 S-016 剩余聊天能力，不提前进入 SearchMob 内置化 / Tool Registry，除非 S-016 已达到既定验收终点。
NaN

## S-016 第二批 — 会话全文搜索与消息定位已合并（2026-12-20）

- PR #8：[#8 feat(chat): add user-scoped full-text conversation search](https://github.com/PaleSquire71029/zhixingaiapp/pull/8)，已 squash merge。
- main 合并提交：`4e96ff44e5569bfa7ba14b57eb5f33761f4bc3c1`。
- 新增设备认证 `GET /api/v1/search/messages?q=...&limit=50`，只查当前配对用户自己的会话，限定 user / assistant 正文；不返回 reasoning / usage / 密钥；query 2–120 字、最多 50 条。
- 侧栏搜索同时支持会话标题即时筛选与消息正文服务端防抖搜索；命中结果显示会话、角色、时间和片段；点击后切换会话、定位并短暂高亮。
- Server Tests [#50604786160](https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50604786160)：**50 passed**。
- Android Client CI [#50604786182](https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50604786182)：success；Artifact ID 17356994196，16,811,356 bytes；ZIP SHA-256 `4239d0dc6dde0aa929b34e41f761b463edd86ab831729d4d780a408c4cec87e9`；[下载客户端 ZIP](https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50604786182/artifacts/17356994196)。
- Android Server App CI [#50604786188](https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50604786188)：success；Artifact ID 17357306997，29,961,069 bytes；ZIP SHA-256 `cc2fdcafda8c6c99042c49b763f0f2c3a9bc9e7dae4d0a0cde5da0788faeb428`；[下载服务端 ZIP](https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50604786188/artifacts/17357306997)。
- 真机验收待完成；需要验证跨会话命中、快速输入请求取消、点击定位与高亮。
- S-016 尚余宽屏双栏和超长普通 Markdown 分段阅读；后续单独处理，不伪装成已完成。


## 2026-12-23 最新交接：S-017 真机验收 + DSH Runtime 迁移

### 当前仓库
- 仓库：`PaleSquire71029/zhixingaiapp`。
- 当前文档计划分支：`docs/dsh-agent-runtime-plan`。
- S-017 实现分支：`feat/s017-embedded-local-search`；PR #9 Draft，未合并。
- S-017 最新分支 head（CI 验证头）：`74ac7feb41805385279a1f74d9ed0b0f7eaf91e0`。
- Server Tests #91：success；Android Server App CI #145：success；服务端 Artifact ID 17569230635。
- S-017 代码候选服务端版本 0.4.4 / versionCode 8；main 稳定版仍为 0.4.3 / versionCode 7。真机真实搜索尚待用户验收。

### Agent 技术决策
- 用户指定用 DSH（DeepSeek Harness）构建 Agent，不再自研 Agent Loop / 通用 Tool Registry。
- Android 打包参考：[Windmill12/dsh-for-android](https://github.com/Windmill12/dsh-for-android)，v0.2.0，捆绑 DSH 0.2.0-rc.2 + Node 22.23.3。
- 官方 DSH Runtime / Cordis 负责 Agent Loop、Session 和工具注册；知行工具通过 Cordis plugin 提供。
- 首选 DSH SDK stdio JSON-RPC profile；保持现有 SimpleChat 客户端和 Agent SSE，第一阶段不直接替换成 DSH Web UI。
- SearchMob 注册为模型可选择的本地 `web_search`；关闭云端 DeepSeek Web Search；Shell / 任意文件写入 / 插件管理默认禁用。
- DSH Node 作为图形化服务端 App 的子进程，由现有 Foreground Service 统一管理，不安装第二个 AndroidDSH App。
- 详细计划：`docs/DSH_AGENT_RUNTIME_INTEGRATION_PLAN.md`。

### 唯一下一步
1. 用户真机安装 0.4.4 候选服务端并按 S-017 验收清单测试五个来源真实公网搜索、普通提示路由、失败不回退、服务停止 / 重启；PR #9 通过前不合并。
2. S-017 通过后执行 S-018.1：固定 DSH / Node 版本，先验证 Android ARM64 的 `dsh --profile sdk` JSON-RPC 启动、一次流式 Agent 请求、事件、停止 / 重启、工具 allowlist、内存与包体积。
3. 若 SDK profile 在 AndroidDSH 固定版本不可用，先修复版本 / profile 兼容性；不要退回自研 Agent Loop。


## 2026-12-23 补充：DSH 插件生态必须兼容

用户明确要求知行支持 DSH 插件。后续实现必须保留 DSH 原生 Cordis Plugin / Bundle 兼容和 Plugin Manager，不得只实现几个内置工具。

目标插件管理能力：市场 / 官方目录浏览、元信息和许可证查看、安装、启用 / 禁用、升级、卸载、Android 兼容性诊断。安装由用户主动发起并逐次确认，固定版本、校验依赖和 integrity、留安装审计；不允许普通 Agent 自行安装第三方 npm 代码。

兼容分级：
- A：纯 JS / TS DSH / Cordis 插件，目标直接兼容。
- B：普通 npm 依赖，检查 Node / 文件系统兼容。
- C：native addon、PTY、FFI、shell，须 Android ARM64 预编译或可维护 NDK 构建。
- D：桌面 OS / IDE / 不可用沙箱依赖，默认不兼容，需 Android adapter。
- Web UI 插件不会自动出现在 SimpleChat；工具能力可以接入，但 UI 卡片 / 设置页需要知行 adapter。

安全注意：AndroidDSH 当前使用 danger-full-access（Android 不具备该上游 sandbox 所依赖的 bubblewrap / Landlock）。不能对用户声称有桌面隔离沙箱；默认禁用 Shell、任意代码、任意文件写入和模型自助插件安装。插件管理只给认证的服务端所有者使用。

详细规则见 `docs/DSH_AGENT_RUNTIME_INTEGRATION_PLAN.md` §13。下一步仍为 S-017 真机验收，其后 S-018.1 ARM64 SDK Runtime + Plugin Manager Spike。

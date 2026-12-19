# 知行 AI Android

独立的 Android 原生通用 AI / Agent / 语音助手。数学学习、学科讲解、拍照搜题、作业辅导、学习版和计算器内 AI 继续留在原仓库 PaleSquire71029/zhixingapp。

> 仓库：PaleSquire71029/zhixingaiapp  
> 客户端：Kotlin + Jetpack Compose。服务端：独立图形化 Android Server App + Chaquopy + FastAPI + SQLite；Termux 为备用方式。DeepSeek 负责模型推理，API Key 只保存在服务端。

## 当前版本

**Android 客户端 0.5.0**：已将 DSH Mobile 的完整聊天工作区布局接入主流程，不再停留在上一次的 Markdown / Composer 局部组件移植。当前包括 DSH 风格顶栏、会话抽屉、搜索 / 新建 / 删除、欢迎页、阅读式消息列表、思考过程卡、Agent 活动卡、普通 / Agent 输入区和独立设置页。

客户端只替换 UI；配对、Android Keystore 令牌、ServerApi、SSE、服务端 SQLite 历史与模型密钥边界均保持不变。升级只需安装 0.5.0 客户端，0.4.0 图形化服务端可继续使用，不需要重新配对。

## 当前唯一下一步

**S-011 — 完整 DSH 工作区移植后的目标手机视觉验收。**

- 检查主聊天工作区、侧栏抽屉、搜索、新建 / 删除和设置页。
- 检查 Markdown / 表格 / 代码块、历史思考卡、普通聊天与联网 Agent、停止生成和键盘避让。
- 若真机发现问题，按实际反馈修复；不再回到旧版自绘聊天布局继续叠加局部组件。

Android Client CI #50478998875 已通过：`:app:testDebugUnitTest`、`:app:assembleDebug` 和 APK Artifact 上传均成功。0.5.0 客户端 Artifact `zhixing-ai-debug-apk`，ID `17306127235`，16,692,490 bytes，保留至 2026-12-26 UTC。下载：[0.5.0 客户端 APK Artifact ZIP](https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50478998875/artifacts/17306127235)。

本步没有修改服务端 API。模型切换、附件上传、单条消息编辑 / 删除 / 重新生成、LaTeX 与真实 Token / 耗时统计仍受后端能力限制，因此未放置无效控件。

## 开发与交接

每次新会话从仓库恢复上下文，依次阅读：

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

严格执行“一次一个有限交付、每一步记录仓库”。规划、代码提交、CI 和真机验收分别记录，不提前制造连续微步骤。

## 技术与安全边界

- 服务端默认只绑定 127.0.0.1:8765，不默认开放 LAN / 公网。
- DeepSeek Key 不进入客户端 APK、Git、SQLite、日志或 API 响应。
- 本地搜索是“搜索工具运行在手机服务端”，仍需访问公共搜索源和网页，不等于离线搜索。
- 模型只负责推理和提出工具调用；本地工具必须由服务端白名单注册表校验参数、权限、预算后执行。
- 用户选择的文件才允许读取；不扫描整个手机存储。
- 首版不提供任意 Shell、任意 Python / 代码执行，也不自动进行外部发送、购买、发布或删除。
- Windows 7 64 位完整服务端继续延期，先完成 Android 闭环。

## 已完成里程碑

- S-007：Android 配对、会话 / 消息闭环和 App 重启恢复通过目标手机核心验收。
- S-008：独立图形化 Android 服务端 App 已由用户确认可用。
- S-009：DeepSeek 普通聊天、SSE 流式输出、停止生成和历史恢复已由用户确认可用。
- S-010：首版只读联网 Agent 已实现；搜索执行仍在 DeepSeek 云端。
- S-011：完整 DSH 聊天工作区 UI 已接入 Android 客户端主流程；真实 reasoning_content 链路与 UI 已通过 CI。0.5.0 客户端 CI #50478998875 通过，目标手机视觉验收待完成。

S-010 CI：
- Server Tests #50465966687
- Android Client #50464802069
- Android Server App #50465966739

## 代码目录

- server/：FastAPI / SQLite 核心服务端。
- android/：Kotlin + Jetpack Compose Android 客户端。
- server-android/：Chaquopy + Android Foreground Service 图形化服务端 App。
- docs/：产品边界、开发协议、API、架构、路线图、日志和跨会话交接。
- .github/workflows/：Server Tests、Android Client、Android Server App CI。

聊天界面适配记录：docs/DSH_MOBILE_UI_INTEGRATION.md；第三方开源许可：docs/THIRD_PARTY_NOTICES.md。


### 历史版本：0.4.0 Android APK（当时需配套升级）

- 客户端：<https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50476175297/artifacts/17304774247>
- 图形化服务端：<https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50476033046/artifacts/17305111658>
- 下载 ZIP 并解压 app-debug.apk；两个 Artifact 保留至 2026-12-26 UTC。服务端升级会自动迁移 SQLite，不需要重新配对。


### 当前客户端：0.5.0

- 客户端：[Android CI #50478998875 / Artifact 17306127235](https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50478998875/artifacts/17306127235)，16,692,490 bytes。
- 仅更新客户端即可；已配对的 0.4.0 图形化服务端无需升级，既有令牌与服务端 SQLite 历史不变。


## 0.5.1 DSH 视觉一致性修正（CI 待完成）

用户对 0.5.0 真机截图的反馈是界面仍像默认 Android 原生控件。复核后确认：上游 DSH Mobile 本身也是 Kotlin / Compose 原生应用，但它使用独立固定色板、排版、紧凑 Composer、小图标按钮、定制抽屉和消息布局；0.5.0 主要复用了结构而未忠实适配这些组件。

0.5.1 正在改为移植这些上游界面实现与主题，并保留知行自己的 ServerApi / 配对 / SQLite / SSE。代码已提交，Android CI Run #50488598955 仍在执行；**新 APK 尚未生成，暂勿安装或分发 0.5.1**。0.5.0 Artifact 仍是上个可构建版本，但其 UI 不是本次目标效果。


## 当前客户端：0.5.1（DSH 视觉修正版）

用户指出 0.5.0 截图仍呈现默认 Material 控件外观。复核上游后确认 DSH Mobile 本身也是 Kotlin / Compose 原生应用，但采用自己的固定色板、排版、紧凑 Composer、小图标按钮、会话抽屉和消息组件。0.5.1 已按这些上游组件修正，不再用默认 FilterChip 和大块输入卡重新拼装。

Android Client CI Run #50488932635 **success**：单元测试、Debug APK 构建和 Artifact 上传成功。APK Artifact：`zhixing-ai-debug-apk`，ID `17309528415`，16,708,558 bytes，保留至 2026-12-26T12:45:54Z。

[下载 0.5.1 客户端 Artifact ZIP](https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50488932635/artifacts/17309528415)。

本次只改客户端。现有 0.4.0 图形化服务端继续兼容，已有配对和 SQLite 历史保持不变；只需升级客户端。真机视觉验收仍待用户提供新截图。


## 0.5.2 — 第二张真机截图后的 DSH 布局修正

- 底部 Composer 改回 DSH 单行输入 + 圆形发送 / 停止；不再放普通 / Agent / 深度思考按钮行。
- 模式选择改至顶栏副标题下拉菜单；欢迎页去掉重复新建按钮；设置页继续对齐 DSH Section 和小控件。
- Android Client CI [#50494760698](https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50494760698) **success**：单元测试、Debug APK 构建和 Artifact 上传均通过。APK：[下载 0.5.2 Artifact ZIP](https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50494760698/artifacts/17312293348)（Artifact ID 17312293348，16,709,661 bytes，到期 2026-12-26T13:46:43Z）。

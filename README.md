# 知行 AI Android

独立的 Android 原生通用 AI、Agent 与语音助手。数学学习、学科讲解、拍照搜题、作业辅导、学习版和计算器内 AI 继续留在原仓库 PaleSquire71029/zhixingapp，本项目不重复开发这些专业学习功能。

> 仓库：PaleSquire71029/zhixingaiapp
> 客户端：Kotlin + Jetpack Compose。服务端：独立图形化 Android Server App + Chaquopy + FastAPI + SQLite；Termux 为备用方式。

## 当前版本

- **Android 客户端：0.5.3 / versionCode 8**
- **图形化 Android 服务端：0.4.0**
- **Android Client CI：Run #50496969675，success**
- 已通过：:app:testDebugUnitTest、:app:assembleDebug 和 APK Artifact 上传。
- APK Artifact：zhixing-ai-debug-apk，ID 17312944190，16,729,333 bytes；保留至 2026-12-26 UTC。

[下载 0.5.3 客户端 APK Artifact ZIP](https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50496969675/artifacts/17312944190)

0.5.3 只修改客户端 UI 与滚动体验，没有修改服务端 API、SQLite schema、配对协议或 Key 管理。已配对的 0.4.0 图形化服务端继续兼容，只需更新客户端，不需要清库或重新配对。**CI 成功不代表目标手机视觉验收已经完成。**

## 0.5.3 本轮交付

本轮以 DSH Mobile（MIT、Kotlin + Jetpack Compose）上游组件为依据，固定参考提交 5a24137267d4d7b6d426f24f152baa2ef6ccf5b5，把之前自行仿制的几个关键组件改为按上游实现移植并适配知行的数据层：

- 会话抽屉：移植 DSH 的 Drawer Sheet、搜索、新建、会话行和轻量操作布局；知行保留自己的会话 API。
- 聊天消息行：用户消息气泡、助手阅读式正文、复制操作和思考内容展示。
- Composer：紧凑 BasicTextField、圆形发送 / 停止按钮、语音输入；多行输入可扩展，最多 6 行。
- 欢迎页：按 DSH 的品牌区、标题和建议问题排版，并恢复居中布局。
- 小图标按钮：改用上游使用的 Material3 IconButton 实现。
- 滚动：仅在用户仍靠近底部时自动跟随流式输出；主动向上阅读时不再被每个新 token 拉回底部，并提供“回到底部”入口。
- 消息区边距调整到上游对应布局。

知行自己的 Android Keystore 配对令牌、ServerApi、普通聊天 / Agent SSE、服务端 SQLite 历史和服务端密钥边界保持不变。由于知行服务端尚无对应 API，不显示虚假的附件上传、单条消息编辑 / 删除 / 重生成、置顶 / 重命名、模型 Provider 管理或 Token 统计入口。

## 已完成里程碑

- **S-007：** Android 配对、会话 / 消息闭环和 App 重启恢复通过目标手机核心验收。
- **S-008：** 独立图形化 Android 服务端 App 已由用户确认可用。
- **S-009：** DeepSeek 普通聊天、SSE 流式输出、停止生成和历史恢复已由用户确认可用。
- **S-010：** 首版只读联网 Agent 已实现；当前搜索仍由 DeepSeek 云端 Web Tools 执行。
- **S-011：** DSH 风格聊天工作区、真实 reasoning 内容链路和 0.5.3 核心组件移植已提交并通过 Android CI；目标手机视觉 / 交互验收待完成。

## 还未实现的主要能力

- 手机服务端本地执行的 web_search / web_fetch 搜索工具。
- 通用 Tool Registry、AgentRun / AgentStep 持久化、工具权限 / 审批 / 审计。
- 基础计算、日期时间、单位换算。
- 用户主动选择文件后的读取 / 搜索，以及 CSV / JSON / XLSX 数据分析。
- Android 服务端管理台重设计。
- LaTeX 渲染、模型选择、附件与真实 Token / 耗时统计。
- DeepSeek ASR / TTS 语音通话、Pad 双栏 / 三栏布局。
- Windows 7 64 位完整服务端部署体验。

**搜索状态特别说明：** 目前 Agent 联网搜索能够使用，但执行位置仍在 DeepSeek 云端，不是手机本地搜索。RustXNG 等候选仍处于兼容性 / 许可证评估阶段，不能视为已集成。本地工具通过验收前保留 S-010 现有路径，不静默伪装成本地搜索。

## 当前唯一接续点

先在目标 Android 手机上安装 0.5.3 客户端，验收欢迎页、会话抽屉、消息行、Composer 多行输入、软键盘避让、语音输入、流式阅读时的滚动跟随 / 回到底部、普通 / Agent / 深度思考和设置页。根据实际截图修正，不把 CI 当作手机验收。

完成这轮真实设备验收后，再以 docs/LOCAL_SEARCH_AND_WHITE_UI_PLAN.md 与 docs/LOCAL_AGENT_TOOLS_PLAN.md 为依据，继续手机本地搜索和通用工具系统；不提前拆成连续微步骤。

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

DSH 移植记录：docs/DSH_MOBILE_UI_INTEGRATION.md。第三方授权：docs/THIRD_PARTY_NOTICES.md。

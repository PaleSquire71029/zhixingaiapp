# 下一步开发交接单

> 当前唯一接续点：S-011 完整 DSH 工作区主界面的目标手机验收。完整 UI 已接入主流程并通过 Android CI；不要继续沿用“只移植几块局部组件”的旧方案。

## 当前仓库快照

- 仓库：PaleSquire71029/zhixingaiapp，分支 main；开始工作前重新读取最新 HEAD。
- 当前客户端：0.5.0 / versionCode 5，Kotlin + Jetpack Compose。
- 当前服务端：0.4.0 图形化 Android Server App（Chaquopy / FastAPI / SQLite），Termux 为备用。
- DeepSeek 负责模型推理；S-010 搜索仍使用 DeepSeek 云端托管 Web Tools。
- Windows 7 64 位服务端延后。
- 数学学习、学科讲解、拍照搜题、作业辅导和计算器 AI 仍留在 PaleSquire71029/zhixingapp。

## 本次完整 DSH UI 交付

用户明确指出上次只是局部样式移植、整体仍像旧版，并要求直接移植界面。本次已将 DSH 工作区整体接入主流程：

- MainActivity.AppRoot() 配对后进入 DshWorkspaceScreen，旧 ConversationHomeScreen 不再是用户实际主入口。
- DSH 风格顶栏、会话抽屉、品牌区、新建、标题搜索、最近会话、删除、设置入口。
- DSH 欢迎页、用户消息气泡、Assistant 阅读式内容、Markdown / 表格 / 代码高亮、可折叠 reasoning。
- DSH Agent 活动卡与 Composer：普通聊天、联网 Agent、深度思考开关、发送和停止。
- DSH 风格设置页：连接检测、服务端地址、配对安全说明和关于页面。
- 浅色主题、圆角组件及设置页动画转场。

### 代码与 CI

- 新主界面：android/app/src/main/java/us/zhixing/ai/DshWorkspaceScreen.kt
- 消息 / Composer 组件：DshChatComponents.kt
- Markdown：android/app/src/main/java/us/zhixing/ai/ui/markdown/
- 0.5.0 客户端 CI：Run #50478998875，结论 success。
- :app:testDebugUnitTest、:app:assembleDebug 和 APK Artifact 上传均通过。
- 当前 APK Artifact：zhixing-ai-debug-apk / ID 17306127235，16,692,490 bytes，到期 2026-12-26T10:59:15Z。
- 下载：https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50478998875/artifacts/17306127235

## 关键架构边界

- 本次只有 Android 客户端界面变化，服务端与 API 契约未修改。
- 配对仍由 TokenStore / ServerApi 处理，令牌仍由 Android Keystore 加密保存。
- DeepSeek Key 只在图形化服务端保存与使用；不移入 DSH Provider 设置。
- 服务端 SQLite 仍是会话 / 消息历史权威存储；普通聊天和 Agent 分别沿用既有 SSE 接口。
- 因此只需要安装 0.5.0 客户端；已有 0.4.0 图形化服务端可继续使用，不需要重配对或清库。

## 不要误做的功能

当前知行后端未提供模型枚举 / 切换、附件上传、单条消息编辑 / 删除 / 重新生成、置顶 / 重命名、Token / 耗时统计和 LaTeX 等完整契约。本次不显示无效控件，不把 DSH 的 OpenAiClient、SettingsStore 或本地 ConversationStore 带入知行客户端。

Agent 活动卡只显示 Agent SSE 实际返回的 stage；搜索仍由 DeepSeek 云端 Web Tools 执行，不称为手机本地搜索。

## 当前唯一接续点：目标手机验收

先安装 0.5.0 客户端，保留图形化服务端 0.4.0 和既有配对状态。重点检查：

1. 主聊天页整体是否已明显变为 DSH 布局；欢迎页、会话抽屉、顶栏和设置页显示是否完整。
2. 新建 / 搜索 / 切换 / 删除会话以及历史恢复。
3. 普通消息、Markdown / 表格 / 代码块、真实思考卡的显示与折叠。
4. 普通 / Agent 模式切换、流式输出和停止后的历史恢复。
5. 键盘弹出时输入区是否无遮挡；竖屏 / 横屏布局是否合理。

CI 通过不等于真机视觉验收通过。收到设备反馈后，只修复实际发现的问题；完成目标手机验收后再确定下一项有限研发交付。不要提前拆成 S-012 等连续微步骤。

## 固定接续流程

1. 获取 main 最新 HEAD。
2. 阅读 README、docs/DEVELOPMENT_PROTOCOL.md、本交接单、docs/IMPLEMENTATION_STATUS.md、docs/IMPLEMENTATION_ROADMAP.md、docs/DEVELOPMENT_LOG.md。
3. 阅读本步主界面源码和 ServerApi 契约。
4. 不复用上次“不做整页替换”的旧结论；当前完整 DSH 工作区已经接入，后续只围绕真机反馈验收。

## DSH Mobile 来源与许可

- 上游项目：https://github.com/adgry/dsh-mobile，MIT。
- 许可与第三方通知：docs/THIRD_PARTY_NOTICES.md。
- 适配边界和当前 UI 能力列表：docs/DSH_MOBILE_UI_INTEGRATION.md。

# 知行 AI Android

独立的 Android 原生知行 AI 应用，定位为**带 Agent 执行能力、语音通话体验的通用 AI 助手**。学习功能全部保留在原来的 PaleSquire71029/zhixingapp，本仓库只负责通用 AI、Agent 和语音能力。

> 规划建立日期：2026-12-19  
> 仓库：PaleSquire71029/zhixingaiapp  
> 当前阶段：Android / Termux 最小服务端与原生客户端配对骨架已写入仓库，尚待 CI 和真机验收。  
> 平台：Android 原生 Kotlin + Jetpack Compose；不使用整页 WebView 套壳。

## 开发顺序（已调整）

**第一阶段：Android 手机同时承担服务端宿主和客户端设备。**

- 服务端运行在 Termux：Python + FastAPI + SQLite，不依赖 Docker、不需要 Root。
- Android App 使用原生 Compose，先完成服务地址配置、健康检查和设备配对。
- 同一台手机上通过 127.0.0.1 访问 Termux 服务；以后需要 Pad / 其他设备连接时，再明确开启可信局域网访问。
- Agent Runtime 后续运行在 Termux 服务进程中；DeepSeek 模型推理仍通过官方 API 完成。
- Windows 7 64 位完整服务端部署延后到 Android 端闭环后再做。当前服务端代码尽量保持跨平台，不把业务逻辑绑定到 Termux。

## 产品边界

**数学学习、学科讲解、拍照搜题、作业辅导、学习版、计算器内 AI 分析等学习功能全部留在 PaleSquire71029/zhixingapp。** 本仓库只负责独立知行 AI 的通用对话、Agent 和 AI 语音通话，不重复建设计算器和学习工具。

## 技术方向

- **服务端：** FastAPI + Uvicorn + SQLite；当前阶段直接在 Termux 中启动。Windows / Docker 不是当前开发前置条件。
- **模型：** 使用 DeepSeek 官方 API。API Key 只保存在服务端环境变量 / 私密配置中，客户端不接触密钥。
- **Agent：** 先验证 DeepSeek 官方 Tool Calls，再决定是否引入 smolagents ToolCallingAgent；只启用显式注册工具，不开放任意 Shell 或无隔离代码执行。
- **语音：** 后续接入 DeepSeek 官方 ASR / TTS。首版采用可打断的轮次式语音，不宣传为低延迟全双工实时通话。
- **UI：** 延续深蓝夜景 / 山脉氛围、青蓝与少量紫色光效、悬浮玻璃输入框。手机单列沉浸式体验，Pad 使用双栏 / 三栏自适应工作区。

## 文档入口

1. [产品范围与需求边界](docs/PRODUCT_SCOPE_AND_REQUIREMENTS.md)
2. [Agent 架构与安全设计](docs/AGENT_ARCHITECTURE_AND_SAFETY.md)
3. [Android 优先的 Termux 服务端方案](docs/LAN_TEST_SERVER_PLAN.md)
4. [Android 与后端接入契约](docs/MOBILE_BACKEND_INTEGRATION.md)
5. [Termux 服务端快速启动](docs/ANDROID_TERMUX_SERVER_QUICKSTART.md)
6. [DeepSeek AI 语音通话方案](docs/VOICE_CONVERSATION_PLAN.md)
7. [响应式 UI 与 Pad 适配](docs/RESPONSIVE_UI_DESIGN.md)
8. [分阶段实施路线图](docs/IMPLEMENTATION_ROADMAP.md)
9. [当前实现状态](docs/IMPLEMENTATION_STATUS.md)
10. [旧仓库 AI 接入文档（原文参考）](docs/reference/AI_CALCULATOR_ANDROID_INTEGRATION_PLAN.md)

## 当前实现状态

| 模块 | 状态 |
|---|---|
| 产品边界与 Agent 安全方向 | 已规划 |
| Termux 服务端 FastAPI / SQLite 骨架 | 已实现代码，API 自动测试 6 项通过；待 Termux 真机验证 |
| 一次性配对码 / 设备令牌哈希 | 已实现代码，API 自动测试通过 |
| 会话元数据 CRUD | 已实现代码，API 自动测试通过 |
| Android Compose 客户端工程 | 已建立，Android CI 构建仍在验证 |
| 客户端健康检查 / 配对界面 | 已实现代码，待真机配对 |
| Android Keystore 令牌加密存储 | 已实现代码，待真机验证 |
| DeepSeek 普通聊天 / SSE | 未开始 |
| Agent Runtime / 工具 | 未开始 |
| ASR / TTS 语音通话 | 未开始 |
| Pad 自适应完整聊天 UI | 设计已规划，未开始 |
| 完整 Windows 服务端 | 延后，未开始 |

## 第一阶段代码结构

- server/app：FastAPI、一次性配对、SQLite 仓储。
- server/scripts/start-termux.sh：Termux 启动脚本。
- server/tests：API 基础测试。
- android/app：原生 Compose 客户端，目前是连接 / 配对入口。
- .github/workflows：Android 构建和服务端测试工作流。

## 安全与开发原则

1. 当前服务默认只监听 127.0.0.1:8765；如需其他设备访问，必须手动开启 LAN 监听并限制在可信网络。
2. 当前 HTTP 只用于本机开发测试；不做路由器端口映射，不暴露公网，不使用真实敏感数据。
3. 配对码短时有效且单次使用；服务端仅存设备令牌 SHA-256 摘要，Android 端使用 Android Keystore + AES-GCM 保存令牌。
4. DeepSeek API Key 只放服务端，绝不进入 APK 或客户端日志。
5. 普通聊天、Agent、语音分阶段交付；一个阶段验收后再展开下一阶段。
6. 不把学习功能迁入本仓库。

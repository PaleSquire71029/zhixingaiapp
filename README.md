# 知行 AI Android

独立的 Android 原生通用 AI / Agent / 语音助手。数学学习、学科讲解、拍照搜题、作业辅导、学习版和计算器内 AI 继续留在原仓库 PaleSquire71029/zhixingapp。

> 仓库：PaleSquire71029/zhixingaiapp  
> 客户端：Kotlin + Jetpack Compose。服务端：独立图形化 Android Server App + Chaquopy + FastAPI + SQLite；Termux 为备用方式。DeepSeek 负责模型推理，API Key 只保存在服务端。

## 当前版本

0.3.0 已具备普通聊天和首版只读联网 Agent。普通聊天与托管联网搜索已由用户确认可用。当前搜索 / 网页读取仍由 DeepSeek 云端 Web Tools 执行，还不是手机本地搜索。

## 当前唯一下一步

**S-011 — DSH 风格响应式聊天工作区与会话侧栏。**

本步只做 Android 客户端聊天 UI，不同时改服务端或 Agent 后端：

- 宽屏 / 平板采用固定左侧会话栏，手机采用可呼出的抽屉侧栏。
- 侧栏支持新建、搜索、切换、删除会话和连接设置。
- 聊天页采用白色阅读区，用户消息浅蓝靠右，助手回答直接排版。
- 输入区适配软键盘和系统导航栏；可在普通对话与现有 Agent 模式间切换。
- 保留原有 SSE、停止生成、历史读取、设备配对和服务端 API。

详细方案见 docs/LOCAL_SEARCH_AND_WHITE_UI_PLAN.md。工具规划见 docs/LOCAL_AGENT_TOOLS_PLAN.md。服务端管理台另见 docs/SERVER_ANDROID_APP_DESIGN.md。

本步代码已提交，Android CI #50472030329 已通过（单元测试、Debug APK 构建和 Artifact 上传成功）。APK Artifact：zhixing-ai-debug-apk，9,706,046 bytes，Artifact ID 17303188425，下载入口见 [Android CI](https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50472030329)。目标手机视觉 / 键盘验收尚未完成。它不会被误记为完整 DSH 功能已交付：折叠思考、结构化工具活动、Markdown / LaTeX 和模型选择仍需后续实现。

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
- S-011：基于 DSH Mobile（MIT）移植原生聊天 UI；Markdown / 代码高亮 / 表格、Agent 活动卡、DSH 风格 Composer、真实 reasoning_content 流式 / 持久化链路均已通过 Server Tests、Android Client 和 Android Server App 三类 CI。0.4.0 双 APK 已产出；目标手机验收待完成。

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


### 0.4.0 Android APK（需配套升级）

- 客户端：<https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50476175297/artifacts/17304774247>
- 图形化服务端：<https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50476033046/artifacts/17305111658>
- 下载 ZIP 并解压 app-debug.apk；两个 Artifact 保留至 2026-12-26 UTC。服务端升级会自动迁移 SQLite，不需要重新配对。

# 知行 AI Android

独立的 Android 原生通用 AI / Agent / 语音助手。数学学习、学科讲解、拍照搜题、作业辅导、学习版和计算器内 AI 继续留在原仓库 PaleSquire71029/zhixingapp。

> 仓库：PaleSquire71029/zhixingaiapp  
> 客户端：Kotlin + Jetpack Compose。服务端：独立图形化 Android Server App + Chaquopy + FastAPI + SQLite；Termux 为备用方式。DeepSeek 继续负责模型推理，API Key 只保存在服务端。

## 当前版本

0.3.0 已具备普通聊天和首版只读联网 Agent。普通聊天与托管联网搜索均已由用户确认可用。需要明确区分：0.3.0 的搜索 / 网页读取由 DeepSeek 云端 Web Tools 执行，尚不是手机本地搜索。

## 当前唯一下一步

**S-011 — 本地工具宿主、DSH 风格聊天 UI 与服务端管理台方案验证。**

这一阶段围绕用户最新反馈修订，不再采用通用 IM 气泡式聊天模板：

- 参考 DSH 的聊天交互：用户消息浅蓝靠右；助手正文直接排版在白色阅读区；思考过程可折叠；工具调用以步骤活动呈现；输入区包含模型、深度思考、搜索和工具入口。
- 参考旧版知行 AI 后端管理台的信息架构，重做 Android 服务端控制台：总览、模型/API、工具、提示词与 Agent、调用记录、安全与备份。
- 搜索之外也规划可真正执行的本地工具：基础计算、日期时间、单位换算、用户选择文件读取、结构化数据分析和本地笔记等。
- 验证 RustXNG 的 Android ARM64 构建 / 运行路径和 AGPL 许可要求；它目前只是搜索引擎候选，不能提前视为已集成。

详细设计：
- [本地搜索与 DSH 风格 UI 规划](docs/LOCAL_SEARCH_AND_WHITE_UI_PLAN.md)
- [本地 Agent 工具清单与执行规范](docs/LOCAL_AGENT_TOOLS_PLAN.md)
- [Android 服务端管理台设计](docs/SERVER_ANDROID_APP_DESIGN.md)
- [Agent 架构与安全设计](docs/AGENT_ARCHITECTURE_AND_SAFETY.md)
- [唯一接续单](docs/NEXT_SESSION_HANDOFF.md)

**本轮只完成设计基线和仓库文档更新，没有修改客户端 / 服务端业务代码，也没有生成 APK。** RustXNG 尚未通过 Android 兼容性门槛；DSH 插件依赖 DSH 自身运行时，不会直接作为 Android Compose 库导入。

## 如何只凭仓库继续开发

每次新会话开始，依次检查：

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

严格执行“一次一个有限交付、每一步记录仓库”。不预先创建一串微步骤，不把规划、代码提交、CI 和目标手机验收混为一谈。

## 技术与安全边界

- 服务端默认只绑定 127.0.0.1:8765，不默认开放 LAN / 公网。
- DeepSeek Key 不进入客户端 APK、Git、SQLite、日志或 API 响应。
- 本地搜索是“搜索工具运行在手机服务端”，仍需访问公共搜索源和网页，不等于离线搜索。
- 模型只负责推理和提出工具调用；本地工具必须由服务端白名单注册表校验参数、权限、预算后执行。
- 用户选择的文件才允许读取；不扫描整个手机存储。
- 首版不提供任意 Shell、任意 Python / 代码执行，也不自动进行外部发送、购买、发布或删除。
- 本地工具不可用时必须明确报告，不得悄悄切回 DeepSeek 托管搜索。
- Windows 7 64 位完整服务端继续延期，先完成 Android 闭环。

## 已完成里程碑

- S-007：Android 配对、会话 / 消息闭环和 App 重启恢复通过目标手机核心验收。
- S-008：独立图形化 Android 服务端 App 已由用户确认可用。
- S-009：DeepSeek 普通聊天、SSE 流式输出、停止生成和历史恢复已由用户确认可用。
- S-010：首版只读联网 Agent 已实现；Server Tests 26 passed，Android Client / Server App CI 通过；用户确认搜索功能可用，但搜索执行仍在 DeepSeek 云端。

S-010 CI：
- Server Tests #50465966687
- Android Client #50464802069
- Android Server App #50465966739

## 代码目录

- server/：FastAPI / SQLite 核心服务端。
- android/：Kotlin + Jetpack Compose 客户端。
- server-android/：Chaquopy + Android Foreground Service 图形化服务端 App。
- docs/：产品边界、开发协议、API、架构、路线图、日志和跨会话交接。
- .github/workflows/：Server Tests、Android Client、Android Server App CI。
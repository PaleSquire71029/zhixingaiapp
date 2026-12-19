# 知行 AI Android

独立的 Android 原生知行 AI 应用，定位为**带 Agent 执行能力、语音通话体验的通用 AI 助手**。数学学习、学科讲解、拍照搜题、作业辅导、学习版和计算器内 AI 功能全部留在原 `PaleSquire71029/zhixingapp`。本仓库只负责通用 AI、Agent 和 AI 语音。

> 仓库：`PaleSquire71029/zhixingaiapp`  
> 当前路线：Android 原生客户端 + 独立图形化 Android 服务端 App；Termux 作为备用启动路径，Windows 7 64 位完整服务端延后。  
> 当前已完成：S-007 / S-008 / S-009 已关闭；S-010 首版只读联网 Agent 的服务端、Android 客户端和服务端 APK 均已构建，自动化测试全部通过。当前唯一待办是 0.3.0 版本的真实联网 Agent 目标设备验收。

## 如何只凭仓库继续开发

新对话 / 新执行者必须从仓库恢复全部上下文，不依赖旧聊天或模型记忆。按顺序阅读：

1. [开发执行协议（强制）](docs/DEVELOPMENT_PROTOCOL.md)
2. [下一步开发交接单（唯一接续点）](docs/NEXT_SESSION_HANDOFF.md)
3. [当前实现状态](docs/IMPLEMENTATION_STATUS.md)
4. [原子步骤路线图](docs/IMPLEMENTATION_ROADMAP.md)
5. [完整开发日志](docs/DEVELOPMENT_LOG.md)
6. [产品范围与需求边界](docs/PRODUCT_SCOPE_AND_REQUIREMENTS.md)
7. [Agent 架构与安全设计](docs/AGENT_ARCHITECTURE_AND_SAFETY.md)
8. [Android Termux 服务端方案](docs/LAN_TEST_SERVER_PLAN.md)
9. [Android 与后端接入契约](docs/MOBILE_BACKEND_INTEGRATION.md)
10. [Termux 服务端快速启动](docs/ANDROID_TERMUX_SERVER_QUICKSTART.md)
11. [语音通话方案](docs/VOICE_CONVERSATION_PLAN.md)
12. [响应式 UI / Pad 设计](docs/RESPONSIVE_UI_DESIGN.md)
13. [旧仓库 AI 接入文档（原文参考）](docs/reference/AI_CALCULATOR_ANDROID_INTEGRATION_PLAN.md)

**每次只执行一个有编号的原子步骤。每一步完成后先追加 `docs/DEVELOPMENT_LOG.md`，再更新实现状态、路线图和交接单。** 不能将代码已提交等同于 CI 通过，也不能将 CI 通过等同于真机通过。

## 当前服务端运行路线

Termux 已证明基础 API 可在目标手机运行，但用户实际体验发现需要保持 Termux 前台。当前新增独立 `server-android/` 图形化服务端 App，使用 Android 前台服务承载同一套 FastAPI / SQLite 代码。设计与验收范围见 [SERVER_ANDROID_APP_DESIGN.md](docs/SERVER_ANDROID_APP_DESIGN.md)。Termux 继续保留作为开发和排障备用路径。

## 产品与技术边界

- Termux 服务端：Python + FastAPI + Uvicorn + SQLite，不依赖 Docker，不需要 Root；Android 上使用 FastAPI 0.115–0.125 + Pydantic 1.10.26 纯 Python 安装，绕过 Rust 原生扩展编译。
- Android 客户端：Kotlin + Jetpack Compose，不使用整页 WebView。
- 当前同机地址：`http://127.0.0.1:8765`；默认仅本机监听。
- S-010 首版联网搜索 / URL 阅读由 DeepSeek 服务端托管；后续自有 Agent Runtime 才运行在图形化服务端 App 的 Python 进程中。模型推理调用 DeepSeek 官方 API。
- DeepSeek API Key 只在服务端保存，绝不进入 APK、Git 或客户端日志。
- Windows 7 64 位完整服务端放到 Android 端闭环后实现，并复用同一服务端核心。
- LAN / HTTP 目前仅为开发测试，不得暴露公网或放真实敏感数据。

## Termux Python 3.13 兼容说明

用户首次实测发现 Pydantic 2 的 Rust `pydantic-core` 无法按默认方式在 Android Termux 编译。仓库已切换到仍支持 Pydantic 1 的 FastAPI 版本范围，固定 Pydantic 1.10.26，并在启动脚本中启用纯 Python 安装。GitHub Actions Python 3.13.18 已使用相同纯 Python 安装路径成功构建 `pydantic-1.10.26-py3-none-any.whl`，12 项 API 测试通过；这仍不替代 Termux 真机验收。

## S-009 已关闭；S-010 当前交付

S-009 普通 AI 聊天已由用户确认可用。此前的 S-009 CI 记录保留在开发日志中，当前最新交付以 S-010 的 0.3.0 构建为准。

### S-010 — 首版只读联网 Agent

- 后端：新增 `POST /api/v1/conversations/{id}/agent/stream`，启用 DeepSeek `deepseek_web_search` / `deepseek_read_url`。
- 客户端：会话输入区新增「Agent」按钮；检索阶段、增量回答、来源和停止操作接入 SSE。
- 安全范围：只读网页搜索 / 阅读；不执行命令、任意代码、文件写入或第三方副作用操作。
- Agent 边界：使用 DeepSeek 托管的对话型 Web Tools，不是完整本地 Agent Runtime；链接读取只检查当前最新用户消息中的最多前 10 个不同 URL。自有工具注册表、审批、AgentRun 持久化 / 恢复、文件与命令工具尚未实现。
- Server Tests：**26 passed, 1 warning**；[Run #50464975836](https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50464975836)。
- Android Client CI：**success**；[Run #50464802069](https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50464802069)，Artifact ID 17300177903。
- Android Server App CI：**success**；[Run #50465966739](https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50465966739)，Artifact ID 17301041185。

### 0.3.0 APK

- 客户端 APK：约 9.7 MB，包名 `us.zhixing.ai.next`。
- 图形服务端 APK：约 46 MB，包名 `us.zhixing.ai.server.next`。
- 0.3.0 与 S-009 的 0.2.0 新版使用相同包名，可覆盖升级；旧版无 .next 的 App 保留作回退。Artifact 保留至 2026-12-26。

**当前唯一接续点：**S-010 目标手机真实联网验收。CI 使用 Mock provider，不表示真实 DeepSeek 联网请求已通过。安装 / 更新、验收标准见 [下一步开发交接单](docs/NEXT_SESSION_HANDOFF.md)。

## 代码目录

- `server/`：Termux 可运行的 FastAPI / SQLite 服务端。
- `android/`：原生 Android 聊天客户端；新版 0.3.0 使用独立包名，与旧版并存。
- `server-android/`：独立图形化 Android 服务端 App（S-008 已完成；0.3.0 使用独立包名并与旧版并存）。
- `.github/workflows/`：服务端测试与 Android CI。
- `docs/`：架构、API、路线图、状态、日志和跨对话交接。

**S-007 / S-008 / S-009 均已关闭。S-010 首版只读联网 Agent 已通过 Server Tests、Android Client 和 Android Server App CI；当前唯一接续点为目标手机真实联网体验验收。**新版聊天客户端与图形服务端使用独立包名，与旧版并存；不要卸载旧版。新版服务端可导入 Termux 导出的 SQLite，但不会自动读取旧图形服务端 APK 的私有目录；旧版两 App 必须保留作为历史入口 / 回退。验收步骤见 `docs/NEXT_SESSION_HANDOFF.md`，设计见 `docs/P2_CHAT_IMPLEMENTATION_DESIGN.md`。详见 [下一步开发交接单](docs/NEXT_SESSION_HANDOFF.md)。


### S-010 — 首版只读联网 Agent

- 后端：新增 `POST /api/v1/conversations/{id}/agent/stream`，使用 DeepSeek Messages API、`deepseek-flash`、`deepseek_web_search` / `deepseek_read_url` 和高等级 safety check。
- 客户端：会话输入区新增“Agent”按钮；检索阶段、增量回答与停止操作接入现有 SSE 流。
- 安全范围：只读网页搜索 / 阅读；没有本地命令执行、任意代码、文件写入或第三方副作用工具；尚未实现本地 Tool Registry / 审批 / AgentRun 事件恢复。
- Server Tests：**26 passed, 1 warning**；[Run #50464975836](https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50464975836)。
- Android Client CI：**success**，版本 0.3.0，Artifact ID 17300177903；[Run #50464802069](https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50464802069)。
- Android Server App CI：包含同一份新服务端代码的构建正在最终核验；请以后续更新的本节记录为准。
- 真实 DeepSeek API 请求与 Agent 真机体验尚未专项验收；CI provider 使用 Mock。

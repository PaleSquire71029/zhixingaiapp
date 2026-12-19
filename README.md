# 知行 AI Android

独立的 Android 原生知行 AI 应用，定位为**带 Agent 执行能力、语音通话体验的通用 AI 助手**。数学学习、学科讲解、拍照搜题、作业辅导、学习版和计算器内 AI 功能全部留在原 `PaleSquire71029/zhixingapp`。本仓库只负责通用 AI、Agent 和 AI 语音。

> 仓库：`PaleSquire71029/zhixingaiapp`  
> 当前路线：Android 原生客户端 + 独立图形化 Android 服务端 App；Termux 作为备用启动路径，Windows 7 64 位完整服务端延后。  
> 当前已完成：Termux 服务端基础 API 与测试、Android 原生客户端配对和会话 / 消息闭环；目标手机已确认配对、会话、消息及 App 重启恢复正常。S-008 图形化服务端已由用户确认可用；当前 S-009 的代码与 CI 已通过，唯一待办为真实 DeepSeek Key 的目标手机验收。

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
- Agent 后续运行在图形化服务端 App 托管的 Python 服务进程；模型推理调用 DeepSeek 官方 API。
- DeepSeek API Key 只在服务端保存，绝不进入 APK、Git 或客户端日志。
- Windows 7 64 位完整服务端放到 Android 端闭环后实现，并复用同一服务端核心。
- LAN / HTTP 目前仅为开发测试，不得暴露公网或放真实敏感数据。

## Termux Python 3.13 兼容说明

用户首次实测发现 Pydantic 2 的 Rust `pydantic-core` 无法按默认方式在 Android Termux 编译。仓库已切换到仍支持 Pydantic 1 的 FastAPI 版本范围，固定 Pydantic 1.10.26，并在启动脚本中启用纯 Python 安装。GitHub Actions Python 3.13.18 已使用相同纯 Python 安装路径成功构建 `pydantic-1.10.26-py3-none-any.whl`，12 项 API 测试通过；这仍不替代 Termux 真机验收。

## 当前已验证结果（S-009）

- Server Tests：**19 passed, 1 warning**；覆盖 DeepSeek SSE、user / assistant 持久化、无 Key、错误脱敏、用户隔离、输入上限、部分回复保留、Key 不进入 SQLite。  
  [CI Run #50460448214](https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50460448214)
- Android Client CI：单元测试与 Debug APK 构建成功，含 SSE 客户端测试；新版 APK 9,675,788 bytes，Artifact ID 17298244738，包名 `us.zhixing.ai.next`。  
  [CI Run #50460853066](https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50460853066)
- Android Server App CI：Python bridge、Gradle 构建和 APK 上传成功；新版 APK 29,866,669 bytes，Artifact ID 17297884467，包名 `us.zhixing.ai.server.next`。  
  [CI Run #50460877658](https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50460877658)
- S-007 核心真机流程已通过；S-008 图形服务端已获用户确认可用。S-009 代码和 CI 已完成，但真实 DeepSeek Key / 流式回复 / 停止生成仍待目标手机验收。

## 代码目录

- `server/`：Termux 可运行的 FastAPI / SQLite 服务端。
- `android/`：原生 Android 聊天客户端；新版 0.2.0 使用独立包名，与旧版并存。
- `server-android/`：独立图形化 Android 服务端 App（S-008 已完成；0.2.0 使用独立包名并与旧版并存）。
- `.github/workflows/`：服务端测试与 Android CI。
- `docs/`：架构、API、路线图、状态、日志和跨对话交接。

**S-007 / S-008 均已关闭。S-009 的代码与三类 CI 已通过，仍待真实 Key 的手机验收。**新版聊天客户端与图形服务端使用独立包名，与旧版并存；不要卸载旧版。新版服务端可导入 Termux 导出的 SQLite，但不会自动读取旧图形服务端 APK 的私有目录；旧版两 App 必须保留作为历史入口 / 回退。验收步骤见 `docs/NEXT_SESSION_HANDOFF.md`，设计见 `docs/P2_CHAT_IMPLEMENTATION_DESIGN.md`。详见 [下一步开发交接单](docs/NEXT_SESSION_HANDOFF.md)。

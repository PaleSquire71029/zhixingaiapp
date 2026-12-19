# 知行 AI Android

独立的 Android 原生通用 AI / Agent / 语音助手。数学学习、学科讲解、拍照搜题、作业辅导、学习版和计算器内 AI 全部留在原仓库 `PaleSquire71029/zhixingapp`。

> 仓库：`PaleSquire71029/zhixingaiapp`  
> 客户端：Kotlin + Jetpack Compose。服务端：独立图形化 Android Server App + Chaquopy + FastAPI + SQLite；Termux 为备用运行方式。DeepSeek 继续负责模型推理，Key 只保存在服务端。  
> 当前 0.3.0 具备普通聊天和 DeepSeek 托管联网 Agent。用户确认联网搜索可用，但搜索 / 抓取仍由 DeepSeek 云端执行；当前规划是将搜索工具移到用户手机服务端，并重做白色主题聊天 UI。

## 当前唯一下一步

**S-011 — 本地搜索引擎 / 白色 Compose Chat UI 兼容性验证。**

详细规划：[本地联网搜索与白色聊天 UI 规划](docs/LOCAL_SEARCH_AND_WHITE_UI_PLAN.md)。接续步骤、验收标准和工程边界：[下一步开发交接单](docs/NEXT_SESSION_HANDOFF.md)。

S-011 先验证：
- RustXNG 能否通过 Android NDK ARM64 构建，并在图形服务端 App 中受控运行；同时审核 AGPL-3.0-or-later 许可义务。
- lovechat 的 `:chatui` 模块能否在当前 Kotlin / Compose / AGP 版本下编译，并适配现有 SSE。
- 真实搜索结果、安全限制、来源、体积和手机动画流畅度是否达标。

**目前只完成了调研与规划，RustXNG 和 lovechat 尚未集成。** 不会因为项目有 Linux / Desktop 版本就宣称它能直接在 Android 上运行。

## 如何只凭仓库继续开发

每次新会话从仓库恢复完整上下文，依次阅读：

1. [README](README.md)
2. [强制开发协议](docs/DEVELOPMENT_PROTOCOL.md)
3. [唯一接续单](docs/NEXT_SESSION_HANDOFF.md)
4. [实现状态](docs/IMPLEMENTATION_STATUS.md)
5. [实施路线图](docs/IMPLEMENTATION_ROADMAP.md)
6. [开发日志](docs/DEVELOPMENT_LOG.md)
7. [本地搜索与白色 UI 规划](docs/LOCAL_SEARCH_AND_WHITE_UI_PLAN.md)
8. [Agent 架构与安全设计](docs/AGENT_ARCHITECTURE_AND_SAFETY.md)
9. [Android / 后端 API 契约](docs/MOBILE_BACKEND_INTEGRATION.md)

**严格执行“一次一个有限交付、每一步记录仓库”的协议。** 不提前创建连续微步骤；代码提交、CI 通过、目标手机验收必须分别记录。

## 当前技术和安全边界

- 当前服务端默认仅绑定 `127.0.0.1:8765`；不默认开放 LAN / 公网。
- DeepSeek Key 不进入客户端 APK、Git、SQLite、日志或 API 响应。
- 当前 0.3.0 Agent 搜索使用 DeepSeek provider-managed Web Tools；它不是手机本地搜索引擎。用户确认这条路径能用，但希望替换为本地搜索工具。
- 计划中的本地搜索引擎程序将运行在 Android 服务端 App 内；它仍需访问公共搜索来源和目标网站，因此不是离线搜索，也不代表无限免费。
- 本地搜索只能被服务端 Agent 通过 loopback 私有接口调用；抓取必须有 SSRF / DNS / redirect / robots / 响应大小和超时保护。
- Windows 7 64 位完整服务端继续延期；当前优先手机端。
- 本地搜索不可用时普通聊天仍要能正常使用，不能悄悄切回 DeepSeek 托管搜索。

## 历史里程碑

- S-007：Android 配对、会话 / 消息闭环与 App 重启恢复通过目标手机核心验收。
- S-008：独立图形化 Android 服务端 App 已由用户确认可用。
- S-009：DeepSeek 普通聊天 SSE、停止生成、历史恢复已由用户确认可用。
- S-010：只读联网 Agent 已实现；Server Tests 26 passed、Android Client CI 和 Android Server App CI 通过。用户确认搜索功能可用，但搜索执行依赖 DeepSeek Web Tools。

S-010 最终构建：
- Server Tests #50465966687：26 passed, 1 warning。
- Android Client #50464802069：success。
- Android Server App #50465966739：success。

## 代码目录

- `server/`：FastAPI / SQLite 核心服务端。
- `android/`：Kotlin + Jetpack Compose 客户端。
- `server-android/`：Chaquopy + Android Foreground Service 图形化服务端 App。
- `docs/`：产品边界、开发协议、API、架构、路线图、日志和跨会话交接。
- `.github/workflows/`：Server Tests、Android Client、Android Server App CI。


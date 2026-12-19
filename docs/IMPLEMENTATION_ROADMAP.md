# 知行 AI：Android 优先实施路线图

> 日期：2026-12-19；只维护有限里程碑和当前唯一接续点，避免路线图扩展成无穷编号清单。

## 产品里程碑

| 里程碑 | 验收终点 | 状态 |
|---|---|---|
| P0：项目基础 | 产品边界、Android / 服务端架构、开发协议、CI 建立 | 完成 |
| P1：本地消息存储闭环 | 当前设备身份下能创建会话、写入 / 读取消息，App 重启恢复 | 完成（代码、CI、目标手机核心流程通过） |
| P2：普通 AI 聊天 | DeepSeek 对话、流式显示、停止生成、历史恢复 | **S-009 已完成；用户确认可用** |
| P3：Agent 能力 | 受控工具调用、事件展示、取消、审批和恢复 | **S-010 首版只读联网模式代码 / CI 完成；目标设备验收待完成；自有 Agent Runtime 尚未开始** |
| P4：语音与 Pad | ASR / TTS 语音交互和 Pad 自适应布局 | 未开始 |
| P5：稳定性与 Windows | Termux / Android 服务稳定性、Windows 7 64 位服务端 | Windows 延后 |

## 已完成原子步骤

| 编号 | 结果 | 验证 |
|---|---|---|
| S-001 | 确立 Android 优先路线、服务端由手机宿主、Windows 延后 | 文档核对 |
| S-002 | 建立 FastAPI、SQLite、健康检查、配对与会话 API | Server Tests |
| S-003 | 配对码限制、设备令牌摘要、持久化与用户隔离 | 自动化测试 |
| S-004 | Compose 客户端、连接 / 配对 UI、Keystore 令牌加密 | Android CI |
| S-005 | 修复 Maven 依赖限流并上传 Debug APK | Android CI |
| S-006 | 受保护的用户消息写入 API、32 KiB 限制与用户隔离 | Server Tests |
| S-007 | Android 会话 / 消息闭环、Termux Python 3.13 纯 Python 依赖兼容 | Android / Server CI；目标手机核心流程和 App 重启恢复通过 |
| S-008 | 独立图形化 Android 服务端 App、Chaquopy / Foreground Service、SQLite 导入 | Server App CI；用户确认可用 |
| S-009 | DeepSeek 普通聊天 SSE、Keystore Key、停止 / 历史恢复 | Server / Client / Server App CI；用户确认可用 |
| S-010 | 首版只读联网 Agent：DeepSeek 搜索 / 链接读取、客户端状态 / 来源 / 停止 | **Server Tests 26 passed；Client CI success；Server App CI success；目标设备验收待完成** |

## S-010 交付细节

- 新接口：`POST /api/v1/conversations/{id}/agent/stream`。
- DeepSeek Messages API，模型 `deepseek-flash`，启用 `deepseek_web_search` 与 `deepseek_read_url`，thinking disabled，`safety_check.level=high`。
- SSE 事件：`user_message`、`stage`、`delta`、`citation`、`completed`、`error`。
- 客户端聊天输入区新增「Agent」按钮；使用既有停止按钮和 SQLite 历史。
- 不执行 Shell、代码、文件写入或第三方副作用。
- **能力边界：**使用 DeepSeek 托管的对话型搜索 / URL 阅读工具，不是本地自有 Agent Runtime。DeepSeek 官方说明这些托管工具面向 Chatbot；通用自有 Agent 应改用独立 Search / Fetch API。最新用户消息中的前 10 个不同 URL 才会参与链接阅读。完整架构见 `docs/AGENT_ARCHITECTURE_AND_SAFETY.md`。

## S-010 CI 与 APK

- Server Tests：26 passed, 1 warning；[Run #50464975836](https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50464975836)。
- Android Client：success；[Run #50464802069](https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50464802069)，Artifact ID `17300177903`。
- Android Server App：success；[Run #50464975782](https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50464975782)，Artifact ID `17299913832`。
- 两个 APK 都是 0.3.0，包名保持 `us.zhixing.ai.next` / `us.zhixing.ai.server.next`，可升级 S-009 的 0.2.0 新版包。

## 当前唯一接续点

**S-010 目标设备验收。** 更新新版图形服务端和客户端 0.3.0，测试联网搜索、来源链接、最新用户消息里的 URL 阅读、停止后部分内容持久化，以及普通聊天回归。CI 的 provider 使用 Mock；真实 DeepSeek 联网请求仍需用户设备验收。

验收通过后关闭 S-010，再根据用户目标开始设计完整自有 Agent Runtime。当前不创建 S-011 或预列其他微步骤。

## 平台与产品约束

- 独立图形化 Android 服务端 App 为首选宿主；Termux 备用；默认服务仅绑定 `127.0.0.1:8765`。
- Android 客户端使用 Kotlin + Jetpack Compose，不采用整页 WebView。
- DeepSeek Key 只在服务端；不进入客户端 APK、Git、SQLite、日志或 API 响应。
- Windows 7 64 位完整服务端部署在 Android 闭环后实现。
- 数学学习、学科讲解、拍照搜题、作业辅导、学习版和计算器 AI 全部留在原 `zhixingapp`。
- 严格遵循 `docs/DEVELOPMENT_PROTOCOL.md`。新对话通过 README、开发协议、交接单、状态、路线图和日志恢复上下文，不依赖聊天记忆。

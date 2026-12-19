# 知行 AI：Android 优先实施路线图

> 日期：2026-12-19；只维护有限里程碑和当前唯一接续点，避免路线图扩展成无穷编号清单。

## 产品里程碑

| 里程碑 | 验收终点 | 状态 |
|---|---|---|
| P0：项目基础 | 产品边界、Android / 服务端架构、开发协议、CI 建立 | 完成 |
| P1：本地消息存储闭环 | 当前设备身份下能创建会话、写入 / 读取消息，App 重启恢复 | 完成（代码、CI、目标手机核心流程通过） |
| P2：普通 AI 聊天 | DeepSeek 对话、流式显示、停止生成、历史恢复 | **S-009 已完成；用户确认可用** |
| P3：Agent 能力 | 本地搜索 / 抓取、工具调用、事件展示、取消和权限边界 | **S-010 托管联网模式可用；目标方向改为手机本地执行。当前 S-011 只做候选项目兼容性验证** |
| P4：白色 UI / 语音与 Pad | 白色主题聊天体验、ASR / TTS、Pad 自适应布局 | UI 规划已完成；实现尚未开始 |
| P5：稳定性与 Windows | Android 服务稳定性、Windows 7 64 位服务端 | Windows 延后 |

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
| S-010 | 首版 provider-managed 只读联网 Agent：DeepSeek 搜索 / 链接读取、客户端状态 / 来源 / 停止 | Server Tests 26 passed；Client CI success；Server App CI success；用户确认搜索可用，但搜索执行仍在 DeepSeek 服务端 |

## S-010 当前能力与限制

- 接口：`POST /api/v1/conversations/{id}/agent/stream`。
- 使用 DeepSeek Messages API 的 `deepseek_web_search` / `deepseek_read_url`。
- 用户确认联网搜索可以使用，但该方式仍依赖 DeepSeek 托管 Web Tools；手机服务端没有实际执行搜索 / 抓取。
- 它先保留作为 0.3.0 可用路径和回退；不再把它当作最终本地搜索架构。
- 不提供 Shell、任意代码、文件写入或第三方副作用操作。

历史验证：
- Server Tests #50465966687：26 passed, 1 warning。
- Android Client #50464802069：success，Artifact ID `17300177903`。
- Android Server App #50465966739：success，Artifact ID `17301041185`。

## 当前唯一接续点：S-011 — 本地搜索 / Chat UI 兼容性门槛

完整方案见 [LOCAL_SEARCH_AND_WHITE_UI_PLAN.md](LOCAL_SEARCH_AND_WHITE_UI_PLAN.md)。

### 本地联网搜索

优先验证 [RustXNG](https://github.com/RustXNG/RustXNG)：

- 手机服务端本地运行，提供 loopback JSON API；模型通过 DeepSeek function tool calls 调用本地 `web_search` / `web_fetch`。
- Standard profile 有无需单独 API Key 的公共 API / RSS / JSON 搜索来源；不等于离线搜索或无限免费。
- 当前没有 Android 预编译包；必须验证 Android NDK ARM64 交叉构建和运行方式。
- RustXNG 为 AGPL-3.0-or-later；许可证 / NOTICE / 源码义务是采用门槛。
- Websift 为 MIT 备选参考，但 `ddgs` / `primp` / `lxml` 依赖的 Android 兼容性未验证。

### 白色聊天 UI

优先验证 [chinalwb/lovechat](https://github.com/chinalwb/lovechat) 的 `:chatui` 模块：

- MIT 许可；复用聊天布局、流式文字、渐进动画、键盘 spring 和可替换 composer / top bar slot。
- 只引入 UI 库模块，不复制 Demo App。
- 保持当前 Kotlin 2.0.21 / AGP 8.7.3 / Compose BOM 2024.12.01 / JDK 17；先验证当前工具链可编译，不为单一库无依据升级。
- 白色设计基线：白色主背景、浅灰辅助表面、深色正文、少量蓝色交互强调；轻量淡入 / spring 动效，优先真实机流畅度。
- Markdown / LaTeX 渲染器单独评估；目前不为 LaTeX 依赖强行升级 Kotlin / Compose。

### S-011 完成定义

- RustXNG Android ARM64 可运行性和至少一轮真实公开搜索已验证，或明确记录阻断点。
- 搜索安全验证覆盖 robots、SSRF / DNS、redirect、响应大小和超时。
- lovechat `:chatui` 当前工具链编译 / SSE 适配得到明确结果。
- 许可证、上游归属、native / APK 体积、启动与内存增量得到记录。
- 最终给出采用 / 不采用 / 有条件采用的决策；S-011 不代表完整搜索 Agent 或 UI 重构已经交付。

## 后续方向（暂不编号）

只有 S-011 有明确验证结论后，再决定本地搜索引擎和聊天 UI 的实际集成步骤。未来功能不提前拆成编号清单；一次只做一个有限、可独立验收的交付。

## 平台与产品约束

- 独立图形化 Android 服务端 App 为首选宿主；Termux 备用；默认服务仅绑定 `127.0.0.1:8765`。
- Android 客户端使用 Kotlin + Jetpack Compose，不采用整页 WebView。
- DeepSeek Key 只在服务端；不进入客户端 APK、Git、SQLite、日志或 API 响应。
- 本地搜索组件只允许 loopback 服务端调用；不得默认开放公网或 LAN。
- Windows 7 64 位完整服务端部署在 Android 闭环后实现。
- 数学学习、学科讲解、拍照搜题、作业辅导、学习版和计算器 AI 全部留在原 `zhixingapp`。
- 严格遵循 `docs/DEVELOPMENT_PROTOCOL.md`。新对话通过 README、开发协议、交接单、状态、路线图和日志恢复上下文，不依赖聊天记忆。

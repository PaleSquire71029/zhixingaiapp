# 知行 AI：Android 优先实施路线图

## 产品里程碑

| 里程碑 | 验收终点 | 状态 |
|---|---|---|
| P0：项目基础 | 产品边界、Android / 服务端架构、开发协议、CI 建立 | 完成 |
| P1：本地消息存储闭环 | 设备配对、会话、消息写入 / 读取、重启恢复 | 完成；目标手机核心流程通过 |
| P2：普通 AI 聊天 | DeepSeek 对话、流式显示、停止生成、历史恢复 | S-009 完成；用户确认可用 |
| P3：本地 Agent 工具体系 | 服务端 Tool Registry、搜索 / 读取、基础工具、文件 / 数据处理、权限 / 审计 | S-010 云端托管搜索可用；本地工具体系尚未完成 |
| P4：AI 体验与服务端管理台 | DSH 风格聊天 UI、管理控制台、语音、Pad 自适应 | 设计正在修订；尚未实现 |
| P5：稳定性与 Windows | Android 服务稳定性、Windows 7 64 位服务端 | Windows 延后 |

## 已完成原子步骤

| 编号 | 结果 | 验证 |
|---|---|---|
| S-001 | 确立 Android 优先路线、手机服务端宿主、Windows 延后 | 文档核对 |
| S-002 | 建立 FastAPI、SQLite、健康检查、配对与会话 API | Server Tests |
| S-003 | 配对码限制、设备令牌摘要、持久化与用户隔离 | 自动化测试 |
| S-004 | Kotlin + Compose Android 客户端配对骨架 | Android CI |
| S-005 | 修复 Maven 依赖限流并上传 Debug APK | Android CI |
| S-006 | 受保护消息写入 API、32 KiB 限制与用户隔离 | Server Tests |
| S-007 | Android 会话 / 消息闭环、Termux Python 3.13 依赖兼容 | Android / Server CI；目标手机核心流程通过 |
| S-008 | 独立图形化 Android 服务端 App、Chaquopy / Foreground Service、SQLite 导入 | Server App CI；用户确认可用 |
| S-009 | DeepSeek 普通聊天 SSE、Keystore Key、停止 / 历史恢复 | Server / Client / Server App CI；用户确认可用 |
| S-010 | 首版 provider-managed 只读联网 Agent：DeepSeek 搜索 / 网页读取、来源、停止和历史 | Server Tests 26 passed；Client / Server App CI success；用户确认搜索可用 |

## S-010 当前能力边界

- 接口：POST /api/v1/conversations/{id}/agent/stream。
- 使用 DeepSeek Messages API 的 provider-managed deepseek_web_search / deepseek_read_url。
- 搜索与网页读取发生在 DeepSeek 服务端，不能称为手机本地搜索。
- S-010 保留为当前已验证可用路径 / 兼容回退；新本地搜索通过真实设备验证前不移除。
- 当前没有本项目自有的通用 Tool Registry、可持久化 AgentRun / AgentStep、逐项审批和工具审计。
- 不提供 Shell、任意代码执行或未经确认的外部副作用操作。

历史验证：
- Server Tests #50465966687：26 passed。
- Android Client #50464802069：success。
- Android Server App #50465966739：success。

## 当前唯一接续点：S-011 — 本地工具与 DSH 风格 UI 验证

### 本地搜索与工具注册表

- RustXNG 是优先验证的本地元搜索候选，但 Android ARM64 交叉构建、应用内运行和 AGPL-3.0-or-later 许可证仍是硬门槛。
- 本地搜索服务只接受 loopback 请求；网页抓取需要 SSRF / DNS rebinding / redirect / robots / 响应上限 / 超时保护。
- 建立服务端统一 Tool Registry。首批除了 web_search / web_fetch，还包括基础计算、日期时间、单位换算、用户主动选择的文件读取、CSV / JSON / 表格分析。
- 本地笔记和提醒属于后续工具能力，不得把尚未实现的功能写成可用。
- 权限按 R0-R4 分类；文件只能读取用户当前主动选择的 URI；写入 / 外部动作需要明确审批。

### DSH 风格聊天 UI

- 参考第三方开源 DSH sidebar chat 的交互，不采用通用 IM 气泡布局。
- 助手正文直接显示在白色阅读区；用户消息浅蓝靠右；思考行可折叠；工具执行以活动步骤呈现；底部输入卡整合模型、思考、联网和工具开关。
- DSH 插件依赖 DSH 的 Node / Cordis 运行时与内部 UI primitives，不能直接导入 Android。Android 侧使用 Jetpack Compose 原生实现，不再将 lovechat 设为主 UI 候选。
- Markdown / LaTeX 渲染器单独评估，不为单一组件无依据升级全工程构建链。

### Android 服务端管理台

- 参考旧版 calculator 仓库 ai-admin.html 的总览、模型/API、提示词、调用记录、图表、安全备份结构。
- 新增“工具”管理页面，展示各工具启用状态、权限、健康状态、调用限制和最近执行记录。
- 手机端采用清晰的主导航 + 管理子页；桌面宽度下可使用导航侧栏。
- 仅展示服务端真实支持的数据；当前尚无的用量、延迟、工具统计必须等后端埋点和 API 完成后才展示。

### S-011 完成定义

- RustXNG Android ARM64 兼容性和至少一轮真实公开搜索有明确结论；许可证风险有审查记录。
- 工具注册表 schema、权限层级、调用预算和首批工具范围完整。
- DSH 风格聊天 UI 组件 / 动效 / 交互规范冻结，明确 Compose 原生实现路线。
- 服务端管理台页面结构与字段映射确定，保留既有启动 / 停止 / Key / WakeLock / 数据库导入行为。
- 文档、状态、路线图和交接单只指向一个当前步骤。

## 后续方向（暂不编号）

S-011 关闭后，根据兼容性结果分阶段实施本地工具基础、搜索引擎、客户端 DSH UI 和服务端管理台。语音 ASR / TTS、Pad 双栏 / 三栏、提醒和更高级数据分析根据真实使用需求确定。不得提前制造 S-012、S-013 等微步骤。

## 平台与产品约束

- Android 图形化服务端 App 为首选宿主；Termux 为备用；默认只绑定 127.0.0.1:8765。
- Android 客户端保持 Kotlin + Jetpack Compose，不以整页 WebView 替换原生界面。
- DeepSeek Key 只保存在服务端 Keystore / 内存，不进入 APK、Git、SQLite、日志或 API 响应。
- 本地工具由服务端白名单执行；模型提出调用不代表授权。
- 用户主动选择文件才允许读取；首版不扫描全盘。
- 不提供任意 Shell / 任意 Python 执行；外部副作用工具默认关闭。
- Windows 7 64 位完整服务端待 Android 闭环后再规划。
- 数学学习、学科辅导、拍照搜题、作业辅导和计算器 AI 全部留在原 zhixingapp 仓库。
- 严格遵循 docs/DEVELOPMENT_PROTOCOL.md：一次一个有限交付，代码、CI、真机验收分别记录。
# 下一步开发交接单

> 本文件只指定一个当前接续点。S-007、S-008、S-009 已关闭；S-010 首版云端托管搜索可用，但不满足本地工具执行目标。当前唯一下一步为 S-011。不要提前创建 S-012、S-013 等编号。

## 当前快照

- 仓库：PaleSquire71029/zhixingaiapp，主分支 main；开始工作前必须重新获取最新 HEAD。
- 产品：独立通用 AI / Agent / AI 语音 Android 应用。
- 客户端：Kotlin + Jetpack Compose。
- 首选宿主：图形化 Android Server App（Chaquopy / FastAPI / SQLite）；Termux 为备用。
- DeepSeek 负责模型推理；本地工具由手机服务端注册、授权和执行。
- Windows 7 64 位完整服务端延后。
- 数学、学科、拍照搜题、作业辅导、学习版和计算器 AI 全部留在 PaleSquire71029/zhixingapp。

## 已关闭阶段

- S-007：Android 会话 / 消息闭环通过目标手机核心验收，重启后配对和历史恢复正常。
- S-008：独立图形化 Android 服务端 App 已由用户确认可用。
- S-009：普通 DeepSeek 聊天已由用户确认可用。
- S-010：只读联网 Agent、SSE、来源、停止和历史存储已实现并通过三类 CI；用户确认搜索可用。但它仍使用 DeepSeek provider-managed web_search / read_url，搜索和抓取由 DeepSeek 云端执行。

## 当前唯一接续点：S-011 — 本地工具与 DSH 风格 UI 验证

### 目标

把产品方案从“一个本地搜索工具 + 通用聊天 UI”修订为完整的本地 Agent 工具体系，并统一规划 Android 聊天页与服务端管理台。先锁定技术和交互边界，再分阶段实现；不把规划写成已交付功能。

### 聊天 UI 参考决定

参考第三方开源项目 [Gnatnaituy/dsh-sidebar-chat](https://github.com/Gnatnaituy/dsh-sidebar-chat) 的 DSH / DeepSeek 风格交互：

- 用户消息靠右，浅蓝气泡；助手答案直接铺在白色阅读区，不套普通 IM 气泡。
- 思考过程折叠；工具调用显示为可展开的活动步骤；回答末尾可展示输入 / 输出 Token、耗时和复制动作。
- 顶栏含会话切换 / 新建；底部输入卡片集成附件、深度思考、联网搜索、工具入口、模型选择、发送 / 停止。
- 需要搜索 / 计算 / 文件处理时，在回答中呈现真实的工具执行活动与结果来源。
- 该插件 MIT，但依赖 DSH 自身的内部组件与宿主运行时，不能直接作为 Android Compose 依赖；采用其交互模式，Android 侧使用原生 Compose 实现。不再把 lovechat 作为首选聊天 UI。

### 服务端管理台参考决定

旧版知行 AI 管理页为 calculator 仓库的 ai-admin.html。它的有效信息架构包括总览、模型/API、提示词管理、调用记录、图表统计、安全与备份。新 Android 服务端控制台在此基础上新增工具管理，并按手机宽度重新组织导航，不照搬网页尺寸。

### 本地工具范围

首批工具规划不止搜索，详见 docs/LOCAL_AGENT_TOOLS_PLAN.md：

- 网页：本地 web_search、受控 web_fetch。
- 确定性实用工具：基础计算、日期 / 时间和日期运算、单位换算。
- 用户主动选择的文件：文本 / Markdown / PDF / DOCX / XLSX / CSV 读取。
- 数据处理：CSV / JSON / 表格筛选、汇总和结构化分析。
- 后续：用户可管理的本地笔记、天气 / 汇率等外部数据适配器、提醒。

不允许首版加入任意 Shell、任意 Python 执行、全盘扫描、自动发送外部信息、购买、发布或删除第三方数据。

### S-011 工作范围

1. **本地搜索兼容性：**验证 RustXNG 上游版本、Android NDK ARM64 构建 / 运行、loopback API 真实搜索和抓取；明确 AGPL-3.0-or-later 的分发 / 源码义务。不能通过只测 health endpoint 判定通过。
2. **工具注册表设计：**锁定工具 schema、R0-R4 权限、参数校验、超时 / 响应大小 / 调用次数预算、审计与取消语义。确定性基础工具优先用纯 Python / Kotlin 实现，避免不必要的 native 依赖。
3. **DSH 聊天 UI 方案：**形成 Android 原生 Compose 页面规范；确认 Markdown / LaTeX 渲染方案与当前构建工具链的兼容性。不要为了引入一个 UI 库贸然升级 Kotlin / Compose / AGP。
4. **服务端管理台方案：**按旧版 ai-admin.html 信息架构，明确总览、模型/API、工具、提示词 / Agent、调用记录、安全 / 备份页面的字段和当前 / 未来实现边界。
5. 更新文档和验收清单；S-011 只做兼容性验证与设计冻结，不代表本地搜索、工具体系或两套 UI 已完成。

### S-011 验收标准

- RustXNG Android ARM64 采用 / 不采用 / 有条件采用有明确结论，并有实际构建和真实查询证据。
- 本地 Agent Tool Registry 与首批工具清单、权限和调用协议清晰可实施。
- DSH 风格聊天交互和 Compose 实现策略清晰；不将 DSH 专用插件误报为 Android 可直接复用库。
- 服务端管理台与旧版知行 AI 后端界面的对应关系、页面结构和数据来源明确。
- 文档只保留一个当前接续点；现有 S-010 普通聊天 / 托管搜索回退不被破坏。

## 后续架构约束

目标链路：

Android Client → FastAPI Agent SSE → 服务端 Tool Registry → 本地工具 handler → 工具结果回传 DeepSeek Chat Completions → 最终回答。

DeepSeek 仍提供模型推理；搜索、网页读取、计算、文件解析和表格处理等工具在手机服务端执行。工具结果属于不可信数据，不得覆盖系统指令或扩大权限。

本地搜索仍需访问公网搜索源和网页。“本地”描述执行宿主，不代表离线或无限免费。S-010 provider-managed 搜索在本地路径验证前保留为既有可用路径，但切换时必须明确由用户选择 / 明确状态，不能静默降级。

## 每次接续的固定流程

1. 重新获取 main 最新 HEAD。
2. 阅读 README.md、docs/DEVELOPMENT_PROTOCOL.md、本文件、docs/IMPLEMENTATION_STATUS.md、docs/IMPLEMENTATION_ROADMAP.md、docs/DEVELOPMENT_LOG.md。
3. 阅读 docs/LOCAL_SEARCH_AND_WHITE_UI_PLAN.md、docs/LOCAL_AGENT_TOOLS_PLAN.md、docs/SERVER_ANDROID_APP_DESIGN.md 和 docs/AGENT_ARCHITECTURE_AND_SAFETY.md。
4. 只执行上面 S-011 的一个有限交付。完成后追加开发日志，更新状态 / 路线图 / 交接单，再决定下一步。不预先创建后续编号。
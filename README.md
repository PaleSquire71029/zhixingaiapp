# 知行 AI Android

独立的 Android 原生知行 AI 应用，产品定位为**带 Agent 执行能力的通用 AI 助手**：理解目标、拆解任务、调用受控工具、展示执行过程，并在必要时请求用户确认。

> 规划建立日期：2026-12-19  
> 仓库：PaleSquire71029/zhixingaiapp  
> 当前阶段：A0 产品规划已建立；Android 客户端与 Agent 后端尚未实现。  
> 平台：Android 原生，Kotlin + Jetpack Compose；不使用整页 WebView 套壳。

## 产品边界

**数学学习、学科讲解、拍照搜题、作业辅导、学习版、计算器内 AI 分析等学习功能全部留在 PaleSquire71029/zhixingapp。** 本仓库只负责独立知行 AI 的通用对话与 Agent 能力，不重复建设计算器和学习工具。

两个 App 可以复用经过审计的账号、Worker、模型网关和基础云服务，但产品身份、会话数据、功能入口和发布节奏必须隔离。

## Agent 首版方向

- 多轮对话、流式回答、会话管理。
- 自然语言目标理解、计划和多步骤执行。
- 首批只读工具优先评估网页搜索、网页读取和用户主动上传文件解析。
- 展示 Agent 计划、执行步骤、工具状态、结果摘要和来源。
- 允许用户停止运行；外部写入、发送、发布、购买、删除等动作必须先经用户逐次确认。
- 首版不开放任意 Shell、任意文件系统访问或未经确认的外部写操作。

## 文档入口

1. [产品范围与需求边界](docs/PRODUCT_SCOPE_AND_REQUIREMENTS.md)
2. [Agent 架构与安全设计](docs/AGENT_ARCHITECTURE_AND_SAFETY.md)
3. [Android 与后端接入契约](docs/MOBILE_BACKEND_INTEGRATION.md)
4. [分阶段实施路线图](docs/IMPLEMENTATION_ROADMAP.md)
5. [旧仓库 AI 接入文档（原文参考）](docs/reference/AI_CALCULATOR_ANDROID_INTEGRATION_PLAN.md)
6. [参考文档说明](docs/reference/README.md)

## 已核对的旧系统信息

- 旧 Android 项目：PaleSquire71029/zhixingapp。
- 旧 AI 接入规划：docs/AI_CALCULATOR_ANDROID_INTEGRATION_PLAN.md，已复制到本仓库参考目录，原文保留。
- 旧 Worker 源码位于 PaleSquire71029/calculator 的 ai-proxy 目录；聊天路由为 /api/chat，网页 Origin 白名单不等于原生 App 身份认证。
- 旧云聊天存储按 zhixing-ai 与 learning 两个产品 ID 隔离。新 App 暂定使用 zhixing-ai；学习功能继续留在 learning / 原知行 App。
- 这些是仓库源码层面的核对结果，不代表生产 Worker、DNS、Secrets、数据库或所有路由已经通过线上验收。

## 开发原则

1. 先完成产品与服务端边界，再开发 Android UI；不在客户端硬编码上游 API Key。
2. Agent 编排和工具执行由服务端负责；Android 负责交互、授权、展示和取消。
3. 工具采用白名单、严格参数 Schema、权限范围和资源预算；工具返回内容一律视为不可信数据。
4. 普通聊天不能因 Agent 功能不可用而失效。
5. 按可测试的小阶段交付，不把 Agent、安全、账号、附件和 UI 混成一个大任务。
6. 明确区分“规划中”“已实现”“已部署”“已验收”。

## 当前状态

| 模块 | 状态 |
|---|---|
| 仓库与产品边界 | 已建立 |
| Agent 产品规划 | 已建立 |
| Android 原生工程 | 未开始 |
| 移动端身份认证 / 请求签名 | 待设计与实现 |
| Agent 编排与工具注册 | 未实现 |
| 普通聊天 Android 客户端 | 未实现 |
| Agent 运行界面 | 未实现 |
| 账号与云历史兼容性 | 待核对 |
| Release / 签名发布 | 未开始 |

下一步从 A0 接口与部署审计开始；完成审计后再进入 A1。

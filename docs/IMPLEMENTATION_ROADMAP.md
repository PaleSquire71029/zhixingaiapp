# 知行 AI：Android 优先实施路线图

> 日期：2026-12-19；开发策略：先让 Android 手机同时承载 Termux 服务端和原生客户端，再扩展 Pad，最后补完整 Windows 服务端。

## 总体顺序

| 阶段 | 目标 | 状态 |
|---|---|---|
| A0 | 产品边界、Agent 安全、DeepSeek / 语音 / UI 规划 | 规划完成 |
| A1 | Termux 服务端最小骨架：FastAPI、配对、SQLite、会话 API | 代码已写入，待 Termux 验收 |
| A2 | Android 原生客户端骨架：Compose、服务地址、健康检查、设备配对 | 代码已写入，待 CI / 真机验收 |
| A3 | Android ↔ Termux 端到端配对与历史接口验收 | 未开始 |
| A4 | DeepSeek 普通聊天：服务端密钥、模型适配、SSE、停止 / 重试 | 未开始 |
| A5 | 消息持久化、会话管理和 Worker 兼容层 | 未开始 |
| A6 | 本地 Agent Runtime、工具白名单、事件流、取消和预算 | 未开始 |
| A7 | 首批只读工具与安全验证 | 未开始 |
| A8 | DeepSeek ASR / TTS 语音通话 | 未开始 |
| A9 | 手机完整聊天 / Agent UI | 未开始 |
| A10 | Pad 双栏 / 三栏、窗口适配、体验优化 | 未开始 |
| W1 | 完整 Windows 服务端启动器、配置和部署 | 延后，Android 闭环之后 |
| W2 | Windows / Termux 共用契约测试与跨平台验证 | 延后 |

## A1：Termux 服务端基础

当前代码交付：
- FastAPI / Uvicorn 应用入口。
- SQLite：测试用户、配对设备、会话和消息表。
- 5 分钟有效、单次使用的配对码。
- 服务端生成设备令牌，只保存 SHA-256 摘要。
- 健康检查、服务信息、配对、会话列表 / 创建 / 消息读取 / 删除接口。
- Termux 启动脚本与 pytest API 测试。
- 默认绑定 127.0.0.1:8765，先只允许同一台手机本机访问。

验收待办：
- [ ] 在目标 Android 手机安装 Termux。
- [ ] 安装 Python、Git 并拉取仓库。
- [ ] 启动脚本能自动创建虚拟环境并安装依赖。
- [ ] 健康检查返回 ok，SQLite 数据库成功创建。
- [ ] 一次性配对码正确显示、过期 / 重复使用均被拒绝。
- [ ] 配对成功后令牌有效，未配对请求返回 401。
- [ ] 服务重启后会话元数据仍保留。

## A2：Android 原生客户端基础

当前代码交付：
- Kotlin + Jetpack Compose 工程。
- 服务地址和设备名称输入。
- 健康检查按钮和一次性配对入口。
- 令牌使用 Android Keystore AES-GCM 加密后保存。
- Android CI 工作流负责构建 Debug APK。

验收待办：
- [ ] GitHub Actions 的 Android Debug 构建通过。
- [ ] 安装 APK 后能连接同机 Termux 的 127.0.0.1:8765。
- [ ] 健康检查、错误提示和配对码提交工作正常。
- [ ] 令牌可安全保存并在应用重启后解密读取。
- [ ] Pad / 横屏基础布局无溢出。

## A3：端到端配对与历史接口

- App 首次启动提供服务端地址配置和配对流程。
- 完成设备状态、令牌无效 / 撤销、服务离线的反馈。
- App 调用会话列表、创建、读取和删除接口。
- 服务重启后数据保留；不同配对用户的数据互不可见。
- 测试环境数据与生产 Worker / Supabase 完全隔离。

## A4：DeepSeek 普通聊天

- DEEPSEEK_API_KEY 仅由 Termux 服务端读取。
- 实现 DeepSeek Model Adapter、超时、错误映射、请求 ID。
- 实现文本流式 SSE、取消和重连。
- 暂不接 Agent，先把普通聊天打通。

## A5：消息与 Worker 兼容

- 实现消息写入、分页、编辑 / 删除策略和会话标题更新。
- 业务逻辑通过 Repository / Provider 接口访问存储和模型。
- 不在 Android 客户端写死 Termux 专属行为，为后续 Windows 服务端复用同一 API 契约。

## A6–A7：Agent 与只读工具

- 先实现受控 Tool Calling 循环，再比较是否引入 smolagents ToolCallingAgent。
- Agent 运行在 Termux 服务端进程中，模型请求走 DeepSeek 官方 API。
- 工具必须白名单、参数 Schema 校验、超时、预算、审计、取消。
- 首批只做只读工具；不执行任意 Shell，不启用无隔离 CodeAgent。

## A8：AI 语音通话

录音 → DeepSeek ASR → 普通聊天 / Agent → DeepSeek TTS → App 播放。首版轮次式，可停止录音、取消请求和打断播放；后续再优化连续轮次、蓝牙和音频焦点。

## A9–A10：客户端 UI 与 Pad

保留既有深蓝夜景 / 山脉氛围与悬浮玻璃输入框设计方向。手机以单列聊天为主；Pad 依据可用窗口宽度切换双栏 / 三栏，支持旋转、分屏、自由窗口和外接键盘。

## W1–W2：Windows 服务端（延后）

Android 端闭环通过验收后，再补 Windows 服务端安装包 / 启动脚本、配置管理、数据目录、日志、自动启动和防火墙说明。服务端核心仍使用可移植 Python / FastAPI / SQLite，避免复制第二套业务逻辑。用户当前 Windows 7 64 位仅作为后续兼容目标，不作为当前开发环境。

## 执行纪律

- 每次开始前检查 main 最新提交和对应文档。
- 一次只完成一个能独立检查的小阶段。
- 先做接口和自动化测试，再做 UI 接入；不以“代码已提交”冒充真机验收。
- Android 构建交给 GitHub Actions；无需用户在 Windows 7 安装 Android Studio。
- 每一阶段更新 README、路线图和 API 契约。
- 学习功能全部留在原 zhixingapp。

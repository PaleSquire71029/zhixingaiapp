# 知行 AI Android：分阶段实施路线图

> 日期：2026-12-19；以最小闭环、分阶段验收为原则。

| 阶段 | 目标 | 交付 | 状态 |
|---|---|---|---|
| A0 | 产品 / 技术方案定稿 | 边界、LAN 架构、DeepSeek / Agent / 语音 / Pad 方案 | 规划已完成，验证待做 |
| A1 | LAN 服务最小骨架 | FastAPI、配对、SQLite、健康检查、Docker Compose | 未开始 |
| A2 | DeepSeek 文本链路 | 服务端密钥、聊天代理、SSE、错误映射 | 未开始 |
| A3 | 历史与 Worker 兼容层 | 会话 / 消息 CRUD、测试账号、删除与隔离 | 未开始 |
| A4 | Android 基础工程 | Compose、手机 / Pad 自适应导航、聊天 UI | 未开始 |
| A5 | 普通聊天闭环 | 配对、SSE、历史、停止 / 重试 | 未开始 |
| A6 | Agent Runtime | smolagents PoC、Tool Registry、run 状态机、取消与预算 | 未开始 |
| A7 | 首批工具 | 搜索、网页读取、用户附件读取、安全测试 | 未开始 |
| A8 | DeepSeek 语音通话 | ASR、模型回复、流式 TTS、播放打断 | 未开始 |
| A9 | Agent 原生交互 | 计划时间线、工具详情、审批、恢复 | 未开始 |
| A10 | Pad / 体验完善 | 三栏布局、窗口适配、动效、无障碍、弱网优化 | 未开始 |
| A11 | 稳定性与发布 | 安全回归、性能、签名、Release、文档 | 未开始 |

## A0：方案定稿

- [x] 独立通用 Agent 产品定位。
- [x] 学习功能全部留在 zhixingapp。
- [x] 明确 Agent 在 LAN 服务端运行，DeepSeek 模型走官方云 API。
- [x] 规划本地 Worker / 云历史模拟服务。
- [x] 初步选型 smolagents ToolCallingAgent，禁用无沙箱任意代码执行。
- [x] 规划 DeepSeek 官方 ASR / TTS 轮次式语音通话。
- [x] 规划手机、Pad 和大屏自适应 UI。
- [ ] 在目标主机完成 smolagents + DeepSeek Tool Calling 最小 PoC。
- [ ] 核对 DeepSeek 账号 API 权限、额度和可用模型。
- [ ] 确定 LAN 主机系统、Docker 支持和证书 / 配对方式。

## A1：LAN 服务最小骨架

FastAPI + Uvicorn；健康检查、启动配置、一次性配对码、设备 token、SQLite、迁移、Docker Compose 和本地 venv 启动方式。服务默认不暴露公网。

验收：手机和 Pad 可在同一网络发现 / 配置服务并完成配对；未配对请求被拒绝。

## A2：DeepSeek 文本链路

服务端环境变量注入 DeepSeek Key；实现模型 Adapter、文本流式代理、超时、取消、错误映射和请求 ID。先做纯聊天，不接 Agent。

验收：App 通过 LAN 服务得到 DeepSeek 流式回复；APK 与日志中均无 API Key。

## A3：历史与 Worker 兼容层

实现测试账号 / 设备归属、会话与消息 CRUD、产品 ID 隔离、删除、备份和数据迁移。优先保持稳定的 App API 契约，不强求逐字复刻旧 Worker 内部实现。

验收：服务重启后历史仍在；不同测试用户数据互不可见；删除按约定生效。

## A4–A5：Android 与普通聊天

原生 Kotlin + Jetpack Compose；按窗口宽度适配手机单列、Pad 双栏和大屏三栏。完成配对、SSE、会话、输入区、键盘避让和异常态。

验收：手机 / Pad 端到端完成文本聊天和历史读写。

## A6–A7：Agent 与工具

先验证 smolagents ToolCallingAgent 与 DeepSeek 工具调用协议。只注册有限只读工具；建立 run 状态机、事件流、幂等、取消、预算、SSRF 防护和工具结果净化。首版不启用 CodeAgent。

验收：Agent 完成“用户任务 → 计划 → 工具调用 → 结果整合”；重连不重复执行工具；恶意页面无法扩大权限。

## A8：语音通话

实现录音、DeepSeek ASR、文本模型回复、DeepSeek TTS 音频流播放和打断。先轮次式语音，再优化分句播放和连续轮次。

验收：手机 / Pad 可完成语音问答；权限拒绝不影响文字聊天；录音 / 播放可随时停止。

## A9–A10：Agent UI 与 Pad 完善

显示计划、步骤、工具、确认卡片和恢复状态。按窗口宽度做 Compact / Medium / Expanded 布局；覆盖 Pad 竖屏、横屏、分屏和自由窗口。

验收：不同窗口尺寸下布局不崩溃，任务状态一致，输入与滚动无冲突。

## A11：稳定与发布

覆盖弱网、服务端重启、长任务、低内存、音频焦点、权限撤销、数据删除和安全测试；检查发布包无密钥，完善隐私说明、签名与发布材料。

## 执行纪律

- 每次先检查 main 最新提交和相关文档，再开始一个可独立验收的小任务。
- 后端先做最小 API 与测试，再接 Android；不一次性实现所有模块。
- 不用构建成功替代真实接口和设备验收。
- 测试环境与生产数据完全隔离。
- 每阶段更新 README、路线图、API 契约和实际状态。
- 不把学习功能迁入本仓库。

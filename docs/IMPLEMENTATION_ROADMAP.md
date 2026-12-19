# 知行 AI：Android 优先实施路线图

> 日期：2026-12-19；本路线图使用原子步骤编号。每一步完成后先记 DEVELOPMENT_LOG，再更新状态和路线图。

## 总体阶段

| 阶段 | 目标 | 状态 |
|---|---|---|
| A0 | 产品边界、架构、安全、DeepSeek / 语音 / UI 规划 | 规划完成 |
| A1 | Termux 服务端最小 API 与本地持久化 | 基础骨架 CI 已验证；消息写入未完成 |
| A2 | Android 原生客户端连接与配对 | Debug APK CI 已验证；真机未验收 |
| A3 | App 会话 / 消息接入及同机端到端闭环 | 待执行 |
| A4 | DeepSeek 普通聊天与 SSE | 待执行 |
| A5 | 历史管理与 Worker 兼容层 | 待执行 |
| A6 | Agent Runtime、安全策略与运行事件 | 待执行 |
| A7 | 只读工具与安全验证 | 待执行 |
| A8 | DeepSeek ASR / TTS 语音通话 | 待执行 |
| A9 | 完整手机聊天 / Agent UI | 待执行 |
| A10 | Pad 双栏 / 三栏与体验完善 | 待执行 |
| W1 | 完整 Windows 服务端部署 | Android 端闭环后 |
| W2 | Windows / Termux 跨平台兼容验证 | W1 后 |

## 已完成的原子步骤

| 编号 | 结果 | 验证 |
|---|---|---|
| S-001 | 确立 Android / Termux 优先基线，Windows 延后 | 文档核对 |
| S-002 | 建立 FastAPI、SQLite、健康检查、配对、会话元数据接口 | Server Tests |
| S-003 | 配对码格式 / 猜测限制、设备令牌摘要、持久化与用户隔离测试 | 6 passed, 1 warning |
| S-004 | 建立 Compose 客户端、连接 / 配对 UI、Keystore 令牌加密 | 代码已提交 |
| S-005 | 修复 Maven 依赖限流并上传 Debug APK Artifact | Android CI success |

详细提交、文件、测试链接和真机状态见 `docs/DEVELOPMENT_LOG.md`。

## 当前唯一执行步骤

### S-006 — 增加会话消息写入 API

- [ ] 在 SQLite Repository 增加新增消息方法。
- [ ] 增加受设备令牌保护的 `POST /api/v1/conversations/{conversation_id}/messages`。
- [ ] App 只能提交用户文本，服务端固定写入 `role=user`。
- [ ] 空内容、超长内容、未认证请求和不属于当前用户的会话均拒绝。
- [ ] 写入时更新会话 `updated_at`。
- [ ] 增加成功、输入校验、用户隔离和不存在会话测试。
- [ ] Server Tests CI 通过。
- [ ] 完成后按协议更新日志、状态、路线图和接续单。

**不在 S-006 做：** DeepSeek API、SSE、Agent、语音、Android UI、Windows 启动器。

S-006 详细验收与上下文见 `docs/NEXT_SESSION_HANDOFF.md`。

## 后续原子步骤拆分

以下均为规划，不得标记为已实现：

- **S-007：** Android 客户端接入会话列表、创建与删除。
- **S-008：** Android 客户端接入消息读取；完善令牌恢复 / 失效反馈。
- **S-009：** Termux 手机端启动与 App 同机配对真机验收；提供完整的用户操作记录。
- **S-010：** DeepSeek 服务端密钥配置与最小非流式请求验证。
- **S-011：** 普通聊天消息持久化与错误映射。
- **S-012：** SSE 流式回复、停止生成与客户端断流处理。
- **S-013 以后：** Agent、工具、语音、Pad 和 Windows 依次拆成单独可验收步骤；具体内容在启动相应阶段前再次分解。

## 平台与产品约束

- 当前首要运行环境是 Android 手机内的 Termux；服务端核心保持标准 Python / FastAPI / SQLite，避免绑定 Android 私有 API。
- Android App 使用 Kotlin + Jetpack Compose，不采用整页 WebView。
- Agent 后续运行在 Termux 服务端进程中；推理通过 DeepSeek 官方 API。
- Windows 7 64 位完整服务端部署延后到 Android 端闭环后。
- 数学学习、学科讲解、拍照搜题、作业辅导、学习版和计算器 AI 全部留在原 `zhixingapp`，不得迁入本仓库。
- 测试服务默认只监听 `127.0.0.1:8765`；不向公网开放，不做端口映射；DeepSeek Key 不进入客户端。

## 执行纪律

严格遵循 `docs/DEVELOPMENT_PROTOCOL.md`。新对话只需读取 README、开发协议、接续单、实现状态、路线图、开发日志和当前步骤源码即可继续，无需依赖聊天记录或模型记忆。

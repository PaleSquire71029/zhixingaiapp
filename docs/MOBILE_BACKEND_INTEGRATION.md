# Android 与后端接入契约

> 日期：2026-12-19；本文件为接入草案，不是已部署 API 文档。

## 1. 已核对的旧系统基线

参考文件：

- PaleSquire71029/zhixingapp：docs/AI_CALCULATOR_ANDROID_INTEGRATION_PLAN.md
- PaleSquire71029/calculator：ai-proxy/src/index.js
- PaleSquire71029/calculator：ai-proxy/src/cloud-storage.js
- PaleSquire71029/calculator：ai-proxy/supabase/CLOUD_CHAT_SETUP.md
- PaleSquire71029/calculator：ai-proxy/SECURITY.md

源码层面确认：

1. 旧 AI Worker 提供 /api/chat，网页端以 SSE 处理流式输出。
2. 旧主聊天路由检查网页 Origin 白名单。原生 Android 不得伪造 Origin，也不能把 CORS 当成 App 身份认证。
3. 旧主路由的产品 ID 归一化显式保留 zhixing-ai，其余值回落到 learning；云聊天存储校验也以 zhixing-ai / learning 为有效产品空间。
4. 旧云聊天部署说明要求 Supabase 高权限密钥只留在 Worker Secrets，由 Worker 校验用户、产品 ID 和会话归属。
5. 旧安全文档说明调用统计只记录必要元数据的设计边界；Cloudflare 和模型服务商仍可能按各自政策处理内容。

这些是仓库源码与部署文档信息，不代表线上 Worker 与仓库 main 一致。A0 必须核对生产部署版本、DNS、Secrets、数据库迁移和账号流程。

## 2. 产品 ID 规则

- 新独立知行 AI App：暂定 zhixing-ai。
- 原学习功能：继续使用 learning，并留在知行 App / 学习版。
- 不要将新 App 传为 calculator-ai；当前主聊天路由不保证它拥有独立命名空间。
- 计算器内部 AI 分析继续属于原知行 App。
- 若新增 Agent 数据表，服务端必须验证 user ID、product ID、conversation ID 和 run ID 所有权。

## 3. 移动端认证

禁止把模型 API Key、Supabase Service Role Key、管理密码或共享服务端密钥写入 APK / BuildConfig / 资源文件；禁止伪造网页 Origin；不相信客户端自报 IP 或权限。

推荐复用旧 AI 接入文档中的移动端签名思路，并在 Agent 后端单独实现：

1. 在 Android Keystore 生成不可导出的 P-256 ECDSA 密钥对。
2. App 向移动端注册 / challenge 路由提交公钥与客户端版本。
3. 服务端用一次性 challenge 绑定注册，限流并签发匿名安装身份或短期会话。
4. 每次请求签署 method、path、timestamp、nonce 和 body SHA-256。
5. Worker 校验签名、时钟窗口、nonce 唯一性、账号权限与速率预算。
6. 支持安装身份吊销、密钥轮换、IP / 设备 / 用户限流与成本熔断。

该方案提高滥用门槛，但不证明 APK 必定来自官方渠道；服务端仍应按公共接口进行防滥用设计。

## 4. Agent API 建议

旧 /api/chat 可继续承担普通聊天兼容层；Agent 应增加独立版本化路由，不要把整个 Agent 执行逻辑塞入旧聊天分支。

建议接口：

- POST /api/agent/runs：创建运行，包含 conversation ID、用户输入、附件引用、授权工具范围和客户端幂等键。
- GET /api/agent/runs/{run_id}/events：订阅事件，支持 Last-Event-ID / sequence 恢复。
- POST /api/agent/runs/{run_id}/cancel：取消运行。
- POST /api/agent/runs/{run_id}/approvals/{approval_id}：批准或拒绝待确认动作。
- GET /api/agent/runs/{run_id}：读取运行状态、步骤摘要和最终结果。
- POST /api/mobile/bootstrap 与 /api/mobile/challenge：移动端注册和 challenge；最终路径由后端实现确定。

以上是新 API 设计建议，不代表这些路径当前存在。实现前要确定错误格式、版本策略、幂等语义、身份校验顺序与 SSE 重连行为。

## 5. 身份与事件字段

创建请求建议包含 protocol_version、conversation_id、client_request_id、message、attachment_ids、enabled_tool_scopes 和 user_constraints。user_id / app_id 应从可信认证上下文和服务端配置确定，不接受客户端自报身份。

事件流建议包含 protocol_version、run_id、sequence、event、created_at、data。服务端分配 sequence；客户端重复收到相同 sequence 不得重复展示。事件流不包含密钥、访问令牌、完整附件文本或敏感工具参数。

## 6. 运行数据模型建议

旧云历史采用会话与消息分表。可评估复用普通消息表，但 Agent 需要运行、步骤、工具调用和审批记录：

- zx_agent_runs：用户、产品、会话、状态、预算摘要、时间。
- zx_agent_steps：运行 ID、序号、类型、状态、用户可见摘要、时间。
- zx_agent_tool_calls：工具 ID / 版本、风险等级、脱敏参数摘要、状态、耗时和错误码。
- zx_agent_approvals：一次性 approval ID、运行 ID、tool call ID、用户决定、过期和消费时间。

这些是新表建议，不代表旧数据库已创建。迁移 SQL 必须包含索引、RLS、外键级联、所有权校验与保留 / 删除策略。

## 7. 文件处理

Android 使用系统文件选择器 / Photo Picker，由用户主动选择，不扫描整个设备存储。上传前和服务端都要校验文件类型与大小；附件引用绑定用户和会话。默认不把原始文件写入云聊天历史；保留期限必须明示。

## 8. 流式处理

SSE Parser 处理 UTF-8 跨 chunk 字符、CRLF / LF、多条 data 行、event ID、断流、超时、重复事件和取消。重连按最后消费序号恢复；无法恢复则读取 run 状态快照。错误提示不回显堆栈、密钥或上游原始 HTML。

## 9. A0 部署审计

- 核对 api.zhixing.us.ci 的 DNS / TLS / Worker 部署版本。
- 实测 /api/chat、登录、模型配置、额度和云历史路由。
- 验证 zhixing-ai 账号与历史；确认 learning 与 zhixing-ai 隔离。
- 核对 Durable Objects、Supabase 表、RLS、Cron、Secrets 与限流。
- 单独实现并验证无 Origin 原生请求和签名认证。
- 新增 Agent 路由与工具执行服务；旧 /api/chat 不自动获得 Agent 权限。
- 制定运行数据保留、删除、审计和成本告警策略。

完成前，Android 只使用 mock / 测试环境接口，不得把未验证生产路由写成已正式接入。

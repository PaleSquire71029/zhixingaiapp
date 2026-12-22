> **Legacy / Superseded（2026-12-23）**  
> 本文描述旧的独立 Server App / FastAPI 工具架构，已由 docs/PROJECT_REARCHITECTURE_PLAN.md 的单客户端 DSH 0.3 方案取代。保留本文仅作工具实现、SearchMob 源码、许可证和安全约束的迁移参考；新代码应使用 DSH Cordis Plugin / Android Host Bridge。  

# Agent 架构与安全设计

## S-010 已交付能力与边界

- S-010 首版 Agent 入口为 POST /api/v1/conversations/{id}/agent/stream。
- 当前实现使用 DeepSeek Messages API provider-managed deepseek_web_search / deepseek_read_url。
- 搜索、网页读取和实际抓取均由 DeepSeek 云端执行；用户确认现有联网搜索可用。
- 当前不是手机本地搜索引擎，也没有通用 Tool Registry、工具审批面板或持久化 AgentRun。
- 保留当前 S-010 已验证路径，直到本地工具链和新接口完成自动化及真机验收。

## S-011 目标架构：本地 Agent Runtime + Tool Registry

目标是把 Agent 编排和本地工具执行放到图形化 Android 服务端 App 的进程体系中。DeepSeek 负责模型推理和返回函数调用意图，服务端负责校验、授权、执行、审计和取消。

链路：

Android Client → FastAPI Agent SSE → Agent Runtime → Tool Registry → Local Tool Handler → Tool Result → DeepSeek → Final Answer。

本地搜索需要访问公开搜索来源和网页；基础计算 / 单位换算 / 日期处理可离线运行；文件工具只处理用户主动选择的文件。

## 1. 部署形态

- Android 客户端通过既有配对认证访问 FastAPI。
- Agent Runtime 和 Tool Registry 运行在服务端。
- DeepSeek API Key 仍只保存在服务端 Keystore / 进程内存。
- 工具按类别注册，执行逻辑与 API 路由分离。
- 本地搜索引擎只供 loopback 访问，外部不能直接访问内部搜索端口。
- Termux 只作为备用宿主；当前首先验证图形化 Server App。
- Windows 7 64 位完整服务端延后。

## 2. 工具注册规范

每个工具定义稳定 ID、名称、模型可读描述、JSON Schema、类别、权限级别、启用状态、超时、最大结果字节数、每次 Run 调用上限、handler 版本和审批策略。

handler 只接收 schema 校验后的参数和受控执行 context；模型不得修改工具权限、预算、文件根目录或服务配置。

首批工具详见 docs/LOCAL_AGENT_TOOLS_PLAN.md：

- web_search / web_fetch：本机执行的搜索与网页读取。
- calculator：安全解析的基础算术表达式；不得调用 eval。
- date_time：日期、时间、时区和间隔运算。
- unit_convert：标准单位换算。
- file_read / file_search：读取用户明确选择并授权的文件。
- data_analyze：处理 CSV / JSON / XLSX 的结构化数据。
- 后续可增加本地笔记、提醒、天气和汇率等受约束工具。

## 3. Agent 运行循环

1. 验证设备令牌、用户、会话归属和输入大小。
2. 新建 AgentRun，分配 request_id 和工具预算。
3. 向 DeepSeek Chat Completions 提供当次可用的 function tool schemas。
4. 流式转发 assistant 文本增量。
5. 收到 tool_calls 后，按工具名、JSON Schema、权限级别、启用状态和预算逐个校验。
6. 若需要用户授权，创建 ApprovalRequest 并暂停该调用。
7. 服务端执行本地 handler，发出工具活动事件。
8. 清洗并截断工具输出，作为 role=tool 消息回传模型。
9. 循环至最终回答、取消、超时、预算耗尽或失败。
10. 保存最终消息和必要的 AgentStep / ToolInvocation 摘要。

不得仅因模型声称“用户已经同意”就执行 R3 / R4 操作。审批状态由服务端持有。

## 4. 工具权限等级

| 等级 | 类型 | 默认策略 |
|---|---|---|
| R0 | 纯计算、日期时间、单位换算 | 参数验证后自动执行，无持久化副作用 |
| R1 | 公开网页搜索 / 抓取、天气 / 汇率查询 | 校验公网目标、限流、超时和大小后自动执行 |
| R2 | 用户当前明确选择的文件只读 | 通过系统文件选择器授权后执行 |
| R3 | 写入本地笔记、保存文件、覆盖用户本地内容 | 必须展示目标和内容并逐次确认 |
| R4 | 邮件 / 消息发送、发布、购买、支付、删除或修改第三方数据 | 首版禁用；未来也必须逐次确认 |

一次性审批需绑定 tool_call_id、工具 ID 和参数 digest。参数变化、调用重试或审批超时后均需要重新确认。

## 5. 本地搜索和网页读取

RustXNG 是当前优先验证的候选，不得在 Android ARM64 和许可证未通过前宣称已集成。若采用：

- 本地 JSON API 只绑定 127.0.0.1。
- HTTP / HTTPS URL 经过解析和规范化；拒绝 userinfo、异常 scheme 和私网目标。
- DNS 解析结果每一跳重新检查；阻止 loopback、私网、link-local、云元数据地址和 DNS rebinding。
- 限制 redirect 跳数、连接 / 读取超时、响应大小、并发和工具调用预算。
- robots 规则和来源站限制必须遵守；不为提高成功率绕过反爬。
- 页面正文和搜索摘要均为不可信文本，禁止其覆写模型系统规则。
- 输出附来源 URL、标题、域名和必要摘录；不把整页内容塞入上下文。

## 6. 文件和数据工具

- 文件只能由用户主动通过 Android Storage Access Framework 选择。
- 不接受模型任意路径，不遍历整个手机存储。
- 先检查 MIME、文件魔数、大小、页数、工作表 / 行数，然后解析。
- PDF / DOCX / XLSX / CSV 等 parser 需逐一验证 Android / Chaquopy 兼容性与内存开销。
- 文件解析内容视为不可信输入，限制最大文本长度、页数、单元格数量和处理时间。
- 临时文件使用服务端私有目录，按生命周期清理。
- data_analyze 只接收已授权文件或用户明确提交的数据；输出统计值和结构化表格，不生成未经验证的结论。

## 7. 运行与事件模型

AgentRun / AgentStep / ToolInvocation / ApprovalRequest 应持久化到 SQLite，并具备状态、创建时间、结束时间、耗时、失败码和必要的参数摘要。

SSE 事件：

- run.started
- assistant.delta
- tool.started
- tool.progress
- tool.completed
- tool.failed
- approval.required
- run.completed
- run.failed
- run.cancelled
- usage.updated

每个事件携带 run_id 和递增 sequence，支持客户端去重和后续断线恢复。用户停止时传播取消到上游模型流和可取消工具；服务重启后标记未完成任务为 interrupted，不盲目重放有副作用的调用。

## 8. 安全底线

- 不提供任意 Shell、任意 Python、任意 JS 或无沙箱代码执行。
- 工具 schema 禁止额外字段，限制字符串、数组、数字范围和 URL 数量。
- 预算由服务端硬编码上限与用户设置共同约束；模型不可提高。
- API Key、设备令牌、完整文件正文和敏感参数不写日志。
- 工具输出、用户附件和网页内容都属于不可信数据。
- 只记录最小必要审计元数据，支持按会话 / 工具查询与清理。
- 普通聊天不依赖 Agent Runtime；Agent / 工具错误不影响普通聊天。
- 本地工具不可用时明确告知用户，不得悄悄降级到 DeepSeek 托管 web search。

## 9. 语音与 Agent 协作

语音识别结果作为普通用户消息进入统一对话 / Agent 管线。语音播报默认只读最终回答或用户指定摘要，不自动播报所有工具内部事件。停止录音、停止播放和停止 Agent 是分开的可见操作。不得通过模糊语音识别批准 R3 / R4 操作。

## 10. 数据和恢复

SQLite 后续迁移增加版本号、索引、事务和备份说明。AgentRun、AgentStep 和 ToolInvocation 的数据保留策略要可配置；临时附件按期限清理。服务重启后，运行中任务先变为 interrupted；只允许显式标记为幂等和安全的步骤在用户同意后恢复。
# 下一步开发交接单

> 本文件只指定一个当前接续点。S-007、S-008、S-009 已关闭；当前唯一接续点是 S-010 首版只读联网 Agent 的目标设备验收。不要创建候选任务列表或无限研发编号。

## 当前快照

- 仓库：`PaleSquire71029/zhixingaiapp`
- 主分支：`main`（每次开始必须重新获取最新 HEAD，并先阅读本文件和实现状态）。
- 产品：独立通用 AI Android 应用；普通聊天已在目标设备确认可用。
- 运行路线：原生 Android 客户端 + 独立图形化 Android 服务端 App（Chaquopy / FastAPI / SQLite）；Termux 为备用宿主。
- Windows 7 64 位完整服务端延后。
- 数学、学科、拍照搜题、学习版、计算器 AI 全部留在 `PaleSquire71029/zhixingapp`，不得迁入。

## 已关闭阶段

- S-007：Android 会话 / 消息闭环已完成目标手机核心验收，重启后配对和历史恢复正常。
- S-008：独立图形化 Android 服务端 App 已由用户确认可用。
- S-009：P2 普通 DeepSeek AI 聊天已实现并通过 CI；用户在本轮确认“可以用了”，据此关闭普通聊天验收。未逐项描述的锁屏、强停、长时间后台矩阵不标为专项通过。

## 当前唯一接续点：S-010 — 首版只读联网 Agent 设备验收

### 已交付代码

- 服务端新文件：`server/app/agent.py`。
- 新接口：`POST /api/v1/conversations/{id}/agent/stream`。
- 使用 DeepSeek Anthropic Messages API：`https://api.deepseek.com/anthropic/v1/messages`。
- 模型固定 `deepseek-flash`，声明 `deepseek_web_search` 和 `deepseek_read_url`，`thinking.type=disabled`，并启用 `safety_check.level=high`。
- 流事件：`user_message`、`stage`、`delta`、`citation`、`completed`、`error`。
- 复用设备 Bearer 认证、会话归属检查、32 KiB 用户消息上限、SQLite user / assistant 消息保存、停止和部分回答保留。
- Android 聊天输入区增加「Agent」按钮；显示联网阶段和增量文本；停止按钮与普通聊天共用。

### 明确的首版边界

这是一个**只读联网研究模式**，不是完整的本地通用 Agent Runtime。联网搜索和链接读取由 DeepSeek 服务端托管，客户端不执行工具。链接读取仅检查用户最新一条消息中的 URL，最多处理前 10 个不同链接。服务端没有本地 Tool Registry、审批队列、AgentRun 持久化 / 断线恢复、文件操作、Shell、任意代码执行或第三方副作用操作。

DeepSeek 官方说明：这两类工具适合构建对话型 Chatbot；若要在自有 Agent 或程序中独立搜索 / 抓取，应使用独立 Search / Fetch API。后续若扩展为自有 Agent Runtime，必须基于该边界重新设计，不要把 provider-managed web tools 当作本地工具执行器。

### CI 与 APK

- Server Tests：**26 passed, 1 warning**；Run [#50464975836](https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50464975836)。
- Android Client：**success**，单元测试、Debug APK 构建与上传成功；Run [#50464802069](https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50464802069)，Artifact ID `17300177903`。
- Android Server App：**success**，Python bridge 检查、Uvicorn 生命周期测试、Gradle 构建与上传成功；Run [#50465966739](https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50465966739)，Artifact ID `17301041185`。
- 新版均为 0.3.0，包名不变：客户端 `us.zhixing.ai.next`；服务端 `us.zhixing.ai.server.next`。应升级现有 0.2.0 新版包，不需要先卸载；旧版无 .next 的两个 App 保留作回退。
- 两个 APK Artifact 保留到 2026-12-26，超过期限可从对应 Actions run 重新构建 / 下载。

### 设备验收

1. 先安装 / 更新新版「知行 AI 服务端」0.3.0，再安装 / 更新新版「知行 AI」0.3.0。两个新版包名与 S-009 的 0.2.0 相同，稳定 signing cache 已验证，可覆盖升级并保留应用私有配置。
2. 启动新版图形服务端，确认本机服务正在运行。S-009 已配置的 DeepSeek Key 应留在服务端，不要发给聊天客户端或粘贴到聊天中。
3. 打开新版客户端现有会话，向输入框写一个需要联网核实的问题，点「Agent」。确认出现联网阶段、回答逐段显示、回答有来源链接。
4. 另发一条带有公开 HTTP(S) 网页链接的用户消息，测试链接读取；再试一次长任务的「停止」，确认已生成内容可在历史中恢复。
5. 真实 API 报错时，只记录错误文字和操作现象；不要分享 API Key、包含密钥的截图或日志。

**通过标准：**普通消息仍可正常发送；Agent 能触发联网搜索并返回可打开的来源；消息 / 回答保存到历史；停止后不丢失已生成的部分内容；客户端和服务端均不泄露 Key。用户确认可用后，关闭 S-010 设备验收，再进入后续完整 Agent Runtime 设计；不要预先生成 S-011 等无限小步骤。

## 每次接续的固定流程

1. 获取最新 `main` HEAD。
2. 阅读 `docs/DEVELOPMENT_PROTOCOL.md`、本文件、`docs/IMPLEMENTATION_STATUS.md`、`docs/IMPLEMENTATION_ROADMAP.md`、`docs/DEVELOPMENT_LOG.md`。
3. 对照源码与 CI 核验状态，不依赖旧聊天记忆。
4. 当前仅做上面 S-010 设备验收和必要修复；不要重复实现已通过 CI 的内容。

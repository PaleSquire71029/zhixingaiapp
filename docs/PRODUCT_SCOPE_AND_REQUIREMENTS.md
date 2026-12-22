# 知行 AI：产品范围与需求边界

> 修订日期：2026-12-23；新架构为单 Android App + DSH 0.3，尚未完成代码迁移。

## 产品定位
通用 AI Agent 与 AI 通话 Android App。用户只装一个 App，不再需要 Server App、Termux、配对码或服务地址。DSH 管理 Agent / Session / Provider / Plugin 和主聊天 UI；Android Host 负责本机 Runtime、Keystore、音频、SAF 和系统桥接。模型可能云端推理，不代表离线。

专业数学 / 化学、函数绘图、拍照搜题、作业辅导和学习版仍在 PaleSquire71029/zhixingapp。

## 功能模块
- Chat：DSH 原生聊天、会话、Markdown、代码、表格、流式和停止。
- Agent：计划、工具调用、活动轨迹、取消与恢复。
- Models：多 Provider、模型发现、自定义 API、会话级选择。
- Plugins：DSH Cordis / Bundle / Plugin Manager。
- Local Tools：SearchMob、web_fetch、日期、计算、单位、授权文件、数据分析。
- AI Call：全屏多轮语音、识别、模型回应、TTS、打断。
- Data：本机 Session、Keystore 凭证、历史迁移、备份与隐私。
- Responsive：手机 / Pad / 自由窗口。

## Provider
首批真实验证 DeepSeek、OpenAI、Anthropic、Google Gemini、Moonshot / Kimi、Z.ai / GLM；最终列表以固定 DSH Provider Catalog 为准。自定义 API 首批覆盖 OpenAI Chat Completions、OpenAI Responses、Anthropic Messages、Gemini API。自托管 / 中转 / 企业网关逐个 endpoint 测试。用户可为每个 Session 选模型；切换时提示数据发送范围，不自动静默 fallback。

按模型 metadata 展示 Context、Max Output、图片、工具调用、Reasoning、Streaming、Usage 和 Audio 能力。未知不猜。

Key 由 Android Keystore Credential Vault 保护；不能写入明文 DSH 文件、Session、Prompt、日志或导出。旧 Server App Keystore 不跨 App 访问，需重新输入。

## AI 通话
独立全屏体验，显示聆听 / 录音 / 识别 / 思考 / 播报状态和音量反馈。首发录音 → ASR → DSH Session / Agent → 任意选定 LLM → 流式文本 → 分句 / 流式 TTS → 播放。可打断并返回聆听，支持切换文字聊天。ASR / LLM / TTS 分开选 Provider。真正 Realtime 只在 Provider 支持双向音频、增量识别和 barge-in 时开放。原始录音默认不保存。

## Tools / Plugins
- web_search：SearchMob 本机搜索，Agent 自动选择调用；仍需要互联网。
- web_fetch：SSR F / DNS rebinding / redirect / 私网防护。
- date_time、calculator、unit_convert：本机确定性执行。
- file_read / file_search / data_analyze：仅用户系统文件选择器授权。
- local_notes / reminders：后续，写入需确认。

第三方插件逐次确认安装；显示来源、版本、许可证、依赖和权限。默认关闭 Shell、任意代码和全盘访问。Android 没有桌面级沙箱，不宣称 danger-full-access 插件隔离。

## 旧数据迁移
审计 applicationId / 签名 / Keystore；从旧 Server SQLite 导入历史，校验数量和摘要、重复导入幂等；旧 Server Key 不迁移。迁移前保留旧服务端代码。

## 安全等级
R0 日期 / 计算 / 单位自动；R1 公网搜索 / 读取限时限量；R2 授权文件只读；R3 本地写入逐次确认；R4 外部发送 / 支付 / 发布 / 删除默认禁用。

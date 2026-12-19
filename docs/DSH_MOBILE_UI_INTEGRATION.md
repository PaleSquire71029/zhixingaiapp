# DSH Mobile 聊天 UI 移植记录

> 状态：第一批 UI 已通过 Android CI；真实思考数据链路已实现代码，等待 Server / Android Client / Android Server App 三类 CI；目标手机视觉验收尚未进行。

## 选型

采用 [adgry/dsh-mobile](https://github.com/adgry/dsh-mobile) 作为聊天体验与 Compose 组件参考。该项目使用 Kotlin + Jetpack Compose，可直接作为 Android 原生代码适配；MIT 授权。它具备会话侧栏、消息呈现、Markdown / 表格 / 代码块、输入组件、思考区和附件等实现。

其他 DSH Android 项目不少是完整引擎或远程控制客户端，依赖 DSH 专用 HTTP/WebSocket 工作区协议；直接嵌入会替换本项目已有配对、服务端 SQLite 和 Agent API，不采用整 App 替换方案。

## 必须保留的知行架构

- 设备配对与 Bearer token 认证继续由 TokenStore / ServerApi 处理。
- DeepSeek API Key 只存在 Android 服务端的 Keystore / 进程内存。
- 服务端 SQLite 仍是会话和消息历史权威数据源。
- 普通聊天继续使用 /api/v1/conversations/{id}/chat/stream。
- 联网 Agent 继续使用 /api/v1/conversations/{id}/agent/stream；目前搜索由 DeepSeek 云端托管，不宣称是本地搜索。
- 不引入 DSH 的 SettingsStore、本地 ConversationStore 或直连 OpenAI OpenAiClient，防止绕过设备认证和服务端密钥边界。

## 第一批实际移植

- 从 DSH Mobile 适配 Markdown block parser、inline styling、code highlighter 和 Compose renderer。
- 对话正文支持标题、段落、列表、引用、分割线、表格、链接和语法高亮代码块；流式未闭合代码围栏也可正常显示。
- Assistant 回答增加品牌标识与复制动作，用户消息使用独立浅蓝气泡。
- 输入区换为紧凑的圆角 Composer，普通 / 联网 Agent 模式明确区分，停止 / 发送按钮与状态联动。
- Agent SSE 的状态更新累积成可折叠活动卡，不伪造模型思考内容。

## 真实思考数据链路（实现中，待 CI）

- 普通聊天请求包含 thinking 布尔值，默认 true；输入栏「深度思考」控件允许关闭。
- 服务端把该值转换为 DeepSeek Chat Completions 的 thinking.enabled / disabled 参数。
- 上游 delta.reasoning_content 被单独映射成 reasoning_delta SSE 事件，不与最终回答混在一起。
- messages 表新增 reasoning_content；SQLite 启动迁移会给旧数据库补列，旧消息保留且字段默认为空。
- Android ChatMessage 模型持久化读取 reasoning_content；生成时实时显示思考卡，正文开始后默认折叠；完成后历史恢复同一张思考卡。
- 用户停止或上游断流时，服务端尽可能同时保存已生成的思考内容与正文。
- 本链路只用于普通 Chat Completions；Agent 仍使用单独的 Anthropic Messages / Web Tools 路由，其思考保持关闭，活动卡只显示真实阶段事件。

## 当前限制与后续验收

- Agent 活动记录只来自 Agent SSE 运行阶段，不是 DSH 工具调用原始 trace。
- 当前 API 尚未提供模型枚举 / 切换、附件上传、单条消息编辑删除、LaTeX、输出 Token 与耗时统计；不显示无效控件或虚构统计。
- 本次需要 Server Tests、Android Client 和 Android Server App 三类 CI 全部通过；用户需同时安装新版客户端与服务端 APK，才能使用新增 thinking 请求字段。
- 目标手机仍需验收竖屏 / 横屏、抽屉、键盘避让、思考卡展开 / 自动折叠和停止后历史恢复。

## 授权

第三方版权与完整 MIT 许可文本见 docs/THIRD_PARTY_NOTICES.md。

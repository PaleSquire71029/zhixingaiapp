# DSH Mobile 聊天 UI 移植记录

> 状态：第一批原生 UI 组件已接入，等待 Android CI；目标手机视觉验收尚未进行。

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

## 当前限制与后续验收

- 服务端普通聊天目前只传输 content delta，没有独立的 reasoning_content，所以不显示虚假的思考轨迹；要实现真实思考区，必须先扩展服务端上游事件解析与 SSE 契约。
- 当前 API 尚未提供模型枚举 / 切换、附件上传、单条消息编辑删除、输出 token 与耗时统计；本批不显示无效控件或虚构统计。
- 目前活动记录只来自 Agent SSE 运行阶段，不是 DSH 工具调用原始 trace。
- 需要通过 Android unit tests、Debug APK 构建和目标手机竖屏 / 横屏 / 软键盘验收后，才能把这批 UI 标记为完成。

## 授权

第三方版权与完整 MIT 许可文本见 docs/THIRD_PARTY_NOTICES.md。

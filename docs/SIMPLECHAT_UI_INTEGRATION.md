# SimpleChat Android v1.1.3 UI 适配记录

> 当前状态：客户端 0.5.8 延续 SimpleChat v1.1.3 视觉基线；设置面板之上新增 DSH 风格 Agent 步骤时间线、真实 Token 用量与滚动 / 流式性能修复。Android Client CI #50590597875 和 Server Tests #50590211086 通过；真机验收待用户确认。

## 上游项目与版本

- 项目：https://github.com/Pokanshuu/Simple-Chat
- 用户设备 About 页面：版本 1.1.3 (16)，包名 com.simplechat.app。
- 源码标签：v1.1.3。
- 固定提交：ce0e5f830794d1708ad38a6c5bb13d748ffa8ce5。
- 技术：Kotlin + Jetpack Compose。
- 授权：MIT。完整许可文本见 docs/THIRD_PARTY_NOTICES.md。

本项目不使用 v1.2.6 代替用户实际安装版本；主题、颜色、排版、空态、顶栏、输入栏和气泡尺寸均以 v1.1.3 源码为准。

## 适配原则

SimpleChat 的 ChatScreen、ChatViewModel、Room、DataStore 和 Provider 网络调用彼此耦合。不能把它整个 ChatScreen / ViewModel 直接替换知行主流程，否则会绕过知行的设备配对、Keystore token、ServerApi、SSE 和服务端 SQLite。

因此只移植视觉层和与当前后端兼容的交互结构，消息数据仍由 Zhixing 的 Conversation / ChatMessage 与既有服务端 API 提供。

## 已移植内容（0.5.4）

- 主题 / 色板：SimpleChat v1.1.3 Light 基线，主蓝 #4D6BFE、用户气泡 #DCE6FF、主文字 #1A1A1A、次级文字 #9AA0A6、占位文字 #B8BCC4、描边 #EAEBEF、分割线 #F0F0F2、输入底色 #F2F3F5、选中底色 #E8EDFF。
- Typography：保留上游 0.925 字体比例；bodyLarge 基准 17.3 / 30.3，缩放后约 16sp / 28sp。
- 顶栏：56dp 单行；48dp 菜单 / 新建触控区。因知行已有 Markdown 导出和删除当前对话操作，仍保留更多菜单，不移除现有功能。
- 空态：单一 44dp 对话图标，18dp 后接一句“一起对话，开始创作吧”；没有三张建议卡。
- 输入栏：16dp 页面边距；白色容器 24dp 圆角、16dp 横向 / 12dp 纵向内边距、轻描边 / 轻阴影；上方 BasicTextField 支持多行；下方 32dp 设置 / 模式 / 语音 / 发送操作。
- 模式入口：保留知行普通对话、联网 Agent 与深度思考；使用图标 + 下拉箭头胶囊，不伪造后端不支持的思考档位 / 模型选择。
- 用户气泡：82% 最大宽度、14dp 横向 / 11dp 纵向内边距，右下外角收紧，背景使用上游 UserBubbleLight。
- 助手正文：沿用知行 MarkdownText、reasoning 区和 Agent 活动卡，文字采用 SimpleChat 排版主题。

## 尚未完整移植

- 会话抽屉仍使用 0.5.3 之前的 DSH 风格 Drawer Sheet / NavigationDrawerItem；尚未替换成 SimpleChat 的侧栏 / 会话树。
- Markdown block / inline / code / table renderer 仍使用知行原有渲染，不是 SimpleChat 的 Markdown 子系统。
- 助手回答的 reasoning 卡和 Agent 活动内容使用知行服务端真实字段，不引入 SimpleChat 本地状态模型。
- SimpleChat 的 Room / DataStore / OpenRouter / DeepSeek Provider API / API Key 设置与本地会话历史未复制。
- 服务端不支持附件 API、分支 / 版本树、编辑 / 重生成或上下文 Token 统计，故未开放这些按钮。
- Agent 搜索仍由 DeepSeek 云端 Web Tools 执行；手机本地搜索尚未实现。

## CI 与 APK

- 客户端：0.5.4 / versionCode 9。
- Android Client Run #50504042488：success。
- 已通过：:app:testDebugUnitTest、:app:assembleDebug、Artifact 上传和 cleanup。
- Artifact：zhixing-ai-debug-apk，ID 17316156899，16,732,864 bytes。
- SHA-256：92df9e4543e9b7761314b2d20ec7c4b81eaa76d7d2915748dae1fddc0fcd4de8。
- 下载：https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50504042488/artifacts/17316156899。
- 服务端 API / SQLite / 配对没有改变；图形化服务端 0.4.0 继续兼容。
- 目标手机验收：尚未进行；CI 通过不代表视觉 / 性能验收完成。

## 目标设备验收

请安装 0.5.4 后提供首页和已有对话截图，重点检查空态、顶栏、消息气泡、助手 Markdown、Composer 多行输入、32dp 操作行、模式切换、键盘避让和抽屉。若出现明显差异，按真实截图修正。


## 0.5.5 菜单 / 键盘适配

- 顶部更多菜单与底部模式菜单改用共享 SimpleChatPopupCard / SimpleChatPopupItem，不再使用 Material3 默认 DropdownMenu 面板。
- 自定义浮层：浅灰白背景、18dp 圆角、细描边、8dp 阴影；更多菜单 216dp 宽，模式菜单 176dp 宽。
- MainActivity 在 Manifest 中设置 adjustResize。
- Composer 容器使用 navigationBarsPadding().imePadding()；键盘打开时将 Composer 推到键盘上方，关闭后恢复底部位置。
- Android Client Run #50505688066 success，Artifact ID 17316512899。
- [下载 0.5.5 APK Artifact ZIP](https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50505688066/artifacts/17316512899)。
- 真机验收待用户确认：菜单位置、键盘打开 / 关闭时的输入栏位置与动画。

## 0.5.5 真机截图复核（2026-12-20）

目标手机截图显示模式菜单浮层虽然已采用统一样式，但会遮挡 Composer 上方的 Agent 活动卡片。定位：`DshMobileComposer` 内部的模式 Popup 采用 `Alignment.BottomStart`，在底部胶囊上方展开；Popup 不占用 `Scaffold` 的布局空间，聊天列表不会自动为其让位。该问题属于实际布局 / 可用性缺陷，不能以 Popup 阴影或层级样式修饰代替修复。后续需保留所有菜单项和 Agent 活动内容，调整浮层呈现与聊天内容的空间关系，并在 IME 打开 / 关闭两种状态下检查锚点和 Insets。0.5.5 原 CI 结果不代表此问题已修复。


## 0.5.6 模式菜单与输入栏布局修复（2026-12-20）

0.5.5 真机截图确认底部模式 Popup 向上覆盖 Agent 活动卡片，并侵入输入栏可用空间。0.5.6 不再用独立 Popup 承载底部菜单，而是在 Composer 的 Column 中插入 AnimatedVisibility 菜单行。菜单展开后，Composer / Scaffold bottomBar 高度真实增加，聊天 LazyColumn 得到相应缩小的视口；Agent 内容仍保留在列表中，不会被菜单窗口盖住。

- 模式菜单仍为 SimpleChatPopupCard / SimpleChatPopupItem 风格，宽 176dp，普通对话 / 联网 Agent / 深度思考三项保留。
- 菜单与模式胶囊左边缘对齐；按钮支持切换展开 / 收起。
- 返回键关闭菜单；输入框重新获得焦点时自动关闭菜单，避免键盘打开后菜单残留。
- IME 仍由 adjustResize 和 Compose navigationBarsPadding / imePadding 处理。Compose Insets modifier 自动跟随 IME Insets 动画；未增加手动 WindowInsets 动画进度或键盘高度偏移。
- Android Client Run #50585349367：success；单测、Debug APK 构建和 Artifact 上传通过。
- APK Artifact ID：17349557205；SHA-256：2d6b2d79a51282dfb34e500c719dcf018e381842674385d4020c115b2175efe6；[下载 0.5.6 APK ZIP](https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50585349367/artifacts/17349557205)。
- 当前状态：修复已通过 PR #1 squash merge 到 main（e2e4aa1）；真机验收待用户确认。

## 下方聊天设置面板方向（2026-12-20）

用户提供 SimpleChat 实际界面截图，希望点击模式胶囊后在输入卡片下方展示独立设置面板。当前适配目标包括普通对话 / 联网 Agent 选择、思考档位控件、模型区域和列表刷新。

知行现有服务端真实能力受限于：
- 普通聊天只接受 `thinking=true/false`，没有可配置 high / max 推理档位；因此 UI 仅提供关闭 / 开启滑杆，并说明开启后采用服务端默认强度。
- 服务端仅配置一个模型 `deepseek-flash`，当前没有模型切换接口；新接口只返回当前模型信息，不将其伪装成可选多模型目录。
- 图形化服务端需要更新到 0.4.1 才提供 GET /api/v1/models；旧服务端 0.4.0 的客户端模型区会显示升级提示。

## 0.5.7 独立聊天设置面板（2026-12-20）

- 输入卡片保留 SimpleChat 白色圆角容器；模式胶囊展开下方独立设置卡，而不是把设置控件塞进输入卡或使用 Popup。
- 设置卡由 `AnimatedVisibility` 展开 / 收起，参与 bottomBar 测量，聊天消息视口随之缩小。
- 面板含普通对话 / 联网 Agent 选择、思考滑杆、模型区域与刷新入口。
- 思考滑杆仅控制后端支持的布尔值；滑块松开后归位到关闭 / 开启端点。服务端未提供 high / max 强度配置，界面明确说明开启后使用服务端默认强度。
- 模型区域通过 Bearer 认证 GET /api/v1/models 加载当前服务端模型；当前只有一个 DeepSeek 模型，不提供虚假的多模型选择。
- 打开设置面板时先隐藏 IME 并清除输入焦点；再次点入输入框时面板自动关闭。
- 自动化：Server Tests #50587912376、Android Client #50587966858、Android Server App #50587912406 均通过。
- 真机验收：待用户安装 0.5.7 客户端与 0.4.1 服务端后确认。

## 0.5.8 Agent 活动记录、答案位置与 Token 用量（2026-12-20）

- Agent 活动记录改为可展开步骤时间线，显示联网搜索 / 网页读取、步骤详情、运行 / 完成状态和请求耗时。
- Agent 最终回答始终排在活动时间线之后；流式完成切换到历史消息时不改变其相对位置。
- 用户上滑阅读时暂停自动滚动；回到最底部后恢复；发送新问题时开始新一轮自动跟随。
- SSE 内容约 80ms 批量刷新；流式正文用轻量文本，完成后才进入 Markdown 渲染。
- Assistant 回复下显示后端返回的真实 Token（总数、输入 / 输出、缓存）；未提供 usage 的旧消息不显示估算数值。
- 后端 usage 对 Agent 来自最终 `message_delta.usage`；它是整次请求的累计用量，不应再叠加 `message_start` 的初始值。

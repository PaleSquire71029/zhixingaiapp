# DSH Mobile 完整聊天工作区移植记录

> 当前状态：DSH 聊天工作区整体已接入知行 Android 客户端主流程；Android Client CI #50478998875 通过。目标手机视觉 / 交互验收待完成。

## 上游项目与授权

- 上游：https://github.com/adgry/dsh-mobile
- 技术：Kotlin + Jetpack Compose 原生 Android 界面。
- 授权：MIT，完整版权与许可声明见 docs/THIRD_PARTY_NOTICES.md。

上一轮仅移植 Markdown、代码渲染、局部消息组件和 Composer，主流程仍使用旧版 ConversationHomeScreen / ConversationDetailScreen。用户反馈“和上次差不多”后，实施方向改为以 DSH 工作区结构整体替换旧主界面入口，而不是继续叠加少量样式组件。

## 本次接入的完整界面层

主入口：android/app/src/main/java/us/zhixing/ai/DshWorkspaceScreen.kt。

- DSH 顶部导航栏：当前会话标题、普通 / Agent 模式信息、抽屉按钮、新建和会话操作菜单。
- DSH 会话抽屉：品牌区、新建会话、标题搜索、最近会话、删除、刷新和设置入口。
- DSH 欢迎页：品牌图形、主标题和快捷提示。
- DSH 消息工作区：用户消息浅蓝气泡；Assistant 品牌标识、阅读式正文、复制、Markdown / 表格 / 代码渲染。
- DSH 思考区：普通聊天的 reasoning_content 以独立可折叠卡片显示；使用服务器真实返回数据。
- DSH Agent 活动卡：只展示 Agent SSE 实际发送的阶段字符串，不伪造工具调用 trace。
- DSH Composer：普通 / 联网 Agent 切换、深度思考开关、输入框、发送 / 停止状态。
- DSH 设置页：滑动 / 淡入转场、分组卡片、连接检测、服务端地址、安全说明和关于页面。
- 浅色主题与整体圆角视觉，不提供深色块主题。

旧 ConversationHomeScreen / ConversationDetailScreen 源码目前保留作历史实现和回退参照，但 AppRoot() 配对后的实际主流程已改为 DshWorkspaceScreen。

## 知行适配层：必须保留

界面整体移植不等于替换知行后端。下列架构继续保持：

- 配对：TokenStore / ConnectionStore。
- 认证：Android Keystore + AES-GCM 存储设备 Bearer token。
- 网络：通过既有 ServerApi 访问 FastAPI，不使用 DSH 的直连 OpenAI 客户端。
- 会话 / 消息：服务端 SQLite 是唯一权威历史数据源，客户端仅渲染接口返回内容。
- 普通聊天：既有 Chat Completions SSE、reasoning_delta、停止和历史恢复。
- Agent：既有独立 Agent SSE；搜索仍是 DeepSeek 云端 Web Tools，不宣称是手机本地执行。

本次没有修改 server/、server-android/ 或 API schema；Android Server App 0.4.0 与客户端 0.5.0 兼容。

## 不直接启用的 DSH 功能

当前知行后端还没有对应 API，因此移植外观时明确隐藏 / 不开放：

- 多 Provider / 模型枚举和客户端直连 API Key 设置。
- 图片 / 文件附件上传及 HTML 页面预览。
- 单条消息编辑、删除、重新生成、继续生成等远端操作。
- 会话置顶 / 重命名（后端暂时没有对应 API）。
- 真实 Token 计数 / 耗时、LaTeX 数学渲染等完整能力。

不把 DSH 的 OpenAiClient、SettingsStore、本地 ConversationStore 直接带入项目，防止绕过配对、服务端 Key 保管和 SQLite 历史边界。界面不显示无法工作的假按钮。

## CI 与版本

- 客户端：0.5.0 / versionCode 5。
- Android Client CI：https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50478998875 — success。
- 已通过：:app:testDebugUnitTest、:app:assembleDebug、Artifact 上传。
- Artifact：zhixing-ai-debug-apk，ID 17306127235，16,692,490 bytes；到期 2026-12-26T10:59:15Z。
- APK：https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50478998875/artifacts/17306127235。
- 更新范围仅客户端；0.4.0 图形化服务端不需要升级，无需清除数据或重新配对。

## 目标设备验收清单

- 竖屏 / 横屏下会话抽屉、列表与主消息区域布局。
- 搜索、新建、切换、删除和历史恢复。
- 软键盘弹出 / 收起时 Composer 位置和可点击区域。
- Markdown、代码高亮、表格与长消息阅读。
- reasoning 卡流式显示、正文到达后的折叠、停止后历史恢复。
- Agent 阶段卡和普通 / Agent 模式切换。
- 设置页连接测试、返回转场和重新配对流程。

CI 成功只证明自动化测试与构建通过，不代表上述目标设备项目已验收。


## 0.5.1 视觉一致性修正（CI 已通过）

用户展示 0.5.0 手机截图后认为默认 Material 控件观感过重。检查上游源码后，0.5.1 改为进一步移植 DSH 实际的定制实现：

- `ZhixingDshTheme.kt`：上游 DSH 固定 Light 色板 / Typography，避免跟随 OEM Dynamic Color。
- `DshCommon.kt`：上游 SmallIconButton、TypingDots、Pulse 动效的知行适配实现。
- Composer：改用紧凑圆角输入区域、BasicTextField、圆形发送 / 停止按钮；知行模式以 capsule 扩展，替代 Material FilterChip。
- Drawer：采用 DSH 的标题统计、设置快捷入口、新建按钮、条件搜索和 NavigationDrawerItem 布局。
- Message：调整为 DSH 用户气泡、Assistant 直接阅读式正文、独立 reasoning 区和轻量复制动作。

上游本身是 Jetpack Compose 原生项目，因此使用原生 Compose 并不是问题；关键是自定义色彩、组件尺寸、排版和交互实现要跟随上游，不能只套默认 Material 组件。

验证：Android Client Run #50488932635 success（单元测试 / Debug APK / Artifact 上传）。Artifact ID 17309528415，16,708,558 bytes；链接：
https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50488932635/artifacts/17309528415

服务端 API 未变化；0.4.0 图形服务端兼容 0.5.1 客户端。目标手机视觉验收未完成。


## 0.5.2 第二轮截图调整与验证

- 模式控制从 Composer 上方按钮行移到顶栏副标题下拉菜单，遵照上游 ChatScreen 的顶栏选择思路。
- Composer 恢复单行输入 + 44dp 圆形发送 / 停止按钮的上游布局。
- 欢迎页删除重复新建会话按钮；设置页使用 DSH section / small icon / text action 风格。
- CI Run #50494760698 success；单元测试、APK 构建、Artifact 上传和 cleanup 均通过。
- Artifact ID `17312293348`，16,709,661 bytes；下载：https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50494760698/artifacts/17312293348
- 真机验收尚待用户安装后提供截图。

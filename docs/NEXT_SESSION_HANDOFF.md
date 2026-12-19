# 下一步开发交接单

> 当前唯一接续点：在目标 Android 手机上验收客户端 0.5.4 的 SimpleChat v1.1.3 聊天视觉基线。自动化测试、Debug APK 构建、Artifact 上传和 CI cleanup 均已通过；真实设备视觉 / 交互验收尚未完成。完成这一轮之前，不开始本地搜索或 Agent Tool Registry 新主题。

## 仓库与版本

- 仓库：PaleSquire71029/zhixingaiapp，分支 main。
- 当前 Android 客户端：0.5.4 / versionCode 9。
- 当前图形化 Android 服务端：0.4.0。
- 本轮代码提交：60011121a875a7e861f64b8701a03f13dd790317。
- 服务端 API、SQLite schema、配对协议、设备令牌、普通 / Agent SSE 与 DeepSeek Key 保管没有变化；更新客户端不需要升级服务端、清库或重新配对。

## 0.5.4 自动化验证与 APK

- Android Client Run #50504042488：**success**。
- 已通过：:app:testDebugUnitTest、:app:assembleDebug、Artifact 上传及 CI cleanup。
- Artifact：zhixing-ai-debug-apk，ID 17316156899，16,732,864 bytes。
- SHA-256：92df9e4543e9b7761314b2d20ec7c4b81eaa76d7d2915748dae1fddc0fcd4de8。
- 下载：[0.5.4 客户端 APK Artifact ZIP](https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50504042488/artifacts/17316156899)。
- Artifact 到期：2026-12-26 UTC。

## UI 参考项目与版本锁定

- 项目：[Pokanshuu/Simple-Chat](https://github.com/Pokanshuu/Simple-Chat)。
- 用户设备 About 页面：版本 1.1.3 (16)，包名 com.simplechat.app。
- 源码标签：v1.1.3。
- 固定提交：ce0e5f830794d1708ad38a6c5bb13d748ffa8ce5。
- 授权：MIT，完整版权与许可声明见 docs/THIRD_PARTY_NOTICES.md。
- 不使用 v1.2.6 代替用户设备版本；主题色、排版、空态、顶栏、输入栏和气泡尺寸以 v1.1.3 源码为准。

## 0.5.4 已移植范围

- ZhixingSimpleChatTheme：固定 SimpleChat v1.1.3 浅色主题、字体缩放比例和文字层级；保留 ZhixingDshTheme 兼容入口及 DshMonoFamily 兼容别名。
- SimpleChatDesignTokens：记录页面边距、圆角、用户气泡形状和 v1.1.3 色板。
- 顶栏：56dp 单行布局；保留知行原有更多操作（Markdown 导出 / 删除当前会话）和新建入口。
- 空态：44dp 对话图标 + “一起对话，开始创作吧”，不再显示三张建议卡。
- Composer：白色圆角面板、轻描边与轻阴影；上方多行输入，下方 32dp 设置按钮、图标 + 箭头模式胶囊、语音和发送 / 停止。
- 用户消息：宽度上限 82%，14dp 横向、11dp 纵向内边距，SimpleChat 浅蓝气泡色与右下角收紧的圆角。
- 助手 Markdown、reasoning 卡、Agent 活动内容继续映射知行现有 ChatMessage 与 MarkdownText，不伪造 SimpleChat 自己的工具 / Provider 数据。

## 明确保留 / 尚未完整移植的部分

- 会话抽屉仍使用此前 DSH 风格 ModalDrawerSheet / NavigationDrawerItem 适配；尚未替换成 SimpleChat 自己的侧栏 / 会话树。
- Markdown block / inline / code / table renderer 仍使用知行原有渲染，不是 SimpleChat 的 Markdown 子系统。
- 助手思考卡和 Agent 活动内容使用知行服务端真实字段，不引入 SimpleChat 本地状态模型。
- SimpleChat 的 Room / DataStore / OpenRouter / DeepSeek Provider API / API Key 设置与本地会话历史未复制。
- 服务端不支持附件 API、分支 / 版本树、编辑重生成或上下文 Token 统计，故未开放这些按钮。
- Agent 搜索仍由 DeepSeek 云端 Web Tools 执行；手机本地搜索尚未实现。

## 目标手机验收清单

安装 0.5.4 后检查并提供首页、已有对话两张截图：

1. 首页空态是否为单图标 + 单句提示，留白是否自然。
2. 顶栏是否变成单行 56dp；会话长标题是否截断正常；抽屉、更多菜单、新建入口是否可点。
3. 用户气泡宽度、浅蓝色、圆角、文字行距是否贴近 SimpleChat v1.1.3。
4. 助手正文、Markdown、表格、代码块、reasoning 和 Agent 活动是否正常。
5. 输入面板是否有轻阴影和 24dp 圆角；多行输入、IME Send、设置按钮、模式胶囊、语音、发送 / 停止是否正常。
6. 键盘弹出后输入区是否保持可见；长消息滚动、流式自动跟随和回到底部是否仍正常。
7. 横屏 / 窄屏下没有控件重叠、横向溢出或底部按钮被系统导航栏遮挡。

只记录真实设备观察结果；CI 成功不等于真机视觉 / 性能验收完成。发现差异后按截图逐项修正。

## 后续方向（真机验收之后再开始）

先修正这轮真实设备差异，再按 docs/LOCAL_SEARCH_AND_WHITE_UI_PLAN.md 与 docs/LOCAL_AGENT_TOOLS_PLAN.md 继续手机本地搜索、通用 Tool Registry、权限 / 预算 / 审计和 Agent SSE 事件。S-010 DeepSeek 云端搜索继续作为已验证回退路径，不能声称已完成本地搜索。

# 下一步开发交接单

> 当前唯一接续点：在目标 Android 手机上验收客户端 0.5.5。SimpleChat v1.1.3 主聊天视觉已移植；本轮进一步修复右上角更多菜单、底部模式菜单和输入法弹出时输入栏的位置。Android 单元测试、Debug APK 构建、Artifact 上传与 CI cleanup 全部通过；设备上的视觉 / 键盘实际行为尚未验收。完成这一轮之前，不开始本地搜索或 Agent Tool Registry 新主题。

## 仓库与版本

- 仓库：PaleSquire71029/zhixingaiapp，分支 main。
- Android 客户端：0.5.5 / versionCode 10。
- 图形化 Android 服务端：0.4.0。
- 本轮代码提交：c3dcbdbb9eb320407ad3c067044683f231083a46。
- 服务端 API、SQLite schema、配对协议、Keystore token、普通 / Agent SSE 与 DeepSeek Key 保管没有变化；升级客户端不需要升级服务端、清库或重新配对。

## 0.5.5 自动化验证与 APK

- Android Client Run #50505688066：**success**。
- 已通过：:app:testDebugUnitTest、:app:assembleDebug、Artifact 上传及 CI cleanup。
- Artifact：zhixing-ai-debug-apk，ID 17316512899，16,738,880 bytes。
- SHA-256：8b7231caafefc42ee8dae0b11b6ce547cf2396461bb90588bde484964ef3e6dc。
- 下载：[0.5.5 客户端 APK Artifact ZIP](https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50505688066/artifacts/17316512899)。
- Artifact 到期：2026-12-26 UTC。

## 本轮修复内容

- 右上角更多菜单：改用共享 SimpleChatPopupCard / SimpleChatPopupItem，浅灰白背景、18dp 圆角、细描边、8dp 阴影和 56dp 菜单行；导出禁用状态、删除动作与确认流程保留。
- 底部模式菜单：使用相同浮层风格，宽 176dp，菜单项 52dp；普通对话、联网 Agent、深度思考动作不变，支持返回键 / 点击外部关闭。
- 输入栏位置：Manifest 为 MainActivity 设置 windowSoftInputMode=adjustResize；Composer 容器采用 navigationBarsPadding().imePadding()，输入法弹出时应将输入栏整体推到键盘上沿。
- 客户端 0.5.5 / versionCode 10；服务端 0.4.0 和数据协议没有改变。

## UI 参考项目与版本锁定

- 项目：[Pokanshuu/Simple-Chat](https://github.com/Pokanshuu/Simple-Chat)。
- 用户设备 About 页面：版本 1.1.3 (16)，包名 com.simplechat.app。
- 源码标签：v1.1.3；固定提交 ce0e5f830794d1708ad38a6c5bb13d748ffa8ce5。
- 授权：MIT；完整声明见 docs/THIRD_PARTY_NOTICES.md。

## 已移植范围与保留边界

- 主聊天顶栏、空态、用户气泡、输入面板和弹出菜单采用 SimpleChat v1.1.3 视觉基线。
- 会话抽屉仍使用此前 DSH 风格 ModalDrawerSheet / NavigationDrawerItem；Markdown / reasoning / Agent 活动继续使用知行现有渲染与数据模型。
- SimpleChat 自己的 Room / DataStore / Provider API / API Key / 本地会话层未引入。
- 附件 API、分支 / 版本树、编辑重生成、上下文 Token 统计不显示；Agent 搜索仍由 DeepSeek 云端 Web Tools 执行。

## 目标手机验收清单

安装 0.5.5 后检查：

1. 更多菜单是否变成浅灰白圆角浮层；空会话下导出项禁用，删除项可正常打开确认框。
2. 模式菜单是否使用同一套浮层，三种模式的状态与点击外部关闭是否正常。
3. 点入输入框后键盘弹出，输入栏应整体停在键盘上方，不能留在屏幕底部或被键盘遮挡。
4. 键盘收起后输入栏回到原底部位置，系统导航条不会覆盖面板。
5. 多行输入、IME Send、语音、发送 / 停止、普通聊天、Agent 和深度思考仍正常。
6. 横屏 / 窄屏没有控件重叠或横向溢出。

只记录真实设备观察结果；CI 成功不等于真机视觉 / 键盘行为验收完成。验收通过后再考虑继续移植 SimpleChat 侧栏 / Markdown 或推进本地搜索。

## 2026-12-20 真机反馈补充：0.5.5 模式菜单遮挡

用户已提供 0.5.5 实际聊天截图。截图确认：模式菜单的 SimpleChat 浮层样式已生效，但展开后覆盖了 Agent 活动卡片，导致活动内容被菜单挡住。此前交接单只把“菜单锚点 / 键盘避让”列为待验收；现在应将“模式菜单遮挡 Agent 活动卡片”提升为已复现的布局问题。

代码定位：
- `DshMobileComposer` 中模式胶囊位于底部 Composer 内部的 `Box`。
- `Popup(alignment = Alignment.BottomStart)` 以胶囊为锚点向上展开。
- 菜单包含普通对话、联网 Agent、分隔线、深度思考，整体高度约 176dp；当聊天内容紧贴 Composer 时会覆盖列表末端的 Agent 活动卡片。
- `DshWorkspaceScreen` 的 `Scaffold` bottomBar 仅为 Composer 预留布局高度；Popup 属于独立浮层，不会自动缩小聊天内容视口。因此这不是单纯提高 z-index 或更换背景色可以解决的问题。

下一步有限交付：修正模式菜单与聊天内容的空间关系，避免展开时遮挡 Agent 活动卡片；同时核对键盘打开时 Popup 的实际锚点与 IME / navigation bar insets。不要通过隐藏 Agent 活动卡片或删除模式项规避问题。修复后运行 `:app:testDebugUnitTest` 与 `:app:assembleDebug`，确认 Artifact 上传成功，再更新版本记录。当前 0.5.5 CI #50505688066 仍是旧版成功构建，不是该问题的修复验证。

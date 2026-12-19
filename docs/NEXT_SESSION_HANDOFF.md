# 下一步开发交接单

> 当前唯一接续点：在目标 Android 手机上验收客户端 0.5.3。该版本的单元测试、Debug APK 构建和 Artifact 上传已通过；真机视觉 / 交互验收尚未完成。完成验收前，不开始新的本地搜索 / 工具系统开发主题。

## 仓库与版本

- 仓库：PaleSquire71029/zhixingaiapp，分支 main。
- 当前客户端：0.5.3 / versionCode 8。
- 当前图形化 Android 服务端：0.4.0。
- 最新代码提交：282c816c6a3ceb0c7213fd719e780684b0d97dd4。
- 服务端 API、SQLite schema、配对协议、设备令牌和服务端 Key 保管没有变化；更新客户端不需要升级服务端、清库或重新配对。

## 0.5.3 自动化验证与 APK

- Android Client CI Run #50496969675：**success**。
- 已通过：:app:testDebugUnitTest、:app:assembleDebug、Artifact 上传及 CI cleanup。
- Artifact：zhixing-ai-debug-apk，ID 17312944190，16,729,333 bytes。
- 下载：[0.5.3 客户端 APK Artifact ZIP](https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50496969675/artifacts/17312944190)。
- Artifact 到期：2026-12-26 UTC。

## 本轮代码范围

- DshMobileUi.kt：新增 DSH 风格会话抽屉、Composer、消息行和欢迎页的知行适配实现。
- DshWorkspaceScreen.kt：实际主流程调用上述组件；语音输入把识别结果作为草稿，不直接发送。
- DshCommon.kt：小图标按钮采用 DSH 上游的 Material3 IconButton 行为。
- Composer 多行输入由固定高度改为 heightIn(min = 24.dp, max = 144.dp)，最多 6 行。
- 欢迎页恢复居中；消息区边距按 DSH 布局调整。
- 滚动跟随行为参考 DSH：用户停留在底部附近时跟随流式输出；用户主动向上阅读时不强制拉回，并提供回到底部入口。
- 客户端版本升至 0.5.3 / versionCode 8。

参考上游：adgry/dsh-mobile，MIT，固定参考提交 5a24137267d4d7b6d426f24f152baa2ef6ccf5b5。上游本身是 Compose 原生 Android 应用，因此本项目保留原生 Compose，不改用整页 WebView。

代码提交：
- d9dee2be87749b5f237e0ebda2df28e583fcad3a — 迁移 DSH 核心聊天组件。
- adedb636a6e3d56962c0e05b12a944eef8ac1725 — 修复 Composer 多行高度。
- 4a831c867c1bae1d79850ca49a03edeccb8c8973 — 欢迎页居中、滚动跟随 / 回到底部、版本更新。
- 282c816c6a3ceb0c7213fd719e780684b0d97dd4 — 补齐 DSH 抽屉 / 欢迎页图标导入。

## 目标手机验收清单

请安装 0.5.3 后依次核对：

1. 首次打开和已有配对：现有配对状态、会话列表和历史消息是否保留。
2. 欢迎页：图标、标题和建议问题是否整体居中，留白是否协调。
3. 抽屉：呼出 / 收起、新建、按标题搜索、切换、删除、刷新、设置入口。
4. 消息行：用户浅蓝气泡、助手阅读式正文、Markdown / 表格 / 代码、复制、reasoning 卡和 Agent 活动卡。
5. 输入区：单行起始高度、多行扩展、最大 6 行、IME Send、发送 / 停止按钮和语音识别。
6. 键盘与滚动：弹出 / 收起键盘时输入区无遮挡；流式生成时停留底部会自动跟随；上滑查看历史后不应被强拉回；回到底部按钮有效。
7. 普通聊天、联网 Agent、深度思考开关和设置页连接检测仍正常。
8. 横屏和窄屏抽屉没有明显错位、控件重叠或横向溢出。

只记录你真实观察到的设备结果；CI 通过不等于真机视觉 / 性能验收通过。若发现问题，提供对应页面截图，围绕具体差异修正。

## 已知能力边界

- 普通聊天与深度思考使用既有 ServerApi / SSE。
- 当前 Agent 联网搜索仍由 DeepSeek 云端 Web Tools 执行，尚不是手机本地搜索。
- 附件上传、模型 Provider 管理、单条消息编辑 / 删除 / 重生成、会话置顶 / 重命名、LaTeX 与真实 Token / 耗时统计尚未开放；不要增加无效控件。
- 本轮不修改服务端，也不升级服务端 0.4.0。

## 后续方向（设备验收后再开始）

下一开发主题为手机本地搜索 / 通用 Agent 工具体系：先按 docs/LOCAL_SEARCH_AND_WHITE_UI_PLAN.md 和 docs/LOCAL_AGENT_TOOLS_PLAN.md 重新核对 RustXNG / Websift 兼容性与许可证，再设计 Tool Registry、参数 schema、权限等级、预算、审计和 SSE 事件。S-010 云端搜索暂作可用回退，只有本地路径通过真实验收后才考虑切换。

## 开发恢复顺序

新会话从 README.md、本文件、docs/IMPLEMENTATION_STATUS.md、docs/IMPLEMENTATION_ROADMAP.md 和 docs/DEVELOPMENT_LOG.md 恢复上下文，并遵守 docs/DEVELOPMENT_PROTOCOL.md 的单步交付规则。

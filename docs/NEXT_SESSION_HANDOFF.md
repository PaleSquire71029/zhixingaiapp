# 下一步开发交接单

> 本文件只指定一个当前接续点。S-007、S-008、S-009 已关闭；S-010 云端托管联网搜索可用。当前唯一接续点为 S-011：Android DSH 风格响应式聊天工作区。不要预建后续编号。

## 当前快照

- 仓库：PaleSquire71029/zhixingaiapp；主分支 main，开始工作前必须重新获取 HEAD。
- 客户端：Kotlin + Jetpack Compose。
- 服务端：图形化 Android Server App（Chaquopy / FastAPI / SQLite）；Termux 为备用。
- DeepSeek 负责模型推理；S-010 搜索仍使用云端托管 Web Tools。
- Windows 7 64 位服务端延后。
- 学科、数学、拍照搜题和计算器 AI 仍留在 PaleSquire71029/zhixingapp。

## 已关闭阶段

- S-007：Android 会话 / 消息闭环和 App 重启恢复通过目标手机核心验收。
- S-008：图形化 Android 服务端 App 已由用户确认可用。
- S-009：普通 DeepSeek 聊天已由用户确认可用。
- S-010：只读联网 Agent、SSE、来源、停止和历史存储已实现并通过三类 CI；搜索 / 网页读取发生在 DeepSeek 云端。

## 当前唯一接续点：S-011 — DSH 风格响应式聊天工作区与会话侧栏

### 本步目标

把会话列表整合为聊天工作区侧栏，桌面 / 平板固定显示，手机抽屉呼出；同时将聊天页切换为白色 DSH 风格排版。只处理客户端，不改 Agent 服务端和工具系统。

### 已提交的界面行为

- 当前断点为 760dp：宽屏固定 292dp 左侧会话导航，右侧为聊天区域。
- 手机窄屏使用 Material 3 ModalNavigationDrawer；顶栏菜单按钮打开侧栏，选中会话或新建后自动收起。
- 会话侧栏包含品牌区、新建、按标题搜索、最近会话、删除和连接设置。
- 用户消息使用靠右浅蓝气泡；助手回答直接铺在白色阅读区。
- 输入区使用圆角输入卡，软键盘 / 系统导航栏弹出时自动避让。
- 普通对话 / 当前 Agent 联网模式复用既有接口；原 SSE、停止生成、历史恢复和设备认证不变。

### 范围边界

- 不修改 server/、server-android/ 或 ServerApi API 契约。
- 不把当前 Agent 模式描述成本地搜索；S-010 仍为 DeepSeek 云端托管搜索。
- 本步不是完整 DSH 功能。折叠思考、工具步骤卡、Token / 耗时摘要、Markdown / LaTeX 和模型选择尚未完成。
- 本步不处理服务端管理台改版或本地 Tool Registry。

### 验收标准

1. Android Client CI 的 :app:testDebugUnitTest 与 :app:assembleDebug 均成功。
2. APK Artifact 已上传并能从该次 Actions 下载。
3. 代码审查确认宽屏侧栏、窄屏抽屉、会话新建 / 搜索 / 切换 / 删除回归。
4. 目标手机分别验证竖屏抽屉、手势打开、切换会话后抽屉自动收起、键盘弹出 / 收起和底部输入区无遮挡。
5. 真机未验收前只记为 CI 已验证，不标记设备已验证。

## 后续方向（暂不编号）

S-011 关闭后，再根据目标手机反馈确定下一项有限交付。后续方向包括本地 Tool Registry 与多工具、RustXNG Android 兼容性验证、完整 DSH 工具活动 / 思考 UI、旧版知行 AI 后端管理台改版。不要提前生成 S-012 等微步骤。

## 每次接续固定流程

1. 重新获取 main 最新 HEAD。
2. 阅读 README.md、docs/DEVELOPMENT_PROTOCOL.md、本文件、docs/IMPLEMENTATION_STATUS.md、docs/IMPLEMENTATION_ROADMAP.md、docs/DEVELOPMENT_LOG.md。
3. 阅读本步涉及的客户端源码和 API 契约。
4. 只执行当前 S-011；完成后追加开发日志，更新状态 / 路线图 / 交接单。
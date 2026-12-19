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

## 当前唯一接续点：S-011 — DSH Mobile 原生聊天体验移植与验收

### 本步目标

在已提交的响应式侧栏基础上，将聊天正文、代码与表格、活动状态和输入区域改为 DSH Mobile 风格原生 Compose 组件；同时让普通聊天接收 DeepSeek 的真实 reasoning_content 并持久化。Agent 工具协议不在本步修改。

### 已提交的界面行为

- 当前断点为 760dp：宽屏固定 292dp 左侧会话导航，右侧为聊天区域。
- 手机窄屏使用 Material 3 ModalNavigationDrawer；顶栏菜单按钮打开侧栏，选中会话或新建后自动收起。
- 会话侧栏包含品牌区、新建、按标题搜索、最近会话、删除和连接设置。
- 用户消息使用靠右浅蓝气泡；助手回答直接铺在白色阅读区。
- 输入区使用圆角输入卡，软键盘 / 系统导航栏弹出时自动避让。
- 普通对话 / 当前 Agent 联网模式复用既有接口；原 SSE、停止生成、历史恢复和设备认证不变。

### 范围边界

- 普通聊天扩展 server/、ServerApi 和 SQLite 消息模型；Agent endpoint / 工具逻辑保持不变。server-android/ 需重新构建，因为通过 Chaquopy 打包同一份 server/ 源码。
- 不把当前 Agent 模式描述成本地搜索；S-010 仍为 DeepSeek 云端托管搜索。
- 第一批已新增 DSH Mobile 的 Markdown / 代码 / 表格渲染、Assistant 复制、Agent 活动卡与圆角 Composer。
- 首次 CI #50474752939 失败，原因是 Composer 漏导入 `heightIn`；修复提交 `32c8248` 后，CI #50475215528 success，Artifact ID 17304502578（16,593,540 bytes）。目标手机验收仍未进行。
- 普通聊天现已提交 reasoning_content：`thinking` 请求开关、`reasoning_delta` SSE、SQLite reasoning_content 列迁移与 Android 折叠展示。首轮测试失败均已修复。Server Tests #50476033092 28 passed；Android Client #50476175297 success；Android Server App #50476033046 success。0.4.0 客户端 Artifact ID 17304774247、服务端 Artifact ID 17305111658 均已上传。
- Agent 仍使用独立 Anthropic Messages / Web Tools API，思考保持关闭；活动卡只展示真实 stage，不显示虚假思考内容。
- 模型选择、附件、LaTeX、Token / 耗时仍无后端契约，不应显示假控件。
- Agent 活动卡仅展示现有 Agent SSE 的进度字符串，不是 DSH 原生工具 trace。
- 本步不处理服务端管理台改版或本地 Tool Registry。

### 验收标准

1. Android Client CI 的 :app:testDebugUnitTest 与 :app:assembleDebug 均成功。已由 Run #50475215528 验证。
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

## DSH Mobile UI 复用说明

- 组件源项目：[adgry/dsh-mobile](https://github.com/adgry/dsh-mobile)，MIT；适配文件在 android/app/src/main/java/us/zhixing/ai/ui/markdown/。
- 不复制其 OpenAI Client、SettingsStore 和本地会话数据库；请求继续通过知行 ServerApi 与配对 Bearer token。
- 阅读 docs/DSH_MOBILE_UI_INTEGRATION.md 和 docs/THIRD_PARTY_NOTICES.md。


## 0.4.0 双 APK 下载

- 客户端：Android CI #50476175297，Artifact ID 17304774247，16,600,491 bytes：https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50476175297/artifacts/17304774247
- 服务端：Android Server App CI #50476033046，Artifact ID 17305111658，29,880,498 bytes：https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50476033046/artifacts/17305111658
- 下载 Artifact ZIP，解压后安装 app-debug.apk。两个 Artifact 保留至 2026-12-26 UTC。

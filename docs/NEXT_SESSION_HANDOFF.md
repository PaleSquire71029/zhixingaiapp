# 下一步开发交接单

> 当前唯一接续点：完成客户端 0.5.1 的 Android CI，取得 APK 后再进行目标手机视觉验收。0.5.0 的真机截图已确认旧版本仍呈现默认 Material 组件观感，不可把它当作最终 DSH 视觉。

## 当前仓库快照

- 仓库：PaleSquire71029/zhixingaiapp；分支 main；开始工作前重新获取最新 HEAD。
- 客户端代码版本：0.5.1 / versionCode 6。
- 当前最后可构建 Artifact：0.5.0 / Artifact ID 17306127235；这是回退版本，不代表用户认可其 DSH 外观。
- 服务端：0.4.0 图形化 Android Server App；本轮客户端 UI 未修改 ServerApi 或服务端 schema。
- 搜索仍使用 DeepSeek 云端 Web Tools，尚非手机本地搜索。

## 用户反馈与正确理解

用户给出 0.5.0 主界面截图并指出“全是原生组件”。上游 `adgry/dsh-mobile` 实际也是 Kotlin / Jetpack Compose 原生 Android 项目，所以不能把“原生”理解为必须改用 WebView；问题是旧实现用默认 Material 3 外观重写了关键组件，没有忠实移植 DSH 的定制视觉和组件细节。

## 0.5.1 已提交的视觉修正

- 新增 `ui/theme/ZhixingDshTheme.kt`：固定 DSH light color scheme、typography、浅色系统栏。
- 新增 `ui/components/DshCommon.kt`：紧凑图标按钮、模式 capsule、打字点、呼吸效果。
- 重做 `DshComposer`：紧凑输入区域、BasicTextField、圆形发送 / 停止；模式 capsule 替代默认 FilterChip。
- 调整顶栏、会话抽屉、欢迎页、用户气泡、Assistant 正文与 reasoning 卡，使其遵循 DSH 对应源组件。
- 保持知行服务端 API、配对和 SQLite 历史边界不变；服务端 0.4.0 兼容。
- 客户端版本 0.5.1 / versionCode 6。

## 当前 CI 状态

- Android Client Run #50488598955：https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50488598955
- 当前最近读取结果为 in_progress，Gradle 测试 / assemble 步骤尚未结束。
- Artifact 尚未上传。不可提供新的 0.5.1 APK 下载地址，也不可称它已通过 CI。
- 后续首先查询 Run #50488598955；若失败，读 job logs，修复真实编译 / 测试错误并重新构建；成功后读取 Artifact ID 与过期时间并更新本文档。

## 目标手机验收标准

取得 0.5.1 Artifact 后，用户只需要升级客户端，0.4.0 服务端无需升级或重新配对。重点观察：
1. Composer 是否变为紧凑 DSH 输入器，默认 FilterChip / 大按钮观感是否消失。
2. 顶栏图标按钮、会话抽屉、欢迎页与消息正文是否与 DSH 上游视觉接近。
3. 普通 / Agent / 深度思考切换是否仍可用。
4. 输入法显示时 Composer 是否避让正常。
5. reasoning 展开 / 收起、Markdown / 代码 / 表格与 Agent 活动卡是否正常。

CI 成功不等于手机视觉验收成功。必须使用新截图决定是否需要进一步微调。

## 固定接续流程

1. 读取 main 最新 HEAD。
2. 阅读 README、docs/DEVELOPMENT_PROTOCOL.md、本文件、docs/IMPLEMENTATION_STATUS.md、docs/IMPLEMENTATION_ROADMAP.md、docs/DEVELOPMENT_LOG.md。
3. 先完成 0.5.1 CI；不要跳到本地搜索或服务端管理台。
4. 真机验收结束后，再确定下一项有限研发交付。

## DSH Mobile 来源

- https://github.com/adgry/dsh-mobile，MIT。
- 许可文本：docs/THIRD_PARTY_NOTICES.md。
- 详细适配边界：docs/DSH_MOBILE_UI_INTEGRATION.md。

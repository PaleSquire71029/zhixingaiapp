# 下一步开发交接单

> 当前唯一接续点：目标手机验收 0.5.1 的 DSH 视觉一致性修正。代码与 Android CI 已通过；0.5.0 的默认控件观感问题已针对上游 DSH 组件修正。

## 当前快照

- 仓库：`PaleSquire71029/zhixingaiapp`，分支 main；接手时重新读取最新 HEAD。
- 客户端：0.5.1 / versionCode 6，Kotlin + Jetpack Compose。
- 服务端：图形化 Android Server App 0.4.0；本次没有改服务端或 API。
- 用户已配对令牌、服务端 SQLite 会话 / 消息历史继续有效，不需要重新配对或清库。

## 0.5.1 本次实际修改

- 新增固定 DSH 色板 / typography / 系统栏：`ui/theme/ZhixingDshTheme.kt`。
- 新增 DSH 小图标按钮、模式 capsule、TypingDots 和 pulse 动效：`ui/components/DshCommon.kt`。
- Composer 改成紧凑 DSH 输入器；移除默认 Material FilterChip，模式开关使用 capsule。
- 顶栏、会话抽屉、欢迎页、用户消息气泡、Assistant 阅读式正文、reasoning 视觉进一步对齐 DSH 上游实现。
- DSH Mobile 上游本身也是 Kotlin / Compose 原生应用；不需要 WebView。重点是用它的定制主题和组件，不是默认 Material 控件拼装。

## CI 与 APK

- CI：[Android Client Run #50488932635](https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50488932635) — success。
- 已通过：`:app:testDebugUnitTest`、`:app:assembleDebug`、Artifact 上传。
- APK：[0.5.1 Artifact ZIP](https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50488932635/artifacts/17309528415)。
- Artifact ID：17309528415；16,708,558 bytes；到期 2026-12-26T12:45:54Z。
- 只需更新客户端；图形化服务端 0.4.0 可保持不动。

首轮 Run #50488598955 因漏导入 `Modifier.clip` 失败；提交 `7864a74f2555f2c631632014570d37a840e41192` 修复后，Run #50488932635 完整成功。

## 用户设备验收

安装 0.5.1 客户端后，提供新的主页面截图，检查：
1. Composer 是否紧凑，默认 FilterChip / 高大白色输入卡外观是否消失。
2. DSH 固定色板、排版、顶栏按钮、欢迎页和抽屉是否接近上游样式。
3. 普通 / Agent / 深度思考是否可切换，发送和停止仍正常。
4. 打开键盘时 Composer 是否无遮挡。
5. Assistant Markdown、代码 / 表格、reasoning 卡和 Agent 活动卡显示是否正常。

CI 成功不代表真机视觉验收已通过。根据新截图修正真实问题后，再关闭本轮验收并讨论下一项研发；不要提前增加 S-012 等微小编号。

## 固定接续流程

1. 获取 main 最新 HEAD。
2. 阅读 README、`docs/DEVELOPMENT_PROTOCOL.md`、本文件、`docs/IMPLEMENTATION_STATUS.md`、`docs/IMPLEMENTATION_ROADMAP.md`、`docs/DEVELOPMENT_LOG.md`。
3. 阅读 `DshWorkspaceScreen.kt`、`DshChatComponents.kt`、DSH theme / component 和 `ServerApi.kt`。
4. 先完成 0.5.1 手机视觉验收，不要跳到本地搜索或管理台。

## 来源 / 授权

- [adgry/dsh-mobile](https://github.com/adgry/dsh-mobile)，MIT。
- 许可与通知：`docs/THIRD_PARTY_NOTICES.md`。
- 移植边界：`docs/DSH_MOBILE_UI_INTEGRATION.md`。

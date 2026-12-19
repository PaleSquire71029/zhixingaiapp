# 下一步开发交接单

> 当前唯一接续点：确认 Android Client CI #50494476555 结果，成功后安装 0.5.2 并进行目标手机截图验收。此次是用户 0.5.1 截图反馈后的第三轮主界面校正，不能再把 0.5.1 当最终视觉版本。

## 当前版本 / 兼容性

- 仓库：PaleSquire71029/zhixingaiapp，main。
- 客户端：0.5.2 / versionCode 7。
- 服务端：图形化 Android Server App 0.4.0；本轮没有更改服务端 API、SQLite schema、配对和 token。
- 安装 0.5.2 只需更新客户端，不需要升级服务端 / 重新配对 / 清库。

## 0.5.2 按真机截图改动的内容

- 上游 DSH ChatScreen 的模式 / 模型选择区域在顶栏标题，Composer 本身没有模式胶囊行。因此将普通 / Agent / 深度思考选择从 Composer 移至顶栏副标题的下拉菜单。
- Composer 改为单行 DSH 布局：圆角输入面板 + 圆形发送 / 停止，去掉截图中占高度的模式胶囊行；支持 IME Send。
- WelcomePane 去掉重复的“新建对话”文字按钮，保持上游欢迎布局。
- Settings 进一步对齐上游 DSH Section、SmallIconButton 和轻量 TextButton。

## CI 状态

- Android Client Run #50494760698：**success**。
- 已通过：`:app:testDebugUnitTest`、`:app:assembleDebug`、Artifact 上传、CI cleanup。
- APK Artifact：ID `17312293348`，16,709,661 bytes，到期 `2026-12-26T13:46:43Z`。
- 下载：[0.5.2 客户端 Artifact ZIP](https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50494760698/artifacts/17312293348)。
- 首轮 #50494476555 因旧页面保留旧 Composer 参数失败；修复提交 `cd605a4881536a0f7e4f1e217d6570b4688d3cd7` 后，第二轮通过。

## 代码边界

- 客户端仍为 Kotlin + Jetpack Compose；DSH 上游本身也使用 Compose Material3，因此不以“去掉所有原生/Material 组件”作为目标。目标是移植 DSH 实际组件结构、尺寸、排版、行为。
- 服务端仍是 DeepSeek 推理和既有 Agent / SQLite / SSE 实现。
- 模式、API Key、模型配置不能绕过 ServerApi；模型密钥仍只保存在服务端。

## 设备验收

0.5.2 安装后核对：
1. 底部是否不再出现模式按钮行，输入区是否变为 DSH 单行结构。
2. 顶栏副标题是否可展开模式选择；三种模式仍可使用。
3. 欢迎页是否删除重复的新建对话按钮，整体留白 / 建议项是否接近上游。
4. 设置页返回 / 连接检测控件是否使用 DSH 轻量样式。
5. 键盘、发送 / 停止、历史消息和 reasoning 是否正常。

CI 通过不等于真机验收通过。必须等用户的新截图确认后再关闭本轮，不提前拆出新的小任务。

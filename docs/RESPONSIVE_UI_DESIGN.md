# 知行 AI：DSH Web UI 手机与 Pad 适配方案

> 修订：2026-12-23；以 DSH 0.3 Web Frontend 为基础，不再建设第二套完整 Compose 聊天 UI。

## 1. 设计基线
- DSH 官方 Web Frontend 是唯一主要聊天工作区。
- 白色 / 浅色知行主题，品牌蓝用于操作和选中态。
- 保留 DSH Session、Agent Activity、Tools、Models、Plugins 等真实交互。
- SimpleChat 的稳定列表、流式滚动和轻量 Composer 经验仅作性能参考。
- Android Compose 负责 App 外壳、权限、音频、文件与系统能力，不重复造聊天功能。

## 2. 手机
- 聊天单栏，会话抽屉 / 侧栏。
- Composer 固定在 IME 上方，菜单测量进布局，不遮挡消息。
- Agent 时间线默认折叠，工具细节由用户展开。
- Provider / Plugin / Settings 独立页面，不把所有选项塞进 Composer。
- AI 通话独立全屏入口。
- 横屏、键盘开合和窗口尺寸变化时保留 Session、草稿和滚动位置。

## 3. Pad / 大窗口
- Compact：单栏聊天 + 抽屉。
- Medium：会话列表 + 聊天双栏。
- Expanded：导航 / 会话 / 聊天三栏；Agent Inspector / Settings 作为可折叠面板。
- 适配分屏、自由窗口、外接键盘。
- 根据可用窗口宽度变化，不硬编码设备型号。

## 4. WebView / Host Bridge
- WebView 只加载随机 loopback DSH origin。
- 剪贴板、分享、文件、下载、麦克风和音频走单独 capability。
- 外部网址交给系统浏览器。
- 禁止任意 file URL、任意路径、任意 Intent、反射和 Shell。
- 正确处理 IME Insets、系统返回和状态栏 / 导航栏。
- Voice UI 只有 Android 权限通过后才能打开录音。

## 5. 性能和验收
- 每个流式 token 不触发整页滚动动画。
- 长代码 / 表格按需渲染；监控 WebView + Node + Tool + Voice 并发内存。
- 减少动态效果可以关闭高成本视觉。
- 手机竖屏 / 横屏、键盘、抽屉、Agent 详情、Voice Call。
- Pad 双栏 / 三栏、分屏和外接键盘。
- Runtime 崩溃恢复、WebView origin、文件选择、剪贴板、外链和麦克风权限。

# 知行 AI：DSH 0.3 Android Web Runtime 集成计划

> 修订日期：2026-12-23  
> 状态：规划；尚未集成到 APK。总架构见 docs/PROJECT_REARCHITECTURE_PLAN.md。

## 1. 目标

在唯一知行 AI APK 中运行 DSH 0.3 Web profile / 官方 Web Frontend。Android Host 管理 Node 子进程、WebView、Credential Vault、音频与 SAF。取消独立 Server App / Termux / FastAPI / Uvicorn / Chaquopy 作为日常产品依赖。SDK / headless profile 可用于测试，不是主聊天 UI 路径。

## 2. 固定版本

首轮评估锁定：
- DSH 0.3.0-rc.4
- Node 24.22.3
- pnpm 11.28.5
- arm64-v8a
- DSH 官方 Web profile

截至 2026-12-23，RC4 仍为预发布版；该 tag package manifest 要求 Node ^24.22.3 或 >=26.13.1。构建前若 stable 0.3.0 已发布，需比较 Plugin ABI、Provider 和 Web profile 后改锁 stable。旧 AndroidDSH DSH 0.2.0-rc.2 / Node 22.23.3 只作打包经验参考。

## 3. Android Host 结构

- MainActivity：WebView、启动 / 错误页面、主题和返回导航。
- RuntimeController：版本、随机端口、启动参数、health probe、日志脱敏和恢复。
- RuntimeService：仅托管本 APK 内长任务 / Voice 所需 Node 进程。
- WebViewClient：限制 origin、导航、下载和 file access。
- AndroidBridge：逐项 capability，拒绝任意 Intent / 反射 / 路径访问。
- CredentialVault：Android Keystore 加密 Provider Key，运行时 just-in-time 注入。
- MediaBridge：麦克风、AudioRecord / AudioTrack、Audio Focus、蓝牙。
- FileBridge：SAF URI 授权，不接受任意路径。

Runtime 只绑定随机 loopback 端口，不开放 LAN。Android Service 是一个 APK 的内部实现，不是另一个服务端 App。

## 4. Node 24 Android / bionic 适配

- 使用 Android / bionic ARM64 binary，不能使用 Linux glibc Node。
- 检查 jniLibs / nativeLibraryDir 和 Android 10+ executable restrictions。
- 对 DSH 0.3 实际 native modules 做清单，逐个验证加载、文件锁、信号、WebSocket、SQLite。
- 不沿用 DSH 0.2 原生模块清单。
- 首轮不打包 Bash、Python、PTY、远程桌面或无必要桌面 connector；若官方 Plugin Manager 依赖 pnpm / npm，保留经测试所需工具。
- Android patch set 单独维护并可针对固定 tag 重放。

## 5. Web UI / Provider / Plugin

- DSH Web Frontend 是唯一主聊天 UI；品牌主题优先通过 DSH theme / UI extension / Cordis UI plugin，避免大面积 fork。
- 通过 Provider Catalog 验证至少一个真实模型请求；R3 再覆盖多个厂商和协议。
- Credentials 必须走 Android Keystore Vault。若 DSH 默认凭证配置文件为明文落盘，必须替换存储适配。
- 使用官方 Plugin Manager，验证纯 JS Cordis 插件安装、加载、tool register、调用、disable / uninstall。
- Native / PTY / Shell 插件单独标记；不得承诺桌面插件普遍兼容。
- Android 缺少 bubblewrap / Landlock 的限制必须写清；danger-full-access 不等于沙箱隔离。

## 6. R1 自动化与真机验收

自动化验证：
- Node 版本与 ABI。
- Runtime 启停、崩溃、重启。
- Web health / assets。
- WebView origin、外链和 Bridge capability。
- 一个真实 Provider 请求、Session 持久化。
- Key 不出现在文件、Session 和日志。
- 最小纯 JS Cordis plugin load / dispose。

目标手机：
- 冷启动、热恢复、后台、系统回收。
- APK / 首次提取体积、冷启动、idle / 请求内存峰值。
- 长聊天 / Agent、温度和耗电。
- Runtime 崩溃后的可恢复状态。

通过标准：目标 arm64 Android 设备显示真实 DSH Web UI，完成一轮 Provider 对话并保存 Session，Runtime 停止 / 重启正常，安全边界通过，并记录资源数据。CI 不等于真机验收。

## 7. 风险停止条件

Node 24 / bionic、DSH Web profile 原生依赖、WebView 安全、Plugin Manager 依赖、Credential 明文存储、包体积和 RAM 都是 R1 必须验证的风险。遇到阻塞先报告根因和数据，再比较官方 SDK / headless 等替代方案，不默默退回旧 Compose / Server App。

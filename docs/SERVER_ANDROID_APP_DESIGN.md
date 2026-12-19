# 知行 AI 图形化 Android 服务端 App 设计与验收

## 目标

新增独立安装的 Android 服务端 App，替代用户手动保持 Termux 前台运行的方式。服务端 App 应以 Android 前台服务托管现有 Python / FastAPI / SQLite 服务，用户可以离开控制台页面，服务器继续在后台运行并通过常驻通知显示状态。

## 本次唯一交付：S-008

### 产品边界

- 独立 APK，独立 applicationId：`us.zhixing.ai.server`，应用名称“知行 AI 服务端”。
- 不改造、不替换现有聊天客户端 APK；聊天客户端继续使用 `http://127.0.0.1:8765`。
- 复用仓库 `server/app` 的 FastAPI / SQLite 实现，不另写一套重复 API。
- 使用 Chaquopy 将 Python 3.13、FastAPI、Pydantic 1.10.26、Uvicorn 打包进 APK，不再要求 Termux / pip / Rust。
- 服务器默认只绑定 `127.0.0.1`，不提供公网监听、端口映射或自动开放局域网开关。
- SQLite 放在服务端 App 自身私有文件目录，卸载服务端 App 会删除该目录；升级 App 保留数据。该目录与 Termux 私有目录隔离，不会自动迁移；但控制台提供数据库导入入口，可将 Termux 导出的 SQLite 文件安全复制到图形版目录，从而保留原设备令牌摘要、会话和消息。导入前必须停止 Termux 服务并保留原数据库备份。
- 服务端 App 不持有 DeepSeek Key；当前只承载现有本地 API / 配对 / 消息历史。
- Termux 方案保留为开发与故障排查备用路径。

### 界面范围

- 图形化服务控制台：运行状态、服务地址、端口、启动 / 停止。
- 启动成功后显示一次性 6 位配对码；提供复制地址 / 配对码。
- 显示服务运行说明和明确的错误状态，不把“按钮点击成功”误报为“服务已启动”。
- 提供“锁屏时保持 CPU 唤醒”选项；开启会增加耗电，默认关闭。
- 提供 Termux SQLite 导入入口：通过 Android 文件选择器导入；验证必需表和 SQLite integrity_check；替换前备份图形服务端现有数据库。
- 常驻通知显示服务器状态，并提供返回控制台与停止服务的操作。

### 后台运行与安全

- 用户必须从可见的控制台点击启动；不在后台偷偷拉起前台服务。
- 使用 Android Foreground Service，声明 `specialUse` 类型和明确 subtype；Android 13+ 请求通知权限。
- 服务启动后立即发布通知，再在工作线程初始化 Python / Uvicorn。
- 正常停止时请求 Uvicorn 优雅退出、释放可选 WakeLock、移除通知。
- 服务进程被系统强制结束、用户强制停止 App、设备重启及部分厂商电池管控仍可能中断服务；本次不承诺 7×24 永不掉线，也不自动重启设备重启后的服务。
- 不把前台服务描述为绝对保活。用户应在电池设置中允许后台活动；仅在确有锁屏服务需求时开启 CPU 唤醒锁。
- `specialUse` 的 Google Play 用途声明需经 Play Console 审核；测试 APK 可侧载，不保证商店审核结果。

### 技术架构

- 新工程目录：`server-android/`，独立 Gradle 根工程。
- Kotlin + Jetpack Compose 图形控制台。
- Chaquopy 17.2、Python 3.13、ARM64 与 x86_64 ABI。
- Chaquopy Python source set 直接引用仓库 `server/`，避免复制 FastAPI 源码。
- Python bridge：在后台线程运行 Uvicorn，提供 start / stop 方法及一次性配对码。
- Android 前台服务负责通知、生命周期、可选 PARTIAL_WAKE_LOCK 和状态发布。
- Android CI 同时构建原聊天客户端和新的服务端 APK；保留两份独立 Artifact。

## 完成条件

1. 新的服务端 App 工程及独立 Debug APK 能在 CI 成功构建。
2. APK 内包含 Python 3.13、FastAPI、Pydantic 1.10.26、Uvicorn，以及仓库当前 `server/app` 源码。
3. 控制台可以启动服务，并在服务确实监听成功后显示配对码和地址。
4. 点击停止或通知栏停止操作后，Uvicorn 退出且状态回到停止。
5. 服务在控制台退出 / 切换后台后由 Foreground Service 持续托管，通知显示运行状态。
6. 可以从 Termux 导入数据库；文件 schema 和完整性校验成功后才替换当前数据库；导入后原设备令牌和历史可被现有聊天客户端继续使用。
7. 现有聊天客户端不需要改地址、不需要重新配对流程改造；原 API 路径和 SQLite 语义保持兼容。
8. CI 增加 Python bridge 的静态语法检查和原服务端 API 测试；记录完整 CI 结果。
9. README、Termux 启动说明、开发日志、状态、路线图和交接单同步；明确 APK 下载方法和服务端数据位置。
10. 真机验收单独记录：安装服务端 APK、从 Termux 备份并导入数据库、启动、检查原令牌和历史继续可用、切后台、锁屏验证可选、通知栏停止。

## 不做

- 不接入 DeepSeek 聊天 / SSE、Agent、语音或 Pad UI。
- 不迁移学习 / 数学 / 计算器功能。
- 不做 Windows 服务端。
- 不增加公网 / 远程管理或开放 LAN 监听。
- 不承诺绕过用户强制停止、重启、厂商后台限制或系统资源回收。
- 不在本步骤后继续人为拆成无穷微步骤。

## 官方技术依据

- Chaquopy 17.2 支持 AGP 7.3–9.5、Python 3.13、arm64-v8a 与 x86_64；Android API 最低 24。
- Android 12+ 对从后台启动前台服务有限制，因此只由用户在可见控制台主动启动。
- Android 14+ 要求服务声明具体 FGS 类型和对应权限；本地服务器用途使用 specialUse，并提供 subtype 说明。

## 当前状态

设计已定，独立工程、Compose 控制台、Chaquopy Python bridge、前台服务、Termux SQLite 导入能力和 Python 生命周期测试已经提交。最终 Android Server App CI run #50458811790 success；Python bridge test 1 passed，Gradle APK 构建和 Artifact 上传成功；目标手机安装与后台验收未完成。

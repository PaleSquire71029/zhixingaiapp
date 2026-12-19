# 知行 AI：当前实现状态

> 最后更新：2026-12-19。状态只记录已提交代码与已验证事实，不把计划当作完成。

## 已写入仓库

- [x] Termux FastAPI 服务端目录与依赖清单。
- [x] SQLite 数据表：users、paired_devices、conversations、messages。
- [x] 5 分钟有效、单次使用的配对码。
- [x] 配对码 8 次错误尝试限制。
- [x] 设备随机令牌和服务端 SHA-256 摘要存储。
- [x] 健康检查、服务信息、配对、会话元数据接口。
- [x] Termux 启动脚本与启动文档。
- [x] pytest API 测试；GitHub Actions 最近一次结果为 **6 passed**。
- [x] Kotlin + Jetpack Compose Android 工程。
- [x] 客户端连接测试 / 配对 UI。
- [x] Android Keystore AES-GCM 设备令牌保存。
- [x] Android Debug 构建 GitHub Actions 工作流。
- [x] 服务端自动测试 GitHub Actions 工作流。

## 已验证 / 待设备验收

- [x] 服务端 API 自动测试：6 项通过（最新测试提交 8430b7a）。
- [ ] Android Debug APK 构建（GitHub Actions 当前正在运行，不能视为已通过）。
- [ ] 目标手机 Termux 实际启动。
- [ ] 手机 App 对 127.0.0.1 的实际连接与配对。
- [ ] 设备令牌重启后读取。
- [ ] SQLite 服务重启后数据保留（自动化测试已覆盖，真机还需确认运行目录）。

## 尚未实现

- [ ] DeepSeek 普通聊天和 SSE。
- [ ] 消息写入 / 完整历史闭环。
- [ ] Agent Runtime、工具注册和用户审批。
- [ ] DeepSeek ASR / TTS。
- [ ] 完整手机聊天 UI 与 Pad 双栏 / 三栏。
- [ ] 完整 Windows 服务端部署体验。

## 当前下一步

等 Android CI 返回构建结果，修复构建问题并产出 Debug APK；之后在目标手机上启动 Termux 服务端，完成 App 配对和健康检查真机验收。此阶段不需要用户在 Windows 7 上安装 Android Studio。

# 知行 AI：当前实现状态

> 最后更新：2026-12-19。状态只记录已提交代码与已验证事实，不把计划当作完成。

## 已写入仓库

- [x] Termux FastAPI 服务端目录与依赖清单。
- [x] SQLite 数据表：users、paired_devices、conversations、messages。
- [x] 一次性配对码（5 分钟有效、单次使用）。
- [x] 设备随机令牌和服务端 SHA-256 摘要存储。
- [x] 健康检查、服务信息、配对、会话元数据接口。
- [x] Termux 启动脚本与启动文档。
- [x] 基础 pytest API 测试。
- [x] Kotlin + Jetpack Compose Android 工程。
- [x] 客户端连接测试 / 配对 UI。
- [x] Android Keystore AES-GCM 设备令牌保存。
- [x] Android Debug 构建与服务端测试 GitHub Actions 工作流。

## 尚未验证

- [ ] GitHub Actions Android Debug 构建结果。
- [ ] GitHub Actions 服务端测试结果。
- [ ] 目标手机 Termux 实际启动。
- [ ] 手机 App 对 127.0.0.1 的实际连接与配对。
- [ ] 设备令牌重启后读取。
- [ ] SQLite 服务重启后数据保留。

## 尚未实现

- [ ] DeepSeek 普通聊天和 SSE。
- [ ] 消息写入 / 历史完整闭环。
- [ ] Agent Runtime、工具注册和用户审批。
- [ ] DeepSeek ASR / TTS。
- [ ] 完整手机聊天 UI 与 Pad 双栏 / 三栏。
- [ ] 完整 Windows 服务端部署体验。

## 当前下一步

先取得 GitHub Actions 结果；修复编译 / 测试失败后，安排 Termux 真机启动与 App 配对验收。此阶段不需要用户在 Windows 7 上安装 Android Studio，也不要求构建本地 APK。

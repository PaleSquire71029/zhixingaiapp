# 知行 AI：当前实现状态

> 最后更新：2026-12-19。状态只记录已提交代码与已验证事实，不把计划当作完成。

## 已实现并提交

- [x] Termux FastAPI 服务端目录、依赖和启动脚本。
- [x] SQLite 数据表：users、paired_devices、conversations、messages。
- [x] 6 位数字配对码：5 分钟有效、单次使用、8 次错误尝试后锁定。
- [x] 服务端生成设备令牌，只保存 SHA-256 摘要。
- [x] 健康检查、服务信息、配对、会话元数据接口。
- [x] 受设备令牌保护的用户消息写入 API：只保存 role=user，32 KiB UTF-8 上限。
- [x] 会话归属校验、空白内容和额外字段拒绝。
- [x] SQLite 数据跨服务实例保留与用户隔离测试。
- [x] Kotlin + Jetpack Compose Android 工程。
- [x] 客户端服务地址、健康检查和配对界面。
- [x] Android Keystore + AES-GCM 令牌加密存储。
- [x] Android Debug 构建工作流、Maven 镜像回退、构建重试和 APK Artifact 上传。
- [x] 仓库驱动开发协议、开发日志和下一步交接单。

## CI 已验证

| 工作流 | 结果 | 具体记录 |
|---|---|---|
| Server Tests | 成功 | **11 passed, 1 warning**；Run #50447455363 |
| Android CI | 成功 | Debug APK 构建与上传成功；Run #50445650249 |
| Android Artifact | 已上传 | `zhixing-ai-debug-apk`，9,063,251 bytes，保留 7 天 |

- Server Tests：https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50447455363
- Android CI：https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50445650249

## 已实现但待真机验收

- [ ] Termux 在目标 Android 手机中实际安装并启动。
- [ ] Termux 默认数据目录实际创建并能跨重启保留。
- [ ] Android App 连接同机 `127.0.0.1:8765`。
- [ ] App 提交一次性配对码并收到设备令牌。
- [ ] App 进程重启后可从 Android Keystore 解密并使用令牌。
- [ ] 目标手机的后台运行限制、电池优化行为已实际测试。

## 尚未实现

- [ ] Android 客户端会话列表、创建、删除和消息读写接入。
- [ ] DeepSeek 普通聊天、服务端密钥配置和 SSE。
- [ ] Agent Runtime、工具白名单、审批、事件恢复与取消。
- [ ] DeepSeek ASR / TTS 语音通话。
- [ ] 完整手机聊天 UI 与 Pad 双栏 / 三栏。
- [ ] 完整 Windows 服务端部署体验（按要求延后）。

## 下一步唯一入口

执行 `S-007 — Android 客户端本地会话与消息闭环`。完整目标、范围和验收标准见 `docs/NEXT_SESSION_HANDOFF.md`。

## 维护规则

每次只执行一个有限、可验收的交付步骤，不人为制造连续微任务。完成后必须先追加 `docs/DEVELOPMENT_LOG.md`，再更新本文件、`docs/IMPLEMENTATION_ROADMAP.md` 和 `docs/NEXT_SESSION_HANDOFF.md`。详细规则见 `docs/DEVELOPMENT_PROTOCOL.md`。

# 知行 AI：当前实现状态

> 最后更新：2026-12-23  
> 本文件区分旧架构事实与新架构规划，不把文档变更写成代码完成。

## 1. 新架构决定

用户要求把项目从客户端 + 独立服务端改为单 Android App，采用 DSH 0.3 和其完整聊天 UI，保留 AI 通话，并支持多个模型提供商。新总方案：docs/PROJECT_REARCHITECTURE_PLAN.md。

## 2. 新架构状态

| 项目 | 状态 | 事实 |
|---|---|---|
| 单 App 方向 | 文档已确定 | 尚未移除旧 Server App 依赖 |
| DSH 版本 | 已核对 | v0.3.0-rc.4，预发布 |
| Node / pnpm | 已核对 | Node 24.22.3；pnpm 11.28.5 |
| Android ARM64 Runtime | 未实现 | 需要 Node 24 / bionic spike |
| DSH Web Frontend | 未集成 | 当前 APK 仍使用旧 Compose UI |
| 多 Provider | 未实现 | 旧版本主要由 DeepSeek 驱动 |
| DSH Plugin Manager | 未集成 | 仅有架构和兼容策略 |
| AI 通话 | 规划中 | 原 Voice 需求保留；新多 Provider 状态机未实现 |
| SearchMob 单 APK | 未实现 | PR #9 集成的是旧 Server App；需要抽取核心 |
| Session 本地化 / 迁移 | 未实现 | 需要审计签名、Keystore 与 SQLite |
| Pad 新 UI | 未完成 | 已有适配目标，需以 DSH Web UI 实测 |

## 3. 旧双 App 已实现成果

以下仅描述旧版本：
- 旧 Client main 为 0.5.9 / versionCode 14。
- 旧独立 Server App main 为 0.4.3 / versionCode 7。
- 已有设备配对、FastAPI、SQLite、普通聊天 SSE、初版 Agent SSE 和服务端基础控制台。
- 旧客户端有部分 DSH / SimpleChat 风格 Compose 组件、Token usage、可关闭上下文面板、消息分享、代码块折叠和跨会话消息搜索。
- 用户曾确认普通聊天和早期联网 Agent 可用，图形服务端能够配对工作。
- 这些成果不代表新 DSH 0.3 单 App 架构已经实现。

## 4. 旧 PR 的处理

- PR #9：SearchMob 接入旧 Server App。单 App 方向下不应原样合并。保留 SearchMob 源码、AGPL 许可与适配记录供 R6 抽取。
- PR #10：从旧 DSH 0.2 SDK / 双 App 方案改为本次整体架构文档 PR。
- 旧服务端数据在迁移完成前保留；旧 Provider Key 不保证跨 App Keystore 迁移。

## 5. 新架构迁移风险

- 审计旧客户端 applicationId、签名和 Keystore；不能未经验证承诺覆盖升级保留所有数据。
- 旧服务端 Keystore 密钥不可直接由新 App 读取；需用户重新添加 Provider Key。
- DSH 0.3 Node 24 Android / bionic 兼容未验证。
- Web profile / WebView 安全 origin / Bridge 未验证。
- DSH credentials 持久化方式需要审计，不能默认允许明文 Key 文件。
- Android 插件不具备桌面级沙箱；必须严格限制权限。
- 运行时体积 / 内存 / 发热 / 耗电未测试。

## 6. 完成口径

规划中、实现中、CI 已验证、设备已验证必须分别标注。任何新阶段都需记录 commit、测试、Artifact、真机结果和遗留事项。

## 7. 当前唯一接续点

R1 — DSH 0.3.0-rc.4 + Node 24.22.3 的 ARM64 Android Runtime Spike。范围只包括 Web profile、WebView、一次真实 Provider 对话、Session 持久化、启停、资源和安全边界。

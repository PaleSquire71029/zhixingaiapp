# 知行 AI：单客户端重构路线图

> 修订日期：2026-12-23  
> 总架构：docs/PROJECT_REARCHITECTURE_PLAN.md  
> 原则：先验证底层 Runtime，每阶段有终点，不制造无限“下一步”。

## 产品里程碑

| 阶段 | 验收终点 | 状态 |
|---|---|---|
| R0 | 单 App / DSH 0.3 / 多 Provider / AI 通话和迁移的文档基线 | 文档候选已完成，待 PR 合并 |
| R1 | DSH 0.3 + Node24 ARM64 Runtime | 未开始 |
| R2 | DSH 官方 Web 聊天 UI 在单 APK 中运行 | 未开始 |
| R3 | 多 Provider 与 Keystore Credential Vault | 未开始 |
| R4 | 本机 Session 与旧历史迁移 | 未开始 |
| R5 | DSH Plugin Manager / Android 权限层 | 未开始 |
| R6 | SearchMob 和第一方本机工具 | 未开始 |
| R7 | AI 通话 V1 | 未开始 |
| R8 | 授权文件阅读 / 数据分析 | 未开始 |
| R9 | Pad / 性能 / 安全 / 发布 / 旧服务端退役 | 未开始 |

## R1 — 当前唯一下一步：DSH 0.3 Android Runtime Spike

### 范围
- 锁定 DSH 0.3.0-rc.4、Node 24.22.3、pnpm 11.28.5；如 stable 0.3.0 已发布，先比较并重新锁版。
- 目标 ABI 为 arm64-v8a。
- 验证 Android / bionic Node、DSH Web profile、Web assets 和 WebView。
- 在单 APK 内启动 / 停止 Node，WebView 只加载随机 loopback origin。
- 完成一次真实 Provider 请求和 Session 持久化。
- 记录 APK / 首次解压体积、冷启动、空闲 / 请求 RAM 峰值。
- 验证 Credential 数据不明文泄漏。

### 不在 R1
不实现完整 Provider 管理 UI、历史迁移、插件市场完整操作、SearchMob、AI 通话、文件 / 数据工具或 Pad 完整适配。

### 完成条件
目标 ARM64 Android 设备启动真实 DSH Web UI，完成一轮 Provider 请求并持久化 Session，Runtime 可正常停止 / 重启；WebView origin / Bridge 通过安全测试；资源数据达标。CI 与真机结果分开记录。

### 失败条件
Node / bionic 不兼容、Web profile 原生依赖无法适配、WebView 安全边界不可控、必须开放任意 Shell、Credential 无法安全管理，或资源不适合目标手机。失败后先提交证据和替代方案，不静默退回旧架构。

## 后续范围

- R2：完成 DSH Web Frontend 主界面、白色知行主题、手机抽屉 / Composer / Agent 轨迹与 Pad 多栏。
- R3：复用 DSH Provider Catalog，至少真实验证 DeepSeek + 两家其他 Provider、两种以上协议和自定义 endpoint；Key 走 Android Keystore。
- R4：审计旧 Client 签名 / applicationId；导入旧 Server SQLite；幂等校验；不迁移旧 App Key。
- R5：使用官方 Plugin Manager；纯 JS Cordis 插件安装、调用、禁用和卸载闭环；第三方安装确认与 Android 权限诊断。
- R6：从 PR #9 抽取 SearchMob 核心并遵守 AGPL；本机 Agent 自动调用；安全 web_fetch、date_time、calculator、unit_convert。
- R7：多轮 ASR → LLM → 流式 TTS，语音打断、音频焦点、蓝牙、来电与后台通知测试。
- R8：SAF 授权 PDF / DOCX / TXT / Markdown / CSV / JSON / XLSX 阅读与数据分析。
- R9：手机 / Pad、内存 / 耗电基准、备份 / 删除、WebView / 插件 / Provider 安全、历史迁移后旧 Server App 退役。

## 执行规则

- 每阶段单独 PR，记录范围、测试、真机 checklist 和不包含内容。
- 每步结束先追加 DEVELOPMENT_LOG，再更新状态 / 路线图 / 交接。
- 不一次性开发所有模块，也不将一个完整功能拆成无限小步骤。
- 未真机验证时不得标记为设备已验证。

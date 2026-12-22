# 知行 AI Android

**一个完整的 Android 通用 AI Agent 与 AI 通话应用。** 新架构采用 DeepSeek Harness（DSH）0.3 作为 Agent Runtime 和主要聊天界面，支持多模型 Provider、DSH 插件、本机工具和 AI 通话。用户只需安装一个知行 AI App，不再需要单独安装 / 启动知行 Server App。

> 仓库：PaleSquire71029/zhixingaiapp  
> 重规划日期：2026-12-23  
> 当前状态：**单客户端架构文档已规划；DSH 0.3 Runtime 尚未进入 APK。**

## 核心架构决定

- DSH：0.3.0-rc.4 作为当前评估基线（预发布版，构建前重新核对 stable）。
- Node：24.22.3；pnpm：11.28.5。旧 AndroidDSH Node 22.23.3 不适合 DSH 0.3。
- UI：DSH 官方 Web Frontend + Android WebView，不继续向 Compose 聊天页堆复杂功能。
- 产品：一个 Android APK；内部 Node / Android Service 只用于托管本机 Runtime，不是独立服务端。
- 模型：DeepSeek、OpenAI、Anthropic、Gemini、Kimi、GLM 和自定义兼容 API。
- Voice：保留全屏多轮 AI 通话，首发 ASR → LLM → 流式 TTS、可打断；Realtime 单独验证。
- Plugins：兼容 DSH Cordis / Bundle 和官方 Plugin Manager。
- Tools：SearchMob、日期、计算、单位、授权文件和网页读取在当前 App 内运行。

完整总方案：docs/PROJECT_REARCHITECTURE_PLAN.md。

## 版本核对

截至 2026-12-23，DSH 官方 0.3.0 系列最新可见版本为 v0.3.0-rc.4，仍是预发布版。该 Tag package.json 要求 Node ^24.22.3 或 >=26.13.1，并使用 pnpm 11.28.5。

- Releases：https://github.com/deepseek-ai/deepseek-harness/releases
- DSH 0.3.0-rc.4 manifest：https://github.com/deepseek-ai/deepseek-harness/blob/dsh-v0.3.0-rc.4/package.json
- Provider guide：https://github.com/deepseek-ai/deepseek-harness/blob/master/docs/user/guide/providers.md
- Android packaging reference：https://github.com/Windmill12/dsh-for-android

旧 AndroidDSH 是 DSH 0.2.0-rc.2 / Node 22.23.3，只用于 Android packaging 经验参考。

## 产品模块

| 模块 | 目标功能 |
|---|---|
| Chat | DSH 原生聊天、Markdown、代码、表格、流式和会话 |
| Agent | 计划、工具调用、活动轨迹、取消和恢复 |
| Models | 多 Provider、模型发现、自定义 endpoint、Keystore Key |
| Plugins | DSH Plugin Manager、Bundle、启停、更新与诊断 |
| Local Tools | 本机搜索、网页读取、日期、计算、单位、授权文件和数据分析 |
| AI Call | 全屏多轮语音、识别、播报、打断和 Provider 选择 |
| Responsive | 手机 / Pad 多栏、键盘和 WebView 系统桥接 |
| Data | 本机 Session、加密凭证、旧历史迁移、备份 / 清理 |

专业数学 / 化学、拍照搜题、作业辅导、学习版和计算器 AI 继续留在 PaleSquire71029/zhixingapp。

## 旧版本和迁移说明

旧 main 的客户端 0.5.9 / versionCode 14 与 Server App 0.4.3 / versionCode 7 描述旧双 App 架构，不能视为新架构 APK。旧 Server App 代码和历史数据库先作为迁移来源保留；确认迁移成功后再退役。

旧 PR #9 把 SearchMob 集成到独立 Server App；新架构不原样合并它，只抽取 SearchMob 引擎、许可证和来源记录。PR #10 已改为维护本次新架构文档。

## 新路线图

R0 文档架构重定；R1 DSH 0.3 + Node 24 ARM64 Runtime Spike；R2 DSH Web UI 单 APK 集成；R3 多 Provider；R4 本地 Session / 旧历史迁移；R5 Plugin Manager；R6 本机搜索和工具；R7 AI 通话；R8 文件 / 数据分析；R9 Pad、性能、安全、发布与旧 Server App 退役。

唯一接续点和验收要求见 docs/IMPLEMENTATION_ROADMAP.md 与 docs/NEXT_SESSION_HANDOFF.md。

## 下一步

R1：验证 DSH 0.3.0-rc.4 + Node 24.22.3 在 ARM64 Android 上启动真实 Web profile，完成一次模型请求、Session 持久化、停止 / 重启，并记录包体积、解压体积、启动耗时与内存。没有真机通过之前，不开始堆叠 Provider、Voice 和插件功能。

## 目录

- android/：现有 Android 工程，后续演进为唯一 App Host。
- server/、server-android/：旧架构 Legacy 代码，仅用于迁移和历史回归；暂不删除。
- docs/：产品边界、架构、语音、路线图、测试和开发交接。
- .github/workflows/：现有旧版 CI；新 Runtime Spike 将新增单 APK / Node / WebView 测试。

## 安全说明

- 本机 Agent Runtime 不表示模型离线；所选 Provider 会接收请求内容。
- 本机搜索仍需联网访问公开搜索源。
- Provider Key 使用 Android Keystore 保护，不写入 Session、日志或导出包。
- Android 插件不具备自动桌面级沙箱；第三方插件逐次确认，危险工具默认关闭。
- CI 成功不等于设备验收通过。

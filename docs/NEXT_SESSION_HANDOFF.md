# 下一会话开发交接单

> **唯一接续点：R1 — DSH 0.3.0-rc.4 + Node 24.22.3 Android ARM64 Web Runtime Spike。**  
> 当前重规划已提交文档候选；尚无新的 DSH Runtime / Web UI / 多 Provider / Voice APK。

## 仓库
- 仓库：PaleSquire71029/zhixingaiapp
- 默认分支：main
- 当前规划分支：docs/dsh-agent-runtime-plan
- PR #10：单 App DSH 0.3 架构文档 PR。
- PR #9：SearchMob 集成旧 Server App，已被单 App 方向取代，不原样合并；抽取搜索引擎用于 R6。
- 旧 main Client 0.5.9 / versionCode 14。
- 旧 main Server App 0.4.3 / versionCode 7。

## 必读
1. README.md
2. docs/DEVELOPMENT_PROTOCOL.md
3. docs/PROJECT_REARCHITECTURE_PLAN.md
4. docs/NEXT_SESSION_HANDOFF.md
5. docs/IMPLEMENTATION_STATUS.md
6. docs/IMPLEMENTATION_ROADMAP.md
7. docs/DEVELOPMENT_LOG.md
8. docs/DSH_AGENT_RUNTIME_INTEGRATION_PLAN.md
9. docs/PRODUCT_SCOPE_AND_REQUIREMENTS.md
10. docs/VOICE_CONVERSATION_PLAN.md
11. docs/RESPONSIVE_UI_DESIGN.md

## 架构决定
- 只保留一个 Android App，不再需要独立 Server App、Termux、服务地址和配对码。
- DSH 0.3.0-rc.4（若 stable 0.3.0 已发布则先比较）；Node 24.22.3；pnpm 11.28.5。
- DSH 官方 Web profile / Web Frontend + Android WebView 是主运行面和聊天 UI。
- Kotlin Host 管理同一 APK 内 Runtime、Keystore、音频、SAF 和通知。
- Provider 通过 DSH Catalog / Custom API 支持多家，不锁 DeepSeek。
- AI 通话保留：多轮轮次式 ASR → LLM → 分句流式 TTS、打断、回到聆听；Realtime 单独验收。
- DSH Cordis / Bundle / Plugin Manager 兼容；插件用户确认，Android 能力分级。
- SearchMob 从旧 PR #9 抽取；本地搜索仍需互联网。
- DSH Session 作为主历史；旧 Server SQLite 一次性迁移；旧 Server App Key 不迁移。

## R1 只做 Runtime Spike
1. 审计 applicationId、签名、Keystore alias、Gradle / NDK 和目标手机 ABI。
2. 锁 DSH / Node / pnpm；复核 stable 0.3.0。
3. 验证 Node 24 Android / bionic。
4. 启动最小 DSH Web profile 与官方 Web Frontend。
5. 单 APK Host / Service 启停 Node；WebView 只加载随机 loopback origin。
6. 完成一轮真实 Provider 请求、Session 持久化、停止 / 重启。
7. 输出 APK / 解压体积、启动时间、idle / 请求 RAM 和 Key 安全审计。
8. 跑 CI 后安排目标手机真机验收。

## R1 不做
不做完整 Provider 页面、历史全迁移、完整插件市场、SearchMob、本机工具、AI 通话、SAF 文件、Pad 完整适配或旧 Server App 删除。

## 风险
Node 24 / bionic、DSH Web profile 桌面依赖、native addons、WebView origin / Bridge、Provider Key 落盘、插件安全、包体积 / RAM / 耗电、旧数据库和 App 签名迁移。

R1 成功或阻塞都要追加 DEVELOPMENT_LOG，更新 STATUS / ROADMAP / HANDOFF，附 commit、CI、Artifact 和真机结果。未实测不得标记设备验收通过。

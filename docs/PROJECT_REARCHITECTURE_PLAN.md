# 知行 AI：单客户端 DSH 0.3、多模型与 AI 通话整体重构方案

> 决策日期：2026-12-23  
> 状态：架构与文档规划已确定；新 Runtime 尚未集成进 APK。本文是项目唯一总架构基线，取代旧双 App 方案。

## 0. 正式决定

1. 用户只安装和维护一个知行 AI Android App。不再要求单独安装知行 Server App、Termux、输入服务地址或配对码。
2. 采用 DSH 0.3 系列。当前核对的最新 0.3.0 系列 Tag 是 v0.3.0-rc.4，仍是预发布版。首轮锁定 DSH 0.3.0-rc.4、Node 24.22.3、pnpm 11.28.5；实际构建前重新检查 stable 0.3.0。
3. 主聊天 UI 使用 DSH 官方 Web Frontend / Web profile，通过 Android WebView 承载。停止继续把越来越复杂的 Agent、Provider、插件与语音界面堆进当前 Compose 聊天页。
4. Kotlin Android Host 只负责运行时生命周期、Keystore、麦克风 / 音频、SAF 文件选择、通知、分享和系统集成。
5. DSH Node 子进程与 Android Service 可作为同一 APK 的内部实现；WebView 与 Runtime 用受限的 loopback 连接，不开放 LAN / 公网。这不是独立服务端 App。
6. 模型不锁 DeepSeek。复用 DSH Provider Catalog、Models UI、模型发现和自定义 API；DeepSeek 只是一个可选服务商。
7. 保留 AI 通话为正式核心功能。首发多轮轮次式语音、流式 TTS、用户打断和连续聆听；ASR、LLM、TTS 可独立选择服务商。真正全双工 Realtime 另设阶段。
8. 支持 DSH 原生 Cordis Plugin / Bundle 和 Plugin Manager，插件安装、更新必须用户确认，诊断 Android ABI / Node / 权限兼容性。
9. SearchMob、本机网页读取、日期、计算、单位、用户授权文件和数据分析作为客户端内插件 / Host 能力。
10. 旧数据先迁移、旧服务端后退役。server / server-android 保留为 Legacy 迁移来源，暂不删除。

## 1. DSH 版本与运行时基线

截至 2026-12-23，官方 Releases 中最新可见 0.3.0 系列是 v0.3.0-rc.4（预发布）。该 Tag 根 package.json 的 Node engines 是 ^24.22.3 或 >=26.13.1，packageManager 是 pnpm 11.28.5。

首轮固定评估：
- DSH 0.3.0-rc.4
- Node 24.22.3
- pnpm 11.28.5
- Android ABI arm64-v8a
- 官方 Web profile / Web Frontend

旧 AndroidDSH 公开版使用 DSH 0.2.0-rc.2 / Node 22.23.3，只作为 Android 可执行文件打包、nativeLibraryDir、进程托管和 WebView 的经验参考；不得将旧 Node 22 与 DSH 0.3 混搭。

真正构建前重新核对 Releases。若 stable 0.3.0 已发布，先对比依赖、Provider、Plugin ABI 和 Web profile 后重新锁版。DSH、Node、pnpm、Cordis、native addons、Web assets 和 Android patch 作为一组固定。禁止使用浮动 latest。

## 2. 产品定位与范围

知行 AI 是 Android 通用 AI Agent 与语音助手，单 App 提供：
- 多 Provider 普通聊天、会话和模型选择。
- Agent 计划、多步骤工具调用、活动轨迹、取消和恢复。
- DSH 插件市场、安装、启停、升级、卸载和兼容性诊断。
- 本机搜索、网页读取、日期、计算、单位转换、文件和结构化数据。
- 全屏 AI 通话、多轮语音、转写、语音播报和打断。
- 手机 / Pad / 自由窗口响应式 UI。
- 本机 Session、加密凭证、历史迁移、备份和隐私控制。

专业数学 / 化学、函数绘图、拍照搜题、作业辅导、学习版和计算器 AI 继续留在 PaleSquire71029/zhixingapp，不在本仓库重复建设。

模型推理可以由云端 Provider 执行。Agent Runtime 在手机运行，不等于模型离线。只有设备实际本地推理的模型才可标记为本地模型。

## 3. 单 APK 目标架构

### Android Host（Kotlin）
MainActivity / WebView、Runtime Controller、同包 Foreground Service、Keystore Credential Vault、SAF 文件 Bridge、麦克风与音频 Bridge、通知和系统集成。

### DSH Runtime（Node 24）
DSH Agent Loop、Session、Provider Catalog、Cordis Tool Registry、Plugin Manager、Agent 轨迹和官方 Web profile。

### DSH Web Frontend
主聊天工作区、会话列表、Agent 活动、工具卡、Provider / Models、Plugins 和 Settings。UI 状态由 DSH 管理，不再建立第二套 Compose Agent Timeline。

### ZhiXing Cordis Plugins
Android Host Bridge、本机搜索、网页读取、日期、计算、单位、文件、数据分析和 AI 通话控制。

### 本地数据
DSH Session / trajectory 为聊天和 Agent 的主要数据源。知行仅保存必要的应用设置、语音偏好、凭证引用、迁移索引和插件专属元数据，避免双历史库。

### 日常使用移除项
不再依赖独立 Server App、Termux、FastAPI、Uvicorn、Chaquopy、服务地址、配对码、Bearer 设备配对和服务端管理台。SQLite 只作为同一 APK 内本机持久化的一种实现，不是远程后端。

## 4. DSH 聊天界面改造

- 主 UI 用 DSH Web Frontend，不在 Compose 重造聊天和 Agent 工具管理。
- 白色 / 浅色知行主题，保留 DSH 原生消息结构、Session、Agent 活动、工具调用、Provider、插件和设置。
- 优先使用 DSH 官方 Theme / UI extension / Cordis UI 插件；无法覆盖的移动适配才使用小范围 CSS patch，并记录上游版本。
- 手机：会话列表抽屉、聊天单栏、Composer 固定在 IME 上方、Agent 时间线折叠、弹层参与布局不遮挡内容。
- Pad：Medium 双栏；Expanded 导航 / 会话 / 聊天三栏，Agent Inspector 可折叠。
- WebView 只加载随机 loopback origin；外链交给系统浏览器；禁用任意 file URL、混合内容和未授权文件访问。
- Host Bridge 按 capability 逐项授权，不能暴露任意文件路径、反射、Intent 或 Shell。
- DSH Web profile 无法适配时必须先提交实际阻塞和对比方案，不得悄悄退回旧 Compose 聊天系统。

## 5. 多模型 Provider

复用 DSH Provider Catalog / Models UI，而不是维护长期过时的硬编码名单。首批验证目标：
- DeepSeek
- OpenAI
- Anthropic Claude
- Google Gemini
- Moonshot AI / Kimi
- Z.ai / GLM
- 固定 DSH Catalog 中其他服务商

自定义 Provider 首批协议目标：
- OpenAI Chat Completions
- OpenAI Responses
- Anthropic Messages
- Gemini API

用户可配置 Provider、Base URL、协议、Key 和模型 ID；支持模型发现或手动 ID；每个 Session 可选模型。兼容中转站、自托管服务和企业 Gateway，但每个 endpoint 都要单独测试。Provider 失败不能静默改发到另一厂商；切换模型前应提示上下文将发送至新服务商。

能力按每个具体模型 metadata 展示：上下文长度、最大输出、文本 / 图片、Tool Calling、Reasoning、Streaming、真实 Usage、Audio / Realtime。未知显示未知，不编造模型能力。

### Key 安全
Provider Key 由 Android Keystore-backed Credential Vault 加密保存。DSH 配置只存 opaque credential reference；请求发出时由 Host just-in-time 提供给 adapter。必须审计 DSH 默认 credentials 文件，若明文落盘就替换存储路径。Key 不进 Session、Prompt、日志、Crash report 或导出。旧 Server App Keystore 与新 App 隔离，旧 Key 不承诺自动迁移，用户需重新录入。

## 6. AI 通话

AI 通话是独立全屏多轮语音交流，不是语音输入按钮或简单朗读。

### V1 连续轮次通话
录音 / VAD 结束本轮 → 选定 ASR → 当前 DSH Session / Agent → 任意已配置的 Dialogue Provider → LLM 流式文本 → 分句 TTS → AudioTrack 播放 → 用户可打断 → 回到聆听。

保留旧 Voice 规划的录音音量反馈、识别文本、语音播报状态、静音、结束本轮、打断 AI、结束通话、文字 / 语音切换。用户可取消识别结果。Agent 执行工具时展示短进度，语音不朗读冗长内部细节。

### Provider 解耦
ASR：DeepSeek ASR、实测可用的本地 SenseVoice 或第三方识别插件。  
Dialogue：任意 DSH 文本 / 多模态模型 Provider。  
TTS：DeepSeek TTS、DSH TTS Provider 或第三方插件。  
Realtime：单独声明双向音频协议与能力。

ASR、LLM、TTS 可来自不同厂商。语音 Provider 不因聊天默认模型变化而静默切换。

### V2 真正 Realtime
只有服务商实际支持双向音频、增量转写、VAD、barge-in 和低延迟会话时才显示 Realtime；可评估 WebSocket / WebRTC、AEC、降噪和蓝牙音频。轮次式 ASR 不得标为全双工。

Android Host 管理麦克风权限、AudioRecord / AudioTrack、Audio Focus、蓝牙路由、来电中断和 microphone Foreground Service。原始录音默认不落盘；转写保留由用户控制。拒绝麦克风权限不影响文字聊天。

## 7. DSH 插件与本机工具

复用官方 Cordis Plugin / Bundle、Plugin Manager。兼容分级：
- A：纯 JS / TS、当前 DSH API：目标直接兼容，须 Android smoke test。
- B：普通 npm 依赖：检查 Node engine、安装脚本、文件系统与网络。
- C：Native addon / PTY / FFI / 系统命令：仅 Android ARM64 预编译或可维护 NDK 重建时支持。
- D：桌面 OS / IDE / 系统服务 / 不可用沙箱：默认不兼容，需 adapter。
- UI 插件可扩展 DSH Web Frontend；原生 Android 能力仍需 Host Bridge。

管理功能包含目录 / 市场浏览、元数据、许可证、来源、安装、启用 / 禁用、更新、卸载、冲突诊断、版本锁定和审计。安装 / 更新由用户确认；模型不能任意安装第三方 npm 包。

AndroidDSH 使用 danger-full-access 是因为 Android 缺少 bubblewrap / Landlock；这不是完整沙箱。插件应视为在知行 App 权限范围运行的代码。默认禁用 Shell、Terminal、任意代码、全盘访问和外部副作用。

首批本机工具：
- web_search：SearchMob 核心抽取至单 App，Agent 自动选择调用。
- web_fetch：严格 SSRF / DNS rebinding / redirect / 私网保护。
- date_time、calculator、unit_convert：确定性本机工具。
- file_read / file_search：仅 Android SAF 主动授权文件。
- data_analyze：用户选择的 CSV / JSON / XLSX。
- local_notes / reminders：后续阶段，写入需确认。

SearchMob 在手机本机执行，但仍联网访问公开搜索源。继续复用其 AGPL-3.0-or-later 代码必须保留许可证、修改源码与构建资料。

## 8. 旧版本数据迁移

1. 审计旧 Client applicationId、签名证书 / lineage、Keystore alias、SharedPreferences 和本地文件。
2. 尽量沿用旧客户端 applicationId / 签名，避免无故丢失用户数据；不能假设可以直接覆盖升级。
3. 旧 Server SQLite 通过用户明确启动旧服务的一次性导入或备份文件导入到 DSH Session。
4. 保留时间戳、角色、正文、可迁移 usage / sources；缺失 reasoning / tool trace 不编造。
5. 导入幂等，校验会话数 / 消息数 / 抽样摘要，用户确认后再清理旧数据。
6. 旧 Server App Keystore 的 Key 不跨 App 提取；新 Provider UI 重新输入。
7. 迁移通过前保留 server / server-android 旧目录；通过后再单独提交退役 PR。

## 9. 设备 / 资源与安全验收

目标先是 ARM64 Android 手机（现有 iQOO Neo5 活力版 / Android 14），同一 APK 后续适配 Pad。需要实测：
- Node 24 Android / bionic 与原生模块。
- Android 10+ 可执行文件限制、nativeLibraryDir / jniLibs。
- DSH Web profile、WebView、Plugin Manager 与 pnpm 链路。
- APK / 首次展开体积、冷启动时间、idle / 高负载 RAM、温度和耗电。
- WebView origin / Host Bridge、Provider Key 是否明文、插件权限边界。
- 语音权限、后台通话通知、蓝牙和来电。

旧 AndroidDSH 数百 MB 完整包不可直接照搬；首轮仅打包被验证必需的 Web profile / Runtime 组件。

## 10. 有限实施路线图

| 阶段 | 交付与完成条件 |
|---|---|
| R0 | 本次总架构、状态、路线图、交接统一；旧双 App 方案标为 Legacy |
| R1 | DSH 0.3 + Node 24 ARM64 Spike：真机启动 Web UI，一次 Provider 对话、Session 持久化、启停恢复、资源数据 |
| R2 | DSH 官方 Web 聊天 UI 单 APK 集成：手机 / Pad 基础适配、Agent 活动和 WebView 安全 |
| R3 | 多 Provider：至少 DeepSeek + 两个其他 Provider，至少两种协议；Keystore 凭证与会话级模型选择 |
| R4 | 本机 Session 和旧历史迁移：幂等、校验、Key 不迁移 |
| R5 | Plugin Manager：纯 JS Cordis 插件安装 / 调用 / disable / uninstall、用户确认和兼容诊断 |
| R6 | 第一方工具：SearchMob 自动调用、web_fetch、date_time、calculator、unit_convert |
| R7 | AI 通话 V1：ASR / LLM / 分句流式 TTS、多轮、打断、Audio Focus / 蓝牙 / 后台测试 |
| R8 | SAF 文件 / 数据分析：格式和大小约束、提示注入防护 |
| R9 | Pad、性能、安全、备份、发布、旧 Server App 退役 |

### R1 范围边界
仅验证 Node 24 / Android ARM64、DSH Web profile、WebView、一次 Provider 请求、Session、停启和资源。R1 不做 Provider 完整 UI、插件市场、SearchMob、Voice、文件、Pad 完整布局或旧数据迁移。

### R1 阻塞条件
Node / bionic 不兼容、Web profile 原生依赖无法适配、WebView origin 不安全、需要开放任意 Shell、Key 无法安全管理、包体积 / 内存 / 耗电明显不适合目标手机时，停止功能堆叠，提交证据与替代方案。不能默默退回旧架构。

## 11. 文档入口
总方案：本文件。  
Runtime 专项：docs/DSH_AGENT_RUNTIME_INTEGRATION_PLAN.md。  
产品范围：docs/PRODUCT_SCOPE_AND_REQUIREMENTS.md。  
AI 通话：docs/VOICE_CONVERSATION_PLAN.md。  
UI：docs/RESPONSIVE_UI_DESIGN.md。  
状态 / 路线图 / 唯一交接：docs/IMPLEMENTATION_STATUS.md、docs/IMPLEMENTATION_ROADMAP.md、docs/NEXT_SESSION_HANDOFF.md。

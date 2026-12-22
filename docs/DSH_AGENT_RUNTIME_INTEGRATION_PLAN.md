# 知行 AI：基于 DeepSeek Harness（DSH）的 Agent Runtime 集成方案

> 决策日期：2026-12-23  
> 状态：**架构决策已确定；Android Runtime 可行性验证尚未开始。**  
> 当前 S-017（内置 SearchMob）仍需目标手机验收；本计划不把 S-017 的 CI 成功视为真机通过。

## 1. 决策

知行 AI 不再从零维护自己的 Agent Loop / Tool Registry / 工具调用循环。**采用真正的 DeepSeek Harness（DSH）作为 Agent Runtime**，由 DSH 负责：

- Agent Loop、模型请求、工具调用循环和步骤状态。
- Cordis 插件式 Tool Registry、工具参数 Schema 校验、执行结果和生命周期。
- Agent / Session 管理、持久化轨迹、工具调用事件。
- DSH 原生的取消、权限 / 审批以及扩展点（仅开放知行明确允许的能力）。

知行继续负责：

- Android 客户端、SimpleChat 风格聊天 UI、设备配对 / Bearer 认证。
- 图形化 Android 服务端、DeepSeek Key 的 Android Keystore 保存和服务生命周期。
- 知行自己的会话入口、用户隔离、服务端 SQLite 投影、聊天 SSE 兼容层。
- 知行自己的工具插件与安全策略；兼容 DSH / Cordis Bundle 和 Plugin Manager；不直接暴露 DSH 默认的所有系统能力。

**不把 DSH 当成一个新的独立 App 安装，也不在本阶段整体替换知行客户端 UI。** DSH Runtime 作为现有图形化服务端 App 管理的内嵌运行时，和现有 Python FastAPI / SearchMob 一起由原来的 `ServerForegroundService` 管理；它是受管理的 Node 子进程，不是另一个 Android App 或另一条常驻通知。

## 2. 上游选择与版本锁定

### Android 运行时参考

- Android 移植项目：[Windmill12/dsh-for-android](https://github.com/Windmill12/dsh-for-android)，MIT。
- 参考发行版：`v0.2.0`，上游提交短 SHA `6c9a95e`。
- 其实际捆绑版本：DeepSeek Harness `0.2.0-rc.2`、Node.js `22.23.3`。
- 它已经解决 Android 可执行文件的关键问题：Node 以 `jniLibs` 原生库名打包到只读 `nativeLibraryDir`，运行时 JS 依赖解压到应用私有目录，由前台服务通过 `ProcessBuilder` 启动。
- 参考项目默认运行 `dsh --profile web`，WebView 展示 DSH 自带的 Web 前端；知行第一阶段不采用其整套 UI，只借鉴它的 Android Runtime 打包、二进制启动和生命周期管理。

### 为什么固定版本，不直接追最新 main

AndroidDSH 经过适配的版本锁定在 DSH `0.2.0-rc.2` / Node `22.23.3`。当前 DeepSeek Harness 主仓库的 CLI / profile / SDK 已继续演进，不能把最新主分支的包直接混入旧 Android 补丁。任何升级必须把 DSH、Node、原生模块、Cordis 插件和 Android patch 当作一个整体重新验证。

### 授权

- AndroidDSH 项目与 DeepSeek Harness 本体均为 MIT；仍需保留版权、许可证和源代码 provenance。
- AndroidDSH 完整发行包还包含 GNU bash / CPython readline 等 GPL-3.0-or-later 组件，以及 ripgrep、PCRE2、OpenSSL 等其他第三方组件。**不因上游 Android 项目是 MIT 就把整包都标成 MIT。**
- Runtime 精简时优先不打包不需要的 shell / Python / 终端能力；若某组件仍为 DSH 运行所必需，则保留对应源码、许可证、NOTICE 和构建材料。每个最终 APK 都要通过第三方许可证清单审查。

## 3. 选择 SDK / JSON-RPC 运行面，而不是复制一套 Agent Loop

DSH 官方 SDK 的运行方式是由 SDK Client 通过 stdin/stdout 上的 JSON-RPC 驱动 `dsh --profile sdk`；`Session.run()` 返回最终结果、运行事件和通知。这个接口比模拟 Chat Completions 的 `tool_calls` 更适合作为知行服务端的 Agent 边界。

**首选方案：**

1. Android Server App 携带适配 ARM64 Android 的 Node + DSH Runtime。
2. `ServerForegroundService` 启动、监控并停止 DSH 子进程；优雅停止后再强制结束超时的进程。
3. DSH 使用 SDK JSON-RPC profile，通过受控 stdin/stdout 协议接收 Agent 请求并输出事件。
4. Python FastAPI 继续作为知行设备认证和对外 API 入口；在 Chaquopy / Kotlin bridge 与 DSH 子进程之间建立有界 JSON-RPC 适配层。
5. 若 AndroidDSH 所固定版本不支持所需的 SDK JSON-RPC profile，则先以最小验证确定兼容的 DSH 版本或 profile；不得先写一个仿制 Agent Loop 来绕过。

DSH 的 Web profile 可以作为上游诊断 / 对照界面，但第一阶段不要求将完整 DSH Web 前端嵌进客户端。知行现有聊天界面保留，由后端事件适配层渲染真实 DSH Agent 活动。

## 4. 知行端整体结构

```
Android 客户端（现有 SimpleChat 风格界面）
    │ Bearer 认证 / 原有 Agent SSE
    ▼
图形化服务端 App
  ServerForegroundService
    ├─ Python FastAPI（会话权限、请求校验、SSE）
    ├─ LocalSearchBridge（已有 S-017 SearchMob 核心）
    └─ DSH Node 子进程（SDK JSON-RPC）
          │
          ├─ DSH Agent Loop / Session / Cordis Tool Registry
          │
          └─ 知行 Cordis 插件
               ├─ web_search ── 内部受认证 bridge ── LocalSearchBridge
               ├─ date_time ── 确定性本地时间工具
               ├─ calculator ── 安全表达式解析器
               ├─ unit_convert ── 确定性单位换算
               └─ web_fetch ── 后续接入受 SSRF 防护的网页读取
```

DSH 是单独的 Node 子进程，因此它不能假设自己可以直接调用 Android Kotlin 静态方法。知行工具插件通过仅绑定 `127.0.0.1` 的内部 bridge 调用 FastAPI / Kotlin 工具端；内部 bridge 使用服务启动时生成的随机进程内令牌，令牌不返回客户端、不落盘、不写日志。外部客户端仍只能走原配对 Bearer API。

## 5. Agent 模式与普通聊天的边界

- 普通聊天先保留现在的 DeepSeek 流式实现，不为了替换 Agent 引擎而重写普通聊天。
- Agent 模式的现有 `/api/v1/conversations/{id}/agent/stream` 入口保留认证、owner 检查和 SSE 契约；内部执行切换到 DSH。
- 模型可以在正常提问中自行决定何时调用 `web_search`，用户不再需要输入“本地搜索：”前缀。
- DSH 的云端 DeepSeek Web Search 默认不对知行 Agent 暴露，避免模型绕过手机本机 SearchMob。普通聊天的原行为不受影响。
- 本地搜索失败返回明确工具错误，不静默回退 DeepSeek 云端搜索。

## 6. 第一批知行工具与安全 allowlist

| 工具 | DSH 暴露名 | 第一阶段执行位置 | 约束 |
|---|---|---|---|
| 本地网页搜索 | `web_search` | 现有 SearchMob / LocalSearchBridge | 仅公共搜索源；关键词与结果数量限额；超时；不调用云端搜索 |
| 日期时间 | `date_time` | 知行本地工具 | 使用系统时钟和明确时区，不让模型猜今天日期 |
| 计算器 | `calculator` | 知行本地工具 | 结构化表达式解析；禁止 eval / 任意代码 |
| 单位换算 | `unit_convert` | 知行本地工具 | 白名单单位与确定性公式 |
| 网页读取 | `web_fetch` | S-020 后续步骤 | 必须自带 SSRF / DNS rebinding / redirect / 私网 / 元数据地址防护 |

DSH 的默认基础工具集包含 Shell、文件读写、Web、子 Agent、任务管理和插件管理等能力。知行通用助手第一版**不向模型暴露** bash / pwsh / terminal、任意文件写入、任意代码执行、插件自我安装 / 更新、无边界子 Agent 和默认云端搜索。不能仅依赖系统提示词说“不要执行”；必须通过 profile / Tool Registry allowlist 使工具本身不可见、不可调用。**这不等于知行不支持 DSH 插件**：插件由用户在服务端插件管理页面主动安装 / 启用 / 更新 / 卸载，作为部署管理操作执行，必须单独确认并留审计记录。

特别注意：DSH 基础 Web Fetch 的上游说明允许访问 loopback / private-network 地址，因此知行不能直接把默认 Fetch 工具开放给模型；必须实现并验证知行自己的安全 Fetch 工具。

## 7. 会话、数据与客户端事件兼容

- 每条知行 Agent 会话映射一个 DSH Session ID；映射与用户 / conversation owner 保存在知行 SQLite。
- DSH 自己的 Session log 保存 Agent 上下文、步骤和工具调用轨迹，是 Agent 恢复执行的来源。
- 知行 SQLite 保留用户可见消息和 UI 投影，供现有聊天历史 API / 客户端使用；投影必须可从 DSH 已持久化事件幂等重建，处理断流、服务崩溃和客户端重连，不把两套数据库当作两个独立上下文源。
- 不将 DSH Session ID 暴露给其他配对用户；每次恢复都验证 conversation owner。
- DSH `agent/step`、`tool/call`、`tool/result`、assistant stream、`turn/end` 等事件映射到现有 SSE 的 stage / delta / usage / completed / error 事件。工具调用应保留 call ID、工具名、状态、耗时与有界的结果摘要。
- 现有 SimpleChat 聊天列表、Composer、消息正文和 Agent 活动时间线继续工作；活动时间线改为显示 DSH 的真实工具调用，不伪造搜索步骤。

## 8. 凭证与运行限制

- DeepSeek Key 仍由 Android Keystore 加密保存；启动 DSH 时只通过服务端内存 / 受控环境注入给运行时，禁止写入 DSH profile、JSONL、SQLite、日志或客户端 SSE。
- DSH home 放在图形化服务端 App 私有目录；不申请“所有文件访问”作为通用 Agent 的默认条件。
- Agent 运行预算从当前产品需求出发设置硬限制：初始目标每个请求最多 4 个 DSH 模型步骤、8 次工具调用、最多 3 个并发只读工具、单工具 deadline、总运行 deadline 和输出字节上限。超限应得到可见错误，而不是无限递归。
- 用户点击停止时同时取消 DSH Agent、等待工具结束并回收子进程资源；服务端停止 / 销毁时完成所有 runtime teardown。
- SearchMob 仍需要互联网访问公开搜索源；“本地”指执行在手机，不代表离线。

## 9. Android 包体积与构建约束

AndroidDSH 0.2.0 的完整 ARM64 APK 约 277 MB，安装加首次运行时解压需要约 600 MB。上游源码构建说明还要求约 40 GB 空闲构建磁盘与约 26 GB 工具链，不能假设普通 GitHub Hosted Runner 不经优化就能完整构建。

知行不照搬完整 AndroidDSH APK。第一轮优先评估：
- 只构建 / 分发 ARM64 真机包（先覆盖 iQOO 等手机设备；x86_64 模拟器支持后置）。
- 不包含 DSH Web UI、bash、CPython、ripgrep、pnpm、终端等非必要组件，前提是选定的 DSH SDK profile 确实不需要它们；**若要支持官方 DSH 插件安装 / 管理，则必须保留经 Android 适配的 pnpm / 插件安装器与 Plugin Manager 管理能力**。
- 精简 Node + DSH 运行依赖，并以真实 Android arm64 设备启动 / Agent / 工具 / 停止测试确认。
- 大体积运行时作为校验过的构建输入或 CI Artifact 管理，不把数百 MB 的生成文件直接提交到 Git 源码仓库。
- 如果无法在可控磁盘、构建时间和包体积内满足稳定运行，先调整 profile / 运行时构成，不把它伪装成普通 Kotlin 依赖。

## 10. 分阶段实施（每步都必须有终点）

| 步骤 | 交付 | 通过条件 |
|---|---|---|
| S-018.1 | DSH ARM64 SDK Runtime 可行性 Spike | 使用固定 DSH / Node 组合成功启动 SDK JSON-RPC profile；完成一次真实流式请求、事件读取、Agent 关闭 / 再启动；无 Shell 工具暴露；记录 APK / 解压体积、启动时长、内存 |
| S-018.2 | Android 服务端托管 DSH Runtime | 同一 Foreground Service 管理 Python + DSH；进程故障可恢复；不新增第二通知 / 第二 App；Stop / Start 后 SDK 通道正常 |
| S-019.1 | Cordis 知行工具插件 | DSH Tool Registry 中注册 `web_search` / `date_time` / `calculator` / `unit_convert`；参数 Schema、输出结构、超时、取消和预算测试通过 |
| S-019.2 | Agent API / DSH Session 适配 | 现有 Agent SSE 入口切到 DSH；会话映射、历史恢复、用户隔离、断流重连、停止生成和真实 usage 通过 |
| S-019.3 | 自动本地搜索真机验收 | 普通提问无需前缀，模型能自主选择知行 `web_search`；结果回到模型后生成回答；不触发 DeepSeek 云端搜索；错误路径明确 |
| S-020 | 安全网页读取及扩展工具 | 实现受 SSRF 防护的 `web_fetch`，并在边界测试通过后加入文件读取 / 数据分析等授权工具 |
| S-021 | 工具管理与审计 | 服务端可管理工具开关 / 权限 / 限额；记录真实运行、调用状态和脱敏摘要；可诊断 DSH Runtime |

### S-018.1 失败判定

以下任一项失败，不进入功能堆叠：
- pinned DSH 与 Node Android ABI / bionic 不兼容。
- SDK JSON-RPC profile 不存在或无法稳定处理多个 Session / 流式事件。
- 精简 profile 仍不可避免地要求广泛 Shell / 文件权限。
- DSH 子进程无法由现有 Foreground Service 可靠停止 / 回收。
- 运行时体积或内存明显不适合目标手机。

遇到阻塞先读取真实构建 / 设备日志，明确是版本、原生模块、IPC、权限还是资源问题；不改成自研 Agent Loop 作为隐形回退。

## 11. 当前接续点

1. S-017 仍按 `https://github.com/PaleSquire71029/zhixingaiapp/blob/feat/s017-embedded-local-search/docs/S017_EMBEDDED_LOCAL_SEARCH_VALIDATION.md` 的清单等待目标手机真实公网搜索 / 生命周期验收，PR #9 未合并。
2. 在 S-017 通过后，开始 S-018.1：锁定 AndroidDSH / DSH / Node 版本，先做最小 SDK JSON-RPC 运行验证。
3. S-018.1 通过后才打包到知行 Server APK；不要先导入完整 DSH UI 或一整套默认高权限工具。
4. 普通聊天 API、现有 SimpleChat UI、设备配对、Key 保管和 Server SQLite 不因替换 Agent 引擎而重写。

## 12. 上游资料

- AndroidDSH（Android 打包参考，MIT）：https://github.com/Windmill12/dsh-for-android
- AndroidDSH v0.2.0 Release：https://github.com/Windmill12/dsh-for-android/releases/tag/v0.2.0
- DeepSeek Harness（Agent Runtime / Cordis）：https://github.com/deepseek-ai/deepseek-harness
- DSH 架构说明：https://github.com/deepseek-ai/deepseek-harness/blob/master/docs/architecture.md
- DSH Tool Authoring：https://github.com/deepseek-ai/deepseek-harness/blob/master/docs/cookbook/adding-a-tool.md
- DSH Python SDK / JSON-RPC：https://github.com/deepseek-ai/deepseek-harness/tree/master/python/sdk


## 13. DSH 插件兼容策略（正式需求）

知行采用 DSH Runtime 后，目标是兼容 DSH 插件生态，而不仅是让 DSH 内置工具可用。**保留 DSH 官方 Bundle / Cordis Plugin 格式与 Plugin Manager**；不另造知行私有插件格式，也不要求用户先安装独立 AndroidDSH。

### 13.1 插件管理能力

知行图形化服务端应提供 DSH 插件管理入口，底层复用对应固定版本的 DSH Plugin Manager / profile 操作，而不是手写 npm 安装器。

- 浏览 / 搜索插件市场及官方 Bundle 目录。
- 查看插件说明、作者、版本、源仓库 / npm 包、许可证、平台要求和依赖。
- 安装、启用、禁用、升级、卸载 DSH Bundle / Cordis Plugin。
- 查看当前 Profile 的已安装列表、启用状态、版本冲突、依赖缺失和 Android 不兼容原因。
- 插件安装 / 升级 / 卸载必须由用户从管理界面发起并确认；不允许模型在一次普通对话中自行安装任意 npm 包。
- 由 DSH 原生 profile / bundle layer 管理插件组合；对需要重载的变更，明确提示并通过受控 Runtime restart 生效。
- 安装与升级记录包名、固定版本、来源、完整性摘要、许可证、请求者、时间和结果。失败时保留当前可运行 Profile，不留下半写入配置。

### 13.2 兼容性等级

| 等级 | 插件类型 | 知行处理 |
|---|---|---|
| A | 标准 DSH Cordis Plugin / Bundle；纯 JS / TS；只依赖受支持的 DSH / Cordis API | 目标为直接兼容，仍需锁定 DSH 版本并通过 Android smoke test |
| B | 有 npm 依赖但无平台原生代码的插件 | 通常可兼容；检查 Node engine、依赖树、动态加载和安装脚本 |
| C | 依赖 Node native addon、PTY、FFI、系统命令或原生二进制的插件 | 仅在具备 Android ARM64 预编译包或 NDK 可重建、且不超出权限策略时支持；否则标记不兼容 |
| D | 依赖 Linux / macOS / Windows 特有 API、桌面 IDE、系统服务或不可用沙箱的插件 | 默认不兼容；需独立 Android adapter，不允许静默降级 |
| UI | DSH Web Frontend 的 UI / Settings / Tool Card 插件 | 后端工具能力可运行，但不保证自动出现在知行 SimpleChat UI；需经知行 SSE / 工具卡 adapter 映射，或在服务端插件管理页提供对应配置 UI |

### 13.3 Android 运行限制与安全要求

AndroidDSH 上游说明：其 Android Runtime 已为 DSH 插件管理准备 pnpm / npm / npx，并对 Node、koffi、node-pty、flock 和若干 DSH 原生加载路径做了 Android 适配；插件市场因此可以工作，但它不是“所有桌面插件自动兼容”的证明。

另一个重要限制：AndroidDSH 当前需要设置 `DSH_PERMISSION_MODE=danger-full-access`，因为 Android 环境缺少该上游沙箱模式依赖的 bubblewrap / Landlock。知行不能把这类运行环境宣传成桌面级隔离沙箱。

因此：
- 模型可见工具始终由 Agent preset / Tool Registry allowlist 决定；默认禁用 Shell、terminal、任意文件写入、任意代码执行、云端 Web Search 和模型自助插件管理。
- 插件管理器是受认证的管理员 / 设备所有者能力，不是普通模型工具。安装与启用第三方代码前必须明确确认并说明该插件会在 Android 服务端进程权限下运行。
- 第一阶段仅开放用户主动安装的、来源和许可证可审查、Android 兼容性明确的插件；未知作者 / 未知安装脚本 / 未锁定版本默认拒绝或提示风险。
- 不向第三方插件暴露 DeepSeek Key、配对令牌、内部 bridge token 或其他插件私有目录；凭证继续按最小范围注入。
- 文件工具只访问知行明确授权的工作区 / 文件；不默认授予全盘访问。
- 下载必须校验 registry integrity / lockfile，固定版本和完整依赖图；不在每次运行时自动更新插件。
- 对 DSH 原生插件和 Cordis lifecycle 使用官方接口；不 monkey-patch / 替换 DSH Tool Registry。

### 13.4 插件兼容实施和验收

在 S-018.1 Runtime Spike 成功后增加以下交付：
1. 验证官方 Plugin Manager 能在精简 Android ARM64 SDK profile 下启动、读取已安装清单和执行一次受控安装。
2. 用一个纯 JS DSH 工具插件做基准：模型能够看见工具 schema、调用插件、收到结构化结果；卸载插件后注册自动撤销。
3. 用一个带原生依赖的插件做兼容性探针，验证 Android ABI / 加载策略；探针失败不得影响纯 JS 插件与知行 Agent。
4. 验证用户确认、版本锁定、Profile 备份 / 回滚、运行时重启和审计记录。
5. 验证 DSH Web UI 插件不会被误认为自动兼容知行 SimpleChat；每种 UI 扩展必须有明确 adapter 或显示“不支持”。

**插件兼容不是“只要 npm install 成功就算通过”。** 每个插件要分别通过依赖解析、运行环境、工具注册、权限、UI 呈现（如适用）、重启 / 卸载和数据安全检查。

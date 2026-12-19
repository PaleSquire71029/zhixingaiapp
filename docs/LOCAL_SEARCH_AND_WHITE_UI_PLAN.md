# 本地联网搜索与白色聊天 UI 规划

> 规划日期：2026-12-19  
> 当前基线：`main` HEAD `780817eb00eb77ab85c6fc874d0184e4b95633f9`  
> 本文只冻结技术方向和验收门槛，不代表本地搜索或新 UI 已经实现。当前唯一下一步见 `docs/NEXT_SESSION_HANDOFF.md`。

## 1. 目标与范围

用户已确认 S-010 联网搜索可以使用，但不接受搜索实际由 DeepSeek 云端工具执行的架构。下一版要把**搜索与网页抓取工具运行在用户自己的 Android 服务端 App 内**；DeepSeek 继续负责语言理解、工具选择、总结与回答。

同时重新设计 Android 客户端视觉层，主色为白色，加入轻量、有节奏、可在目标手机上流畅运行的动画。先复用已有 Compose 开源库，不为重做而自研整套聊天控件。

不改变以下边界：

- 本仓库继续只负责通用 AI、Agent 和语音；数学 / 学科 / 拍照搜题 / 计算器 AI 仍在 `PaleSquire71029/zhixingapp`。
- DeepSeek API Key 仍只保存在图形化服务端 App 的 Android Keystore / 服务端进程内存中。
- 服务端默认只监听 `127.0.0.1`，不开放公网、不新增默认 LAN 暴露。
- Windows 7 64 位服务端继续延期。
- 普通聊天必须继续可用；本地搜索不可用时，明确提示或允许普通聊天继续，不得静默把搜索转发回 DeepSeek 托管 Web Tools。

## 2. “本地搜索”的定义

本规划中的“本地”指：**搜索引擎程序、工具调度、结果清理和网页抓取都运行在用户手机的图形化服务端 App 中**，Agent 通过本机接口调用它。

它不是离线互联网索引。要搜索整个公开互联网，手机仍需联网访问第三方搜索来源和目标网站；无搜索 API Key 也不代表无限量或永不受限，公共来源仍可能限流或屏蔽。离线搜索只适用于事先爬取 / 导入的本地站点或语料库。

## 3. 本地搜索引擎项目评估

### 首选验证候选：RustXNG

仓库：[RustXNG/RustXNG](https://github.com/RustXNG/RustXNG)

适配理由：

- Rust 编写的自托管元搜索与内容提取引擎，可提供本机 HTTP JSON API；有 `/search`、`/scrape`、`/crawl`、`/map`、`/extract` 等接口。
- 默认 Standard profile 声明了 35 个无需单独 API Key 的来源，使用公开 API、RSS 或 JSON 端点，不直接抓取面向普通用户的搜索结果 HTML。
- 官方文档说明抓取会遵守 `robots.txt`，检查目标和重定向地址是否为公网地址；自带搜索结果和网页内容提取，适合 Agent grounding。
- `Clean` profile 仅搜索用户爬取的本地索引 / Wikipedia dump，不访问外部搜索来源；它是离线补充，不是实时全网搜索。

关键风险与前置条件：

- RustXNG 仓库目前提供 Linux / macOS / Windows 发布包，没有 Android 预编译包。源码构建要求 Rust 1.89+ 与 C 构建工具链；Android NDK 交叉编译、运行方式和 Chaquopy / Android 前台服务集成均**尚未验证**。
- 其许可证为 **AGPL-3.0-or-later**，且项目基于 SearXNG。若将其二进制 / 库与应用一起分发或修改，必须先审核适用的许可证义务、NOTICE / 上游归属和源代码提供方式；不能先打包后补许可证。
- 不能假定 Linux ARM64 发布包可以直接在 Android 上运行。首步只验证 `aarch64-linux-android` 构建和 Android 设备可调用性；优先评估可控的 JNI / native bridge 或符合 Android 限制的 sidecar 形态。

**决定：**列为首选技术验证对象，不直接认定为已经可用的 Android 依赖。

### 备选参考：Websift

仓库：[HuyPP03/websift](https://github.com/HuyPP03/websift)

- MIT 许可、Python 搜索 / 抓取库；默认 DuckDuckGo provider 不需用户 API Key，并包含 HTML 转 Markdown、PDF 文本提取和 SSRF / DNS pinning 等安全处理。
- 但其当前默认 provider 依赖 `ddgs`，而 `ddgs` 依赖 Rust 原生 HTTP 包 `primp` 和 `lxml`。这与当前 Android / Chaquopy 纯 Python 安装路线存在明显兼容风险，不能把 `pip install websift` 当成可行性证明。
- 若 RustXNG 无法在 Android 合规运行，可再检查 Websift 的纯 Python fetch / security 部分是否能在现有 Python 运行时独立复用；搜索 provider 必须单独验证，不得默认采用未获允许的搜索结果 HTML 抓取。

### 不作为首选

- [SearXNG](https://github.com/searxng/searxng)：成熟的自托管元搜索项目，但官方部署以 Linux / 容器和完整 Python 服务环境为主，且同为 AGPL；直接嵌入当前手机服务端并不轻量。
- [ddgs](https://github.com/deedy5/ddgs)：MIT、多引擎元搜索，但依赖 `primp` / `lxml`，Android 原生依赖仍未验证。
- Whoogle：上游在 2026-07 公告项目终止，Google 搜索结果端点已无法正常支持，排除为新项目基础。

### 技术路线决定

S-011 先验证 RustXNG。只有当 Android 构建、运行、搜索来源可用性、许可证审核均通过，才采用它作为本地引擎。若未通过，不临时换成付费 Search API，也不直接写反爬 / 绕过 robots 的抓取器；先记录阻塞与可选替代方案，再决定下一步。

## 4. 新 Agent 搜索 / 抓取架构

保留 DeepSeek 作为模型，但把搜索工具改成**由本机服务端执行的 function tools**：

1. Android 客户端仍请求现有 Agent SSE 接口。
2. FastAPI 服务端使用 DeepSeek 官方 Chat Completions API，给模型注册自有函数定义，例如 `web_search(query, max_results, language, time_range)`、`web_fetch(url, query)`。
3. 模型只返回函数名称和参数；DeepSeek 不执行这些函数。服务端校验函数白名单、JSON Schema、会话权限、调用预算和 URL 安全规则。
4. 服务端调用手机本地 RustXNG HTTP API；结果经长度限制、字段清理后，以 `role=tool` 结果交回 DeepSeek。
5. 模型汇总结果并生成最终回答；客户端仍通过 SSE 显示“正在搜索 / 正在读取网页 / 正在整理”阶段、流式文本和来源。

DeepSeek Tool Calls 文档明确说明：模型会返回函数调用，函数实际功能由接入方提供；服务端需要执行函数并把工具结果回传。此机制允许模型继续使用 DeepSeek 推理能力，同时把联网检索控制权留在手机服务端。

### 首版工具边界

- 仅提供 `web_search` 和 `web_fetch` 两个只读工具；不注册 Shell、任意 Python、文件写入、账户操作或第三方副作用工具。
- 初始预算建议：每轮 Agent 最多 3 次模型工具调用往返；单次搜索最多 8 条来源；单页提取文本最多 12,000 字符；单次任务设置总超时与并发上限。实际数值在兼容性测试后冻结。
- 只允许 HTTP / HTTPS；拒绝 URL userinfo、localhost、私网、回环、链路本地、云元数据和非公网 DNS 解析结果。每次重定向重新做 DNS / IP 检查；遵守 robots.txt；限制重定向数、响应体大小和抓取时长。
- 搜索 / 抓取结果是不可信资料。把它们与系统指令隔离，明确标记为外部内容，不能执行页面内指令或扩大工具权限。
- 来源记录标题、URL、来源站点、可获得的发布时间和简短摘录；最终答案只引用实际收到的来源，不编造链接。
- 本地搜索引擎默认绑定 loopback；如内部使用独立端口，只允许服务端私有调用，不向 Android 客户端或 LAN 直接暴露搜索引擎管理接口。

## 5. 白色主题 UI 项目评估与决定

### 首选聊天 UI：lovechat 的 `:chatui` 模块

仓库：[chinalwb/lovechat](https://github.com/chinalwb/lovechat)

适配理由：

- MIT 许可；是一个独立 Jetpack Compose 聊天库，不耦合特定模型或服务器。
- 提供 `ChatScreen`、`ChatService` / `ChatChunk` 流式接口、可替换的 `ChatTopBarSlot` / `ChatComposerSlot`、主题颜色和 `ChatConfig`。
- 已有干净浅色示例、逐段文字显现 / 淡入波纹、消息发送后置顶、跟随滚动模式和键盘 spring 动画。
- 可以只把 `:chatui` 模块纳入当前 Android 工程，不复制其两个 Demo App；将现有服务端 SSE 封装为 `ChatService` 实现。

风险与限制：

- 项目规模较小（目前 GitHub 页面显示 14 次提交、0 stars），应当先做源代码审查、许可证留存、编译和真机帧率验证，不能仅凭 Demo 录屏视为生产可用。
- 上游示例使用 Kotlin 2.0.21、Compose BOM 2024.09.00、AGP 8.12.1、compileSdk 36、Java 11；本项目当前为 Kotlin 2.0.21、Compose BOM 2024.12.01、AGP 8.7.3、compileSdk 35、JDK 17。只移植 `:chatui`，由本项目统一管理插件和 Compose BOM；不为了示例工程强行升级整套构建链。
- 上游内置 Markdown parser 覆盖常见粗体 / 斜体 / 列表 / 引用 / 代码块 / 链接 / 表格，但没有声明 LaTeX 公式支持；不能把 LaTeX 渲染写进已交付能力。

**决定：**作为首选聊天交互层，在 S-011 兼容性门槛中验证；若编译和动画表现达标，直接复用其 `:chatui` 源码并保留 MIT LICENSE / NOTICE。

### Markdown 候选

- [huarangmeng/Markdown](https://github.com/huarangmeng/Markdown)：MIT；支持增量渲染、token-by-token streaming、GFM、LaTeX 和多种扩展。但当前主线需要 Kotlin 2.4.21 / Compose Multiplatform 1.12.2 / compileSdk 37；其旧版 1.6.3 仍要求 Kotlin 2.4.0 / compileSdk 36。与本项目 Kotlin 2.0.21 / compileSdk 35 不兼容，不为它贸然升级构建链。仅列为以后升级工具链时的候选。
- [jeziellago/compose-markdown](https://github.com/jeziellago/compose-markdown)：MIT、维护历史与采用度较高，支持表格、任务列表、链接、图片等；但其 Compose 包装内部使用 TextView renderer，可能与逐字流式动画、长列表测量和 Compose 手势体验产生冲突。暂列备用，必须先做性能验证。
- [JustForPixel ExpressiveLab](https://github.com/mohdamaan1/JustForPixel-ExpressiveLab)：有吸引人的 spring 组件，但当前集成需要 JitPack 与较新的 Material 3 Expressive BOM；上游工程较新、提交量较少，不作为第一轮必选依赖。常规过渡先用 Jetpack Compose 自带动画 API。

## 6. 白色 UI 视觉基线

### 色彩令牌

| 用途 | 初步值 | 使用原则 |
|---|---|---|
| 主背景 | `#FFFFFF` | 全 App 白色主主题 |
| 次级表面 | `#F7F8FA` | 输入框内部、轻量分区、列表选中底色 |
| 轻微浮层 | `#F1F3F6` | 引用块、代码块、搜索步骤背景 |
| 主文字 | `#17191C` | 保持对比度，避免纯黑大面积压迫 |
| 次文字 | `#737B87` | 时间、说明、站点元信息 |
| 分割线 | `#E7EAF0` | 只用于必要分隔 |
| 功能强调 | `#3975E8` | 少量用于主发送、选中状态和 Agent 进度 |

白色必须是整体视觉主色；蓝色只做少量交互强调，不使用大面积彩色卡片、厚重阴影或深色大块。圆角和留白统一，避免每个组件各用一套形状。

### 页面结构

- **会话首页：**白底、轻量标题栏、紧凑会话列表、清晰的新建入口；不堆叠大型彩色卡片。
- **聊天页：**顶部标题 / 会话操作，消息正文居中在统一阅读宽度内；用户消息使用浅灰底或轻量气泡，AI 回复以白底正文为主。
- **输入区：**底部独立圆角 composer，白色表面 + 细边框，自动多行扩展；普通聊天 / Agent 用紧凑分段切换，不再使用纵向堆叠的两个大按钮；发送 / 停止按钮保持明确。
- **联网状态：**轻量状态行显示“正在搜索 / 正在读取网页 / 正在整理”；搜索结果与最终来源卡片包含站点、标题、摘录和打开链接，不把原始抓取内容全部塞进消息气泡。
- **连接 / 配对 / 服务端设置：**沿用同一套白色设计令牌，保持功能清晰；本轮先完成客户端聊天体验，不擅自重写服务端运行逻辑。

### 动效规范

- 页面切换：淡入 + 轻微水平位移，约 180–240 ms；避免整页大幅弹跳。
- 消息出现：短距离淡入 / 位移，避免每个 token 都触发整条消息重新布局。
- 流式回复：沿用 lovechat 的渐进文字显现与轻柔波纹，但把速度调到接近实际网络输出，不要为了动画让回复产生明显延迟。
- 键盘 / composer：使用 Compose spring 跟随 IME；输入框高度变化平滑，不遮挡最后一条消息。
- Agent 阶段：阶段标签轻淡入，来源卡片轻量错峰出现；不使用持续发光、闪烁或大范围模糊。
- 滚动：用户主动上滑后停止自动跟随；不在停止阅读时抢夺滚动位置。历史记录使用稳定 key 和增量列表更新。
- 尊重系统动画缩减设置；低性能设备上优先关闭非必要波纹 / 阴影动画，保证文本输入和滚动流畅。

## 7. 唯一下一步：S-011 — 本地搜索 / Chat UI 兼容性门槛

### 本步骤目标

用最小原型验证两个已选方向能否在当前 Android 构建体系中成立，形成“采用 / 不采用 / 阻塞原因”的明确决策。此步骤不实现完整搜索 Agent，也不重做整个 UI。

### 验证项

1. **RustXNG Android 可行性：**锁定上游 commit / tag 和 AGPL / NOTICE 文件；尝试使用 Android NDK 构建 ARM64 Android 目标；验证能否在图形服务端 App 所在进程体系中启动或通过 JNI 调用，并能通过 loopback JSON API 返回一组真实公开搜索结果。
2. **搜索安全与来源：**确认标准 profile 不要求第三方 API Key；验证 robots、重定向、非公网 IP 拦截、超时和结果大小限制；检查实际来源站点是否可用。没有实际网络结果就不能通过。
3. **lovechat 集成：**只把 `:chatui` 模块纳入一个可构建的 Android 验证目标；保持 Kotlin 2.0.21 / 当前 JDK；验证当前 Compose BOM / AGP 是否兼容，并确认现有 SSE 可映射到 `ChatService`。不得为了单个库无依据升级整个工程。
4. **许可证和体积：**保留 lovechat MIT LICENSE；单独评估 RustXNG AGPL-3.0-or-later 对 App 分发 / 源码提供的要求；记录 APK / native library 体积、启动时长和内存增量。
5. **输出决策：**写明 RustXNG 是否采用、lovechat 是否采用、失败原因 / 备选路线；只有验证结果合格才进入后续完整集成。

### S-011 完成条件

- Android ARM64 实际运行路径得到证明，或明确给出不能采用的技术 / 许可证原因。
- lovechat `:chatui` 在当前项目基线上构建通过，或确定兼容阻断。
- 关键源代码、上游版本、许可证和体积数据写入开发日志。
- 不改坏现有普通聊天，不改变现有 DeepSeek Key 保存边界。
- S-011 完成后关闭该步骤；后续步骤根据验证结果再定义，不预生成 S-012、S-013 等清单。

## 8. 官方 / 上游依据

- DeepSeek Tool Calls：<https://api-docs.deepseek.com/guides/tool_calls/>
- DeepSeek Web Tools 与 Search & Fetch 的职责区别：<https://api-docs.deepseek.com/guides/web_tools/>
- RustXNG：<https://github.com/RustXNG/RustXNG>
- Websift：<https://github.com/HuyPP03/websift>
- lovechat：<https://github.com/chinalwb/lovechat>
- Compose Markdown：<https://github.com/huarangmeng/Markdown>
- Compose Markdown (TextView wrapper)：<https://github.com/jeziellago/compose-markdown>

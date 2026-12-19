# 下一步开发交接单

> 本文件只指定一个当前接续点。S-007、S-008、S-009 已关闭；S-010 首版托管联网搜索由用户确认可用，但搜索仍由 DeepSeek 服务端执行。当前唯一下一步是 S-011：本地搜索引擎与白色 Compose 聊天 UI 的兼容性验证。不要预建 S-012、S-013 等步骤。

## 当前快照

- 仓库：`PaleSquire71029/zhixingaiapp`
- 主分支：`main`；每次开始必须重新获取最新 HEAD。
- 产品：独立通用 AI / Agent / AI 语音 Android 应用。
- 运行路线：原生 Android 客户端 + 图形化 Android 服务端 App（Chaquopy / FastAPI / SQLite）；Termux 为备用宿主。
- DeepSeek 继续负责模型推理；本地搜索引擎目标是运行在用户手机服务端，不再把搜索 / 抓取委托给 DeepSeek Web Tools。
- Windows 7 64 位完整服务端延后。
- 数学、学科、拍照搜题、学习版和计算器 AI 全部留在 `PaleSquire71029/zhixingapp`。

## 已关闭阶段

- S-007：Android 会话 / 消息闭环通过目标手机核心验收，重启后配对和历史恢复正常。
- S-008：独立图形化 Android 服务端 App 已由用户确认可用。
- S-009：普通 DeepSeek AI 聊天可用，用户确认并关闭。
- S-010：首版只读联网 Agent 代码与三类 CI 完成；用户确认联网搜索能用，但当前使用 DeepSeek provider-managed `deepseek_web_search` / `deepseek_read_url`，所以实际搜索与网页读取仍由 DeepSeek 服务端执行。它保留为当前版本可用路径 / 回退，不满足新的“搜索工具运行在手机本地”目标。

## 当前唯一接续点：S-011 — 本地搜索 / Chat UI 兼容性门槛

详细方案与项目评估见 [LOCAL_SEARCH_AND_WHITE_UI_PLAN.md](LOCAL_SEARCH_AND_WHITE_UI_PLAN.md)。

### 目标

用最小兼容性验证确定是否能把 RustXNG 本地元搜索引擎与 lovechat Compose 聊天 UI 模块引入当前 Android 工程。此步骤只做技术门槛验证与决策记录，不实现完整的搜索 Agent，不重做所有页面，不生成新的 APK 交付给用户。

### 当前候选决策

- 本地搜索首选验证：`RustXNG/RustXNG`。标准 Standard profile 公开列出 35 个不需单独 API Key 的来源，并使用公开 API / RSS / JSON 端点；提供本机 JSON Search / Scrape API、robots 规则和公网 IP / redirect 检查。
- RustXNG 是 AGPL-3.0-or-later，且目前无 Android 预编译包；官方源码构建要求 Rust 1.89+ 与 C toolchain。Android NDK ARM64 交叉构建、应用内运行 / JNI 形态和许可证分发义务必须先验证，不能把 Linux ARM64 binary 当 Android APK 依赖。
- Python 备选参考：`HuyPP03/websift`（MIT），但依赖 `ddgs`，而 `ddgs` 依赖 `primp` / `lxml`，Android native wheel 兼容性尚未证实，不当作可直接安装的方案。
- UI 首选：`chinalwb/lovechat` 的 `:chatui` 模块（MIT）；不复制它的 Demo App。它具备 Compose 流式聊天、浅色示例、聊天 / composer 插槽、渐进文字、键盘 spring 等。
- Markdown 备选：`huarangmeng/Markdown` 支持增量流式、表格和 LaTeX，但当前主线要求 Kotlin 2.4.21 / Compose Multiplatform 1.12.2 / compileSdk 37，不兼容本项目 Kotlin 2.0.21 / compileSdk 35 基线；不为它贸然升级构建链。
- 主视觉统一白色：白色背景、浅灰次级面、深色文字、极少量蓝色交互强调；细腻过渡和弹簧动效，不做重阴影、整屏模糊或大面积彩色卡片。

### 本步骤要做的事

1. **RustXNG 构建验证：**锁定上游 tag / commit 与许可证文件；尝试使用 Android NDK 构建 `aarch64-linux-android` 目标。确定可以在 Android 服务端 App 的进程体系中启动或通过 JNI 调用，并让本机 loopback JSON API 返回真实公开搜索结果。
2. **搜索端安全验证：**确认 Standard profile 不需要额外 provider API Key；实际检查 robots、重定向、非公网 IP 拦截、超时、结果数量和抓取文本上限。禁止为了通过测试而绕过 robots 或反爬。
3. **lovechat 构建验证：**仅移植 / 引入 `:chatui` 模块作为验证目标，继续使用项目现有 Kotlin 2.0.21、AGP 8.7.3、Compose BOM 2024.12.01、JDK 17；确认是否需要最小 build 文件适配，禁止无依据升级整个构建链。
4. **现有 SSE 适配验证：**确认当前 `ServerApi` 流式回调能适配 `ChatService`；检查停止生成、历史加载、滚动跟随和键盘 Insets，不更改现有生产聊天页面逻辑。
5. **许可证 / 体积 / 性能记录：**记录 RustXNG 的 AGPL-3.0-or-later 处理意见、NOTICE / 上游归属、native library 或二进制体积、启动和内存增量；lovechat MIT LICENSE 留存要求也要记录。

### S-011 验收标准

- RustXNG 能否在目标 Android ARM64 宿主运行有明确结论；若不能，写明具体失败点和最小替代选择。
- lovechat `:chatui` 能否在当前项目工具链构建有明确结论；现有项目无需无依据升级 AGP / Kotlin / Compose。
- 至少完成一轮真实公开搜索，不能只以 `/healthz` 成功判定通过。
- loopback 限制、robots / SSRF / redirect 等安全行为完成验证或明确阻塞。
- 第三方依赖许可证与 APK 体积增量已核对。
- S-011 的最终输出是采用 / 不采用 / 带条件采用的决策；不把兼容性 spike 当作最终产品功能已经完成。

**范围限制：**S-011 不切换现有 Agent API、不删除 S-010 provider-managed 工具、不整体重写 UI、不增加语音 / Pad / 文件操作 / Shell 工具。验证通过后才制定下一步产品集成范围；不要预先生成 S-012 等编号。

## 后续架构约束

若 S-011 通过，预期正式结构为：

`Android Client → existing FastAPI Agent SSE → local web_search / web_fetch tools → RustXNG on 127.0.0.1 → public search sources / public web pages`

`DeepSeek Chat Completions` 仅用于模型推理和 function tool selection；搜索与抓取由手机本地服务端函数真正执行。通过 DeepSeek Tool Calls 回传 `role=tool` 结果，不再声明 `deepseek_web_search` / `deepseek_read_url` 作为正式本地搜索路径。

“本地”不等于“离线”：Standard profile 仍要访问公共搜索来源和目标网站；如需彻底离线，必须先建立本地爬取 / 导入索引，覆盖范围会显著不同。

## 每次接续的固定流程

1. 获取最新 `main` HEAD。
2. 阅读 `README.md`、`docs/DEVELOPMENT_PROTOCOL.md`、本文件、`docs/IMPLEMENTATION_STATUS.md`、`docs/IMPLEMENTATION_ROADMAP.md`、`docs/DEVELOPMENT_LOG.md`。
3. 阅读 `docs/LOCAL_SEARCH_AND_WHITE_UI_PLAN.md` 及对应上游锁定版本。
4. 只执行上面的 S-011 兼容性验证；完成后追加开发日志、更新状态 / 路线图 / 接续单。

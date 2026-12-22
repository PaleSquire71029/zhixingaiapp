# S-017 内置 SearchMob：CI 与 APK 验证记录

> 更新：2026-12-22。本文为 S-017 最新验证记录；旧状态记录中“CI 待完成”的说法以本文为准。

## 候选代码

- PR：[#9 feat(server): embed SearchMob local search core](https://github.com/PaleSquire71029/zhixingaiapp/pull/9)
- 分支：`feat/s017-embedded-local-search`
- Head：`5486e833bb404284f9fb3dadc64c41ceb082fed4`
- 服务端候选版本：0.4.4 / versionCode 8；main 稳定版本仍为 0.4.3 / versionCode 7。
- SearchMob：v26.11.02，固定上游提交 `e9ee5a414f4781a0b95b153bb3347bed1d9ba5a2`；AGPL-3.0-or-later 许可与 provenance 已随仓库保留。

## 自动化验证

| 项目 | 结果 | 记录 |
|---|---|---|
| Server Tests | success | [Run #88 / 51103367461](https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/51103367461) |
| Android Server App CI | success | [Run #142 / 51105227780](https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/51105227780) |
| Android job | success | `:app:compileDebugKotlin`、`:app:testDebugUnitTest`、`:app:assembleDebug` 与 Artifact 上传步骤全部成功 |
| Android Artifact | uploaded | `zhixing-ai-server-debug-apk`，ID `17565583556` |

Android CI 还验证了 Python bridge 语法、Uvicorn bridge 生命周期、Android Gradle 编译和单元测试。第一次 Android 构建曾因 coroutines 1.11.0 的 Kotlin metadata 2.2 与工程 Kotlin 2.0.21 不兼容而失败；已固定 coroutines 1.9.0 并在 Run #142 成功。没有升级 Kotlin / AGP。

## APK 产物核验

- Artifact ZIP：31,033,437 bytes；GitHub Artifact ID `17565583556`。
- ZIP 内文件：`app-debug.apk`，49,194,327 bytes。
- APK SHA-256：`2ec18747dd6eee30333270ae29d5e51883ea5a431b8c3676082ad96c4015f17d`。
- 包含 `lib/arm64-v8a` 的 Chaquopy / Python 3.13 原生库；与你的 ARM64 Android 设备架构匹配。
- GitHub Artifact 到期：2026-12-29 16:10:44 UTC。
- [GitHub Actions Artifact 下载页](https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/51105227780/artifacts/17565583556)。

本次会话已取回并解压 APK，当前工作文件为 `/mnt/data/zhixing_ai_server_artifact/app-debug.apk`。此路径只在本次工作环境有效；上面的 GitHub Artifact 是仓库长期交接链接（受 GitHub 7 天保留期约束）。

## 真机验收清单（尚未执行）

请把 0.4.4 服务端 APK 覆盖安装到现有 0.4.3 图形化服务端上，**不要先卸载旧版，也不要清除应用数据**，以验证同签名升级和 SQLite / 配对数据保留。

1. 安装后打开服务端管理台，确认版本显示 0.4.4，原有配置、配对设备和数据仍在。
2. 启动现有前台服务，进入“工具”或本地搜索状态区域；确认搜索显示为服务端内置，不再要求安装 / 打开 SearchMob 伴侣 App。
3. 点击“检测内置搜索”，确认健康状态可用，并列出 DuckDuckGo、Mojeek、Marginalia、Mwmbl、Wikipedia 五个搜索源。
4. 在知行 AI Agent 中输入明确命令，例如 `本地搜索：Android 本地搜索引擎`；确认返回搜索结果、来源 / URL，并可正常打开结果。
5. 验证普通“帮我搜索 / 联网搜索”之类非显式本地前缀仍按原 Agent 路径工作，不被强制改成本地搜索。
6. 停止图形服务端，再启动；确认内置搜索随同一个前台服务停止 / 启动，健康状态恢复，无需启动第二个 App 或单独的 8787 服务。
7. 断网或模拟上游不可用时，本地搜索应明确报错，不得静默回退 DeepSeek 云端。注意：本地搜索内核运行在手机进程内，但访问公开搜索源仍需要互联网，并非离线搜索。

只把用户在目标手机上的实际观察记为真机验收。CI 的 Mock / 生命周期测试不能替代真实公网查询。

## 当前结论与下一步

- [x] S-017 候选代码已提交。
- [x] Server Tests 通过。
- [x] Android Server App CI、单元测试、Debug APK 构建与 Artifact 上传通过。
- [x] APK 下载、解压、文件格式和 SHA-256 已核验。
- [ ] 目标手机覆盖安装与数据库 / 配对保留验收。
- [ ] 五个来源的真实公网搜索、非本地路由、失败不回退和服务启停验收。
- [ ] PR #9 仍为 Draft；上述真机项目通过后再考虑合并。

**当前唯一接续点：在目标手机安装 0.4.4 候选 APK，按本文件清单完成真机验收。不要提前开始 S-018 / S-019，也不要在真机搜索通过前合并 PR #9。**

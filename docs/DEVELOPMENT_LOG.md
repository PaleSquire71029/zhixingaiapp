# 开发执行日志

> 本文件是可追溯的步骤记录。每完成一个原子步骤，必须追加一条记录；不得回写掩盖旧结果。若更正历史错误，应新增更正记录并说明原因。

## 记录模板

```markdown
### S-XXX — 步骤名称

- 日期：
- 目标：
- 修改文件：
- 验证：
- 结果：
- 真机验收：
- 遗留问题：
- 下一步：
```

---

## 已完成步骤

### S-001 — 确立 Android / Termux 优先技术基线

- 日期：2026-12-19
- 目标：把新应用服务端从电脑 / Docker 优先调整为 Android 手机 Termux 优先；Windows 完整服务端延后。
- 修改文件：`README.md`、`docs/PRODUCT_SCOPE_AND_REQUIREMENTS.md`、`docs/LAN_TEST_SERVER_PLAN.md`、`docs/MOBILE_BACKEND_INTEGRATION.md`、`docs/IMPLEMENTATION_ROADMAP.md`。
- 结果：统一为 Termux + Python + FastAPI + SQLite；客户端先走同机 `127.0.0.1`；Windows 7 64 位作为后续兼容目标；学习功能继续留在原 `zhixingapp`。
- 验证：读取仓库 `main` 和相关文档确认边界一致。
- 真机验收：未进行。
- 遗留问题：尚无服务端和 Android 代码。
- 下一步：S-002。

### S-002 — 建立 FastAPI / SQLite 服务端基础

- 日期：2026-12-19
- 目标：建立可由 Termux 运行的最小 API 服务，含健康检查、基础设备配对和会话元数据接口。
- 修改文件：`server/requirements.txt`、`server/app/__init__.py`、`server/app/main.py`、`server/app/pairing.py`、`server/app/storage.py`、`server/tests/test_api.py`。
- 结果：提供 `/healthz`、`/api/v1/server/info`、`POST /api/v1/mobile/pair`、会话列表 / 创建 / 消息读取 / 删除接口；SQLite 建立 users、paired_devices、conversations、messages 表。
- 验证：GitHub Actions Server Tests 运行成功；基础测试通过。
- 真机验收：未进行；不能据此宣称 Termux 已在用户手机运行。
- 遗留问题：消息表已有，但 HTTP 消息写入尚未实现；还没有 DeepSeek 聊天。
- 下一步：S-003。

### S-003 — 配对安全强化与持久化 / 用户隔离测试

- 日期：2026-12-19
- 目标：限制配对码猜测，明确配对码格式，并验证 SQLite 跨进程实例的数据保留和用户隔离。
- 修改文件：`server/app/pairing.py`、`server/app/main.py`、`server/app/storage.py`、`server/tests/test_api.py`。
- 结果：6 位数字配对码，5 分钟有效，单次使用，连续 8 次错误后锁定；设备令牌由服务端生成，只保存 SHA-256 摘要。SQLite 连接改为请求后关闭。
- 验证：GitHub Actions Server Tests #50445516817 成功；日志结果 **6 passed, 1 warning**。运行链接：https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50445516817
- 真机验收：未进行。
- 遗留问题：需要在 Termux 上确认运行、数据库路径和重启行为；FastAPI 测试结果不替代 Android 设备测试。
- 下一步：S-004。

### S-004 — 建立 Android 原生客户端配对骨架

- 日期：2026-12-19
- 目标：创建原生 Android 项目，先完成服务地址、健康检查、配对入口和令牌安全保存。
- 修改文件：`android/settings.gradle.kts`、`android/build.gradle.kts`、`android/gradle.properties`、`android/app/build.gradle.kts`、`android/app/src/main/AndroidManifest.xml`、`android/app/src/main/java/us/zhixing/ai/MainActivity.kt`、`ServerApi.kt`、`TokenStore.kt`。
- 结果：Kotlin + Jetpack Compose 工程；配对界面可填写服务地址、设备名、一次性配对码；令牌通过 Android Keystore + AES-GCM 加密保存在 App 私有存储。
- 验证：Android CI 后续已通过，见 S-005。
- 真机验收：未进行；尚未安装到目标手机与 Termux 对接。
- 遗留问题：目前不是完整聊天客户端；配对后还未实现会话列表、消息读写和重新验证状态。
- 下一步：S-005。

### S-005 — 修复 Android CI 依赖限流并产出 Debug APK

- 日期：2026-12-19
- 目标：解决初次构建因 Maven Central HTTP 429 导致的依赖解析失败，并在 CI 成功后保留 APK。
- 修改文件：`android/settings.gradle.kts`、`.github/workflows/android.yml`。
- 结果：为 Maven Central 添加 Google Cloud 托管镜像优先和 Maven Central 回退；Gradle 构建最多重试 3 次；构建成功后上传 `zhixing-ai-debug-apk` Artifact，保留 7 天。
- 验证：Android CI run #50445650249 **success**，Debug APK 构建和上传步骤均成功；Artifact 大小 9,063,251 bytes。运行链接：https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50445650249
- 真机验收：未进行；Artifact 构建成功不等于 APK 已在手机安装 / 运行。
- 遗留问题：当前 APK 仅有配对入口；需完成 Termux 启动与同机配对真机验收。
- 下一步：S-006。


### S-006 — 增加受保护的会话消息写入 API

- 日期：2026-12-19
- 目标：补齐消息表只有读取、没有写入接口的问题，为 Android 客户端后续本地消息历史提供基础。
- 修改文件：`server/app/storage.py`、`server/app/main.py`、`server/tests/test_api.py`；接口契约同步至 `docs/MOBILE_BACKEND_INTEGRATION.md`、`docs/LAN_TEST_SERVER_PLAN.md` 和 `server/README.md`。
- 实现：新增 `POST /api/v1/conversations/{conversation_id}/messages`；必须携带 Bearer 设备令牌；请求只接受 `content` 字段，服务端固定写入 `role=user`；拒绝空白内容，单条内容上限 32 KiB UTF-8；会话不存在或不属于当前用户统一返回 404；写入时更新会话 `updated_at`。
- 安全边界：请求模型禁止额外字段，客户端不能自行传入 `role=assistant` 或 system；仓储层按 user_id 在同一 SQLite 事务中更新会话并写入消息。
- 验证：GitHub Actions Server Tests #50447455363 成功，**11 passed, 1 warning in 0.62s**。新增测试覆盖写入并回读、未认证拒绝、跨用户拒绝、空白文本 / 伪造角色拒绝、超过 32 KiB 的 UTF-8 内容拒绝。运行链接：https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50447455363
- 警告：Starlette TestClient 对当前 httpx 用法的弃用提示；不影响测试通过，后续维护测试依赖时再单独处理。
- 真机验收：未进行；未在目标手机启动 Termux，也未将客户端连接到本接口。
- 遗留问题：Android 客户端尚未接入会话和消息接口；当前没有 assistant 消息生成，不能称为完整 AI 聊天。
- 下一步：S-007 — Android 客户端本地会话与消息闭环（范围和验收标准见 `docs/NEXT_SESSION_HANDOFF.md`）。


### S-007 — Android 客户端本地会话与消息闭环

- 日期：2026-12-19
- 目标：让已配对 Android 客户端能从服务端读取和管理本地会话，保存用户消息，并在应用重启后重新加载历史；本步骤不接入模型回复。
- 修改文件：`.github/workflows/android.yml`、`android/app/build.gradle.kts`、`android/app/src/main/java/us/zhixing/ai/ConnectionStore.kt`、`MainActivity.kt`、`ServerApi.kt`、`android/app/src/test/java/us/zhixing/ai/ServerApiTest.kt`、`docs/MOBILE_BACKEND_INTEGRATION.md`。
- 实现：
  - 扩展 ServerApi：会话列表 / 创建 / 删除、消息历史读取、用户消息写入；所有受保护请求统一携带 Bearer token；HTTP 错误用带状态码的 ApiException 表达。
  - 新增 ConnectionStore 保存服务地址；设备令牌仍通过 Android Keystore + AES-GCM 加密保存。应用重启后自动进入会话列表并从服务端恢复内容。
  - Compose 界面支持会话新建、打开、删除、刷新；消息历史、文本发送与发送中防重复提交；空状态、401 重新配对、404、超时和服务连接失败提示。
  - 明确当前只写入 role=user，不调用 DeepSeek，不生成 assistant 回复。
  - 新增 4 个 JVM API Mock 测试，覆盖 Bearer 认证、列表解析、消息请求体 / 响应解析、401 错误、DELETE 204；Android CI 现会先运行单元测试再构建 APK。
- 验证：Android CI run #50452090812 **success**；`:app:testDebugUnitTest`、`:app:assembleDebug` 和 Artifact 上传全部成功。APK Artifact：`zhixing-ai-debug-apk`，9,119,841 bytes，保留 7 天。链接：https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50452090812
- 测试过程记录：最初的测试 Mock 使用 Android Kotlin JVM 编译环境不可见的 `com.sun.net.httpserver`，run #50451800279 因测试源码无法编译失败；后改为标准 `ServerSocket` Mock，并显式加入 JVM JSON 实现，最终 run #50452090812 通过。早期失败是测试工具实现问题，不是 APK 主源码编译失败。
- 其他警告：本次 GitHub Actions runner 提示部分 Action 的 Node.js 20 运行时 / setup-java v4 后续需要升级；不影响本次构建与测试成功。服务端最近一次测试基线仍为 run #50447455363：**11 passed, 1 warning**；S-007 没有改动服务端代码。
- 真机验收：**未进行**。尚未在目标手机安装本次 APK、启动 Termux、完成配对和会话 / 消息端到端测试；CI 成功不能替代设备验收。
- 结果：S-007 代码与 CI 验证完成；设备验收仍待用户执行。
- 遗留问题：需要在同一台 Android 手机上验证 Termux 服务、配对、会话 CRUD、消息持久化、App 重启恢复，以及服务离线 / 无效令牌提示。
- 下一步：S-007 真机验收（用户侧一次性验收，不新增研发编号）；通过后再进入 P2 普通 AI 聊天。


### S-007 设备验收阻塞修复 — Termux Python 3.13 依赖兼容

- 日期：2026-12-19
- 背景：用户在 Android Termux / Python 3.13 / aarch64 环境执行启动脚本时，Pip 在安装 Pydantic 2 的 `pydantic-core` 时触发 Rust / maturin 构建；构建目标 `aarch64-unknown-linux-android` 不受当前 rustup 工具链支持，导致依赖安装失败。此前 Termux 设备验收因此被阻塞。
- 根因：原依赖范围 `fastapi>=0.115,<1` 允许解析到已不支持 Pydantic 1 的新 FastAPI，同时默认选择依赖 Rust 核心扩展的 Pydantic 2；启动脚本也没有使用 Pydantic 1 官方提供的纯 Python 安装方式。
- 修复：将 FastAPI 范围收紧为 `>=0.115,<0.126`，固定 Pydantic `1.10.26`；将请求模型配置改为 Pydantic 1 的 `class Config` 和 `regex` 字段；Termux 启动脚本采用 `SKIP_CYTHON=1` 与 `--no-binary=pydantic`，不再构建 Pydantic 的原生扩展；Server Tests CI 改为 Python 3.13，并使用同一纯 Python 安装命令；新增非数字配对码格式测试。
- 修改文件：`server/requirements.txt`、`server/app/main.py`、`server/scripts/start-termux.sh`、`server/tests/test_api.py`、`.github/workflows/server-tests.yml`、`server/README.md`、`docs/ANDROID_TERMUX_SERVER_QUICKSTART.md`。
- 技术依据：Pydantic 1 官方安装文档明确支持通过 `SKIP_CYTHON=1 pip install --no-binary pydantic` 安装纯 Python 实现；FastAPI 0.126.0 起移除了对 Pydantic v1 的支持，因此必须限制 FastAPI 版本范围。
- 验证：Server Tests run #50456189194 **success**；GitHub Actions Python 3.13.18 环境使用 `SKIP_CYTHON=1` + `--no-binary=pydantic` 成功构建 `pydantic-1.10.26-py3-none-any.whl`，整个安装过程中未编译 Rust / Cython 原生扩展；API 测试 **12 passed, 1 warning in 0.58s**。运行链接：https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50456189194
- 真机验收：尚未重新执行；用户之前的失败发生在服务端依赖安装阶段，修复后需重新拉取仓库并启动。
- 范围控制：这是 S-007 真机验收的直接阻塞修复，不新增研发编号、不扩展聊天 / Agent / UI 范围。
- 下一步：CI 已通过；随后用户执行 `cd ~/zhixingaiapp && git pull && cd server && bash scripts/start-termux.sh`，确认打印配对码。


### S-007 真机验收进展 — 首轮消息闭环通过

- 日期：2026-12-19
- 用户反馈：Termux 服务端已成功启动，Android 客户端连接正常，设备配对成功；用户随后确认“能用”，对应本轮会话与消息功能测试可用。
- 已确认通过：Termux 启动、客户端连接、配对、会话 / 消息基本操作。此前用户按验收步骤测试新建会话、发送文本并重新打开会话检查历史，反馈功能可用。
- 尚未确认：完全退出并重新启动 App 后是否仍保持配对、会话列表和消息历史恢复；服务离线 / 无效令牌提示及后台运行稳定性也未逐项确认。
- 当前判断：S-007 已获得真实设备上的核心功能正向反馈，但完整真机验收尚未关闭；不将尚未实测项目标记为通过。
- 下一步：只需完成一次 App 完全退出 / 重启恢复检查。确认后再决定是否关闭 S-007 并进入 P2 普通 AI 聊天；不新增微步骤编号。


### S-007 真机验收关闭记录

- 日期：2026-12-19
- 用户确认：Termux 服务启动、客户端连接、设备配对、会话和消息基本功能可用；在进一步核对 App 完全退出并重新打开后，用户回复“都正常”。
- 结果：将 S-007 核心闭环真机验收记为通过，包括 App 重启后配对状态 / 历史恢复。Termux 仍需保持前台才能满足用户期望的后台服务器使用体验，因此本轮转入独立图形化服务端 App 方案。
- 未覆盖：服务离线 / 无效令牌 UI 和长时间后台 / 锁屏电池行为未作为本轮核心验收项。
- 下一步：S-008 — 独立图形化 Android 服务端 App，设计与边界见 `docs/SERVER_ANDROID_APP_DESIGN.md`。


### S-008 — 图形化 Android 服务端 App（第一轮实现与构建验证中）

- 日期：2026-12-19
- 目标：解决 Termux 必须保持前台的问题，新增独立图形化 Android 服务端 App，复用现有 FastAPI / SQLite API，并通过 Android 前台服务在控制台退到后台后继续运行。
- 设计范围：docs/SERVER_ANDROID_APP_DESIGN.md。本步骤是一个有限完整交付，不继续拆成连续微步骤。
- 已提交工程：server-android/ 独立 Gradle / Compose 项目，applicationId us.zhixing.ai.server；Chaquopy 17.2 + Python 3.13；Python source set 直接引用 server/；控制台含启动 / 停止、端口、运行状态、配对码和复制操作。
- 后台能力：Android Foreground Service，通知提供打开控制台和停止服务；Android 14+ 声明 specialUse 类型与用途说明；可选 PARTIAL_WAKE_LOCK 默认关闭并说明耗电；默认绑定 127.0.0.1。
- Python 桥接：server-android/app/src/main/python/server_host.py 在后台线程启动 Uvicorn，监听成功后才返回配对码；停止流程等待 Uvicorn 优雅退出。桥接集成测试已写入 server-android/tests/test_server_host.py，覆盖启动、/healthz、SQLite 文件创建和停止。
- 依赖处理：由于 Pydantic 2 的原生 Rust 扩展不适合 Android，本服务端 App 复用 Pydantic 1.10.26。Chaquopy 交叉平台 pip 不允许同一命令使用 --no-binary 与平台限制，因此 CI 改为先生成 Pydantic 纯 Python wheel，再让 Chaquopy 仅从本地 wheel 查找；前一轮失败是构建参数限制，已修正。
- 已完成的自动化前置项：共享依赖安装、Python bridge 语法检查、Uvicorn 生命周期集成测试均已在最新运行 #50458148755 对应步骤通过；Android APK 编译 / Artifact 上传尚在该 run 中执行。
- CI：Android Server App CI run #50457743450 等早期运行因 Chaquopy --no-binary 平台参数冲突失败；当前修正后的最新 run #50458148755 尚未完成。链接：https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50458148755
- 数据迁移边界：图形化服务端 App 使用独立 Android 私有目录，不会自动读取 Termux 私有目录中的 SQLite 数据。首次使用图形版时需在现有聊天 App 内重新配对；旧 Termux 数据保留在 Termux 内，暂不自动迁移。用户完成新服务端验收前不应卸载 Termux。
- 真机验收：未进行；CI APK 尚未完成上传。服务在目标手机切换后台、锁屏、通知栏停止等行为需要后续由用户验证。Android 前台服务不能防止系统强制停止、重启或厂商电池策略终止。
- 下一步：完成 Android Server App CI 与 APK 上传；然后安排一次有限真机验收，确认启动、切后台后现有聊天客户端可连、通知栏停止、锁屏可选唤醒行为。不扩展 DeepSeek / Agent / 语音 / Windows。


### S-008 CI 修复补充 — Android PowerManager 导入

- 日期：2026-12-19
- 问题：在 run #50458060211 中，Chaquopy Python 依赖安装和 Uvicorn bridge 生命周期测试均通过，但 Kotlin 编译报错：服务代码从错误的 `android.app.PowerManager` 包导入类型。
- 修复：将导入改为 Android SDK 正确的 `android.os.PowerManager`。
- 验证：修复后的最新 Android Server App CI run #50458407949 正在执行 Gradle 构建；尚未宣称通过。运行链接：https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50458407949
- 下一步：仅以最新 run 的 Gradle 构建、单元测试和 APK Artifact 上传结果为准。


### S-008 CI 验收 — 独立服务端 APK 构建与上传通过

- 日期：2026-12-19
- 验证运行：Android Server App CI run #50458407949，最终结论 success。链接：https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50458407949
- Python 依赖：FastAPI / Pydantic 1.10.26 / Uvicorn 安装成功；Pydantic 纯 Python wheel 构建成功（py3-none-any），没有在 Android 目标包内执行 Rust / Cython 编译。
- Python 桥接：语法检查通过；Uvicorn lifecycle integration test 1 passed in 0.45s，实际验证服务启动、健康检查、SQLite 文件生成和优雅停止。
- Android 构建：Gradle 8.9，:app:testDebugUnitTest :app:assembleDebug 成功；构建日志显示 :app:testDebugUnitTest NO-SOURCE（当前服务端 App 尚无 Kotlin JVM 测试），Android APK 编译成功，48 actionable tasks。
- Artifact：zhixing-ai-server-debug-apk，29,404,987 bytes，Artifact ID 17297611615，2026-12-19 上传，2026-12-26 到期。下载入口：https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50458407949
- 结果：S-008 的代码、Python bridge 自动化测试、Android 构建和 APK 上传已通过 CI。
- 真机验收：尚未进行。用户需侧载 APK 并验证后台运行、通知栏停止、锁屏与原聊天客户端联动；不能将 CI 成功视为手机已验证。
- 数据迁移提醒：新服务端 APK 采用独立私有 SQLite 目录，不自动继承 Termux 旧数据库。首次切换后需要在聊天 App 重新配对；旧 Termux 数据尚保留在 Termux 私有目录。用户完成图形版验收前不要卸载 Termux。
- 下一步：用户安装该服务端 APK，完成一次有限真机验收。服务启动后将原聊天客户端重新配对到 http://127.0.0.1:8765，再切换到后台验证服务继续可用，最后使用通知栏操作停止服务器。


### S-008 数据连续性补强 — Termux SQLite 导入

- 日期：2026-12-19
- 背景：图形化服务端 App 使用独立 Android 私有目录，Termux 无法直接跨应用读取；若直接在新服务器配对，聊天客户端的单一 TokenStore 会替换旧 Termux 令牌，旧历史虽还在 Termux 数据文件中，但无法由当前客户端继续查看。
- 实现：在图形控制台加入“选择 Termux 数据库并导入”；使用 Android Storage Access Framework 选择 SQLite 文件，复制到 staging 文件后检查必需的 users / paired_devices / conversations / messages 表和 PRAGMA integrity_check；若新服务端数据库已存在，先重命名保留备份，再替换。失败时删除 staging，并尝试恢复旧数据库。
- 用户迁移路径：停止 Termux 服务，运行 termux-setup-storage，将 ~/.zhixingai-server/zhixingai.sqlite3 复制到共享 Download；图形版停止状态导入后启动。由于数据库中设备 token digest、用户、会话和消息都被保留，聊天客户端原来保存的 bearer token 仍可继续使用，无需重新配对。
- 安全边界：只能在 Termux 停止后复制数据库，避免拷贝写入中的 SQLite 文件；导入验证前保留 Termux 原文件和 Downloads 备份；不要卸载 Termux。
- 修改文件：server-android/app/src/main/java/us/zhixing/ai/server/MainActivity.kt、server-android/README.md、docs/SERVER_ANDROID_APP_DESIGN.md、docs/ANDROID_TERMUX_SERVER_QUICKSTART.md。
- 验证：Android Kotlin 编译与 APK CI 待本次导入 UI 更新后重跑；设备验收未进行。
- 下一步：确认最新 Android Server App CI 通过后，再让用户安装并执行迁移 / 后台验证。


### S-008 交付补充 — 数据库导入与后台线程处理

- 日期：2026-12-19
- 用户数据连续性：加入 Termux SQLite 导入，不再要求无条件从空数据库重新配对。导入验证 users、paired_devices、conversations、messages 四张表及 SQLite integrity_check；旧图形版数据库会先备份，验证 / 替换失败则保留或恢复原文件。
- 导入操作通过 Android Storage Access Framework 选择文件；复制和完整性检查放到 Dispatchers.IO，避免阻塞 Compose 主线程。
- Termux 导出方法：停止服务后运行 termux-setup-storage，并将 ~/.zhixingai-server/zhixingai.sqlite3 复制至 ~/storage/shared/Download/zhixingai.sqlite3。图形版停止状态下选择文件导入，原聊天客户端可复用已保存的设备令牌。
- 验证：包含导入 UI 的最新 Android Server App CI run #50458811790 排队中；此前基础服务端 APK run #50458407949 已 success，但不包含这次数据库导入功能。只有最新 run 构建和 Artifact 上传成功后才能交付该版本。
- 真机验收：尚未进行；用户应保留 Termux 原数据，先在新 App 导入数据库，再验证原客户端历史可访问与后台运行。

### S-008 最终 CI 验收 — 含 Termux 数据导入的图形服务端 APK

- 日期：2026-12-19
- 最终验证运行：Android Server App CI run #50458811790，结论 success：https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50458811790
- Python 依赖与 wheel：Pydantic 1.10.26 纯 Python wheel 生成并由 Chaquopy 安装；Python syntax check 通过。
- Python bridge 生命周期：1 passed in 0.41s，实际执行 Uvicorn start、GET /healthz、SQLite 文件创建与优雅 stop。
- Android 构建：Gradle 8.9，BUILD SUCCESSFUL；48 actionable tasks。:app:testDebugUnitTest 为 NO-SOURCE（无 Kotlin 测试源），不能表述为 Kotlin 单元测试通过。
- Artifact：zhixing-ai-server-debug-apk，29,406,315 bytes，Artifact ID 17298505674；2026-12-19 上传，2026-12-26 到期。
- 本次最终 APK 包含 Termux SQLite 导入 UI：SAF 选择文件、检查四张必需表和 PRAGMA integrity_check、先备份再替换，并在 Dispatchers.IO 执行。
- 真机验收：尚未进行。用户下一步从 Termux 停服并导出数据库，在图形服务端停止状态导入；启动后使用原聊天客户端确认原设备令牌 / 历史仍可用，再切后台验证前台服务和通知栏停止。
- 注意：不要在确认图形服务端与聊天客户端验收完成前卸载 Termux；Termux 文件和 Downloads 导出文件均作为备份保留。

### S-008 目标手机验收记录 — 用户确认图形服务端可用

- 日期：2026-12-19
- 用户确认：“可以用了”，确认独立图形化服务端 App 已可正常使用。
- 结论：S-008 的图形化服务端从“CI 已验证、设备待验收”推进为“用户确认可用”。本次反馈未逐项列出锁屏、强制停止、厂商电池策略的完整测试矩阵，因此不宣称覆盖所有极端后台场景；系统强停、重启与 OEM 省电限制仍按设计文档视为可能的中断条件。
- Termux SQLite 导入入口已经随最终 APK 构建通过 CI；用户本次没有单独描述数据迁移的操作细节，因此记录为功能已交付、用户总体确认可用，不单独推断导入历史条数或具体迁移数据。
- S-008 代码 / CI / 用户可用性确认后关闭；进入有限产品里程碑 P2，唯一研发编号 S-009。

### S-009 — P2 普通 AI 聊天设计冻结

- 日期：2026-12-19
- 设计文件：docs/P2_CHAT_IMPLEMENTATION_DESIGN.md。
- 目标：在现有本机服务端与聊天客户端之间完成真实 DeepSeek 文本聊天、SSE 增量输出、客户端停止 / 服务端上游取消、用户 / assistant 消息持久化。
- 安全：DeepSeek Key 只在“知行 AI 服务端”控制台设置，Android Keystore AES-GCM 加密保存，启动时仅在服务端进程内存使用；不进聊天客户端、不进 Git、日志、SQLite 或 API 响应。
- 默认模型：deepseek-flash；官方 OpenAI-compatible Chat Completions endpoint；第一版默认禁用 thinking，暂不做 Agent / tools / voice / vision / Windows。
- 完成条件和文件范围见设计文档。S-009 是一个完整交付，不拆成连续小编号。
- 下一步：实现 API Key 的 Keystore 存储和服务端 Python bridge 参数传递、FastAPI DeepSeek SSE endpoint 与 mock-provider tests；随后在同一 S-009 中接入客户端 SSE 和停止按钮。

### S-009 — DeepSeek 普通 AI 聊天代码闭环与 CI 验收

- 日期：2026-12-19
- 服务端实现：新增 `server/app/deepseek.py` 和 `POST /api/v1/conversations/{id}/chat/stream`；调用 DeepSeek 官方兼容 Chat Completions，默认 `deepseek-flash`，通过 SSE 转发 `user_message` / `delta` / `completed` / `error`。校验 Bearer、会话归属、空白 / 32 KiB 上限和字段白名单；从会话历史取最近 40 条上下文。
- 持久化：扩展既有 SQLite Store 写入 assistant 消息；正常完成保存完整回复，流中断 / 取消时尽可能保存已生成部分。用户与 assistant 消息都通过原 messages API 恢复。
- 服务端密钥：图形服务端控制台加入 DeepSeek Key 密码输入、加密保存、清除和状态；`DeepSeekSecretStore` 使用 AndroidKeyStore AES-GCM。前台服务启动时解密并通过 Chaquopy bridge 参数传入 Python 内存，不写环境变量、SQLite 或日志。Termux 可通过 `DEEPSEEK_API_KEY` 环境变量配置。
- Android 客户端：增加 OkHttp SSE 流式传输、增量展示、停止按钮和结束后刷新历史；加入 SSE Mock 测试。
- 安全和兼容性：Mock 测试确认 API Key 不进入 SQLite / 上游错误不会泄密 / 跨用户请求保持 404。新增 0.2.0 并存包名 `us.zhixing.ai.next` 与 `us.zhixing.ai.server.next`，旧版保留不覆盖；CI 使用稳定 Debug 签名缓存。Termux 数据库可导入新版服务端；旧图形服务端的私有目录不自动迁移，旧版 App 需保留。
- Server Tests run #50460448214：**19 passed, 1 warning in 0.83s**；覆盖正常 SSE、user / assistant 持久化、无 Key、Key 脱敏、owner 隔离、请求校验、超长、上游中断部分保存和 Key 不进入 SQLite。链接：https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50460448214
- Android Client CI run #50460853066：**success**；`testDebugUnitTest` 与 `assembleDebug` 成功；Artifact `zhixing-ai-debug-apk`，9,675,788 bytes，ID 17298244738，包名 `us.zhixing.ai.next`。链接：https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50460853066
- Android Server App CI run #50460877658：**success**；Chaquopy 依赖、Python 语法、Uvicorn bridge 生命周期测试和 Gradle APK 构建均通过；Artifact `zhixing-ai-server-debug-apk`，29,866,669 bytes，ID 17297884467，包名 `us.zhixing.ai.server.next`。链接：https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50460877658
- 设备验收：未完成真实 DeepSeek Key 的调用、流式返回和停止行为验收。CI 使用 Mock provider，没有真实 API Key。不得将 S-009 记为完全关闭。
- 当前唯一接续点：用户在新版图形服务端录入自己的 DeepSeek Key，启动服务；在新版客户端配对后验证普通问答、逐段输出、停止后部分内容保留及 App 重启历史恢复。旧客户端 / 旧服务端必须保留作回退，不创建 S-010 微步骤。


### S-009 验收关闭补记 — 普通 AI 聊天用户确认可用

- 日期：2026-12-19
- 背景：此前本日志 / 状态文档将真实 DeepSeek Key 手机联调列为 S-009 待办；用户随后在继续开发时确认新版普通聊天“可以用了”。
- 结果：按用户明确确认关闭 S-009。不会将用户未逐项报告的锁屏、强制停止、厂商电池管理和长时间后台稳定性记录为已专项通过。
- 文档：同步更新 README、P2 设计、实现状态、路线图和下一步交接单。
- 下一步：进入 P3 首版只读联网 Agent S-010。

### S-010 — P3 首版只读联网 Agent

- 日期：2026-12-19
- 目标：在普通 AI 聊天基础上增加独立 Agent 模式，先完成有限、可验收的只读联网闭环；不开放任意代码 / Shell / 文件写入或外部副作用操作。
- 修改文件：
  - 新增 `server/app/agent.py`；更新 `server/app/main.py`。
  - 更新 `android/app/src/main/java/us/zhixing/ai/ServerApi.kt`、`MainActivity.kt` 和 `android/app/src/test/java/us/zhixing/ai/ServerApiTest.kt`。
  - 新增 `server/tests/test_agent.py` 并扩展 `server/tests/test_api.py`。
  - 更新 client / server Android Gradle version 为 0.3.0；同步 README、API 契约、Agent 架构、实现状态、路线图、交接单和本日志。
- 实现：
  - 服务端新增 `POST /api/v1/conversations/{id}/agent/stream`，复用 Bearer 认证、会话归属验证、输入上限和 SQLite 消息存储。
  - 使用 DeepSeek Anthropic Messages API，模型 `deepseek-flash`，声明 provider-managed `deepseek_web_search` / `deepseek_read_url`，关闭 thinking 并启用 `safety_check.level=high`。
  - SSE 映射 user_message / stage / delta / citation / completed / error；完成后保存回答与 URL 来源，取消 / 部分失败时尽力保留已生成文本。
  - Android 输入区增加「Agent」按钮，显示搜索 / 网页读取阶段与流式回答，复用停止按钮和历史刷新。
- 安全和限制：
  - 仅只读网页搜索 / 读取；服务端 Key 不入客户端、日志、SQLite 或 API 响应。
  - 不执行 Shell、代码、文件写入、账户登录、发送 / 发布 / 购买 / 删除或第三方数据修改。
  - 此首版使用 DeepSeek 托管的对话型 Web Tools，不是自有本地 Agent Runtime。DeepSeek 官方说明其 Chatbot 工具在本轮对话中提供搜索 / URL 阅读；最新用户消息中的前 10 个不同 URL 才会被考虑。通用自有 Agent 应另外接入独立 Search / Fetch API。参考：https://api-docs.deepseek.com/zh-cn/guides/web_tools/
  - 自有 Tool Registry、AgentRun / Step 持久化、审批、断线恢复和本地工具执行尚未完成。
- 验证：
  - Server Tests #50464975836：**26 passed, 1 warning in 0.82s**。https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50464975836
  - Android Client #50464802069：**success**，`:app:testDebugUnitTest`、`:app:assembleDebug`、Artifact upload 成功；Artifact ID `17300177903`。https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50464802069
  - Android Server App #50464975782：**success**；Python bridge syntax / Uvicorn lifecycle / Gradle build / Artifact upload 成功；Artifact ID `17299913832`。https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50464975782
  - 第一轮 Server Tests 曾因 safety_check 断言误放在普通聊天测试中而失败；已移入 Agent provider 请求测试，最终 26 项通过。此为测试断言位置问题，不是线上 Agent 请求结果。
  - Client / Server APK：0.3.0；client package `us.zhixing.ai.next`，server package `us.zhixing.ai.server.next`；artifact ZIP 已下载并检查内部各含 `app-debug.apk`。APK 本轮工作目录路径：`/mnt/data/zhixing-ai-client-0.3.0.apk`、`/mnt/data/zhixing-ai-server-0.3.0.apk`。
- 真机验收：**未进行 S-010 真实联网设备验收**；CI 使用 Mock provider。S-009 已由用户另行确认可用。
- 遗留问题：需要用户安装 / 更新 0.3.0，确认真实 DeepSeek Web Tools、来源展示、用户消息中的 URL 阅读、停止 / 历史恢复和普通聊天回归。
- 下一步：只有 S-010 目标设备验收；不新增 S-011 等微步骤。


### S-010 安全加固与最终构建记录（同一交付的补充，不新增编号）

- 日期：2026-12-19
- 加固：来源 URL 仅接受 HTTP(S)、拒绝凭据和含空白 / Markdown 分隔字符的 URL；来源标题转义反斜线、Markdown 标签字符和 HTML 字符，避免 provider 返回的外部元数据破坏来源链接格式。
- 测试：新增 / 更新来源标题注入与 URL 校验断言；最终 Server Tests **26 passed, 1 warning in 1.12s**。
- 最终 Server Tests：[Run #50465966687](https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50465966687)。
- 最终 Android Server App：[Run #50465966739](https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50465966739)，success；最终 Artifact ID `17301041185`，ZIP 29,877,519 bytes。
- 最终服务端 APK 已从该 Artifact 下载并验证压缩包完整，提取文件 `/mnt/data/zhixing-ai-server-0.3.0.apk`，48,020,813 bytes，SHA-256 `15c9320334e1bc22bf5d89b328c62ede00b14086cdd9b1efaac547e48ea02fed`。
- 客户端 APK仍使用已通过 CI 的 0.3.0 构建：[Run #50464802069](https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50464802069)，Artifact ID `17300177903`；提取文件 `/mnt/data/zhixing-ai-client-0.3.0.apk`，10,093,169 bytes，SHA-256 `57e5b8d92030775b4a83cdc6657e3c63c420bb568f91e94f6fe6f2b49eb9dd2e`。
- 结论：0.3.0 两端构建与自动化验证完成；真实 DeepSeek Web Tools 的目标手机体验仍是 S-010 唯一接续点。


### S-011 规划评估 — 本地联网搜索与白色聊天 UI（仅规划，未开始实现）

- 日期：2026-12-19
- 用户目标：现有联网搜索能用，但执行依赖 DeepSeek API；希望搜索工具本身运行在本机服务端。同时要求重新规划客户端 UI，白色主题、美观且有动效，优先复用合适开源项目。
- 基线核对：开始前重新读取 main HEAD `780817eb00eb77ab85c6fc874d0184e4b95633f9` 与开发协议、交接单、状态、路线图、日志和 Agent 安全设计。S-010 用户确认当前托管联网搜索可用，但未实现本地搜索引擎。
- 搜索项目评估：
  - RustXNG：优先 Android ARM64 兼容性候选；提供自托管搜索 / 网页提取 JSON API，Standard profile 公开声明 35 个使用 API / RSS / JSON 的无 Key 来源，且抓取遵守 robots 和公网地址检查。尚无 Android 预编译包，源代码要求 Rust 1.89+ / C toolchain；AGPL-3.0-or-later 是采用前必须审核的许可证门槛。
  - Websift：MIT、具备搜索 / 抓取与较好的 SSRF / DNS 安全机制；但默认依赖 ddgs，后者依赖 primp / lxml，Android native wheel 兼容性未验证；作为备选参考而不是直接安装。
  - SearXNG / ddgs：因手机嵌入 / 原生依赖 / 容器成本，不作为首选直接方案；Whoogle 因上游终止公告而排除。
- 搜索架构方向：DeepSeek 继续负责推理；未来通过 DeepSeek Chat Completions Tool Calls 暴露 `web_search` / `web_fetch`，由 FastAPI 服务端校验并执行手机本地搜索函数，再把限长、清洗后的结果回传模型。未通过 Android 构建、来源和许可证门槛前，不更改现有 S-010 正式路径。
- UI 项目评估：
  - lovechat：MIT 的 Jetpack Compose `:chatui` 库，支持 ChatService 流式契约、浅色演示、渐进文字、可替换 top bar / composer slots、键盘 spring 动画；优先验证其模块，不复制 Demo App。上游当前规模较小，需检查源码、许可和真机帧率。
  - huarangmeng/Markdown：MIT，增量流式 / LaTeX / 表格能力较强，但当前主线要求 Kotlin 2.4.21、Compose Multiplatform 1.12.2、compileSdk 37，与当前工程差距较大；不为单一 Markdown 库贸然升级构建链。
  - jeziellago/compose-markdown：MIT、采用度较高，但包装 TextView renderer，可能影响 Compose 消息流式动画 / 性能；只保留为 Markdown 备选。
  - JustForPixel ExpressiveLab：JitPack / 新版本 Material 3 BOM 与当前工程不匹配，且上游规模较小；不作为第一批必选依赖。
- 白色 UI 基线：白色主背景、浅灰次级表面、深色正文、少量蓝色交互强调；轻量淡入 / 位移 / spring、流式文字渐进显示、Agent 搜索状态与来源卡片；优先流畅与可读性，不堆大面积彩色卡片、厚阴影或全屏模糊。
- 修改文档：新增 `docs/LOCAL_SEARCH_AND_WHITE_UI_PLAN.md`；更新 README、`docs/NEXT_SESSION_HANDOFF.md`、`docs/IMPLEMENTATION_STATUS.md`、`docs/IMPLEMENTATION_ROADMAP.md`、`docs/AGENT_ARCHITECTURE_AND_SAFETY.md`、`docs/PRODUCT_SCOPE_AND_REQUIREMENTS.md` 和 `docs/MOBILE_BACKEND_INTEGRATION.md`。
- 验证：本条是规划 / 调研交付，没有修改代码，因此未运行 Android / Python CI；最终检查将核对 README、状态、路线图和交接单均只指向一个下一步。
- 风险：RustXNG Android 交叉编译 / 运行形态、AGPL 义务、lovechat 与当前 Compose BOM / AGP 兼容性均未实际验证；不能写成已集成。
- 下一步：唯一下一步为 S-011 本地搜索 / Chat UI 兼容性门槛；详见 `docs/NEXT_SESSION_HANDOFF.md`。不预生成 S-012 等步骤。


### S-011 方案修订 — DSH 聊天交互、服务端管理台与本地多工具范围

- 日期：2026-12-19
- 用户反馈：原先规划的普通 Compose 聊天 UI 不像 AI 对话界面，要求参考 DSH；服务端界面也要调整，参考原知行 AI 后端管理界面；同时明确要求搜索以外也要有本地工具。
- DSH 调研：检查 Gnatnaituy/dsh-sidebar-chat 的 README、package.json 和 LICENSE。该项目为 MIT 的 DSH 右侧栏聊天插件，描述了用户靠右浅蓝气泡、助手正文直接落在白色阅读区、思考折叠、Token / 耗时摘要、模型选择、深度思考 / 联网芯片、会话管理和停止 / 回到底部等交互。
- 集成结论：该插件依赖 DSH 内部 UI primitives、Node / Cordis 宿主及专用模型 / 附件接口，不是 Android Compose 库。仅参考其交互和视觉；Android 端以 Jetpack Compose 原生实现。不再把 lovechat 作为首选 UI 项目。
- 旧管理台调研：检查 PaleSquire71029/calculator 的 ai-admin.html。确认旧页面包含总览、模型/API、提示词、调用记录 / 图表、安全备份五类页面；新 Android 服务端控制台在此基础上增加工具管理，并适配移动端导航。
- 本地工具范围扩展：首批规划 web_search / web_fetch、基础计算、日期时间、单位换算、用户选择文件读取和 CSV / JSON / XLSX 数据分析；后续规划本地笔记、天气 / 汇率和提醒。定义 Tool Registry、JSON Schema、R0-R4 权限、审批、预算、审计和 SSE 事件。
- 安全边界：不开放任意 Shell / Python / 动态代码执行、不扫描全盘、不读取未授权文件；R3 本地写入逐次确认，R4 外部副作用首版禁用。
- 文档更新：新增 docs/LOCAL_AGENT_TOOLS_PLAN.md；修订 README、下一步交接单、实现状态、实施路线图、本地搜索与 UI 规划、服务端 App 设计、Agent 安全设计和产品范围。
- 验证：本次只更新规划文档，没有修改 Android / Python 业务代码，没有运行 Android / Server CI，也没有生成 APK。现有 S-007 至 S-010 的代码和验收记录保留。
- 当前唯一接续点仍为 S-011；不创建 S-012 等后续编号。


### S-011 实施记录 — DSH 风格响应式聊天工作区与会话侧栏

- 日期：2026-12-19
- 目标：按用户要求在聊天页加入侧边栏，保证手机窄屏体验；此步仅处理 Android 客户端，不改本地工具 / 服务端控制台。
- 修改文件：android/app/src/main/java/us/zhixing/ai/MainActivity.kt。
- 实现：白色 Material 3 配色；宽屏 / 平板 760dp 以上固定 292dp 会话侧栏；手机使用 Material 3 抽屉导航，顶栏按钮打开，选中会话或新建后自动收起；侧栏支持新建、标题搜索、切换、删除、刷新和连接设置。
- 聊天排版：用户消息使用浅蓝靠右气泡；助手正文直接铺在白色阅读区；输入卡使用 IME 与系统导航栏 Insets 避让；普通聊天 / Agent 仍调用既有 SSE API。
- 代码提交：8ce3af123c832a15361ee244aa8ee65ab714739c。
- 自动化验证：Android CI Run #50472030329 正在执行；本记录写入时构建 / 单元测试尚无最终结果。
- 真机验收：未完成；需在目标手机检查竖屏抽屉、手势、切换后关闭、横屏固定栏、软键盘和输入区无遮挡。
- 范围边界：没有实现完整 DSH 的思考折叠、工具步骤、Markdown / LaTeX、模型选择和 Token / 耗时统计；没有改服务端及 S-010 托管搜索。
- 下一步：完成 CI 与目标手机视觉验收后，再确定下一项有限交付。


#### S-011 CI 验收补记（同一交付，不新增编号）

- 日期：2026-12-19
- 自动化验证：Android CI Run #50472030329 **success**；工作流执行 :app:testDebugUnitTest、:app:assembleDebug 和 Artifact 上传步骤，三者均成功。
- APK Artifact：zhixing-ai-debug-apk，9,706,046 bytes，Artifact ID 17303188425；保留至 2026-12-26（UTC）。构建链接：https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50472030329
- 代码提交：8ce3af123c832a15361ee244aa8ee65ab714739c。
- 结论：S-011 已达到代码提交和 CI 验证条件；**目标手机视觉 / 键盘验收尚未完成**，因此不能标记为设备已验证。
- 下一步：让用户在目标手机安装本次 APK，检查抽屉、会话操作和软键盘避让；根据实测结果决定是否需要修正。


### S-011 UI 方案修订 — DSH Mobile 原生组件移植第一批

- 日期：2026-12-19
- 目标：修正第一版聊天界面过于简陋的问题，复用完整 Android Compose 聊天项目中的成熟消息呈现与 Markdown 渲染实现，而不是继续手工堆叠简单文本组件。
- 参考项目：[adgry/dsh-mobile](https://github.com/adgry/dsh-mobile)，MIT License。因其 OpenAI 直连和本地会话存储不符合知行服务端架构，本次只移植 UI / Markdown 组件，不复制其网络、凭据或本地会话实现。
- 修改文件：android/app/build.gradle.kts、android/app/src/main/java/us/zhixing/ai/MainActivity.kt、DshChatComponents.kt、ui/markdown/MarkdownBlocks.kt、MarkdownInline.kt、MarkdownCodeHighlight.kt、MarkdownRenderer.kt、MarkdownSupport.kt、android/app/src/test/java/us/zhixing/ai/ui/markdown/MarkdownParserTest.kt；新增 docs/DSH_MOBILE_UI_INTEGRATION.md、docs/THIRD_PARTY_NOTICES.md，并更新状态 / 路线图 / 交接文档。
- 实现：Assistant 消息支持 Markdown 标题 / 列表 / 引用 / 表格 / 链接 / 代码高亮；用户气泡、助手品牌标识与复制操作；Agent SSE 阶段作为可折叠活动卡；Composer 更换为 DSH 风格圆角输入区。
- 兼容性边界：设备配对、ServerApi、服务端 SQLite、普通聊天 SSE、Agent SSE 均不变；服务端当前没有 reasoning_content，未添加虚构思考卡；附件、模型切换、LaTeX、Token / 耗时暂不显示。
- 验证：新增 Markdown parser 单元测试；本次 Android CI 尚待运行，未宣称构建通过。
- 真机验收：未进行。
- 下一步：运行 Android CI；如果编译 / 测试失败先修复，再记录 APK Artifact。CI 通过后让用户安装检查真实布局。


### S-011 DSH UI 首轮 CI 失败与编译修复

- 日期：2026-12-19
- 复核：最终提交 c631f2f 的 Android CI Run #50474752939 失败；Gradle 重试三次后，唯一报告的 Kotlin 编译错误为 DshChatComponents.kt 第 374 行 unresolved reference heightIn。
- 原因：组件使用 Modifier.heightIn，但忘记导入 androidx.compose.foundation.layout.heightIn。
- 修复：本次补加准确的 Compose layout import；不改变 UI 或网络逻辑。
- 验证：修复后的 Android CI 尚未运行 / 完成；未生成 APK。不得把前述失败 run 标记为通过。
- 真机验收：未进行。
- 下一步：以修复提交跑完整 :app:testDebugUnitTest 和 :app:assembleDebug；根据后续编译结果继续修复。


### S-011 DSH Mobile UI 第一批移植 — CI 修复后通过

- 日期：2026-12-19
- 修复提交：32c8248ec3745c84a671a7541a5adecebed4f645（补齐 DshChatComponents.kt 对 Modifier.heightIn 的 Compose import，并同步失败记录）。
- 验证：Android CI Run #50475215528 **success**；:app:testDebugUnitTest、:app:assembleDebug、Artifact upload 全部成功。运行链接：https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50475215528
- Artifact：zhixing-ai-debug-apk，ID 17304502578，16,593,540 bytes，expires 2026-12-26T10:17:14Z。
- 失败历史：提交 c631f2f 的 Run #50474752939 因缺失 import 失败；修复后 CI 通过。未把失败 run 误标为成功。
- 真机验收：尚未进行；仍需检查真实设备的 Markdown / 代码 / 表格、侧栏、键盘避让和 Agent 活动卡。
- 当前接续：实现真实 reasoning_content 的服务端 SSE、持久化和 Android 折叠展示；不能用假内容代替。


### S-011 真实思考内容链路 — 已提交，等待三类 CI

- 日期：2026-12-19
- 目标：接入 DeepSeek 实际返回的 reasoning_content，支持用户开关、流式显示、折叠以及历史恢复；不造假思考内容。
- 修改文件：server/app/deepseek.py、server/app/storage.py、server/app/main.py、server/tests/test_api.py、server/tests/test_storage.py、android/app/src/main/java/us/zhixing/ai/ServerApi.kt、DshChatComponents.kt、MainActivity.kt、android/app/src/test/java/us/zhixing/ai/ServerApiTest.kt；客户端与图形服务端版本提升至 0.4.0；同步更新 API / 移植说明。
- 服务端：普通聊天请求增加可选 thinking 布尔参数（默认 true）；转为 DeepSeek thinking enabled / disabled；解析上游 delta.reasoning_content 并单独发送 reasoning_delta；部分回答或停止时将正文和思考内容一起持久化。
- 数据库：messages 新增 reasoning_content TEXT NOT NULL DEFAULT ''；初始化时检测旧 schema 并通过 ALTER TABLE 自动迁移，旧历史保留。新增旧库迁移测试。
- Android：ChatMessage 增加 reasoning；SSE 识别 reasoning_delta；Composer 加入“深度思考”开关；思考卡生成时展开、正文出现后默认收起，完成后从 SQLite 历史恢复；Agent 模式隐藏该开关且继续走原来的独立 API。
- 兼容要求：客户端发送新的 thinking 字段，必须同时升级图形化服务端 APK；两端版本已从 0.3.0 / versionCode 3 升级到 0.4.0 / versionCode 4。旧 SQLite 数据自动迁移，旧配对与历史应保留。
- 验证：已加入 Server API 默认开启 / 可关闭 / 部分中断恢复测试、SQLite 旧库迁移测试、Android reasoning SSE / 禁用开关测试。代码提交后 Server Tests、Android Client、Android Server App CI 待运行；当前不得标记通过或提供新版 APK。
- 真机验收：未进行。
- 下一步：修正测试接线问题后运行三类 CI；CI 全部通过后在目标手机同时更新 0.4.0 客户端 / 服务端，测试思考生成、关闭思考、停止后历史和重开会话折叠状态。


### S-011 reasoning 首轮 CI 问题与修复

- 日期：2026-12-19
- 首轮提交：ad94ffa2bce9b5e9da6f22d654c9bac6ba0c9a95。
- CI 结果：Android Server App CI #50475849383 的 Python bridge / Uvicorn 生命周期测试与 Gradle 构建步骤成功，Artifact 正在上传；Server Tests #50475849385 结果 **26 passed, 2 failed**；Android Client #50475849418 当时仍在运行。
- 服务端失败 1：消息 schema 增加 reasoning_content 后，GET history 统一返回空串；create_user_message 返回对象未带该默认字段，导致原有“创建后响应应等于 history”测试不匹配。修复 create_user_message 返回 reasoning_content 空串，统一 API 消息结构。
- 服务端失败 2：旧 SQLite fixture 使用 created_at='now'，而新插入消息用 ISO 时间；字符串排序会将 'now' 排到新时间之后，测试错误取到旧消息。修复 fixture，改用固定早期 ISO timestamp，使测试准确验证新消息可读取。
- 真机验收：未进行。
- 下一步：重新跑 Server Tests、Android Client、Android Server App；若有新错误，按日志继续修复，三类通过后才交付 0.4.0 双 APK。


### S-011 reasoning CI 第二轮测试修复

- 日期：2026-12-19
- 修复提交：d85bd51cecf6f97114171aeb64f14e04a39edfef。
- 服务端修复：create_user_message 返回结构增加 reasoning_content 空串，与历史查询 schema 一致；迁移测试的旧消息 created_at 改用固定早期 ISO 时间，避免文本排序错误。
- 验证：Server Tests Run #50476033092 success，28 passed, 1 warning。链接：https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50476033092
- Android Client Run #50475849418：Kotlin 编译 / APK assemble 通过，但 streamChatCanDisableThinking 测试超时。原因是 mock 发送 [DONE] 结束帧；当前监听器仅以 completed 事件触发完成回调。测试 fixture 已改为发送 completed event，不改变生产 SSE 逻辑。
- Android Server App Run #50476033046：Python dependencies / syntax / bridge lifecycle 步骤正在执行；需继续核对 Gradle 与 Artifact 上传。
- 真机验收：未进行。
- 下一步：将客户端测试 fixture 修复与此记录一同提交，重跑 Android Client；等待 Server App CI 成功后检查两个 0.4.0 APK Artifact。


### S-011 reasoning 链路 — 三类 CI 全部通过与 0.4.0 APK 产出

- 日期：2026-12-19
- 最终客户端测试修复提交：f59bcfb344f4f834f193f9fb77c6642670902731。禁用思考测试改为发送 completed SSE event，避免使用仅用于终止数据流、不会触发 ChatStreamListener.onCompleted 的 [DONE] 帧。
- Server Tests：Run #50476033092 **success，28 passed, 1 warning**。链接：https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50476033092
- Android Client：Run #50476175297 **success**；:app:testDebugUnitTest、:app:assembleDebug、Artifact 上传全部通过。Artifact `zhixing-ai-debug-apk`，ID 17304774247，16,600,491 bytes；SHA-256（Artifact ZIP）5109f93f913787eebebfedbe8b664c50764df24fe8252f0386821e2565487e51。
- Android Server App：Run #50476033046 **success**；Python 3.13 依赖安装、Pydantic pure-python wheel、bridge syntax / lifecycle test、Gradle build、Artifact 上传全部通过。Artifact `zhixing-ai-server-debug-apk`，ID 17305111658，29,880,498 bytes；SHA-256（Artifact ZIP）cd9366924495b284b85bdab9ef1a672d291e549cfbc022f525e7fb77c38864ba。
- 客户端与服务端版本均为 0.4.0 / versionCode 4；客户端请求已扩展 thinking 字段，必须配套升级新版服务端。旧 SQLite 自动迁移 reasoning_content 列，保留既有会话 / 消息 / 配对令牌，无需清库 / 重新配对。
- Artifact 下载：客户端 https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50476175297/artifacts/17304774247；服务端 https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50476033046/artifacts/17305111658。两个 Artifact 保留至 2026-12-26 UTC。
- 真机验收：尚未进行。需同时安装两个 0.4.0 APK，测试深度思考开关、实时思考卡、正文到达后折叠、停止后历史恢复、重启会话后显示思考记录、抽屉与键盘布局。


### S-011 — 按用户要求将 DSH Mobile 聊天工作区整体移植为主界面

- 日期：2026-12-19
- 用户反馈：此前只移植了 Markdown、消息局部组件、Agent 活动卡和 Composer，主聊天页仍由旧版 ConversationHomeScreen 自行实现，视觉差异有限；用户明确要求“直接移植界面”。
- 方向修正：不再继续给旧页面叠加组件。以 DSH Mobile（adgry/dsh-mobile，MIT）完整工作区作为主界面结构，保留知行自己的配对 / 网络 / 数据架构。
- 新增：android/app/src/main/java/us/zhixing/ai/DshWorkspaceScreen.kt，提供 DSH 风格顶栏、完整会话抽屉、搜索、新建 / 删除、欢迎页、消息列表、导出 Markdown、连接设置页和页面转场。
- 主流程：AppRoot() 配对后由旧 ConversationHomeScreen 切换到 DshWorkspaceScreen；旧页面仍留在源码中，但不再作为用户实际主入口。
- 复用已有 DSH 组件：消息 / reasoning / Agent 活动卡 / Composer，以及 Markdown block、inline、code highlighter 和 table renderer。
- 知行后端边界：不改服务端或 API；继续使用 Android Keystore 配对令牌、ServerApi、普通聊天和 Agent SSE、服务端 SQLite。没有带入 DSH 的直连 OpenAI Client、Provider API Key 编辑和本地会话数据库。
- 功能限制：由于 API 尚未提供模型切换、附件、单条消息操作、重命名 / 置顶、Token / 时间统计和 LaTeX，暂不显示这些无效控件。
- 版本：Android 客户端从 0.4.0 / versionCode 4 升至 0.5.0 / versionCode 5；服务端继续保持 0.4.0，接口未变化。
- 代码提交：2ba644fa66c7c63ebda2aa6abc5ca7c1417d8739（新增工作区）、48010c91b51f177f8a98c77037e20f5e4475701d（主流程接入）、bfcf3e7f48f2829fb2741690c8a43ceaa680b31e（版本更新）。
- CI：Android Client Run #50478998875 success；Gradle unit tests、Debug APK 构建、Artifact 上传全部成功。链接：https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50478998875
- Artifact：zhixing-ai-debug-apk，ID 17306127235，16,692,490 bytes；下载：https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50478998875/artifacts/17306127235；到期 2026-12-26T10:59:15Z。
- 真机验收：尚未进行；用户只需安装 0.5.0 客户端，现有 0.4.0 图形服务端与配对数据可保留。
- 下一步：目标手机确认整体 DSH 界面、会话操作、键盘避让、reasoning / Agent、设置页与横屏显示；按真实反馈修复，不继续做无目标的微小 UI 步骤。


### S-011 视觉一致性修正 — 按 0.5.0 真机截图反馈重做 DSH 组件（CI 待完成）

- 日期：2026-12-19
- 用户反馈：0.5.0 首页截图仍像默认 Android 原生组件，未达到直接移植 DSH 界面的预期。
- 复核上游：adgry/dsh-mobile 本身采用 Kotlin + Jetpack Compose，并非网页 UI；但它有完整的固定 DSH 色板 / 排版、SmallIconButton、Composer、ConversationDrawer、MessageItem 等具体定制实现。此前虽换了界面骨架，却又自行用默认 Material3 控件重写关键视觉，这不是足够忠实的移植。
- 修改：新增 DSH 配色与 typography（`ui/theme/ZhixingDshTheme.kt`）、紧凑按钮 / 模式 capsule / 动效组件（`ui/components/DshCommon.kt`）；重做 Composer、顶栏按钮、抽屉、欢迎页、用户气泡、Assistant 正文和思考卡。
- Composer 变化：移除默认 Material FilterChip 和高大的两层输入卡；改成 DSH 紧凑 BasicTextField、输入面板和圆形发送 / 停止按钮；普通 / Agent / 深度思考使用自定义 capsule，保留知行独有模式。
- 架构：仅 Android UI；保留现有 ServerApi、Android Keystore 配对令牌、服务端 SQLite、普通 / Agent SSE；服务端 0.4.0 不需要升级。
- 版本：客户端 0.5.1 / versionCode 6。
- CI：Android Client Run #50488598955 仍在执行，测试 / assemble 阶段尚未返回最终结论；Artifact 未上传，不可宣称通过或给出下载链接。
- 设备验收：0.5.0 截图仅证明原版本视觉未达预期；0.5.1 尚未安装到目标手机。后续必须先取得 CI 成功 / APK，再由用户提供新截图验收。


### 0.5.1 首轮 CI 编译错误与修复

- 日期：2026-12-19
- CI：Android Client Run #50488598955 失败；Gradle 测试 / assemble 在三次重试中都命中同一个 Kotlin 编译错误，因此 Artifact 上传被跳过。
- 错误：`DshChatComponents.kt:474:26 Unresolved reference 'clip'`。
- 根因：新的圆形发送 / 停止控件调用了 `Modifier.clip(CircleShape)`，但文件缺少 `androidx.compose.ui.draw.clip` import。
- 修复提交：`7864a74f2555f2c631632014570d37a840e41192`，只补齐 Compose import，不改 UI 或业务逻辑。
- 下一次 CI：由修复提交触发，当前等待结果；未宣称 0.5.1 构建通过，未生成可下载 APK。


### 0.5.1 DSH 视觉一致性修正 — 第二轮 CI 完整通过并产出 APK

- 日期：2026-12-19
- 修复：`7864a74f2555f2c631632014570d37a840e41192` 为 `DshChatComponents.kt` 补入 `androidx.compose.ui.draw.clip` import。
- CI：Android Client Run #50488932635 **success**；`:app:testDebugUnitTest`、`:app:assembleDebug`、Artifact 上传均通过。链接：https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50488932635
- Artifact：`zhixing-ai-debug-apk`，ID `17309528415`，16,708,558 bytes；到期 `2026-12-26T12:45:54Z`。下载：https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50488932635/artifacts/17309528415
- 版本：客户端 0.5.1 / versionCode 6；服务端仍是 0.4.0。无需升级服务端、重新配对或清库。
- 真机验收：尚未完成；用户应安装 0.5.1 后提供新首页截图，重点确认紧凑 Composer、DSH 自定义控件观感、抽屉、键盘避让和聊天页。


### S-011 视觉反馈修正 0.5.2 — 复用 DSH 原版 Composer / 顶栏模式选择

- 日期：2026-12-19
- 用户反馈：0.5.1 真机截图仍有很多组件与 DSH 原版不同，尤其底部模式胶囊 + 输入框上下两层结构。
- 上游对照：DSH 原版 ChatScreen 将服务 / 模型选择放在顶栏标题区域，Composer 只有紧凑输入框和圆形发送 / 停止按钮；欢迎页没有重复的新建对话按钮；设置页使用 DSH Section、SmallIconButton、TextButton。
- 修改：
  - DshComposer 移除普通 / Agent / 深度思考的独立按钮行，改为单行 DSH Composer；输入区域使用 surfaceContainerHigh / 22dp 圆角 / 细边框 / BasicTextField，右侧 44dp 圆形发送 / 停止按钮；支持键盘 Send action。
  - 将模式选择迁移到顶栏副标题下拉菜单；普通聊天与联网 Agent 选择，以及深度思考开关仍保留。
  - 欢迎页移除上游 DSH 不存在的重复“新建对话”操作，回到上游欢迎布局。
  - 设置页返回按钮改用 DSH SmallIconButton；连接测试改用轻量 TextButton；Section 容器使用 surfaceContainerLow 背景，不再叠加额外描边。
- 客户端版本：0.5.2 / versionCode 7；服务端 API 未变化，0.4.0 图形服务端兼容。
- CI：Android Client Run #50494476555 正在执行；单元测试 / APK 构建 / Artifact 上传尚未出最终结果。不能宣称本版本已通过或提供 APK。
- 设备验收：0.5.2 尚未安装到目标手机；需等 CI 通过后由用户截图验收。


### 0.5.2 首轮 CI 编译问题与修复

- Android Client Run #50494476555 失败，单测 / APK 构建步骤因 Kotlin 编译错误终止，Artifact 上传跳过。
- 错误位置：`MainActivity.kt:926` 与 `934-935`，旧版历史 `ConversationHomeScreen` 仍向 `DshComposer` 传递已移除的 `onModeChange`、`thinkingEnabled`、`onThinkingChange` 参数。
- 根因：Composer API 收敛为 DSH 单行输入器后，没有同步更新源码中保留的旧页面调用点；旧页面不再是实际入口，但仍参与编译。
- 修复提交：`cd605a4881536a0f7e4f1e217d6570b4688d3cd7`，更新旧页面调用参数，与新组件签名一致；不改变主页面逻辑。
- 后续 Android CI 由修复提交触发；完成前 0.5.2 仍不可发布。


### 0.5.2 最终 CI 成功与 APK Artifact

- Android Client Run #50494760698 **success**；`:app:testDebugUnitTest`、`:app:assembleDebug`、Artifact 上传和 cleanup 均通过。
- Artifact：`zhixing-ai-debug-apk`，ID `17312293348`，16,709,661 bytes，到期 2026-12-26T13:46:43Z。
- 下载：https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50494760698/artifacts/17312293348
- 首轮 CI #50494476555 的旧 Composer 调用参数问题已由提交 `cd605a4881536a0f7e4f1e217d6570b4688d3cd7` 修复；第二轮完整通过。
- 客户端版本 0.5.2 / versionCode 7；服务端保持 0.4.0。
- 真机验收仍待用户安装后反馈；0.5.2 不代表视觉验收已关闭。


---

### S-011 0.5.3 — DSH 核心聊天组件移植、滚动行为与 CI 验证

- 日期：2026-12-19
- 用户要求继续直接移植 DSH Android 聊天界面，不再只做外观相似的局部仿制。复核上游 adgry/dsh-mobile：本身是 Kotlin + Jetpack Compose 原生 Android 项目，包含 ModalDrawerSheet、NavigationDrawerItem、BasicTextField、Material3 IconButton 等。因此移植目标是组件结构、排版、尺寸、主题和交互细节，不是改成 WebView 或移除所有 Material 原生组件。
- 上游版本固定：5a24137267d4d7b6d426f24f152baa2ef6ccf5b5，MIT。第三方来源与许可证已补充到 docs/THIRD_PARTY_NOTICES.md。
- 新增 android/app/src/main/java/us/zhixing/ai/DshMobileUi.kt：
  - DshMobileConversationDrawer：按 DSH 抽屉结构移植搜索、新建、会话列表和删除菜单；对接知行现有 Conversation DTO。
  - DshMobileComposer：按上游紧凑输入器结构移植；保留语音识别与普通 / Agent 发送文案；附件上传未开放，因为服务端没有对应 API。
  - DshMobileMessageItem：按 DSH 用户浅蓝气泡和 Assistant 阅读式正文布局移植；保留复制和已有 reasoning 展示；不显示后端未支持的单条消息操作。
  - DshMobileWelcomePane：移植欢迎图形、标题与建议问题。
- 修改 DshWorkspaceScreen.kt：主流程切换到新组件；语音识别通过 Android Activity 返回后填入草稿，不直接发送；不修改配对、ServerApi、SQLite 或 SSE。
- 修改 DshCommon.kt：DshSmallIconButton 改为上游对应的 Material3 IconButton 行为。
- Composer 多行修复：固定高度 24dp 会剪裁多行文本；改为 heightIn(min = 24.dp, max = 144.dp)，最多 6 行。
- 进一步按上游调整欢迎页居中和消息区边距；流式滚动改为仅在用户靠近底部时自动跟随，主动上滑阅读不被强制拉回，并增加回到底部入口。
- 客户端版本从 0.5.2 / versionCode 7 升至 0.5.3 / versionCode 8；服务端仍为 0.4.0，API / SQLite / 配对兼容不变。
- 主要代码提交：
  - d9dee2be87749b5f237e0ebda2df28e583fcad3a — 首轮 DSH 核心组件移植。
  - adedb636a6e3d56962c0e05b12a944eef8ac1725 — Composer 多行输入高度修正。
  - 4a831c867c1bae1d79850ca49a03edeccb8c8973 — 欢迎页居中、滚动跟随 / 回到底部、0.5.3 版本更新。
  - 282c816c6a3ceb0c7213fd719e780684b0d97dd4 — 补齐抽屉 Add 与欢迎页 AutoAwesome 图标导入。
- CI 过程：Android Client Run #50496564631 / #50496615470 / #50496912925 因 DshMobileUi.kt 漏掉 Icons.Outlined.AutoAwesome 和 Icons.Outlined.Add 导入而失败，未上传 APK；在 282c816c6a3ceb0c7213fd719e780684b0d97dd4 补齐导入后，Android Client Run #50496969675 success。
- 最终验证：:app:testDebugUnitTest、:app:assembleDebug、Artifact 上传、cleanup 全部通过。
- APK Artifact：zhixing-ai-debug-apk，ID 17312944190，16,729,333 bytes；到期 2026-12-26T14:09:35Z；SHA-256 8c7885ce2430887076c1b409375529636935e95818b0d2de080cd413844408b1。
- 下载：https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50496969675/artifacts/17312944190
- 真机验收：尚未进行。需检查欢迎页、抽屉、消息、Composer 多行、语音、键盘避让、滚动跟随 / 回到底部、深度思考、Agent 和设置页。
- 当前唯一下一步：目标手机验收 0.5.3；不把 CI 结果当成设备视觉 / 性能验收，也不提前开始下一开发主题。


---

### S-011 0.5.4 — 按用户设备实际 SimpleChat v1.1.3 移植聊天视觉基线

- 日期：2026-12-19
- 用户 About 截图确认：App 为 SimpleChat 1.1.3 (16)，包名 com.simplechat.app，项目地址 https://github.com/Pokanshuu/Simple-Chat。
- 上游锁定：标签 v1.1.3，commit ce0e5f830794d1708ad38a6c5bb13d748ffa8ce5；MIT License。此前曾短暂检查 v1.2.6，但本轮最终以用户设备安装的 v1.1.3 源码为准。
- 修改文件：
  - android/app/src/main/java/us/zhixing/ai/ui/theme/ZhixingDshTheme.kt：采用 SimpleChat v1.1.3 浅色主题与 typography；保留 ZhixingDshTheme 兼容入口和 DshMonoFamily 兼容别名。
  - android/app/src/main/java/us/zhixing/ai/ui/theme/SimpleChatDesignTokens.kt：记录 v1.1.3 间距、圆角、用户气泡形状及品牌 / 文字 / 占位 / 描边 / 输入底色。
  - android/app/src/main/java/us/zhixing/ai/DshWorkspaceScreen.kt：顶栏改为 56dp 单行布局；模式菜单从标题区移入底部输入栏模式胶囊；保留更多操作、新建、抽屉和 ServerApi。
  - android/app/src/main/java/us/zhixing/ai/DshMobileUi.kt：空态改为 44dp 对话图标 + “一起对话，开始创作吧”；输入区改为白色 24dp 圆角面板和 32dp 控件行；用户消息最大宽度 82%，14dp 横向 / 11dp 纵向内边距，背景 #DCE6FF，SimpleChat 非对称下角圆角。
  - android/app/src/main/java/us/zhixing/ai/MainActivity.kt：主界面使用新 SimpleChat 主题。
  - android/app/build.gradle.kts：客户端升级至 0.5.4 / versionCode 9。
- 服务端边界：没有修改 server/、server-android/、API schema、SQLite、配对令牌或普通 / Agent SSE。图形服务端 0.4.0 继续兼容；不需要清库 / 重配。
- 保留限制：会话抽屉仍采用 DSH 风格组件；Markdown / reasoning / Agent 活动仍使用知行现有渲染；不移植 SimpleChat 的 Room / Provider / API Key 和本地会话层；附件 / 上下文统计等后端未支持功能不显示。
- 主要代码提交：
  - 061cc1a8cea816d566cc825790f2833a55eeab73 — 第一批 SimpleChat 浅色主题和界面基线。
  - 83d66203f9d9a9c68d9eba37df3c40972f153303 — Composer divider import 修正。
  - 993b6411751547709ce4dad4ffdcae16e98e51dd — 单行顶栏、32dp 操作行、气泡布局。
  - e0e60f7d82e7d663563c7c086118db36fdeb1dec — 主题兼容入口与 v1.1.3 色值修正。
  - e77187b1187f7c226dbc504313383c20700b2f3f — 输入面板轻阴影与来源注释。
  - 2cd0fd965e6f5e32980d46df1373d177188b7af5 — 组件导入和宽度作用域修正。
  - 884db65570c3ea9b405de4823b82c4fb506ce371 — 用户消息气泡代码整理。
  - 60011121a875a7e861f64b8701a03f13dd790317 — 补齐 SimpleChatPalette 导入，最终 CI 通过。
- CI：中间 Run #50502923904 / #50502969034 / #50503442411 / #50503556658 / #50503681765 / #50503738381 曾失败，修复后 Run #50504042488 success。
- 最终验证：:app:testDebugUnitTest、:app:assembleDebug、Artifact 上传和 cleanup 全部通过。
- APK Artifact：zhixing-ai-debug-apk，ID 17316156899，16,732,864 bytes；SHA-256 92df9e4543e9b7761314b2d20ec7c4b81eaa76d7d2915748dae1fddc0fcd4de8；到期 2026-12-26T15:20:05Z。
- 下载：https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50504042488/artifacts/17316156899
- 真机验收：尚未进行。下一步安装 0.5.4，提供首页和实际对话截图，核对顶栏、空态、用户气泡、助手 Markdown、输入面板、键盘避让与抽屉。


---

### S-011 0.5.5 — 修复弹出菜单外观与 IME 输入栏定位

- 日期：2026-12-19
- 目标：根据 0.5.4 真机截图，修复顶部更多菜单、Composer 模式菜单和键盘弹出时 Composer 位置。
- 修改文件：
  - android/app/src/main/java/us/zhixing/ai/DshMobileUi.kt：
    - 新增 SimpleChatPopupCard / SimpleChatPopupItem，共用浅灰白色浮层、18dp 圆角、1dp 描边、8dp 阴影和紧凑菜单项。
    - 模式菜单改用 Popup，宽 176dp；普通对话、联网 Agent、深度思考保留现有回调与状态。
  - android/app/src/main/java/us/zhixing/ai/DshWorkspaceScreen.kt：
    - 更多菜单改用相同 Popup 卡片，宽 216dp，导出 / 删除行为和删除确认流程不变。
    - Composer bottomBar 容器追加 imePadding()，与 navigationBarsPadding() 一起使用。
  - android/app/src/main/AndroidManifest.xml：MainActivity 显式设置 windowSoftInputMode=adjustResize。
  - android/app/build.gradle.kts：versionCode 10，versionName 0.5.5。
- 服务端没有修改：API、SQLite schema、配对、Keystore token、SSE 和模型 Key 边界不变。
- 代码提交：
  - 476d03e1b54191bd906a8d1c5eb8c962f86c3bf2 — 自定义浮层、输入法避让和版本号更新。
  - c3dcbdbb9eb320407ad3c067044683f231083a46 — 修复弹出菜单形状与 IME modifier imports。
- CI：Android Client Run #50505688066 **success**。
- 已通过：:app:testDebugUnitTest、:app:assembleDebug、Artifact 上传、CI cleanup。
- APK Artifact：zhixing-ai-debug-apk，ID 17316512899，16,738,880 bytes；SHA-256 8b7231caafefc42ee8dae0b11b6ce547cf2396461bb90588bde484964ef3e6dc；到期 2026-12-26T15:36:10Z。
- 下载：https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50505688066/artifacts/17316512899
- 真机验收：尚未进行。下一步安装 0.5.5，重点检查两个菜单实际浮层位置，以及软键盘弹出 / 收起时输入栏是否整体平滑上移 / 复位。

---

### 0.5.5 真机截图复核：模式菜单遮挡 Agent 活动卡片

- 日期：2026-12-20
- 用户提供 0.5.5 真机聊天截图；模式菜单采用的浅色圆角浮层已生效，但展开时覆盖了 Agent 活动卡片。
- 代码定位：DshMobileComposer 的模式 Popup(alignment = Alignment.BottomStart) 以底部模式胶囊为锚点向上展开。Popup 不参与 Scaffold bottomBar 的布局测量，聊天列表不会自动为其预留空间；当 Agent 活动卡片位于列表末端时，菜单会覆盖其可见内容。
- 本轮完成：复核最新 main、README、交接单、状态、路线图、开发日志、SimpleChat 适配记录及 Popup / Composer / Scaffold 实现；将复现现象、根因和下一有限交付同步写入上述文档。
- 本轮未完成：尚未改动 Kotlin UI 代码，未产生修复版 APK。不能把现有 CI #50505688066 / Artifact 17316512899 当成本轮修复验证。
- 下一步：修正 Popup 与聊天内容的空间关系，保留 Agent 卡片和全部模式选项；核对 IME 打开 / 收起时锚点与系统 Insets；随后运行 :app:testDebugUnitTest、:app:assembleDebug 并确认新 Artifact。
- 真机验收：仍待修复版 APK 安装后确认。


---

### S-011 0.5.6 — 将模式菜单改为 Composer 内联布局

- 日期：2026-12-20
- 基线：main `18bc3574f1f7a0dfd0a0ac4ac3a04886bc997e3c`；修复分支：`fix/0.5.6-inline-mode-menu`。
- 修改文件：
  - `android/app/src/main/java/us/zhixing/ai/DshMobileUi.kt`：
    - 移除模式按钮对应的独立 Compose `Popup` 和锚点偏移。
    - 在 Composer 内使用 `AnimatedVisibility` 插入菜单行；该行作为实际布局内容参与测量，展开时增加 bottomBar 高度，让 Scaffold 为菜单预留空间。
    - 菜单卡片左边缘按 32dp 设置按钮 + 8dp 操作间距对齐模式胶囊；保留普通对话、联网 Agent、深度思考菜单项及原回调。
    - 模式按钮支持展开 / 收起；系统返回键关闭菜单；输入框重新获得焦点时关闭菜单。
  - `android/app/build.gradle.kts`：客户端升级到 0.5.6 / versionCode 11。
- Insets / IME 复核：
  - `AndroidManifest.xml` 仍显式设置 `windowSoftInputMode=adjustResize`。
  - `DshWorkspaceScreen` bottomBar 仍使用 `navigationBarsPadding().imePadding()`；Compose Insets padding modifiers 会在 IME Insets 变化时自动同步布局动画，因此没有增加手动键盘高度 / translation 偏移，避免双重位移。
  - 顶部更多菜单仍是 Popup；它不是本次截图复现的底部模式菜单，不在本次改动范围。
- 服务端 API、SQLite、配对、Keystore token、普通 / Agent SSE 与模型 Key 边界未改。
- 自动化验证：本提交触发 Android Client CI；结果待回填。
- APK：待 CI Artifact 上传后回填链接与 SHA-256。
- 真机验收：待用户安装 0.5.6，重点查看模式菜单与 Agent 活动卡片 / 输入框不再重叠，以及 IME 开合动画。


#### 0.5.6 自动化验证结果回填（2026-12-20）

- 最终 Android 代码提交：1af84f2040d8ed06d7ea00b4eb9b5dac6c03dd33。
- Android Client Run #50585349367：success。
- :app:testDebugUnitTest、:app:assembleDebug、zhixing-ai-debug-apk Artifact 上传均成功。
- Artifact ID：17349557205；大小：16,739,671 bytes；SHA-256：2d6b2d79a51282dfb34e500c719dcf018e381842674385d4020c115b2175efe6；到期：2026-12-27T05:21:23Z。
- 下载：[0.5.6 客户端 APK Artifact ZIP](https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50585349367/artifacts/17349557205)。
- PR #1 已创建，基于相同 Android 代码提交；CI 结果对应最终代码 SHA，不使用中间提交的构建记录。
- 真机验收仍待用户完成：模式菜单是否真实腾出空间、Agent 活动卡是否完整、输入栏随 IME 动画是否自然。


#### 0.5.6 合并 main 与 APK 核验（2026-12-20）

- PR #1 已 squash merge；main 合并提交：`e2e4aa1be70d7559090e3881e8d5c2ebf15a3a81`。
- 模式菜单实现与文档已进入 main。0.5.6 APK Artifact 从最终 Android 代码提交 1af84f2 对应的成功 CI #50585349367 下载并解包。
- APK 文件：`app-debug.apk`，17,237,015 bytes；SHA-256：`7ed1c2e2477a7cf6dd1ad304bbec34a5d15510b2c667998507723311d7cb49dc`。
- GitHub Artifact ZIP：ID 17349557205，16,739,671 bytes；SHA-256：`2d6b2d79a51282dfb34e500c719dcf018e381842674385d4020c115b2175efe6`。
- 用户目标手机验收未完成；不把 CI success 记为真机通过。

### S-011 SimpleChat 参考式聊天设置面板（2026-12-20，开发中）

- 依据：用户提供的两张真机截图，要求将左图小 Popup 改为右图输入卡下方的独立设置面板。
- 旧后端确认：普通聊天请求只接受 `thinking: Boolean`；模型由服务端配置，客户端不传 model / API Key；没有多模型选择接口。
- 本轮代码：Composer 两层布局；普通 / Agent 切换；真实思考二态滑杆；认证模型列表接口；客户端 0.5.7、服务端 App 0.4.1。
- 设计约束：不将 DeepSeek 服务端默认强度伪装成 high / max；当前只展示服务端配置的单个模型，不捏造 GPT 模型或 Provider。
- 自动化和 Artifact：待本分支各 CI 完成后回填。
- 真机验收：待用户安装 0.5.7 与服务端 0.4.1 后确认。

#### 0.5.7 / 0.4.1 自动化验证结果回填（2026-12-20）

- Android Client Run #50587966858：success；:app:testDebugUnitTest、:app:assembleDebug 和 Artifact 上传通过。
- 客户端 Artifact ZIP ID：17350841100；16,756,708 bytes；SHA-256：`1cc580c914db2fd931466925f35edb2c6e649fdffe097ac1a3efc5ffbfc8035e`。
- 客户端 APK：17,253,399 bytes；SHA-256：`aa4312bfaad375cb4650169885d19d191706e80d8a5531d03bd6a313009934af`；[下载 0.5.7 客户端 ZIP](https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50587966858/artifacts/17350841100)。
- Server Tests Run #50587912376：success；新增认证模型元数据端点测试通过。
- Android Server App Run #50587912406：success；Python 3.13 纯 Python Pydantic wheel、语法检查、Uvicorn bridge lifecycle 和 Gradle Build 均通过。
- 服务端 Artifact ZIP ID：17350391650；29,882,132 bytes；SHA-256：`9f96e12a5e1a6c6388ea3416465cda1e253026a3d283eea464dcd3732b0e30ef`。
- 服务端 APK：48,020,797 bytes；SHA-256：`b5793debb241adf18d471cdf1e3c5c5bb6fdb1e780636a92ccdba7a0436eed77`；[下载 0.4.1 服务端 ZIP](https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50587912406/artifacts/17350391650)。
- 真机验收仍待用户完成：输入卡 / 设置卡间距、展开后消息区缩小、模式切换、思考开关、模型刷新、IME 开合。

#### 0.5.7 / 0.4.1 合并 main 与真机验收交接（2026-12-20）

- PR #2 已 squash merge；main 合并提交：`8b2fd9068b2be6c324c3b59f0972982cfbe6c60f`。
- 客户端 0.5.7 / versionCode 12；服务端 0.4.1 / versionCode 5。
- Server Tests、Android Client CI、Android Server App CI 均通过；对应 APK SHA-256 与 Artifact 下载地址已在 README 和 NEXT_SESSION_HANDOFF 中记录。
- 当前唯一未完成项：目标手机安装两端 APK 后验收视觉 / IME / 真实控件功能；CI 成功不等于真机通过。

### S-011 后续修复 — 0.5.8 Agent / Token / 滚动性能与服务端管理台

- 日期：2026-12-20
- 目标：按用户 0.5.7 截图和 DSH Android 参考图，修复 Agent 活动记录、回答位置、无 Token 用量、聊天卡顿，并实际完成服务端控制台 UI。
- 修改文件：`server/app/agent.py`、`server/app/main.py`、`server/app/deepseek.py`、`server/app/storage.py`、对应 Server Tests；Android `ServerApi.kt`、`DshWorkspaceScreen.kt`、`DshChatComponents.kt`、`DshMobileUi.kt`、旧入口 `MainActivity.kt`；服务端 App `MainActivity.kt`；客户端 / 服务端 Gradle 版本文件；本日志及状态文档。
- 结果：
  - Agent 活动记录显示结构化搜索 / 网页读取步骤、进行中 / 完成状态与真实耗时；最终答案保持在活动时间线之后。
  - 用户上滑期间暂停自动跟随；回到底部时恢复；新问题开启新一轮跟随。
  - SSE 输出约 80ms 批量刷新，生成时用轻量纯文本，回答结束后再渲染 Markdown。
  - 从 DeepSeek 最终 usage 读取逐条 input / output / cache / thinking Token 与 Agent search / fetch 次数，持久化到 SQLite；旧库自动迁移，旧消息不补造 usage。
  - 图形化服务端 MainActivity 改为总览 / 模型 / 工具 / 管理四个独立页面。保留旧服务生命周期、Key 加密、WakeLock、数据库导入；尚无的数据统计明确显示暂无。
- 验证：Server Tests #50590211086 success；Android Client CI #50590597875 success；Android Server App CI #50590424652 success。
- APK：客户端 Artifact 17352040083 / APK SHA-256 `50d0f020e62dae7b6cdf9c321ac914c26506106f300818d4d6534a1107cb130c`；服务端 Artifact 17351780721 / APK SHA-256 `6920357ad498a145bfef845d8e593bcec49eb1a1699d14f3fb5a214d2a18be25`。下载地址见 README 与 NEXT_SESSION_HANDOFF。
- 真机验收：待用户安装 0.5.8 与 0.4.2 后确认；不得把 CI 成功当作真机流畅度 / 视觉验收。
- 遗留问题：服务端聚合调用统计、Token 趋势、工具注册表、审批 / 审计仍未实现；本轮只完成真实逐条 Token 和四页基础管理台。
- 下一步：目标手机验收本轮 UI / 功能，再根据截图做有证据的小范围修复。

#### S-011 0.5.8 / 0.4.2 合并 main 与最终 Artifact 回填（2026-12-20）

- PR #3 已 squash merge；main 合并提交：`616ad260440b60f4f5f40338ab6d9cc4dd2b21e6`。
- PR 最终提交：`cc2ce97c4aef2ed7f58fd155e4a52df1cf70adf4`；Server Tests #50591057283、Android Client CI #50591057282、Android Server App CI #50591057249 均 success。
- 客户端 Artifact ID：17351294481；16,771,348 bytes；ZIP SHA-256：`9714b44e203d07ade9932f5f85ab12a945e406e3fe2bddbebad34185d5dfd667`；APK SHA-256：`1fedf329224200f393c4be7fe540091857510628c5de25d08fa4bcee1998403d`。
- 服务端 Artifact ID：17352215254；29,898,074 bytes；ZIP SHA-256：`885618c0cb5f33e926ada112072fcee9acbe4cf455d8bada134c3ba749ce5235`；APK SHA-256：`201172a4f5e3b8d737bd800a22342eccb10031c6cf08297c9ac109ecd9c799d9`。
- 下载链接与 SHA-256 已更新至 README / NEXT_SESSION_HANDOFF。
- main 合并后 workflow 正在独立复核；真机验收仍待用户完成。

- main 合并提交 `616ad260440b60f4f5f40338ab6d9cc4dd2b21e6` 的 Server Tests #50591247710、Android Client CI #50591247681、Android Server App CI #50591247693 均 success。

### S-012 — 本地日期工具、Token / 上下文面板与后台管理结构改版

- 日期：2026-12-20
- 分支：feat/local-date-context-admin-v2，未合并。
- 目标：修正“今天几号”使用模型猜测日期；将 Token 用量 / 上下文窗口独立显示在 Composer 下方；把服务端 UI 按旧版知行 AI 管理后台结构重做；核实手机本地搜索是否真实集成。
- 服务端修改：新增 server/app/local_tools.py；普通聊天与 Agent 路由都在 API Key 校验前处理 date_time；日期 / 相对日 / 星期 / 时钟取自当前设备本地时区。
- 模型契约：/api/v1/models 对 deepseek-flash 声明 1,000,000 token 上下文窗口；未知模型不猜测容量。
- 客户端修改：新增 DshUsageContextPanel，放在 composer 下方；显示真实 Provider usage 累计、输入 / 输出 / 缓存 / 思考 Token；上下文占用基于最近 40 条消息和草稿估算，并展示预计剩余容量。
- 管理台修改：五个分区总览 / 模型API / 提示词Agent / 调用记录 / 安全备份；SQLite 新增 service_settings 存储普通聊天和 Agent 补充提示词；新增管理 overview / prompts API 和 loopback 403 guard；UI 显示当前 Provider / 模型 / Base URL / Key 配置状态，但不回显密钥。
- 安全：即使服务之后配置为 LAN listener，管理概览和提示词接口仍拒绝非 loopback 来源；Base URL 输出只保留 scheme / hostname / port，不暴露 URL userinfo。
- 本地搜索核验：当前代码仅有 DeepSeek 云端托管 deepseek_web_search / deepseek_read_url；本地网页搜索尚未集成。RustXNG v0.41.0 许可 AGPL-3.0-or-later；Android NDK 原生编译探针正在执行，许可证审查未完成前不打包。
- CI 已知结果：Server Tests #50594868542 success；Android Server App CI #50594868570 success；Android Client CI #50594754584 success。更晚的 loopback 403 / 版本号提交正在重跑，最终状态需以最新 SHA 运行记录为准。
- 版本候选：客户端 0.5.9 / versionCode 14；服务端 0.4.3 / versionCode 7。
- 真机验收：待完成构建、安装和用户确认；不能用 CI 代替手机体验验证。


### S-013 — SearchMob 本机搜索桥接与候选构建验收

- 日期：2026-12-20
- 分支：`feat/local-date-context-admin-v2`。
- 目标：在已完成的本地日期工具、Token / 上下文面板和服务端管理后台之上，交付可被知行 Agent 显式调用的手机本地网页搜索。
- 修改文件：`server/app/local_search.py`、`server/app/main.py`、`server/tests/test_api.py`、服务端 Android Manifest / MainActivity，以及 README、状态、路线图和交接文档。
- 实现：知行服务端通过 `127.0.0.1:8787` 调用独立 SearchMob 伴侣应用的 `/healthz` 和 `/api/search?q=`；对明确的“本地搜索 / 本机搜索”前缀触发；结果限制数量、长度、URL scheme / userinfo 并去重。
- 执行边界：本地搜索失败时返回清晰错误，不回退到 DeepSeek 云端；普通 Agent 请求仍保留原 DeepSeek 托管搜索 / 读取路径。SearchMob 不随知行 APK 分发，需用户单独安装并启动；上游版本 v26.11.02，AGPL-3.0。当前无本地 web_fetch、通用 Tool Registry 或模型自主编排。
- 同步修正：Android 管理台可检测 SearchMob，并打开已安装的 `org.searchmob` 或上游发布页。服务端本机管理 API 仍 loopback-only。
- 验证：Server Tests #50596380199 success（48 passed）；Android Client CI #50595148318 success；Android Server App CI #50596476614 success；RustXNG v0.41.0 Android ARM64 NDK probe #50595466811 success，产物为 Android aarch64 ELF，37,757,792 bytes。RustXNG 只是编译探针，未打入 APK / 未用于本地搜索运行时。
- APK Artifacts：客户端 ID 17353601546，ZIP SHA-256 `fdfb0a9f7f822bc526050ffaf45711a6d04e21658190c525bfe03ff9e628662b`；服务端 ID 17354086246，ZIP SHA-256 `0579de59ad3587257baf4ffd6417a0498a7b29a1f11d7aea51b4ffa92fb13854`。链接见 README / 交接单。
- 真机验收：未完成。CI 中 SearchMob 使用 MockTransport，仍需目标手机安装三项 APK / 应用后验证真实查询与服务运行。
- 遗留问题：本地 web_fetch、通用 Tool Registry、模型自动编排、SearchMob 不可用提示的体验细化，以及真机搜索验收。
- 下一步：创建 PR；PR checks 全部通过后合并 main，再进行目标手机验收。

#### S-013 后续修正 — 将本地搜索路由限定为明确选择

- 日期：2026-12-20
- 复核发现：最初前缀解析同时接受“帮我查一下 / 搜一下 / 联网搜索”等泛化表达，可能将用户未指定本机执行位置的普通请求转入 SearchMob。
- 修改：删除泛化前缀，只保留明确的“本地搜索 / 本机搜索 / SearchMob search”表达；更新回归测试，确认“帮我查一下明天天气”“搜一下 Android Rust”“联网搜索最新 AI 新闻”均不会被本地路由接管。
- 结果：用户明确选择本地 SearchMob 时才调用本机服务；其余普通 Agent 请求仍保留原云端路径。PR #4 最新 Server Tests 必须覆盖本次修改。

### S-013 最终交付 — PR #4 squash merge main

- 日期：2026-12-20
- PR：[#4](https://github.com/PaleSquire71029/zhixingaiapp/pull/4) 已合并；main 提交 `52d1bc2ead4df654eae59bf3799c1953e00282c7`。
- 版本：Android Client 0.5.9 / versionCode 14；Android Server 0.4.3 / versionCode 7。
- 最终 PR 检查：Server Tests #50600351976 success（48 passed）；Android Client CI #50600351974 success；Android Server App CI #50600351911 success。
- 最终客户端 Artifact：ID 17355152872，ZIP SHA-256 `2640c701932b29387ab4034e7634c3bdd41b0cc431a4a07e96755d1a43c4d7d1`。
- 最终服务端 Artifact：ID 17356125093，ZIP SHA-256 `95759effe6d790bc8cb3a3913fe740a7a6e6ea790b887c4606f0c56359ebeb94`。
- 下载链接见 README.md 和 docs/NEXT_SESSION_HANDOFF.md。
- main push 独立复核工作流 #50600521762 / #50600521790 / #50600521799 / #50600521789 已触发。
- 真机验收：未完成；目标设备需安装两端 APK 与独立 SearchMob，执行真实查询与 UI / Token / 上下文 / 管理页检查。


### S-014 — 统计 / 上下文面板可关闭与显示偏好持久化

- 日期：2026-12-20
- 分支：`feat/chat-server-rework`（基于 main `53550c2b86aa999a0bb18a645bcd7c59aa5f1151`）。
- 目标：根据用户 0.5.9 真机截图，移除统计大卡默认占位，并提供可持久化开关。
- 修改文件：
  - 新增 `android/app/src/main/java/us/zhixing/ai/ChatUiPreferences.kt`。
  - 修改 `android/app/src/main/java/us/zhixing/ai/DshWorkspaceScreen.kt`。
  - 修改 `android/app/src/main/java/us/zhixing/ai/DshMobileUi.kt`。
- 实现：
  - 默认隐藏面板；不因空对话或新安装占用 bottomBar 空间。
  - 顶栏更多菜单增加“用量与上下文面板”开关，显示当前开启 / 关闭状态。
  - 偏好单独存储在本机 `zhixing_ai_chat_ui` SharedPreferences，不写入服务器、不改变 SQLite schema。
  - 面板标题行提供“隐藏”按钮；关闭后条件分支不再组合该面板，因此不会留下空白高度。
- 验证：代码与调用点已核对；Android Client CI / PR checks 尚待执行。
- 真机验收：未完成；需确认默认隐藏、菜单开关、面板内隐藏及重启后偏好保持。
- 遗留问题：上下文估算仍为简化估算；S-015 将独立处理列表流式性能，不把此次面板开关标记为性能修复。
- 下一步：通过 CI 后进入 S-015 聊天列表 / SSE 流式性能重构。


### S-014 最终交付 — PR #5 合并 main

- 日期：2026-12-20
- PR：[#5](https://github.com/PaleSquire71029/zhixingaiapp/pull/5) 已 squash merge；main 合并提交 `14735c00b0fc902db9bc6e0d166107e5cd496f56`。
- 修改文件：`android/app/src/main/java/us/zhixing/ai/ChatUiPreferences.kt`（新增）、`DshWorkspaceScreen.kt`、`DshMobileUi.kt`；规划、状态、路线图和交接文档同步更新。
- 实现：统计 / 上下文面板默认隐藏；顶栏更多菜单提供持久化开关；面板内有隐藏入口；关闭时整个面板不组合，不占 bottomBar 空间。
- 验证：Android Client CI #50602746843 success；`:app:testDebugUnitTest`、`:app:assembleDebug` 和 Artifact 上传通过。
- Artifact：ID 17356650816，16,785,113 bytes；ZIP SHA-256 `7c926422fd6cddd45040290008d3634c570cbd3556a4358dcb570ed8ba76c567`；链接见交接单。
- 真机验收：未完成；待确认首次默认隐藏、菜单和卡片内关闭入口、偏好重启保持。
- 遗留问题：聊天卡顿仍未修复；S-015 将处理每个流式刷新触发列表滚动动画、消息项类型复用和稳定滚动锚点。
- 下一步：S-015 聊天列表与流式渲染性能重构。


### S-015 — SimpleChat 参考式消息列表 / 流式滚动性能重构（候选）

- 日期：2026-12-20
- 分支：`perf/chat-stable-stream-list`。
- 目标：解决用户反馈的长回答卡顿、滚动抖动和流式输出期间视口频繁移动。
- 修改文件：`android/app/src/main/java/us/zhixing/ai/DshWorkspaceScreen.kt`。
- 参考：SimpleChat MessageList 的稳定 LazyColumn key / contentType 和“最后一条流式消息在尾部增长”的锚点思路；不移植其 Room / Provider 数据层。
- 修改：
  - 删除 `LaunchedEffect(streamingLength)`，不再让每次约 80ms 的 UI 缓冲刷新都执行 `scrollToItem`。
  - 初始历史和结构性新增项只定位一次，等待下一帧完成测量后使用非动画 scrollToItem。
  - 用户 drag 时仍暂停跟随；到达底部后恢复；“回到底部”入口仍是用户明确动作并保留动画。
  - LazyColumn items 声明稳定 key 与 contentType（user / assistant / agent activity / streaming / spacer）。
  - 对 final Agent answer 和过滤后的消息列表使用 remember，减少流式状态更新造成的无关列表重建。
- 验证：待 Android Client CI / PR checks。
- 真机验收：未完成；须在目标设备测试长回答、滚动过程中新增内容和主动回到底部。
- 遗留：超长 Markdown 的分段阅读、表格 / 代码块与完整消息操作放在 S-016，不与本次滚动核心修复混合。
- 下一步：完成 CI / PR 后进入 S-016 聊天 UI 补全。


### S-015 最终交付 — PR #6 合并 main

- 日期：2026-12-20
- PR：[#6](https://github.com/PaleSquire71029/zhixingaiapp/pull/6) 已 squash merge；main 合并提交 `35f9c475560eb2a42d160c3bf32d569c67b3bc4a`。
- 修改文件：`android/app/src/main/java/us/zhixing/ai/DshWorkspaceScreen.kt`；路线图、状态、计划、交接和 README 同步更新。
- 实现：移除 `LaunchedEffect(streamingLength)`；SSE 流式文本的每个批次不再触发 scrollToItem；messages / agentSteps 结构性变化后等待下一帧并执行一次非动画定位；初始历史加载同样非动画定位；显式回到底部按钮保留动画。
- 列表：消息保持 ID key，使用 role contentType；Agent activity / streaming / final answer / spacer 项增加 contentType；过滤列表和 final Agent answer 使用 remember。
- 验证：Android Client CI #50603181025 success；`:app:testDebugUnitTest`、`:app:assembleDebug`、Artifact 上传通过。
- Artifact ID 17355824480；16,785,788 bytes；ZIP SHA-256 `58e774902b0ea1594d393a7fd5eb50c05a9bac57eaf79a236cd16d1b9df2128d`；链接见交接单。
- 真机验收：未完成；需长回答、Agent 多步、手动上滑 / 回到底部测试。
- 遗留问题：超长 Markdown 分段、完整消息动作、会话全文搜索和宽屏 UI 仍属于 S-016。
- 下一步：S-016 聊天界面补全。


### S-016 第一批 — 消息分享与长代码块折叠（候选）

- 日期：2026-12-20
- 分支：`feat/chat-message-actions`。
- 目标：在现有 SimpleChat / DSH 视觉基线上补齐有真实系统动作的消息操作，并减少长代码块占据长页面。
- 修改文件：`android/app/src/main/java/us/zhixing/ai/DshMobileUi.kt`、`DshWorkspaceScreen.kt`、`ui/markdown/MarkdownRenderer.kt`。
- 实现：
  - 用户消息操作区新增系统分享按钮，原复制与时间显示保留。
  - 助手回复新增系统分享按钮，原复制和 usage 信息保留。
  - Android ACTION_SEND + 系统 chooser 分享单条消息文本；失败时显示页面错误，不伪造成功。
  - Markdown fenced code block 超过 18 行默认折叠为 18 行，提供“展开全部 / 收起”。
  - 折叠态只对可见部分执行代码高亮；复制仍使用完整代码，HTML 预览仍只在闭合且可预览时显示。
- 验证：待 Android Client CI / PR checks。
- 真机验收：待验证分享面板、复制、长代码块展开和滚动稳定性。
- 遗留：会话全文搜索、宽屏双栏、超长普通 Markdown 分段阅读仍未完成。
- 下一步：通过 CI 后继续 S-016 剩余聊天界面能力，不暴露未实现的重生成 / 编辑 / 附件入口。


### S-016 第一批最终交付 — PR #7 合并 main

- 日期：2026-12-20
- PR：[#7](https://github.com/PaleSquire71029/zhixingaiapp/pull/7) 已 squash merge；main 合并提交 `baa38ffbb10497375d64c3e2351085260aecb095`。
- 修改文件：`DshMobileUi.kt`、`DshWorkspaceScreen.kt`、`ui/markdown/MarkdownRenderer.kt`；README / 路线图 / 状态 / 计划 / 交接同步。
- 实现：用户消息操作条增加系统分享；助手回复增加系统分享；原复制功能均保留。Android `ACTION_SEND` 调用系统 chooser，分享异常显示错误。
- Markdown：fenced code block 超过 18 行默认显示前 18 行，支持展开 / 收起；折叠态只高亮当前可见代码段，复制动作仍传完整源代码。
- 验证：Android Client CI #50603794769 success；`:app:testDebugUnitTest`、`:app:assembleDebug`、Artifact 上传通过。
- Artifact ID：17356433000；16,792,509 bytes；ZIP SHA-256 `db589299a8b8bbc5e10b329570cae17faca6a3e00b30e8b8dbb098f7bb9560d9`；链接见 README / handoff。
- 真机验收：未完成。
- 遗留：会话全文搜索 / 结果定位、宽屏双栏、超长普通 Markdown 分段阅读未完成；S-016 仍在进行中。
- 下一步：完成 S-016 剩余聊天能力并通过真机验收，再推进 SearchMob 内置化 S-017。
NaN

### S-016 第二批最终交付 — PR #8 合并 main

- 日期：2026-12-20
- PR：[#8](https://github.com/PaleSquire71029/zhixingaiapp/pull/8) 已 squash merge；main 合并提交 `4e96ff44e5569bfa7ba14b57eb5f33761f4bc3c1`。
- 修改：`server/app/storage.py`、`server/app/main.py`、服务端 API / SQLite 测试、Android `ServerApi.kt` / `ServerApiTest.kt` / `DshMobileUi.kt` / `DshWorkspaceScreen.kt`，以及 README / 状态 / 路线图 / handoff。
- 服务端新增 device-authenticated `GET /api/v1/search/messages`；基于已认证 device user_id 过滤；只检索 user / assistant 消息正文，不返回 reasoning / usage / 密钥。
- 客户端抽屉支持标题即时筛选 + 320ms 防抖正文检索；点击搜索结果后加载对应会话、定位并高亮消息；搜索跳转期间禁用自动跟随。
- 验证：Server Tests #50604786160 success（50 passed）；Android Client CI #50604786182 success；Android Server App CI #50604786188 success。
- Client Artifact ID 17356994196；16,811,356 bytes；ZIP SHA-256 `4239d0dc6dde0aa929b34e41f761b463edd86ab831729d4d780a408c4cec87e9`。
- Server Artifact ID 17357306997；29,961,069 bytes；ZIP SHA-256 `cc2fdcafda8c6c99042c49b763f0f2c3a9bc9e7dae4d0a0cde5da0788faeb428`。下载链接见 README / handoff。
- 真机验收未完成；需验证搜索速度、跨会话结果、消息定位 / 高亮和长列表。
- S-016 遗留：宽屏双栏、超长普通 Markdown 分段阅读。
- 下一步：S-017 将 SearchMob 的引擎核心内置到图形化服务端 APK，并由现有前台服务统一启动 / 停止。


## 2026-12-23 — Agent Runtime 技术路线切换为 DSH

- 用户选择直接用 DSH 构建知行 Agent，不再自研 DeepSeek `tool_calls` 循环和通用 Tool Registry。
- 核对 AndroidDSH：Android 原生打包的真实 DSH Runtime，包含 DSH 0.2.0-rc.2 / Node.js 22.23.3，并通过前台服务管理 Node 子进程；MIT 项目，完整发行包含有多种第三方许可。
- 核对 DSH 官方架构：Agent Loop、Session、Tool Registry 均为 Cordis 插件化服务，工具可经 Schema 注册、参数校验与生命周期清理。
- 决定采用 DSH SDK / JSON-RPC profile 作为首选后端接入面；保留知行 SimpleChat 客户端、设备认证、FastAPI 和 SQLite UI 投影。
- SearchMob 接为本地 `web_search` Cordis 工具；禁用 DSH 默认 DeepSeek 云搜索和不需要的 Shell / 文件 / 插件能力。
- 需要先验证 AndroidDSH 固定版本是否能稳定运行 SDK JSON-RPC profile；当前只是架构决策，不标记为代码已实现。
- 新方案：[docs/DSH_AGENT_RUNTIME_INTEGRATION_PLAN.md](DSH_AGENT_RUNTIME_INTEGRATION_PLAN.md)。
- 当前依赖项仍是 S-017 目标设备真实搜索 / 服务生命周期验收；之后第一步为 S-018.1 ARM64 runtime spike。


## 2026-12-23 — DSH 插件生态兼容范围确认

- 用户要求知行兼容 DSH 插件生态；确认目标为 DSH 原生 Cordis Plugin / Bundle 和 Plugin Manager，而不仅是内置工具。
- AndroidDSH 上游已经集成 pnpm / npm / npx 和 DSH 插件管理入口；它对 Node、koffi、node-pty、flock 等原生部分做了 Android 特定适配。
- 兼容性划分：纯 JS / TS、普通 npm 依赖、Android native addon、桌面系统依赖，以及 DSH Web UI 扩展分别验收；不承诺所有桌面插件不经适配直接工作。
- 确认复用 DSH Plugin Manager，不另造安装协议；未来服务端管理台要支持浏览、安装、启用 / 禁用、升级、卸载与诊断。
- 安装 / 更新必须用户明确确认、来源 / 许可证 / integrity 检查、版本锁定和审计；模型不能在正常对话里自行安装任意 npm 包。
- AndroidDSH 的 danger-full-access 是重要限制：不能把缺少 bubblewrap / Landlock 的环境称为隔离沙箱；不开放 Shell / 任意文件写入 / 代码执行。
- 详细规则和测试门槛见 DSH_AGENT_RUNTIME_INTEGRATION_PLAN.md §13；代码尚未开始，等待 S-017 真机验收和 S-018.1 Runtime Spike。


---

## 2026-12-23 — R0 单客户端整体架构重定（文档规划）

- 用户要求将知行 AI 从客户端 + 独立服务端改为单一 Android App，采用 DSH 新版完整聊天界面，保留 AI 通话，并支持更多模型 Provider。
- 核对 DSH 官方 Tag：0.3.0-rc.4（仍为预发布）；该 Tag 根 package.json 要求 Node ^24.22.3 或 >=26.13.1，pnpm 11.28.5。
- 首轮评估基线：DSH 0.3.0-rc.4 + Node 24.22.3 + pnpm 11.28.5 + arm64-v8a。旧 AndroidDSH 的 DSH 0.2.0-rc.2 / Node 22.23.3 只作为 Android 打包参考。
- 决策：主 UI 改为 DSH 官方 Web profile / Web Frontend + Android WebView；Kotlin Host 管理同一 APK 内 Runtime、Keystore、音频、SAF 和生命周期。
- 不再依赖独立 Server App / Termux / FastAPI / 服务地址 / 配对码；同 APK 内 Node 子进程和 Foreground Service 只是本机实现，不开放 LAN。
- Provider 复用 DSH Catalog / Custom API；DeepSeek、OpenAI、Anthropic、Gemini、Kimi、GLM 为首批测试目标；支持会话级模型选择，Key 由 Android Keystore 保护。
- 保留全屏 AI 通话：多轮轮次式 ASR → LLM → 分句 / 流式 TTS、打断、回到聆听；Realtime 双向音频后置，不把普通语音识别冒充全双工。
- DSH Cordis / Bundle / Plugin Manager 作为插件标准；安装逐次用户确认，诊断 Android 兼容性；不声称 danger-full-access 是沙箱。
- SearchMob 从旧 PR #9 抽取到单 App；本机搜索仍要访问公网。旧 Server SQLite 只作为一次性迁移来源。
- 更新 README、总架构、Runtime、产品范围、Voice、Responsive、状态、路线图和交接文档；旧 Server / Termux 方案加 Legacy 标记。
- 验证：检查上游 DSH tag manifest、Node / pnpm、Provider 和 Voice 文档及当前仓库；本步骤未修改 Runtime 代码，未运行 Android 构建，未做真机验收。
- 状态：R0 文档候选；唯一下一步 R1 Android ARM64 DSH 0.3 Web Runtime Spike。

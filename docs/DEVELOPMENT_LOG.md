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

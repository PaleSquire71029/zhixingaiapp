# 下一步开发交接单

> 本文件只指定一个当前接续点。S-007 的代码、CI 和核心真机验收均已关闭；当前唯一研发任务为 S-008 独立图形化 Android 服务端 App。不要创建候选任务列表或无限研发编号。

## 当前快照

- 仓库：`PaleSquire71029/zhixingaiapp`
- 主分支：`main`（每次开始必须重新获取最新 HEAD）。
- 当前产品：独立通用 AI / Agent / AI 语音 Android 应用。
- 当前运行路线：独立图形化 Android 服务端 App（开发中）+ Android 原生聊天客户端；Termux 是备用宿主。
- Windows 7 64 位完整服务端：延期。
- 学习功能：全部保留在原 `PaleSquire71029/zhixingapp` 项目，禁止迁入。

## 当前唯一研发步骤：S-008 图形化 Android 服务端 App

完整范围和验收终点见 `docs/SERVER_ANDROID_APP_DESIGN.md`。工程位于 `server-android/`，已经提交 Compose 控制台、Chaquopy Python 3.13、共享 FastAPI 源码、Android 前台服务、常驻通知、通知栏停止操作、本机端口与配对码显示、可选 CPU 唤醒锁，以及 Uvicorn bridge lifecycle integration test。基础图形服务端 APK CI run #50458407949 已成功：Pydantic 纯 Python wheel 构建、Python 语法检查、Uvicorn 生命周期测试（1 passed）、Gradle APK 构建和 Artifact 上传全部通过。该 Artifact 不含后续补加的 Termux SQLite 导入 UI。当前已加入导入功能（验证四张表及 SQLite integrity_check，后台线程完成复制与校验）；包含该功能的最终 run #50458811790 正在验证。` :app:testDebugUnitTest ` 显示 NO-SOURCE（没有 Kotlin 测试），Python bridge 集成测试实际执行通过。目标手机后台 / 通知 / 锁屏行为仍待安装验收。图形版有独立私有 SQLite，但已提供 Termux 数据库导入。先停止 Termux，运行 termux-setup-storage 并将 ~/.zhixingai-server/zhixingai.sqlite3 复制到 Download；图形版保持停止，点击“选择 Termux 数据库并导入”。导入成功后原客户端可继续使用原配对令牌和历史。验收前请保留 Termux 和原数据库。新 App 数据在其独立私有目录，不会自动继承 Termux SQLite；首次切换到图形版要在聊天客户端重新配对，旧 Termux 数据暂保留，未验收前不要卸载 Termux。

## 已交付服务端

位置：`server/`

- Python + FastAPI + Uvicorn；SQLite 默认文件：`~/.zhixingai-server/zhixingai.sqlite3`，可用 `ZHIXING_DATA_DIR` 改写。
- 默认监听：`127.0.0.1:8765`。
- 启动：按 `docs/ANDROID_TERMUX_SERVER_QUICKSTART.md` 操作；核心脚本为 `cd server && bash scripts/start-termux.sh`。
- 配对码：6 位数字、5 分钟有效、单次使用、最多 8 次错误尝试。
- 配对成功后发放随机设备令牌；数据库只保存令牌 SHA-256 摘要。
- 当前 API：
  - `GET /healthz`
  - `GET /api/v1/server/info`
  - `POST /api/v1/mobile/pair`
  - `GET /api/v1/conversations`
  - `POST /api/v1/conversations`
  - `GET /api/v1/conversations/{id}/messages`
  - `POST /api/v1/conversations/{id}/messages` — 仅接受 content，role 固定为 user，32 KiB UTF-8 上限
  - `DELETE /api/v1/conversations/{id}`
- 消息写入必须经过设备 Bearer 认证；跨用户或不存在的会话统一返回 404。空白消息 422，超长消息 413，额外 role 字段 422。
- 目前仍没有 assistant 回复生成；这是本地用户消息历史，不是完整 AI 聊天。

## 已交付 Android 客户端

位置：`android/`

- Kotlin + Jetpack Compose；minSdk 26、compileSdk 35、JDK 17、Gradle 8.9、AGP 8.7.3、Kotlin 2.0.21。
- 配对页支持服务地址、设备名、一次性配对码和连接检查。
- 服务地址通过应用私有偏好设置保存；设备令牌继续使用 Android Keystore + AES-GCM 加密保存。
- 配对后自动进入会话列表；App 重启后恢复令牌并重新向服务端读取列表。
- 支持新建、刷新、打开、删除会话；打开会话读取历史；发送用户文本后读取最新历史。
- 所有受保护请求携带 Bearer 令牌；有空历史、401 重新配对、404、超时和连接失败提示；发送中阻止重复提交。
- 当前客户端只发送 / 显示用户消息；不调用 DeepSeek，不伪造 assistant 回复。

## CI 验证

- Server Tests run #50447455363：**11 passed, 1 warning**。  
  https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50447455363
- Android CI run #50452090812：**success**；`:app:testDebugUnitTest`、`:app:assembleDebug` 和 Artifact 上传全部通过。  
  https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50452090812
- Android 单元测试含 4 个 API Mock 用例，覆盖 Bearer 认证、会话列表响应解析、消息请求 / 响应以及 401、DELETE 204。
- Artifact：`zhixing-ai-debug-apk`，9,119,841 bytes；2026-12-19 上传，计划 7 天后（2026-12-26）过期。请在上述 Run 页面底部的 Artifacts 区域下载。
- 初版测试 Mock 曾因使用 Kotlin JVM 测试编译环境不可见的 `com.sun.net.httpserver` 编译失败；已改为标准 `ServerSocket` Mock，最终 CI 通过。
- Actions runner 同时提示部分 Node.js 20 / setup-java v4 将来需要升级；不影响本次结果。

## S-007 真机验收状态

**核心闭环真机验收通过（2026-12-19）：**用户确认 Termux 服务端启动、客户端连接、设备配对、会话 / 消息功能均正常；App 完全退出后重新打开，配对状态和历史也正常恢复。Termux 需要保持前台的体验不足以满足后台服务器用途。

## S-008 当前实施状态：代码与 CI 已完成，等待一次真机验收

### S-008 的唯一任务范围

读取并遵循 [图形化 Android 服务端 App 设计与验收](SERVER_ANDROID_APP_DESIGN.md)。独立工程位于 `server-android/`，通过 Chaquopy 打包 Python 3.13 + 仓库现有 FastAPI 服务端，使用 Android 前台服务在控制台退到后台后继续运行；界面显示状态、地址、端口和配对码，通知提供停止操作。保持本机回环监听，不暴露公网。完成代码、CI、APK Artifact 与文档交接后，将真机安装 / 后台 / 停止验收单独标记为待用户验证。不要把该步骤拆成连续小编号，也不要提前开发 DeepSeek / Agent / 语音。

## 产品边界与后续阶段

- S-007 已通过核心真机验收；当前只处理 S-008 图形化服务端 App。S-008 不得人为拆成连续微步骤。
- P2 普通 AI 聊天的目标：服务端配置 DeepSeek API Key、普通聊天请求、SSE 增量输出、停止生成和 assistant 历史持久化；进入时再定义一个有限交付项。
- P3 Agent、P4 ASR / TTS 与 Pad、P5 Termux 稳定性 / Windows 服务端均为后续里程碑，尚未开始。
- 数学学习、学科讲解、拍照搜题、作业辅导、学习版和计算器内 AI 继续留在原 `zhixingapp`，不可迁入本仓库。
- 测试服务只默认监听 `127.0.0.1`，不开放公网、不做端口映射；DeepSeek Key 永不进入 APK、Git 或客户端日志。

## 新对话启动

只读取仓库即可继续：先看 `README.md`、`docs/DEVELOPMENT_PROTOCOL.md`、本文件、`docs/IMPLEMENTATION_STATUS.md`、`docs/IMPLEMENTATION_ROADMAP.md`、`docs/DEVELOPMENT_LOG.md`，然后重新核对最新 `main` 与 CI。当前唯一研发待办是完成 S-008 图形化 Android 服务端 App 的 CI 与真机后台验收。

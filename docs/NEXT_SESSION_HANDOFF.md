# 下一步开发交接单

> 本文件只指定一个当前接续点。S-007 与 S-008 已关闭；用户确认图形化服务端可用。当前唯一研发接续点为 S-009 — P2 普通 AI 聊天完整闭环。不要创建候选任务列表或无限研发编号。

## 当前快照

- 仓库：`PaleSquire71029/zhixingaiapp`
- 主分支：`main`（每次开始必须重新获取最新 HEAD）。
- 当前产品：独立通用 AI / Agent / AI 语音 Android 应用。
- 当前运行路线：独立图形化 Android 服务端 App（用户已确认可用）+ Android 原生聊天客户端；Termux 是备用宿主。
- Windows 7 64 位完整服务端：延期。
- 学习功能：全部保留在原 `PaleSquire71029/zhixingapp` 项目，禁止迁入。

## 当前唯一接续点：S-009 — P2 普通 AI 聊天完整闭环

**S-008 已关闭。** 用户于 2026-12-19 确认图形化服务端 App“可以用了”。最终含 Termux SQLite 导入功能的 APK CI run #50458811790 success；Artifact 29,406,315 bytes。用户没有逐项列出锁屏、强制停止、厂商电池管控测试，因此不宣称这些边界均专项通过。

S-009 的唯一范围、架构和验收终点见 [P2_CHAT_IMPLEMENTATION_DESIGN.md](P2_CHAT_IMPLEMENTATION_DESIGN.md)。它在现有后端与 Android 客户端中完成 DeepSeek 普通文本流式聊天、停止生成、user / assistant 历史持久化，以及图形服务端 Android Keystore 加密 Key 配置。默认模型 deepseek-flash；Key 不进聊天客户端、Git、日志、SQLite 或 API 响应。第一版不做 Agent、tools、语音、图片、Pad 或 Windows。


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

## S-008 已关闭；S-009 当前实施中


## 产品边界与后续阶段

- S-007、S-008 均已关闭；当前只实施 S-009 普通 AI 聊天完整闭环，不人为拆成连续微步骤。
- P2 普通 AI 聊天的目标：服务端配置 DeepSeek API Key、普通聊天请求、SSE 增量输出、停止生成和 assistant 历史持久化；进入时再定义一个有限交付项。
- P3 Agent、P4 ASR / TTS 与 Pad、P5 Termux 稳定性 / Windows 服务端均为后续里程碑，尚未开始。
- 数学学习、学科讲解、拍照搜题、作业辅导、学习版和计算器内 AI 继续留在原 `zhixingapp`，不可迁入本仓库。
- 测试服务只默认监听 `127.0.0.1`，不开放公网、不做端口映射；DeepSeek Key 永不进入 APK、Git 或客户端日志。

## 新对话启动

只读取仓库即可继续：先看 `README.md`、`docs/DEVELOPMENT_PROTOCOL.md`、本文件、`docs/IMPLEMENTATION_STATUS.md`、`docs/IMPLEMENTATION_ROADMAP.md`、`docs/DEVELOPMENT_LOG.md`，然后重新核对最新 `main` 与 CI。当前唯一研发待办是完成 S-009。新对话先读取 docs/P2_CHAT_IMPLEMENTATION_DESIGN.md，并从 API Key 加密存储、Python bridge 传参和 FastAPI SSE provider 开始；然后在同一 S-009 完成 Android 客户端流式展示、停止和 CI。

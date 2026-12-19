# 下一步开发交接单

> 本文件只指定一个当前接续点。S-007 代码交付已关闭；当前只等待一次目标手机验收，再进入 P2。不要创建候选任务列表或无限研发编号。

## 当前快照

- 仓库：`PaleSquire71029/zhixingaiapp`
- 主分支：`main`（每次开始必须重新获取最新 HEAD）。
- 当前产品：独立通用 AI / Agent / AI 语音 Android 应用。
- 当前运行路线：Android 手机 Termux 服务端 + Android 原生客户端。
- Windows 7 64 位完整服务端：延期。
- 学习功能：全部保留在原 `PaleSquire71029/zhixingapp` 项目，禁止迁入。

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

## 真机状态

**尚未进行设备验收。**不能声称 Termux 已在用户手机启动，也不能声称 App 已真机配对或跨重启验收。

## 唯一下一步：恢复 Termux 启动并完成 S-007 真机验收（不新增研发编号）

### 本次 Termux 安装失败的已提交修复

用户实际环境为 Termux / Python 3.13 / aarch64。旧依赖选择 Pydantic 2，导致 pip 编译 Rust `pydantic-core` 失败。当前 `main` 已改用 FastAPI `<0.126` + Pydantic `1.10.26`，请求模型已适配 Pydantic v1；启动脚本使用 `SKIP_CYTHON=1` 和 `--no-binary=pydantic`，避免本机编译原生扩展。Server Tests run #50456189194 已通过：GitHub Actions Python 3.13.18 使用相同安装方式成功生成 `pydantic-1.10.26-py3-none-any.whl`，未编译 Rust / Cython 原生扩展；API 测试 12 passed, 1 warning。链接：https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50456189194。该 CI 验证依赖安装路径和 API 行为，不等同 Android Termux 真机验收。

用户已有克隆目录 `~/zhixingaiapp`，无需重新 clone。先执行：

```bash
cd ~/zhixingaiapp
git pull
cd server
bash scripts/start-termux.sh
```

确认脚本成功启动并输出一次性 6 位配对码，再继续以下验收：

1. 确认默认服务地址为 `http://127.0.0.1:8765`。
2. 打开 Android CI Run #50452090812，在 Artifacts 区域下载 `zhixing-ai-debug-apk`，安装 APK。
3. 打开 App，服务地址填 `http://127.0.0.1:8765`；点“测试连接”，再输入 Termux 显示的配对码并配对。
4. 新建会话，打开会话，发送一条中文文本；返回列表再打开，确认文本仍在；再创建一个测试会话并删除，确认列表刷新。
5. 完全退出并重新打开 App，确认不需要重新配对、会话列表和消息历史仍能恢复。
6. 停止 Termux 服务后在 App 刷新，确认显示连接错误且不崩溃；重新启动 Termux 后重试。
7. 将成功情况或失败截图 / 提示发回对话。若失败，只修复被实际复现的问题，不扩大本次功能范围。

**S-007 关闭条件：**代码已提交、API 自动化测试通过、APK CI 构建 / Artifact 上传通过；以上设备验收仍单独保持待完成状态。真机验收通过后再进入 P2 普通 AI 聊天。

## 产品边界与后续阶段

- 当前接续只处理上述 S-007 设备验收，不提前创建 S-008、S-009 等微步骤。
- P2 普通 AI 聊天的目标：服务端配置 DeepSeek API Key、普通聊天请求、SSE 增量输出、停止生成和 assistant 历史持久化；进入时再定义一个有限交付项。
- P3 Agent、P4 ASR / TTS 与 Pad、P5 Termux 稳定性 / Windows 服务端均为后续里程碑，尚未开始。
- 数学学习、学科讲解、拍照搜题、作业辅导、学习版和计算器内 AI 继续留在原 `zhixingapp`，不可迁入本仓库。
- 测试服务只默认监听 `127.0.0.1`，不开放公网、不做端口映射；DeepSeek Key 永不进入 APK、Git 或客户端日志。

## 新对话启动

只读取仓库即可继续：先看 `README.md`、`docs/DEVELOPMENT_PROTOCOL.md`、本文件、`docs/IMPLEMENTATION_STATUS.md`、`docs/IMPLEMENTATION_ROADMAP.md`、`docs/DEVELOPMENT_LOG.md`，然后重新核对最新 `main` 与 CI。当前唯一待办是 S-007 真机验收。

> **Legacy / Superseded（2026-12-23）**  
> 本文描述旧的客户端 + 独立 Server App / Termux 方案，已由 docs/PROJECT_REARCHITECTURE_PLAN.md 的单客户端 DSH 0.3 架构取代，不再作为新功能开发基线。保留本文仅用于旧实现追溯、迁移和可复用代码参考。  

# Android Termux 服务端方案

> 日期：2026-12-19；当前执行顺序：Android 手机优先。Windows 完整服务端延后。

## 1. 目标和拓扑

第一阶段直接在 Android 手机的 Termux 中运行 FastAPI 服务端。知行 AI Android App 与 Termux 在同一台手机时，通过 127.0.0.1 通信；需要 Pad 或其他设备接入时，再显式开放可信局域网访问。

Termux 服务端模拟旧 Worker 的代理、设备身份、测试会话和历史接口。Agent 后续运行在 Termux 服务端进程中；DeepSeek 模型推理、ASR 和 TTS 仍由 DeepSeek 官方云 API 提供。

    Android App
       │
       │ http://127.0.0.1:8765（同机开发）
       ▼
    Termux / Python / FastAPI
       ├── API 与设备配对
       ├── Agent Runtime（后续阶段）
       ├── SQLite 测试历史
       └── DeepSeek API Adapter（后续阶段）
                 │
                 ▼
          DeepSeek 官方 API

## 2. 当前技术栈

| 层 | 技术 | 状态 |
|---|---|---|
| 运行环境 | Termux / Android 用户空间 | 当前第一目标 |
| HTTP API | Python + FastAPI + Uvicorn | 已建立最小骨架 |
| 测试数据 | Python 标准库 sqlite3 | 已建立基础表 |
| 配对认证 | 短时单次配对码 + 随机设备令牌 | 已建立基础实现 |
| Android 客户端 | Kotlin + Jetpack Compose | 已建立连接 / 配对界面 |
| 自动化测试 | pytest + FastAPI TestClient | 已添加基础测试，待 CI 结果 |
| DeepSeek | 官方 API | 下一阶段 |
| Agent | 先验证官方 Tool Calls；再决定 smolagents ToolCallingAgent | 未开始 |
| Windows 部署 | 同一 Python 服务端的后续启动器 / 配置 | 延后 |
| Docker | 可选的未来部署方式 | 当前不需要 |

当前不引入 Docker、PostgreSQL、Redis 或复杂 ORM。先让单手机环境能稳定启动和保存测试数据，再根据实际负载扩展。

## 3. Termux 启动和数据目录

- 代码放在 server/，业务层不得依赖 Termux 私有 API。
- 使用 Python 虚拟环境安装依赖。
- 默认数据库目录为用户主目录下的 .zhixingai-server。
- 默认绑定 127.0.0.1:8765，只开放本机访问。
- 需要 Pad / 其他设备访问时，用户显式设置 ZHIXING_HOST=0.0.0.0；同时限制在可信 Wi-Fi，不得公网暴露。
- 服务关闭后 SQLite 文件保留；重启时继续使用同一数据库。

快速启动说明见 ANDROID_TERMUX_SERVER_QUICKSTART.md。

## 4. 当前已实现的 API

- GET /healthz：公开健康检查。
- GET /api/v1/server/info：服务版本和测试环境标识。
- POST /api/v1/mobile/pair：提交一次性配对码，返回随机设备令牌。
- GET /api/v1/conversations：获取当前设备用户的会话。
- POST /api/v1/conversations：创建会话。
- GET /api/v1/conversations/{id}/messages：读取会话消息。
- POST /api/v1/conversations/{id}/messages：经设备认证后保存用户消息，role 固定为 user，32 KiB UTF-8 上限。
- DELETE /api/v1/conversations/{id}：删除会话。

用户消息写入接口已通过 11 项自动化测试。DeepSeek 回复生成、SSE、Agent 和语音 API 尚未实现；不得把本地消息存储误认为已完成 AI 聊天。

## 5. 身份与安全

- 配对码只在服务进程内保存，有效期 5 分钟，单次使用；进程重启后换新码。
- 每台设备配对后获得独立随机令牌；数据库只保存 SHA-256 摘要。
- App 端通过 Android Keystore 生成 AES-GCM 密钥，加密保存设备令牌。
- 当前 HTTP 仅用于同机开发测试；暂不存放真实账号、敏感资料或生产历史。
- 默认 localhost，不做路由器端口映射，不开放公网。
- 若临时开启 LAN 访问，必须显示测试网络状态、保留设备令牌验证，并在可信网络隔离使用。
- DeepSeek Key 后续只放服务端配置，不进入 APK、Git 仓库或日志。

## 6. 后续模块顺序

1. A1：Termux 启动、健康检查、配对、SQLite 会话元数据。
2. A2–A3：Android App 配对、会话接口与真机端到端验收。
3. A4–A5：DeepSeek 文本代理、SSE、消息存储与 Worker 兼容。
4. A6–A7：Termux 内 Agent Runtime、白名单工具、事件流和取消。
5. A8：DeepSeek ASR / TTS 语音通话。
6. A9–A10：完整手机 / Pad UI。
7. W1：Android 端闭环验收后，再完成 Windows 版本的启动方式、配置和部署体验。

Windows 版本复用同一 FastAPI、Repository 和 API 契约，不单独重写业务。当前 Windows 7 64 位先不作为开发前置条件。

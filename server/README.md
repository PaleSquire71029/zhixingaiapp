# Android / Termux 测试服务端

这是知行 AI 的 Python / FastAPI 服务端核心，供 Termux 备用宿主与独立图形化 Android 服务端 App 共用。日常手机使用优先安装 `server-android/` 中的图形化 App；本说明保留 Termux 开发 / 排障路径。

**Termux 依赖兼容说明：** 当前 Android / Termux 优先使用 FastAPI 0.115–0.125 与 Pydantic 1.10.26。Pydantic 2 的 `pydantic-core` 需要 Rust 原生编译，Termux 的 Android Python 环境没有可直接使用的对应 PyPI wheel。启动脚本通过 `SKIP_CYTHON=1` 和 `--no-binary=pydantic` 安装 Pydantic 1 的纯 Python 实现；不要在 Termux 中直接改装 Pydantic 2。

## 在 Android 手机上启动

1. 安装 Termux，并打开终端。
2. 安装 Git 和 Python：pkg update && pkg install git python
3. 克隆仓库：git clone https://github.com/PaleSquire71029/zhixingaiapp.git
4. 进入服务端目录：cd zhixingaiapp/server
5. 启动：bash scripts/start-termux.sh

第一次启动会自动创建虚拟环境、使用 Termux 兼容方式安装依赖并创建 SQLite 数据库，在终端显示一次性配对码。配对码有效期为 5 分钟，服务重启会生成新码。

## 网络模式

默认只监听 127.0.0.1:8765，适合 Android App 与 Termux 在同一台手机上测试。客户端地址填写 http://127.0.0.1:8765。

需要让同一 Wi-Fi 下的其他设备访问时，启动前可设置 ZHIXING_HOST=0.0.0.0。这会扩大网络暴露面，只能在可信测试网络使用，并应保留设备配对认证；不要做路由器端口映射或公网暴露。当前 HTTP 仅用于开发测试，不能承载生产账号或敏感数据。

## 当前接口

- GET /healthz：公开健康检查。
- GET /api/v1/server/info：服务能力与测试环境标识。
- POST /api/v1/mobile/pair：一次性配对，返回设备令牌。
- GET /api/v1/conversations：读取当前设备所属用户的会话。
- POST /api/v1/conversations：创建测试会话。
- GET /api/v1/conversations/{id}/messages：读取会话消息。
- POST /api/v1/conversations/{id}/messages：保存当前用户消息（只允许 content 字段；role 固定 user；最大 32 KiB UTF-8）。
- POST /api/v1/conversations/{id}/chat/stream：DeepSeek 普通聊天 SSE；请求 content 与可选 thinking 布尔值，默认开启思考模式。
- DELETE /api/v1/conversations/{id}：删除会话。

消息写入接口要求 Bearer 设备令牌。空白文本 / 额外字段返回 422；超长文本返回 413；不属于当前用户的会话返回 404。该接口只保存用户文本，不生成 AI 回复。

除健康检查、服务信息和配对外，接口均要求 Authorization: Bearer 设备令牌。服务端只保存令牌 SHA-256 摘要；原始令牌只在配对响应中返回一次。

## 测试

在服务端目录执行：

    python -m pip install -r requirements-dev.txt
    python -m pytest -q

普通聊天 SSE 会将 DeepSeek reasoning_content 以 reasoning_delta 单独推送，并与最终回答一起保存；旧 SQLite 数据库启动时自动迁移 reasoning_content 列。只读联网 Agent 已另行接入 DeepSeek 托管 Web Tools；搜索仍由 DeepSeek 云端执行。ASR / TTS 尚未接入。

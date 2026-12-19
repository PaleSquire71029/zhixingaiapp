# 下一步开发交接单

> 本文件只指定当前唯一接续点。完成本步骤后，必须先追加 DEVELOPMENT_LOG，再更新 IMPLEMENTATION_STATUS、IMPLEMENTATION_ROADMAP 和本文件。

## 当前快照

- 仓库：`PaleSquire71029/zhixingaiapp`
- 主分支：`main`（每次开始必须重新获取最新 HEAD，不要依赖本文件中的旧 SHA）。
- 当前产品：独立通用 AI / Agent / AI 语音 Android 应用。
- 当前运行路线：Android 手机 Termux 服务端 + Android 原生客户端。
- Windows 7 64 位完整服务端：延期。
- 学习功能：全部保留在原 `PaleSquire71029/zhixingapp` 项目，禁止迁入。

## 已交付代码

### 服务端

位置：`server/`

- Python + FastAPI + Uvicorn。
- SQLite 默认文件：`~/.zhixingai-server/zhixingai.sqlite3`（可通过 `ZHIXING_DATA_DIR` 改写）。
- 默认监听：`127.0.0.1:8765`。
- 启动：`cd server && bash scripts/start-termux.sh`。
- 配对码：6 位数字、5 分钟有效、单次使用、最多 8 次错误尝试。
- 配对成功后发放随机设备令牌；数据库存 SHA-256 摘要。
- 当前接口：
  - `GET /healthz`
  - `GET /api/v1/server/info`
  - `POST /api/v1/mobile/pair`
  - `GET /api/v1/conversations`
  - `POST /api/v1/conversations`
  - `GET /api/v1/conversations/{id}/messages`
  - `DELETE /api/v1/conversations/{id}`
- SQLite 已有 messages 表，但当前没有 HTTP 消息新增接口；读取空列表属于当前实现，不是聊天功能完成。

### Android 客户端

位置：`android/`

- Kotlin + Jetpack Compose。
- minSdk 26、compileSdk 35、JDK 17、Gradle 8.9、AGP 8.7.3、Kotlin 2.0.21。
- 当前主屏：服务地址、设备名称、配对码、测试连接、配对设备。
- 令牌通过 Android Keystore + AES-GCM 加密保存。
- 当前尚未实现完整会话 UI、消息列表和 DeepSeek 聊天。

## 已验证结果

- Server Tests run #50445516817：成功，**6 passed, 1 warning**。  
  https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50445516817
- Android CI run #50445650249：成功；Debug APK 构建成功并上传 Artifact（9,063,251 bytes，保留 7 天）。  
  https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50445650249
- 真机状态：尚未在用户 Android 手机上安装 APK、启动 Termux 或完成配对。不得称作真机已通过。

## 唯一下一步：S-006 — 增加会话消息写入 API

### 目标

补齐当前 SQLite 消息表只有读取、没有写入的缺口，为随后接 DeepSeek 普通聊天建立最小持久化基础。

### 建议范围

- 在 `server/app/storage.py` 增加新增消息的 Repository 方法。
- 在 `server/app/main.py` 增加受设备令牌保护的 `POST /api/v1/conversations/{conversation_id}/messages`。
- 客户端只能提交用户消息文本；服务端将 role 固定为 `user`，不能让客户端伪装 assistant / system 消息。
- 校验内容非空并限制单条长度（建议最多 32 KiB UTF-8）。
- 只有会话所属用户可以写入；不存在或不属于当前用户时返回 404，不泄露会话是否属于他人。
- 写入后更新 conversations.updated_at。
- 返回新消息 ID、role、content、created_at。
- 为成功写入、未配对拒绝、用户越权 / 不存在会话拒绝、空文本 / 超长文本增加 pytest。
- 运行 Server Tests；测试通过后追加日志并更新路线图与本接续单。

### 不要在 S-006 做的事

- 不接入 DeepSeek API。
- 不实现 SSE / 生成回答。
- 不实现 Agent、工具或语音。
- 不调整 Android UI。
- 不增加 Windows 启动器。
- 不把消息存储测试误认为完整聊天已完成。

### 完成后下一步候选

S-007：实现客户端会话列表 / 创建 / 删除与消息读取接入；是否严格拆成独立步骤，以 S-006 的验收结果为准。

## 新对话启动指令

仅依赖本仓库继续时，先阅读：

1. `README.md`
2. `docs/DEVELOPMENT_PROTOCOL.md`
3. `docs/NEXT_SESSION_HANDOFF.md`
4. `docs/IMPLEMENTATION_STATUS.md`
5. `docs/IMPLEMENTATION_ROADMAP.md`
6. `docs/DEVELOPMENT_LOG.md`
7. `server/app/main.py`、`server/app/storage.py`、`server/tests/test_api.py`

随后核对最新 main 和 CI，再只执行 S-006。不要依赖任何旧对话摘要。

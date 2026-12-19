# 下一步开发交接单

> 本文件只指定一个当前接续点。当前任务关闭后才设置下一项；不要创建候选任务列表或无限子步骤。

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
- 启动：`cd server && bash scripts/start-termux.sh`。
- 配对码：6 位数字、5 分钟有效、单次使用、最多 8 次错误尝试。
- 配对成功后发放随机设备令牌；数据库存 SHA-256 摘要。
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
- 当前仍没有 assistant 回复生成；这不是完整 AI 聊天。

## 已交付 Android 客户端

位置：`android/`

- Kotlin + Jetpack Compose；minSdk 26、compileSdk 35、JDK 17、Gradle 8.9、AGP 8.7.3、Kotlin 2.0.21。
- 当前主屏：服务地址、设备名称、配对码、测试连接、配对设备。
- 令牌通过 Android Keystore + AES-GCM 加密保存。
- 会话列表、消息历史和聊天界面尚未接入。

## CI 验证

- Server Tests run #50447455363：**11 passed, 1 warning in 0.62s**。  
  https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50447455363
- Android CI run #50445650249：Debug APK 构建 / 上传成功，Artifact 9,063,251 bytes。  
  https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50445650249
- 警告：Starlette TestClient 对当前 httpx 用法的弃用提示，不影响本次测试结果。
- 真机状态：尚未在用户手机安装 APK、启动 Termux 或完成同机配对。不得称作真机已通过。

## 唯一下一步：S-007 — Android 客户端本地会话与消息闭环

### 交付目标

已配对的 Android App 可以在本地测试服务端上列出 / 创建 / 打开 / 删除会话、读取消息并保存用户新消息。这是本地历史 UI，不是 AI 对话。

### 范围

- 用现有会话接口实现列表、创建、删除。
- 打开会话时调用消息读取接口。
- 添加最简文本输入和发送按钮，调用 `POST /api/v1/conversations/{id}/messages`。
- 每个受保护请求都附加 Bearer token；token 通过现有 TokenStore 读取。
- 显示连接中、空历史、401、404、超时和失败状态；发送中防止重复提交。
- 更新 Compose UI 与 ServerApi；使用自动化测试 / mock 验证请求组装和错误处理。

### 完成条件（达到即关闭 S-007）

1. 已配对用户能看到会话列表，能创建 / 删除会话。
2. 打开会话能显示历史消息。
3. 发送用户文本后能在历史中读到，退出重进仍在。
4. 无效令牌或服务离线会显示可恢复错误，不崩溃。
5. Android CI 构建通过，服务端 11 项测试仍通过。
6. 文档明确标记设备手动验收是否完成。

### 明确不做

- 不调用 DeepSeek，不生成或伪装 assistant 回复。
- 不做 SSE、Agent、工具、ASR / TTS。
- 不做 Pad 最终布局、动效精修或 Windows 部署。
- 除非遇到可证明的技术阻断，不再把 S-007 拆成多个连续编号。

## 新对话启动

只读取仓库即可继续：先看 `README.md`、`docs/DEVELOPMENT_PROTOCOL.md`、本文件、`docs/IMPLEMENTATION_STATUS.md`、`docs/IMPLEMENTATION_ROADMAP.md`、`docs/DEVELOPMENT_LOG.md`，再检查最新 main、CI 和 Android 源码。只执行 S-007，不依赖旧对话记忆。

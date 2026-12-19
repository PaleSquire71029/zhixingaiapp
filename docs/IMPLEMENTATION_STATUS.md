# 知行 AI：当前实现状态

> 最后更新：2026-12-19。状态只记录已提交代码与已验证事实，不把计划当作完成。

## 已实现并提交

- [x] Termux FastAPI 服务端目录、依赖和启动脚本。
- [x] SQLite 数据表：users、paired_devices、conversations、messages。
- [x] 6 位数字配对码：5 分钟有效、单次使用、8 次错误尝试后锁定。
- [x] 服务端生成设备令牌，只保存 SHA-256 摘要。
- [x] 健康检查、服务信息、配对、会话列表 / 创建 / 删除 / 消息读取接口。
- [x] 受设备令牌保护的用户消息写入 API：只保存 role=user，32 KiB UTF-8 上限。
- [x] 会话归属校验、空白内容和额外字段拒绝。
- [x] SQLite 数据跨服务实例保留与用户隔离测试。
- [x] Kotlin + Jetpack Compose Android 工程与配对界面。
- [x] Android Keystore + AES-GCM 令牌加密存储。
- [x] 配对后服务地址持久化；App 重启后恢复令牌并重新加载会话列表。
- [x] Android 客户端会话列表、创建、打开、删除和刷新。
- [x] Android 客户端消息历史读取、用户文本保存和发送后重新读取历史。
- [x] 受保护请求统一使用 Bearer 令牌；界面处理空历史、401、404、超时和连接失败。
- [x] Android API Mock 单元测试：认证头、响应解析、消息请求体、401 和 DELETE 204。
- [x] Android Debug 构建工作流、Maven 镜像回退、构建重试、测试执行和 APK Artifact 上传。
- [x] 仓库驱动开发协议、开发日志和下一步交接单。

## CI 已验证

| 工作流 | 结果 | 具体记录 |
|---|---|---|
| Server Tests（Python 3.13 纯 Python 安装） | 成功 | **12 passed, 1 warning**；Run #50456189194 |
| Android 单元测试 | 成功 | `:app:testDebugUnitTest`；4 个 API Mock 测试均通过 |
| Android Debug 构建 | 成功 | `:app:assembleDebug`；Run #50452090812 |
| Android Artifact | 已上传 | `zhixing-ai-debug-apk`，9,119,841 bytes，保留 7 天 |

- Server Tests（Python 3.13 / Termux 纯 Python 安装路径）：https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50456189194
- S-006 原始基线（Python 3.12）：https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50447455363
- Android CI（单元测试、APK 构建和上传）：https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50452090812

注意：测试 Mock 初版曾依赖 Android Kotlin JVM 测试环境不可见的 `com.sun.net.httpserver`，对应 CI 失败后已改用标准 `ServerSocket` Mock；最终 run #50452090812 成功。Actions runner 另有 Node.js 20 / setup-java v4 的弃用提醒，不影响此次成功结果。

## Termux 设备验收阻塞修复（已提交，CI 已验证）

- 用户实测 Termux / Python 3.13 / aarch64 安装旧依赖时，Pydantic 2 的 Rust `pydantic-core` 构建失败。
- 已将 FastAPI 约束为 `>=0.115,<0.126`、Pydantic 固定为 `1.10.26`；请求模型改为 Pydantic v1 配置。
- Termux 启动脚本设置 `SKIP_CYTHON=1` 并使用 `--no-binary=pydantic` 安装纯 Python 包，不需要用户安装 Rust。
- Server Tests 工作流已改为 Python 3.13.18，并按相同纯 Python 安装路径运行；CI 成功生成 `pydantic-1.10.26-py3-none-any.whl`，未编译 Rust / Cython 原生扩展；**12 passed, 1 warning**（Run #50456189194）。

CI 已验证跨平台纯 Python 安装流程；随后用户也在 Android Termux 真机启动并完成配对 / 消息使用，S-007 的核心闭环已验收。

## S-007 真机验收结果

用户已确认在目标手机完成：
- [x] Termux 服务端成功启动。
- [x] Android 客户端连接正常并完成设备配对。
- [x] 会话创建、消息发送与历史读取可用。
- [x] 完全退出并重新启动聊天 App 后，配对状态和历史恢复正常。

**S-007 核心闭环真机验收通过。**服务离线 / 无效令牌 UI 和长时间后台稳定性未纳入本次核心验收，后续按实际需求处理。用户发现 Termux 需保持前台才能满足持续后台服务器的使用目标，因此当前接续点转为 S-008 图形化服务端 App。

## S-008 图形化 Android 服务端 App（代码、CI 与用户可用性确认通过）

已提交的工程与实现：
- [x] 独立 Gradle 工程 `server-android/`，applicationId 为 `us.zhixing.ai.server`。
- [x] Chaquopy 嵌入 Python 3.13；复用仓库 `server/` 源码，不复制另一份 FastAPI。
- [x] Jetpack Compose 图形控制台：启动 / 停止、本机端口、运行状态、配对码和复制操作。
- [x] Android Foreground Service，声明 Android 14+ `specialUse` 类型；通知提供状态、打开控制台和停止操作。
- [x] 可选 PARTIAL_WAKE_LOCK，默认关闭并明确提示耗电。
- [x] 默认只绑定 `127.0.0.1`；SQLite 放在服务端 App 私有目录。
- [x] Python bridge lifecycle integration test：验证 Uvicorn 启动、健康检查、SQLite 创建和优雅停止。
- [x] CI 已通过共享依赖安装、Pydantic 纯 Python wheel 生成、Python 语法检查和 Uvicorn 生命周期测试。
- [x] Android Server App Gradle 构建通过并上传独立 APK Artifact：最终包含数据库导入 UI 的 run #50458811790 success，Artifact 29,406,315 bytes。
- [x] 用户在目标手机确认图形化服务端 App 已可正常使用。
- [ ] 锁屏、长时间运行、强制停止、重启及厂商电池管控的专项边界测试未逐项完成；不作为当前继续开发 P2 的阻塞项。

最终 CI：Android Server App CI run #50458811790 success；Pydantic 纯 Python wheel / Python syntax 检查通过；Python bridge lifecycle test 1 passed in 0.41s；Gradle Build SUCCESSFUL；Artifact `zhixing-ai-server-debug-apk` 29,406,315 bytes，Artifact ID 17298505674，2026-12-26 到期。`:app:testDebugUnitTest` 显示 NO-SOURCE（当前无 Kotlin 单元测试）；Python bridge 集成测试已实际执行。详见 [CI 与下载](https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50458811790)。

设计与边界：`docs/SERVER_ANDROID_APP_DESIGN.md`。图形版使用独立私有 SQLite，但现在提供手动导入 Termux 数据库的功能；停止 Termux 后导出数据库、在图形版停止状态导入，可保留原设备令牌摘要和聊天历史，不需要重新配对。含导入功能的最终 APK 已通过 CI；用户已确认图形化服务端可用。用户未逐项描述极端后台情形的测试结果，仍按 Android 系统和厂商可能中断服务的边界处理。

## S-009 — P2 普通 AI 聊天（代码已实现，CI 已通过，真实 Key 真机验收待完成）

已提交：
- [x] 服务端使用 DeepSeek OpenAI-compatible Chat Completions；默认模型 deepseek-flash，固定官方 endpoint，stream=true。
- [x] FastAPI SSE endpoint：设备 Bearer 认证、会话 owner 校验、content 字段白名单、32 KiB 上限、空白拒绝、未配置 Key 返回 503。
- [x] 服务端读取最近 40 条会话历史；用户消息与 assistant 完成 / 中断的部分回答都写入原 SQLite messages 表。
- [x] 安全错误映射：隐藏上游错误原文 / API Key；Key 不存 SQLite / Git / API response / 日志。
- [x] 图形化服务端控制台提供 API Key 密码输入、保存、清除、已配置状态；使用 AndroidKeyStore AES-GCM 加密保存，服务运行中禁用修改。
- [x] 服务前台启动时解密 Key 并仅通过 Python bridge 参数传递到服务端进程内存；Termux 备用路径支持 DEEPSEEK_API_KEY 环境变量。
- [x] Android 聊天客户端通过 OkHttp SSE 流实时显示 delta，发送后避免重复提交，并提供停止按钮；停止 / 完成 / 异常后刷新服务端历史。
- [x] Android 单元测试覆盖 SSE 事件解析、请求只传 content、Bearer 认证和正常完成回调。
- [x] 新版聊天客户端 / 服务端 APK 使用独立包名，与旧版并存；CI 缓存对应 Debug signing key，避免后续相同包名版本因构建签名变化不能升级。
- [x] 新版服务器说明 Termux 数据库导入；旧版 App 保留，不要求卸载。

CI：
| 项目 | 结果 | 记录 |
|---|---|---|
| Server Tests | **19 passed, 1 warning** | [Run #50460448214](https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50460448214) |
| Android Client tests + APK | **success**；新增 SSE Mock 测试已执行 | [Run #50460853066](https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50460853066) |
| Android Server App | **success**；Chaquopy / Python bridge / APK 构建成功 | [Run #50460877658](https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50460877658) |

Artifact（均于 2026-12-19 构建，保留至 2026-12-26）：
- 客户端：`zhixing-ai-debug-apk`，9,675,788 bytes，Artifact ID 17298244738，包名 `us.zhixing.ai.next`。
- 图形服务端：`zhixing-ai-server-debug-apk`，29,866,669 bytes，Artifact ID 17297884467，包名 `us.zhixing.ai.server.next`。

仍待真实设备验收：
- [ ] 在新版图形服务端录入用户自己的 DeepSeek API Key，重启服务；确认服务端显示已配置，聊天客户端不显示、不持有 Key。
- [ ] 安装新版聊天客户端并与新版服务端配对；确认普通问题实时流式返回、assistant 历史保存和 App 重启恢复。
- [ ] 发出一条较长请求后点停止，确认上游连接关闭、已生成文本保留并可从历史恢复。
- [ ] 确认 SQLite 文件 / 客户端 APK / 服务日志中无 API Key 明文。

注意：CI 使用 Mock provider，不包含真实 Key 或真实 DeepSeek 调用；CI 不能替代真实账户 / 网络 / 流式停止设备验收。旧包名分别为 `us.zhixing.ai` 和 `us.zhixing.ai.server`，新版并存包名见上。卸载旧版前先确认旧版独有数据已妥善保留；新版服务端可导入 Termux 导出的 SQLite，但不会自动读取旧图形服务端 APK 私有目录。

## 尚未实现

- [ ] Agent Runtime、工具白名单、审批、事件恢复与取消。
- [ ] Agent Runtime、工具白名单、审批、事件恢复与取消。
- [ ] DeepSeek ASR / TTS 语音通话。
- [ ] 完整手机聊天 UI 与 Pad 双栏 / 三栏。
- [ ] 完整 Windows 服务端部署体验（按要求延后）。

## 当前唯一接续点

**S-008 已关闭：**代码、CI、最终 APK 与用户“可以用了”的真机可用性确认均已记录。

**当前唯一接续点：S-009 的真实 Key / 真机验收。**代码与三类 CI 已通过；安装新版并存 APK、录入真实 Key、确认普通对话流式返回 / 停止 / 历史恢复后，才能关闭 S-009。设计见 [P2_CHAT_IMPLEMENTATION_DESIGN.md](P2_CHAT_IMPLEMENTATION_DESIGN.md)。
## 维护规则

每次只执行一个有限、可验收的交付步骤，不人为制造连续微任务。完成后必须先追加 `docs/DEVELOPMENT_LOG.md`，再更新本文件、`docs/IMPLEMENTATION_ROADMAP.md` 和 `docs/NEXT_SESSION_HANDOFF.md`。详细规则见 `docs/DEVELOPMENT_PROTOCOL.md`。

# 知行 AI：Android 优先实施路线图

> 日期：2026-12-19；只维护有限里程碑和当前唯一接续点，避免路线图扩展成无穷编号清单。

## 产品里程碑

| 里程碑 | 验收终点 | 状态 |
|---|---|---|
| P0：项目基础 | 产品边界、Android / Termux 架构、开发协议、CI 建立 | 完成（S-001 至 S-005） |
| P1：本地消息存储闭环 | 当前设备身份下能创建会话、写入 / 读取消息，Android 客户端可管理本地历史 | **代码、CI 与目标手机核心流程 / App 重启恢复均通过** |
| P2：普通 AI 聊天 | Android 可与 DeepSeek 对话、流式显示、停止生成、历史可恢复 | **代码 / CI 已通过；真实 Key 设备验收待完成（S-009）** |
| P3：Agent 能力 | 有权限边界的工具调用、事件展示、取消和审批 | 未开始 |
| P4：语音与 Pad | ASR / TTS 语音交互和 Pad 自适应布局 | 未开始 |
| P5：稳定性与 Windows | Termux 真机稳定性、完整 Windows 服务端适配 | Windows 延后 |

## 已完成的原子步骤

| 编号 | 结果 | 验证 |
|---|---|---|
| S-001 | 确立 Android / Termux 优先基线，Windows 延后 | 文档核对 |
| S-002 | 建立 FastAPI、SQLite、健康检查、配对、会话元数据接口 | Server Tests 通过 |
| S-003 | 配对码格式 / 猜测限制、设备令牌摘要、持久化与用户隔离测试 | 自动化测试通过 |
| S-004 | 建立 Compose 客户端、连接 / 配对 UI、Keystore 令牌加密 | Android 源码已提交 |
| S-005 | 修复 Maven 依赖限流并上传 Debug APK Artifact | Android CI success |
| S-006 | 增加受保护的用户消息写入接口、32 KiB 限制与用户隔离校验 | **11 passed, 1 warning** |
| S-007 | Android 会话列表 / CRUD、消息历史 / 写入、连接状态和 API Mock 测试；Termux 依赖兼容修复 | **Android CI 通过；Python 3.13 纯 Python依赖 CI 通过（12 passed）；Termux 启动、配对、会话 / 消息与 App 重启恢复均已获用户真机确认** |

S-007 CI 记录：https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50452090812  
S-006 Server Tests：https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50447455363
S-007 Termux Python 3.13 pure-Python dependency verification：https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50456189194

## 当前唯一接续点：S-009 — P2 普通 AI 聊天完整闭环

S-007 的 Android 客户端和服务端 API 已完成 CI 与目标手机核心闭环验收。用户确认 Termux 启动、客户端连接、设备配对、会话 / 消息使用以及 App 完全退出后重新打开均正常。Termux 必须保持前台才能满足持续运行需求，因此开始 S-008。

S-008 已关闭。用户在 2026-12-19 确认图形化服务端 App“可以用了”；最终 APK（含 Termux SQLite 导入）CI run #50458811790 成功，Artifact 29,406,315 bytes。用户未逐项描述锁屏、长时间运行、强制停止和厂商后台策略矩阵，因此这些极端边界不宣称已专项验证；这不阻塞进入 P2。

S-008 最终 CI：Android Server App CI run #50458811790 success。Python bridge lifecycle test 1 passed；Gradle `:app:assembleDebug` successful；Artifact `zhixing-ai-server-debug-apk`，29,406,315 bytes，Artifact ID 17298505674，2026-12-26 到期。下载：https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50458811790

### S-009 当前交付状态

代码范围已实现：DeepSeek SSE、assistant SQLite 持久化、服务端 Keystore 密钥配置、Python bridge 内存传递、客户端流式 UI / 停止按钮、Mock 测试、并存安装包与稳定 Debug 签名缓存。

CI：
- Server Tests #50460448214：19 passed, 1 warning。
- Android Client #50460853066：单元测试与 APK 构建成功。
- Android Server App #50460877658：Python bridge、服务端 APK 构建和上传成功。

APK：
- 新聊天客户端 Artifact ID 17298244738，9,675,788 bytes，包名 us.zhixing.ai.next。
- 新图形服务端 Artifact ID 17297884467，29,866,669 bytes，包名 us.zhixing.ai.server.next。
- Actions 下载入口分别为上面两个 workflow run；Artifact 保留到 2026-12-26。

未完成的只是实际设备联调：用户录入真实 DeepSeek Key，安装新版图形服务端和聊天客户端，确认普通问答、SSE、停止生成、历史恢复与密钥不泄漏。CI 仅使用 Mock provider，不视为真实 DeepSeek 请求已通过。

**下一步仍是 S-009 同一交付的设备验收，不创建 S-010 或其他微步骤。**旧 App 必须保留；新版使用独立包名。Termux 导出数据库可以导入新版服务端，但新版不会自动读取旧图形服务端 APK 私有目录；旧图形版和旧聊天版作为回退入口保留。

## 后续范围（暂不编号）

- **P2 普通 AI 聊天（当前 S-009）：** 代码和 CI 已完成，唯一剩余是用真实 Key 在目标手机验收流式问答 / 停止 / 历史恢复。完整范围见 [P2_CHAT_IMPLEMENTATION_DESIGN.md](P2_CHAT_IMPLEMENTATION_DESIGN.md)。
- **P3 Agent：** 工具白名单、权限审批、事件恢复和取消。
- **P4 语音与 Pad：** ASR / TTS、Pad 自适应布局。
- **P5 稳定性与 Windows：** Termux 后台 / 电池策略，之后再适配 Windows 7 64 位服务端。

## 平台与产品约束

- 当前首选运行宿主为独立图形化 Android 服务端 App（Android Foreground Service + Chaquopy）；Termux 保留为备用开发 / 排障宿主。服务端核心保持标准 Python / FastAPI / SQLite，避免绑定 Android 私有 API。
- Android App 使用 Kotlin + Jetpack Compose，不采用整页 WebView。
- Agent 后续运行在图形化服务端 App 托管的 Python 服务进程中；推理通过 DeepSeek 官方 API。
- Windows 7 64 位完整服务端部署延后到 Android 端闭环后。
- 数学学习、学科讲解、拍照搜题、作业辅导、学习版和计算器 AI 全部留在原 `zhixingapp`，不得迁入本仓库。
- 测试服务默认只监听 `127.0.0.1:8765`；不向公网开放，不做端口映射；DeepSeek Key 不进入客户端。

## 执行纪律

严格遵循 `docs/DEVELOPMENT_PROTOCOL.md`。新对话只需读取 README、开发协议、接续单、实现状态、路线图、开发日志和当前步骤源码即可继续，无需依赖聊天记录或模型记忆。

# 知行 AI：Android 优先实施路线图

> 日期：2026-12-19；只维护有限里程碑和当前唯一接续点，避免路线图扩展成无穷编号清单。

## 产品里程碑

| 里程碑 | 验收终点 | 状态 |
|---|---|---|
| P0：项目基础 | 产品边界、Android / Termux 架构、开发协议、CI 建立 | 完成（S-001 至 S-005） |
| P1：本地消息存储闭环 | 当前设备身份下能创建会话、写入 / 读取消息，Android 客户端可管理本地历史 | 代码与 CI 完成；目标手机核心流程已通过用户反馈，App 重启恢复待确认 |
| P2：普通 AI 聊天 | Android 可与 DeepSeek 对话、流式显示、停止生成、历史可恢复 | 未开始 |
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
| S-007 | Android 会话列表 / CRUD、消息历史 / 写入、连接状态和 API Mock 测试；Termux 依赖兼容修复 | **Android CI 通过；Python 3.13 纯 Python依赖 CI 通过（12 passed）；Termux 启动、配对及会话消息基本流程已获用户真机确认，App 重启恢复待确认** |

S-007 CI 记录：https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50452090812  
S-006 Server Tests：https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50447455363
S-007 Termux Python 3.13 pure-Python dependency verification：https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50456189194

## 当前唯一接续点：S-007 App 重启恢复检查

S-007 的 Android 代码和原 Android CI 已完成。首次 Termux 实测发现 Pydantic 2 的 Rust `pydantic-core` 无法按默认方式在 Python 3.13 / aarch64 Android 环境编译；已将服务端切换为 FastAPI `<0.126` + Pydantic `1.10.26`，并在启动脚本中采用 `SKIP_CYTHON=1` + `--no-binary=pydantic`。Server Tests run #50456189194 已通过：Python 3.13.18 纯 Python 安装成功构建 `pydantic-1.10.26-py3-none-any.whl`，API 测试 12 passed, 1 warning。该 CI 仍不等同 Android Termux 真机验证，用户已确认修复后的 Termux 在手机成功启动、客户端连接正常、设备配对成功，并反馈会话 / 消息功能可用。无需重新克隆或重复配对。不新增研发编号。修复与真机反馈均已记录在开发日志。当前只剩一次 App 完全退出后重新打开，检查配对状态和历史是否自动恢复：

1. 完全退出 App（从最近任务中划掉）再重新打开。
2. 确认无需重新配对，自动恢复会话列表。
3. 打开此前的会话，确认已发送的消息仍然存在。
4. 若恢复失败，记录具体提示 / 截图；不要将设备问题误记为 CI 失败。服务离线和后台稳定性不阻塞本次最小闭环验收。

APK Artifact 由 CI 暂存 7 天；若过期，应重新运行 Android CI 获取新 Artifact。

**设备验收状态：核心流程已获用户确认；仅 App 完全退出 / 重启恢复尚待确认。** Termux 启动、客户端连接、设备配对和会话 / 消息基本操作已在用户手机实际完成；CI 结果与真机结果分别记录。

## 后续范围（暂不编号）

- **P2 普通 AI 聊天：** 在服务端配置 DeepSeek Key；实现普通聊天请求、SSE 增量返回、停止生成和 assistant 历史持久化。进入 P2 时再基于真实依赖定义一个有限交付项，不预先编造 S-008、S-009 等编号。
- **P3 Agent：** 工具白名单、权限审批、事件恢复和取消。
- **P4 语音与 Pad：** ASR / TTS、Pad 自适应布局。
- **P5 稳定性与 Windows：** Termux 后台 / 电池策略，之后再适配 Windows 7 64 位服务端。

## 平台与产品约束

- 当前首要运行环境是 Android 手机内的 Termux；服务端核心保持标准 Python / FastAPI / SQLite，避免绑定 Android 私有 API。
- Android App 使用 Kotlin + Jetpack Compose，不采用整页 WebView。
- Agent 后续运行在 Termux 服务端进程中；推理通过 DeepSeek 官方 API。
- Windows 7 64 位完整服务端部署延后到 Android 端闭环后。
- 数学学习、学科讲解、拍照搜题、作业辅导、学习版和计算器 AI 全部留在原 `zhixingapp`，不得迁入本仓库。
- 测试服务默认只监听 `127.0.0.1:8765`；不向公网开放，不做端口映射；DeepSeek Key 不进入客户端。

## 执行纪律

严格遵循 `docs/DEVELOPMENT_PROTOCOL.md`。新对话只需读取 README、开发协议、接续单、实现状态、路线图、开发日志和当前步骤源码即可继续，无需依赖聊天记录或模型记忆。

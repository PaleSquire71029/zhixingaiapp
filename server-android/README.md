# 知行 AI 服务端（Android App）

这是独立的 Android 图形化服务端 APK。0.2.0 起使用独立包名“知行 AI 服务端（新版）”，可与已安装的旧版并存，避免不同 CI Debug 签名导致覆盖安装失败。正常使用时不需要安装 Termux、Git 或在终端执行 Python 命令。

## 安装

从 GitHub Actions 的 **Android Server App CI** 工作流下载 Artifact：

- Artifact 名称：`zhixing-ai-server-debug-apk`
- APK：`app-debug.apk`
- 当前仅打包 `arm64-v8a` 和 `x86_64` 两种 ABI。
- Debug Artifact 保留 7 天。
- 当前含 Termux SQLite 导入功能的已验证版本：CI run #50458811790，Artifact 29,406,315 bytes，2026-12-26 到期。下载：https://github.com/PaleSquire71029/zhixingaiapp/actions/runs/50458811790

安装后保留旧版，不必卸载。打开“知行 AI 服务端（新版）”，允许通知，先导入 Termux 数据库，然后点击“启动服务”。旧版服务端先停止，避免占用同一端口。成功后控制台会显示：

- 服务地址：默认 `http://127.0.0.1:8765`
- 一次性 6 位设备配对码（5 分钟有效、只能使用一次）
- 服务运行状态

打开原“知行 AI”聊天客户端，填写相同地址并输入配对码。客户端无需修改 API 路径或重新设计配对协议。

## 版本与升级

新版包名为 `us.zhixing.ai.server.next`，与旧版 `us.zhixing.ai.server` 并存。安装新版不会覆盖旧版；确认新版启动、导入和旧数据可用后，再决定是否移除旧版。CI 使用独立缓存持久化新版 Debug 签名，后续相同包名构建可以原位更新；旧版与新版之间不做覆盖更新。

## 后台运行

点击启动后，服务器运行在 Android 前台服务中。可以切换到聊天客户端或其他应用；通知栏会持续显示服务状态，并提供“停止服务”操作。

Android 13 及以上需要允许通知，以便看到常驻状态通知。首次启动必须由用户在可见控制台页面主动触发。

“锁屏时保持 CPU 唤醒”默认关闭。若需要屏幕关闭时仍尽可能保持本机 API 响应，可以手动打开；它会增加电池消耗。系统强制停止、设备重启、内存回收或手机厂商后台管控仍可能中断服务。当前版本不在设备重启后自动启动服务器，也不承诺 7×24 小时永不掉线。建议允许应用后台活动。

## 从 Termux 迁移旧会话（建议首次切换时操作）

图形版和 Termux 使用不同 Android 应用私有目录。为了保留已有配对关系和聊天历史，先在 Termux 服务正在运行的终端按 Ctrl+C 停止服务，然后执行：

```bash
termux-setup-storage
cp ~/.zhixingai-server/zhixingai.sqlite3 ~/storage/shared/Download/zhixingai.sqlite3
```

首次执行 termux-setup-storage 时按系统提示授权共享存储。打开“知行 AI 服务端”，确认服务处于停止状态，点击“选择 Termux 数据库并导入”，从 Download / 下载目录选择 zhixingai.sqlite3。App 会校验 users、paired_devices、conversations、messages 数据表和 SQLite 完整性；验证通过后导入，原数据库若存在会先留一份备份。

导入后启动新版图形服务端，原版聊天客户端可继续使用原配对令牌和历史，不需要重新配对。新版聊天客户端使用独立应用数据，首次需要用新版服务端生成的配对码配对；原版聊天客户端应保留作为旧历史入口。不要在 Termux 服务运行时复制数据库；确认两版工作正常前，不要卸载 Termux 或旧 App。

## 数据与安全

- SQLite 数据库位于服务端 App 私有目录：`files/zhixing-ai-server/zhixingai.sqlite3`。
- App 正常升级会保留数据；卸载 App 会删除这份私有数据。导入前选定的 Termux SQLite 文件仍留在 Downloads，可作为额外备份。
- 默认只监听 `127.0.0.1`，不开放 LAN / 公网监听，不需要路由器端口映射。
- 当前仍为本机 HTTP 开发服务，不要通过不可信网络暴露或存放生产敏感数据。
- 服务端 App 不包含 DeepSeek API Key；该 Key 不进入 APK。
- Termux 启动方式仍保留为备用开发 / 排障路径。

## 构建

在仓库根目录：

```bash
cd server-android
mkdir -p app/wheels
SKIP_CYTHON=1 python -m pip wheel --no-deps --no-binary=pydantic \
  --wheel-dir=app/wheels pydantic==1.10.26
gradle --no-daemon :app:testDebugUnitTest :app:assembleDebug
```

项目使用 Chaquopy 把 Python 3.13 和 FastAPI / Pydantic / Uvicorn 打包进 APK。Pydantic 使用纯 Python 构建路径：先在 Python 3.13 环境设置 `SKIP_CYTHON=1` 生成 `py3-none-any` wheel，再让 Chaquopy 只从 wheel 安装，避免 Android 目标交叉安装时调用 Rust / Cython 构建。Python 源码直接引用仓库的 `server/`，因此 Android App 与 Termux 共用同一套 API 实现。


## Embedded local search (S-017 candidate)

The Android server APK vendors the SearchMob v26.11.02 engine core (AGPL-3.0-or-later) under
`app/src/main/java/org/searchmob/engine/`. Its five no-key public adapters are started and stopped
by `ServerForegroundService`; no separate SearchMob APK or local port 8787 process is needed.

The upstream license and pinned source provenance are retained in `vendor/SearchMob/`. Do not remove
the corresponding source or license notices from redistributed builds. The S-017 candidate has not
yet completed Android CI or real-device network verification.

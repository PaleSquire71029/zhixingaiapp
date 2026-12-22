> **Legacy / Superseded（2026-12-23）**  
> 本文描述旧的客户端 + 独立 Server App / Termux 方案，已由 docs/PROJECT_REARCHITECTURE_PLAN.md 的单客户端 DSH 0.3 架构取代，不再作为新功能开发基线。保留本文仅用于旧实现追溯、迁移和可复用代码参考。  

# Android Termux 服务端快速启动

> 备用用途：开发 / 排障时的命令行宿主。日常手机使用优先安装独立的“知行 AI 服务端”图形 App（见 `server-android/README.md`）。Termux 仍可用于调试，不是公网生产服务器。

## 优先方案：图形化 Android 服务端 App

日常使用无需打开 Termux。安装 GitHub Actions 中的 `zhixing-ai-server-debug-apk` 后，打开“知行 AI 服务端”，允许通知并点击“启动服务”。启动成功后控制台会显示 `http://127.0.0.1:8765` 和一次性 6 位配对码；聊天 App 使用相同地址配对。启动服务后可切换到后台，通知栏提供状态与停止入口。锁屏持续响应的 CPU 唤醒选项默认关闭，开启会增加耗电。系统强制停止、重启或厂商省电策略仍可能中断服务。

## 备用方案：Termux 命令行宿主

## 1. 准备 Termux

在 Android 手机上安装 Termux，打开后运行：

    pkg update
    pkg install git python

不要从不明来源下载 Termux 插件或 APK。服务端不需要 Root 权限。

## 2. 获取项目并启动

    git clone https://github.com/PaleSquire71029/zhixingaiapp.git
    cd zhixingaiapp/server
    bash scripts/start-termux.sh

脚本会创建 Python 虚拟环境，并以纯 Python 模式安装兼容 Termux 的依赖后启动服务。当前依赖锁定在 FastAPI 0.115–0.125 与 Pydantic 1.10.26；启动时会设置 `SKIP_CYTHON=1` 并对 Pydantic 使用 `--no-binary`，避免构建 Rust `pydantic-core` 或 Cython 原生扩展。不要在 Termux 中手动升级到 Pydantic 2。首次启动时终端会打印一次性配对码，有效期 5 分钟。

默认监听 127.0.0.1:8765，因此同一台手机上的 Android 客户端可使用：

    http://127.0.0.1:8765

如果要让其他设备连接，需明确设置 ZHIXING_HOST=0.0.0.0，并限制在可信 Wi-Fi 内使用；不能将它暴露到公网。

若此前运行旧版脚本时依赖安装失败，先回到仓库根目录拉取修复：

    cd ~/zhixingaiapp
    git pull
    cd server
    bash scripts/start-termux.sh

脚本会复用现有 `.venv` 并按新依赖约束安装；不需要重新克隆仓库。

## 从 Termux 迁移旧历史到图形服务端

如需保留当前 Termux 中的设备配对、会话与消息，先在 Termux 服务所在终端按 Ctrl+C 停止服务，再执行：

    termux-setup-storage
    cp ~/.zhixingai-server/zhixingai.sqlite3 ~/storage/shared/Download/zhixingai.sqlite3

打开“知行 AI 服务端”，保持服务停止，点“选择 Termux 数据库并导入”，从 Download / 下载目录选择该文件。图形 App 会校验数据表和 SQLite 完整性再导入；之后启动新服务，现有聊天客户端可保留旧令牌和历史，无需重新配对。旧数据库文件仍在 Downloads 与 Termux 私有目录中，确认新 App 正常前不要卸载 Termux。

## 3. 客户端配对

安装 Android Debug APK 后，打开知行 AI，在服务地址填写上面的本机地址，点“测试连接”，再输入 Termux 输出的一次性配对码，完成配对。

设备令牌使用 Android Keystore 生成的 AES-GCM 密钥加密后保存在客户端私有存储。服务端数据库只保存令牌 SHA-256 摘要。

## 4. 后台运行注意事项

Android 可能限制长时间后台运行。测试时保持 Termux 处于前台，或在系统电池设置中允许 Termux 后台运行；不要把当前原型当作 7×24 小时服务器。

## 5. 当前范围与后续

本阶段只有健康检查、配对、设备认证和会话元数据 CRUD。下一阶段加入 DeepSeek 普通文本聊天与 SSE，再加入 Agent / 工具、历史消息持久化和语音。完整 Windows 服务端部署安排在 Android 端闭环之后。

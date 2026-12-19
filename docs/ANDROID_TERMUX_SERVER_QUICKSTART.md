# Android Termux 服务端快速启动

> 当前用途：开发与局域网测试。不是公网生产服务器。

## 1. 准备 Termux

在 Android 手机上安装 Termux，打开后运行：

    pkg update
    pkg install git python

不要从不明来源下载 Termux 插件或 APK。服务端不需要 Root 权限。

## 2. 获取项目并启动

    git clone https://github.com/PaleSquire71029/zhixingaiapp.git
    cd zhixingaiapp/server
    bash scripts/start-termux.sh

脚本会创建 Python 虚拟环境、安装 FastAPI / Uvicorn 并启动服务。首次启动时终端会打印一次性配对码，有效期 5 分钟。

默认监听 127.0.0.1:8765，因此同一台手机上的 Android 客户端可使用：

    http://127.0.0.1:8765

如果要让其他设备连接，需明确设置 ZHIXING_HOST=0.0.0.0，并限制在可信 Wi-Fi 内使用；不能将它暴露到公网。

## 3. 客户端配对

安装 Android Debug APK 后，打开知行 AI，在服务地址填写上面的本机地址，点“测试连接”，再输入 Termux 输出的一次性配对码，完成配对。

设备令牌使用 Android Keystore 生成的 AES-GCM 密钥加密后保存在客户端私有存储。服务端数据库只保存令牌 SHA-256 摘要。

## 4. 后台运行注意事项

Android 可能限制长时间后台运行。测试时保持 Termux 处于前台，或在系统电池设置中允许 Termux 后台运行；不要把当前原型当作 7×24 小时服务器。

## 5. 当前范围与后续

本阶段只有健康检查、配对、设备认证和会话元数据 CRUD。下一阶段加入 DeepSeek 普通文本聊天与 SSE，再加入 Agent / 工具、历史消息持久化和语音。完整 Windows 服务端部署安排在 Android 端闭环之后。

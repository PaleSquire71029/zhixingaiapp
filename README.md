# 知行 AI Android

独立的 Android 原生知行 AI 应用，定位为**带 Agent 执行能力、语音通话体验的通用 AI 助手**。Agent 在用户自己的局域网服务端运行，调用受控工具并展示执行过程。

> 规划建立日期：2026-12-19  
> 仓库：PaleSquire71029/zhixingaiapp  
> 当前阶段：A0 规划已建立；LAN 测试服务、Android 客户端与 Agent 尚未实现。  
> 平台：Android 原生，Kotlin + Jetpack Compose；不使用整页 WebView 套壳。

## 产品边界

**数学学习、学科讲解、拍照搜题、作业辅导、学习版、计算器内 AI 分析等学习功能全部留在 PaleSquire71029/zhixingapp。** 本仓库只负责独立知行 AI 的通用对话、Agent 和 AI 语音通话，不重复建设计算器和学习工具。

## 新的技术方向

- **测试后端：** 先做可在同一局域网访问的自托管服务，模拟旧 Worker 的聊天代理、账号 / 会话与云历史 API；测试数据保存在本地数据库。它是开发测试环境，不等于公网生产服务。
- **Agent 执行：** Agent 在局域网服务端进程中运行，不在 Android 手机内运行，也不把模型给出的代码直接交给手机执行。
- **模型：** 使用 DeepSeek 官方 API。API Key 只配置在 LAN 服务端环境变量 / Secret 文件中，客户端不接触密钥。
- **开源优先：** 优先评估 Hugging Face smolagents 的 ToolCallingAgent，只启用显式注册的工具；不启用无隔离的任意代码执行模式。
- **语音：** 接入 DeepSeek 官方 ASR / TTS。首版采用可打断的轮次式语音对话与流式语音播放；DeepSeek ASR 当前按整段音频请求返回识别结果，因此不把首版宣传为低延迟全双工实时语音。
- **终端适配：** 手机单列沉浸式体验；Pad / 横屏使用双栏或三栏自适应工作区；桌面布局的会话侧栏和设置面板可折叠。

## 视觉方向

参考既有知行 AI 设计参考：深蓝夜景 / 山脉氛围、青蓝与少量紫色光效、中央沉浸式聊天区、悬浮玻璃输入框、轻量发光卡片。桌面采用窄导航 + 会话列表 + 聊天主区 + 可折叠设置面板；手机改为抽屉式侧栏和单列聊天，不照搬桌面缩放。交互以低延迟、清晰层级和真实状态反馈为先，避免重阴影和无意义粒子动画。

## 文档入口

1. [产品范围与需求边界](docs/PRODUCT_SCOPE_AND_REQUIREMENTS.md)
2. [Agent 架构与安全设计](docs/AGENT_ARCHITECTURE_AND_SAFETY.md)
3. [局域网测试服务端方案](docs/LAN_TEST_SERVER_PLAN.md)
4. [Android 与后端接入契约](docs/MOBILE_BACKEND_INTEGRATION.md)
5. [DeepSeek AI 语音通话方案](docs/VOICE_CONVERSATION_PLAN.md)
6. [响应式 UI 与 Pad 适配](docs/RESPONSIVE_UI_DESIGN.md)
7. [分阶段实施路线图](docs/IMPLEMENTATION_ROADMAP.md)
8. [旧仓库 AI 接入文档（原文参考）](docs/reference/AI_CALCULATOR_ANDROID_INTEGRATION_PLAN.md)

## 产品与数据边界

- 学习产品与计算器 AI 留在 zhixingapp；本仓库不接入 learning 学习功能。
- 独立知行 AI 暂定产品 ID 为 zhixing-ai，但局域网测试环境使用独立测试数据库和测试账号，避免误写生产历史。
- 局域网服务端模拟 Worker / 云历史行为，后续通过存储与 API Adapter 决定是否接回现有 Worker / Supabase。
- 本地测试服务只监听局域网或 localhost，不默认暴露公网；不得在客户端硬编码 DeepSeek API Key。

## 当前状态

| 模块 | 状态 |
|---|---|
| 产品边界与 Agent 方向 | 已规划 |
| LAN Worker / 云历史模拟方案 | 已规划，未实现 |
| Agent 开源框架选型 | 初步建议 smolagents ToolCallingAgent，待原型验证 |
| DeepSeek 文本模型接入 | 已规划，未实现 |
| ASR / TTS 语音通话 | 已规划，未实现 |
| Android 手机 UI | 未开始 |
| Pad / 横屏自适应 UI | 已规划，未开始 |
| 账号、云历史兼容生产环境 | 待单独审计 |
| Release / 签名发布 | 未开始 |

## 开发原则

1. 先搭 LAN 测试闭环，避免开发阶段依赖旧 Worker 和生产云历史。
2. Agent 在 LAN 服务端执行；Android 只负责交互、展示、授权、语音采集与播放。
3. 所有工具必须白名单、参数 Schema 校验、权限隔离、预算控制；网页和文件内容视为不可信数据。
4. 普通聊天不能因为 Agent 或语音不可用而失效。
5. 语音、Agent、文件和 UI 分阶段交付，保证每一步都可单独测试。
6. 生产 API Key、Supabase 高权限密钥绝不进入 APK。

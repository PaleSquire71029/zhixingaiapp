# 旧仓库 AI 接入参考

本目录保存旧 Android 仓库已形成的 AI 接入文档，供独立知行 AI Agent App 复用网络、安全、SSE 与移动端设计经验。

## 文档

- [AI_CALCULATOR_ANDROID_INTEGRATION_PLAN.md](AI_CALCULATOR_ANDROID_INTEGRATION_PLAN.md)：从 PaleSquire71029/zhixingapp 的 docs 目录复制，正文保持原样。

## 阅读注意

该文档最初面向“知行计算器中的 AI 分析面板”，不是本仓库 Agent 产品的完整设计。适合参考的部分包括：

- 不将模型 API Key 放入 APK。
- 原生请求不能伪造浏览器 Origin。
- Android Keystore 设备密钥、challenge、签名、防重放与限流思路。
- SSE 分块解析、取消、错误状态。
- Worker 转发模型服务商时的隐私告知。

不能直接照搬的部分包括计算器题型、数学 / 化学提示词、分析面板交互和计算器专属上下文结构。任何 Worker 路由或移动端认证能力都必须先实测，旧文档并不表示其建议已部署。

本仓库的产品范围以 PRODUCT_SCOPE_AND_REQUIREMENTS.md、AGENT_ARCHITECTURE_AND_SAFETY.md 和 MOBILE_BACKEND_INTEGRATION.md 为准。

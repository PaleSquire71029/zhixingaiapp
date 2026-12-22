# 知行 AI：AI 通话与多 Provider 语音方案

> 原计划日期 2026-12-19；修订日期 2026-12-23。状态：正式产品需求，代码尚未实现。总架构见 docs/PROJECT_REARCHITECTURE_PLAN.md。

## 1. 产品定义

AI 通话是独立全屏、连续多轮语音交流，不是语音转文字按钮，也不是只朗读 AI 回复。UI 显示用户 / AI 说话状态、录音波形 / 音量、识别文本、播报状态和通话时长；提供静音、结束本轮、打断 AI、停止聆听、结束通话和切回文字聊天。

## 2. V1：连续轮次通话

流程：麦克风录音 / VAD → 选定 ASR → 当前 DSH Session / Agent → 当前对话模型流式回复 → 分句 / 流式 TTS → Android 播放队列 → 用户可打断 → 回到聆听并进入下一轮。

识别文本可在发送前取消或编辑。Agent 工具执行时只播报简洁状态，不朗读冗长内部步骤。旧 DeepSeek ASR 是整段录音识别，不能包装成边录边识别的全双工能力。

## 3. Provider 解耦

- ASR：DeepSeek ASR、经 ARM64 验证的 SenseVoice、其他语音识别插件。
- Dialogue：任何已配置 DSH 文本 / 多模态模型 Provider。
- TTS：DeepSeek TTS、DSH TTS Provider 或第三方插件。
- Realtime：独立声明双向音频协议和能力。

ASR / LLM / TTS 可由不同厂商提供。更换聊天默认模型不自动更换语音服务商；失败不静默把音频传给其他 Provider。

## 4. V2：Realtime

仅对真正支持双向音频、partial transcript、VAD、barge-in 和实时会话协议的 Provider 显示 Realtime。再评估 WebSocket / WebRTC、AEC、降噪、蓝牙与弱网。没有这些能力就标为轮次通话。DSH 的实验性 speech-to-text / SenseVoice / TTS / voice-input / read-aloud 可作为组件来源，但不是完整 AI 通话体验。

## 5. Android 音频与状态

Kotlin Host 管理麦克风权限、AudioRecord / AudioTrack、Audio Focus、蓝牙、来电抢占、前台服务通知和资源释放。长通话使用同 App microphone Foreground Service，始终有可见通知和结束按钮。拒绝麦克风权限仍可用文字聊天。

状态机：idle → permission → connecting → listening → recording / detecting_speech → transcribing → thinking / agent_running → synthesizing → speaking → listening。任何状态可取消、结束或进入可恢复错误。

原始音频默认仅在内存 / 有界缓存，不落盘；转写保留由用户控制；删除 Session 时清理转写。语音识别文本不构成高风险动作授权。

## 6. V1 验收
- 麦克风首次授权、拒绝、撤销。
- 录音状态和音量反馈。
- ASR 正常、空文本、超时、429、断网、取消。
- 转写文本可取消 / 编辑并发送到正确 Session。
- Agent 工具状态真实呈现。
- TTS 首块播放、分句、队列上限、打断。
- 多轮自动返回聆听；切文字后继续同一 Session。
- 蓝牙、扬声器、听筒、来电、Audio Focus。
- 后台通知、App 回收后释放麦克风和播放器。
- 原始录音不落盘，转写偏好与删除策略生效。

所有验收通过前不标记 AI 通话可用。

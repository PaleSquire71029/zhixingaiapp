package us.zhixing.ai

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.RepeatMode
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import us.zhixing.ai.ui.markdown.MarkdownText
import us.zhixing.ai.ui.components.DshModeCapsule

private val DshUserBubble = Color(0xFFEAF0FF)
private val DshBorder = Color(0xFFE6EAF1)

@Composable
internal fun DshChatMessageRow(
    message: ChatMessage,
    onCopy: (String) -> Unit,
) {
    val isUser = message.role.equals("user", ignoreCase = true)
    if (isUser) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.End,
        ) {
            Surface(
                modifier = Modifier.widthIn(max = 360.dp),
                color = DshUserBubble,
                shape = RoundedCornerShape(
                    topStart = 22.dp,
                    topEnd = 22.dp,
                    bottomStart = 22.dp,
                    bottomEnd = 7.dp,
                ),
            ) {
                SelectionContainer {
                    Text(
                        text = message.content,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        color = MaterialTheme.colorScheme.onSurface,
                        style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 25.sp),
                    )
                }
            }
        }
    } else {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .animateContentSize(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (message.reasoning.isNotBlank()) {
                DshReasoningBlock(
                    reasoning = message.reasoning,
                    streaming = false,
                    hasAnswer = message.content.isNotBlank(),
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.size(27.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
                Spacer(Modifier.width(9.dp))
                Text(
                    text = "知行 AI",
                    color = MaterialTheme.colorScheme.onSurface,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            SelectionContainer {
                MarkdownText(
                    markdown = message.content,
                    color = MaterialTheme.colorScheme.onSurface,
                    style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 26.sp),
                    onCopyCode = onCopy,
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = { onCopy(message.content) },
                    modifier = Modifier.size(34.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ContentCopy,
                        contentDescription = "复制回复",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(17.dp),
                    )
                }
            }
        }
    }
}

@Composable
internal fun DshReasoningBlock(
    reasoning: String,
    streaming: Boolean,
    hasAnswer: Boolean,
) {
    var manuallyExpanded by remember(reasoning.take(48)) { mutableStateOf<Boolean?>(null) }
    val expanded = manuallyExpanded ?: (streaming && !hasAnswer)
    val rotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        label = "reasoningChevron",
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFFF7F8FC), RoundedCornerShape(14.dp))
            .border(1.dp, DshBorder, RoundedCornerShape(14.dp))
            .animateContentSize(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { manuallyExpanded = !expanded }
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Outlined.Psychology,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = if (streaming && !hasAnswer) "正在思考…" else "已思考",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.weight(1f))
            Text(
                text = "${reasoning.length} 字",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
            )
            Icon(
                imageVector = Icons.Outlined.ExpandMore,
                contentDescription = if (expanded) "收起思考过程" else "展开思考过程",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp).size(19.dp).rotate(rotation),
            )
        }
        AnimatedVisibility(visible = expanded) {
            SelectionContainer {
                Text(
                    text = reasoning,
                    style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 23.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Start,
                    modifier = Modifier.padding(start = 13.dp, end = 13.dp, bottom = 12.dp),
                )
            }
        }
    }
}

@Composable
internal fun DshAgentActivityCard(
    steps: List<String>,
    running: Boolean,
) {
    if (steps.isEmpty()) return
    var expanded by remember(steps.firstOrNull()) { mutableStateOf(true) }
    val arrowRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        label = "agentActivityArrow",
    )
    val transition = rememberInfiniteTransition(label = "agentActivityPulse")
    val pulse by transition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(900),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "agentActivityPulseAlpha",
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, DshBorder, RoundedCornerShape(16.dp))
            .background(Color(0xFFFAFBFE), RoundedCornerShape(16.dp))
            .animateContentSize(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { expanded = !expanded }
                .padding(horizontal = 13.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Outlined.Search,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp).alpha(if (running) pulse else 1f),
            )
            Spacer(Modifier.width(9.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (running) "联网 Agent 正在工作" else "联网活动记录",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Medium,
                )
                Text(
                    text = "${steps.size} 个活动步骤",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = if (running) "进行中" else "已完成",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
            )
            Icon(
                imageVector = Icons.Outlined.ExpandMore,
                contentDescription = if (expanded) "收起活动详情" else "展开活动详情",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp).size(19.dp).rotate(arrowRotation),
            )
        }
        AnimatedVisibility(visible = expanded) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 40.dp, end = 14.dp, bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                steps.forEachIndexed { index, step ->
                    Row(verticalAlignment = Alignment.Top) {
                        Text(
                            text = if (running && index == steps.lastIndex) "◌" else "✓",
                            color = MaterialTheme.colorScheme.primary,
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.width(17.dp),
                        )
                        Text(
                            text = step,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun DshStreamingAssistantRow(
    content: String,
    reasoning: String,
    onCopy: (String) -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth().animateContentSize(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.size(27.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Outlined.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
            Spacer(Modifier.width(9.dp))
            Text(
                text = "知行 AI",
                color = MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = "生成中",
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.labelSmall,
            )
        }
        if (reasoning.isNotBlank()) {
            DshReasoningBlock(
                reasoning = reasoning,
                streaming = true,
                hasAnswer = content.isNotBlank(),
            )
        }
        if (content.isBlank()) {
            if (reasoning.isBlank()) DshTypingIndicator()
        } else {
            SelectionContainer {
                MarkdownText(
                    markdown = content,
                    color = MaterialTheme.colorScheme.onSurface,
                    style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 26.sp),
                    onCopyCode = onCopy,
                )
            }
        }
    }
}

@Composable
private fun DshTypingIndicator() {
    val transition = rememberInfiniteTransition(label = "dshTyping")
    Row(
        modifier = Modifier.padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(3) { index ->
            val alpha by transition.animateFloat(
                initialValue = 0.2f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(850, delayMillis = index * 140),
                    repeatMode = RepeatMode.Reverse,
                ),
                label = "typingDot$index",
            )
            Box(
                modifier = Modifier
                    .padding(end = 5.dp)
                    .size(7.dp)
                    .alpha(alpha)
                    .background(MaterialTheme.colorScheme.primary, CircleShape),
            )
        }
        Spacer(Modifier.width(6.dp))
        Text(
            text = "正在组织回答…",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
internal fun DshComposer(
    draft: String,
    onDraftChange: (String) -> Unit,
    useAgent: Boolean,
    onModeChange: (Boolean) -> Unit,
    sending: Boolean,
    stopRequested: Boolean,
    onSend: () -> Unit,
    onStop: () -> Unit,
    thinkingEnabled: Boolean,
    onThinkingChange: (Boolean) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val canSend = draft.isNotBlank() && !sending

    // Port of DSH Mobile's compact bottom composer. The mode controls are an app-specific
    // extension, drawn as DSH capsules rather than Material FilterChip widgets.
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = scheme.surface,
    ) {
        Column(
            modifier = Modifier.padding(start = 8.dp, end = 8.dp, top = 5.dp, bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                DshModeCapsule(
                    label = "普通对话",
                    selected = !useAgent,
                    enabled = !sending,
                    onClick = { onModeChange(false) },
                )
                DshModeCapsule(
                    label = "联网 Agent",
                    selected = useAgent,
                    enabled = !sending,
                    onClick = { onModeChange(true) },
                )
                if (!useAgent) {
                    DshModeCapsule(
                        label = "深度思考",
                        selected = thinkingEnabled,
                        enabled = !sending,
                        onClick = { onThinkingChange(!thinkingEnabled) },
                    )
                }
            }

            Row(verticalAlignment = Alignment.Bottom) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .background(scheme.surfaceContainerHigh, RoundedCornerShape(22.dp))
                        .border(
                            1.dp,
                            scheme.outlineVariant.copy(alpha = 0.5f),
                            RoundedCornerShape(22.dp),
                        )
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                ) {
                    if (draft.isEmpty()) {
                        Text(
                            text = if (useAgent) "描述你希望 Agent 完成的任务…" else "发消息…",
                            style = MaterialTheme.typography.bodyLarge,
                            color = scheme.onSurfaceVariant.copy(alpha = 0.65f),
                        )
                    }
                    BasicTextField(
                        value = draft,
                        onValueChange = onDraftChange,
                        textStyle = androidx.compose.ui.text.TextStyle(
                            color = scheme.onSurface,
                            fontSize = 16.sp,
                            lineHeight = 23.sp,
                        ),
                        cursorBrush = androidx.compose.ui.graphics.SolidColor(scheme.primary),
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Sentences,
                        ),
                        singleLine = false,
                        maxLines = 6,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 24.dp, max = 132.dp),
                    )
                }
                Spacer(Modifier.width(8.dp))
                val sendBackground = when {
                    sending -> scheme.errorContainer
                    canSend -> scheme.primary
                    else -> scheme.surfaceContainerHighest
                }
                val sendTint = when {
                    sending -> scheme.error
                    canSend -> scheme.onPrimary
                    else -> scheme.onSurfaceVariant.copy(alpha = 0.45f)
                }
                Box(
                    modifier = Modifier
                        .padding(bottom = 1.dp)
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(sendBackground)
                        .clickable(
                            enabled = if (sending) !stopRequested else canSend,
                            onClick = { if (sending) onStop() else onSend() },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (sending) Icons.Rounded.Stop else Icons.Filled.ArrowUpward,
                        contentDescription = if (sending) "停止生成" else "发送",
                        tint = sendTint,
                        modifier = Modifier.size(21.dp),
                    )
                }
            }
        }
    }
}

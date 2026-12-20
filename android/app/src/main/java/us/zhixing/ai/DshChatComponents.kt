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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import us.zhixing.ai.ui.markdown.MarkdownText
import us.zhixing.ai.ui.components.DshSmallIconButton
import us.zhixing.ai.ui.components.DshTypingDots

private val DshUserBubble = Color(0xFFEAF0FF)
private val DshBorder = Color(0xFFE6EAF1)

@Composable
internal fun DshChatMessageRow(
    message: ChatMessage,
    onCopy: (String) -> Unit,
) {
    val isUser = message.role.equals("user", ignoreCase = true)
    if (isUser) {
        var actionsVisible by remember(message.id) { mutableStateOf(false) }
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.End) {
            if (message.content.isNotBlank()) {
                Surface(
                    modifier = Modifier.widthIn(max = 320.dp).clickable { actionsVisible = !actionsVisible },
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(18.dp, 18.dp, 6.dp, 18.dp),
                ) {
                    SelectionContainer {
                        Text(
                            message.content,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    }
                }
            }
            if (actionsVisible) {
                DshSmallIconButton(
                    icon = Icons.Outlined.ContentCopy,
                    contentDescription = "复制消息",
                    onClick = { onCopy(message.content); actionsVisible = false },
                    size = 32.dp,
                    iconSize = 17.dp,
                )
            }
        }
    } else {
        Column(Modifier.fillMaxWidth().animateContentSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (message.reasoning.isNotBlank()) {
                DshReasoningBlock(
                    reasoning = message.reasoning,
                    streaming = false,
                    hasAnswer = message.content.isNotBlank(),
                )
            }
            if (message.content.isNotBlank()) {
                SelectionContainer {
                    MarkdownText(
                        markdown = message.content,
                        color = MaterialTheme.colorScheme.onSurface,
                        style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 25.sp),
                        onCopyCode = onCopy,
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 1.dp),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    DshSmallIconButton(
                        icon = Icons.Outlined.ContentCopy,
                        contentDescription = "复制回复",
                        onClick = { onCopy(message.content) },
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
            .background(MaterialTheme.colorScheme.surfaceContainerLow, RoundedCornerShape(14.dp))
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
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
    steps: List<AgentActivityStep>,
    running: Boolean,
    elapsedSeconds: Int,
) {
    if (steps.isEmpty()) return
    var expanded by remember(steps.firstOrNull()) { mutableStateOf(true) }
    val arrowRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        label = "agentActivityArrow",
    )
    val elapsedLabel = remember(elapsedSeconds) {
        val minutes = elapsedSeconds / 60
        val seconds = elapsedSeconds % 60
        if (minutes > 0) "用时 \${minutes}分\${seconds}秒" else "用时 \${seconds}秒"
    }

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
                modifier = Modifier.size(19.dp),
            )
            Spacer(Modifier.width(9.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "联网活动记录",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Medium,
                )
                Text(
                    text = "\${steps.size} 个活动步骤 · $elapsedLabel",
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
                    .padding(start = 40.dp, end = 14.dp, bottom = 13.dp, top = 2.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                steps.forEach { step ->
                    Row(verticalAlignment = Alignment.Top) {
                        Box(
                            modifier = Modifier.size(18.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            when {
                                step.status == "running" && running -> CircularProgressIndicator(
                                    modifier = Modifier.size(13.dp),
                                    strokeWidth = 1.7.dp,
                                )
                                step.status == "completed" -> Icon(
                                    imageVector = Icons.Outlined.CheckCircle,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(15.dp),
                                )
                                else -> Text(
                                    when (step.status) {
                                        "failed" -> "!"
                                        "cancelled" -> "–"
                                        else -> "·"
                                    },
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                            }
                        }
                        Spacer(Modifier.width(8.dp))
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = step.title,
                                color = MaterialTheme.colorScheme.onSurface,
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            )
                            if (step.detail.isNotBlank()) {
                                Text(
                                    text = step.detail,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 3,
                                )
                            }
                        }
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
    Column(Modifier.fillMaxWidth().animateContentSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (reasoning.isNotBlank()) {
            DshReasoningBlock(reasoning = reasoning, streaming = true, hasAnswer = content.isNotBlank())
        }
        if (content.isBlank()) {
            if (reasoning.isBlank()) {
                Row(Modifier.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    DshTypingDots()
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "正在连接…",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        } else {
            SelectionContainer {
                // Stream as plain text; parse the full Markdown after completion.
                Text(
                    text = content,
                    color = MaterialTheme.colorScheme.onSurface,
                    style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 25.sp),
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
    sending: Boolean,
    stopRequested: Boolean,
    onSend: () -> Unit,
    onStop: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val canSend = draft.isNotBlank() && !sending

    // Adapted directly from DSH Mobile's Composer: one compact input row,
    // a quiet surface field and a circular send/stop affordance.
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = scheme.surface,
    ) {
        Row(
            modifier = Modifier.padding(start = 8.dp, end = 8.dp, top = 6.dp, bottom = 8.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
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
                    enabled = !sending,
                    textStyle = androidx.compose.ui.text.TextStyle(
                        color = scheme.onSurface,
                        fontSize = 16.sp,
                        lineHeight = 23.sp,
                    ),
                    cursorBrush = androidx.compose.ui.graphics.SolidColor(scheme.primary),
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Send,
                    ),
                    keyboardActions = KeyboardActions(
                        onSend = { if (canSend) onSend() },
                    ),
                    singleLine = false,
                    maxLines = 6,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 24.dp, max = 144.dp),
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
                else -> scheme.onSurfaceVariant.copy(alpha = 0.5f)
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

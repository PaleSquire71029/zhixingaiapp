package us.zhixing.ai.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

/**
 * SimpleChat v1.2.6 layout scale, adapted for Zhixing's server-backed screens.
 * Source: Pokanshuu/Simple-Chat v1.1.3 (MIT), pinned at ce0e5f830794d1708ad38a6c5bb13d748ffa8ce5.
 */
object SimpleChatSpace {
    val Screen = 16.dp
    val Card = 16.dp
    val Inline = 12.dp
    val Gap = 8.dp
    val Section = 24.dp
    val Row = 46.dp
    val RowPadY = 12.dp
    val Icon = 18.dp
    val IconGap = 12.dp
}

val SimpleChatPillShape = RoundedCornerShape(percent = 50)
val SimpleChatSoftShape = RoundedCornerShape(14.dp)
val SimpleChatMenuShape = RoundedCornerShape(18.dp)
val SimpleChatContainerShape = RoundedCornerShape(24.dp)

/** User bubble shape: the lower outer corner is slightly tighter. */
val SimpleChatBubbleOut = RoundedCornerShape(18.dp, 18.dp, 6.dp, 18.dp)
val SimpleChatBubbleIn = RoundedCornerShape(18.dp, 18.dp, 18.dp, 6.dp)

/** SimpleChat v1.2.6 light palette. */
object SimpleChatPalette {
    val BrandBlue = androidx.compose.ui.graphics.Color(0xFF4D6BFE)
    val UserBubble = androidx.compose.ui.graphics.Color(0xFFDCE6FF)
    val TextPrimary = androidx.compose.ui.graphics.Color(0xFF1A1A1A)
    val TextSecondary = TextPrimary.copy(alpha = 0.56f)
    val Placeholder = TextPrimary.copy(alpha = 0.38f)
    val PageBackground = androidx.compose.ui.graphics.Color.White
    val SettingsBackground = androidx.compose.ui.graphics.Color(0xFFF5F6F8)
    val Card = androidx.compose.ui.graphics.Color.White
    val Outline = TextPrimary.copy(alpha = 0.09f)
    val Divider = TextPrimary.copy(alpha = 0.06f)
    val FieldBackground = TextPrimary.copy(alpha = 0.05f)
    val Selected = androidx.compose.ui.graphics.Color(0xFFE8EDFF)
    val Error = androidx.compose.ui.graphics.Color(0xFFF5222D)
}

package us.zhixing.ai.ui.markdown

import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

internal val MonoFamily: FontFamily = FontFamily.Monospace

@Composable
internal fun SmallIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    enabled: Boolean = true,
    size: Dp = 34.dp,
    iconSize: Dp = 18.dp,
) {
    IconButton(onClick = onClick, enabled = enabled, modifier = modifier.size(size)) {
        Icon(imageVector = icon, contentDescription = contentDescription,
            tint = if (enabled) tint else tint.copy(alpha = 0.38f), modifier = Modifier.size(iconSize))
    }
}

internal fun isPreviewableHtml(language: String, code: String): Boolean {
    val label = language.trim().lowercase()
    if (label !in setOf("html", "htm", "xhtml")) return false
    val text = code.trimStart().lowercase()
    return text.startsWith("<!doctype html") || text.startsWith("<html") ||
        (text.contains("<html") && text.contains("</html>"))
}

package us.zhixing.ai.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat

// Adapted from Pokanshuu/Simple-Chat v1.1.3 (MIT).
// The design layer is ported only; Zhixing's pairing, ServerApi, SSE and server storage remain authoritative.

val SimpleChatMonoFamily: FontFamily = FontFamily.Monospace

/** Compatibility alias for existing DSH-era screen components. */
val DshMonoFamily: FontFamily = SimpleChatMonoFamily

private const val SimpleChatTypeScale = 0.925f

private fun simpleChatTextStyle(
    size: Float,
    lineHeight: Float,
    weight: FontWeight = FontWeight.Normal,
    family: FontFamily = FontFamily.Default,
): TextStyle = TextStyle(
    fontFamily = family,
    fontWeight = weight,
    fontSize = (size * SimpleChatTypeScale).sp,
    lineHeight = (lineHeight * SimpleChatTypeScale).sp,
    letterSpacing = 0.sp,
)

/** SimpleChat's typography scale: 16sp / 28sp reading text after the 0.925 scale. */
private val SimpleChatTypography = Typography(
    bodyLarge = simpleChatTextStyle(size = 17.3f, lineHeight = 30.3f),
    bodyMedium = simpleChatTextStyle(size = 15f, lineHeight = 24f),
    bodySmall = simpleChatTextStyle(size = 13f, lineHeight = 20f),
    titleLarge = simpleChatTextStyle(size = 22f, lineHeight = 30f, weight = FontWeight.Bold),
    titleMedium = simpleChatTextStyle(size = 17f, lineHeight = 24f, weight = FontWeight.SemiBold),
    titleSmall = simpleChatTextStyle(size = 15f, lineHeight = 22f, weight = FontWeight.Medium),
    labelMedium = simpleChatTextStyle(size = 13f, lineHeight = 18f),
    labelSmall = simpleChatTextStyle(size = 12f, lineHeight = 16f),
)

private val SimpleChatLightScheme = lightColorScheme(
    primary = SimpleChatPalette.BrandBlue,
    onPrimary = Color.White,
    primaryContainer = SimpleChatPalette.Selected,
    onPrimaryContainer = SimpleChatPalette.TextPrimary,
    secondary = Color(0xFF585E72),
    onSecondary = Color.White,
    secondaryContainer = SimpleChatPalette.Selected,
    onSecondaryContainer = SimpleChatPalette.TextPrimary,
    background = SimpleChatPalette.PageBackground,
    onBackground = SimpleChatPalette.TextPrimary,
    surface = SimpleChatPalette.Card,
    onSurface = SimpleChatPalette.TextPrimary,
    surfaceVariant = SimpleChatPalette.FieldBackground,
    onSurfaceVariant = SimpleChatPalette.TextSecondary,
    surfaceContainer = Color(0xFFF5F6F8),
    surfaceContainerHigh = SimpleChatPalette.FieldBackground,
    surfaceContainerHighest = SimpleChatPalette.FieldBackground,
    surfaceContainerLow = Color(0xFFFAFAFA),
    outline = SimpleChatPalette.Outline,
    outlineVariant = SimpleChatPalette.Divider,
    error = SimpleChatPalette.Error,
    onError = Color.White,
    errorContainer = Color(0xFFFFE8E8),
    onErrorContainer = Color(0xFF7A1118),
)

@Composable
fun ZhixingSimpleChatTheme(content: @Composable () -> Unit) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            window.statusBarColor = android.graphics.Color.WHITE
            window.navigationBarColor = android.graphics.Color.WHITE
            val insets = WindowCompat.getInsetsController(window, view)
            insets.isAppearanceLightStatusBars = true
            insets.isAppearanceLightNavigationBars = true
        }
    }
    MaterialTheme(
        colorScheme = SimpleChatLightScheme,
        typography = SimpleChatTypography,
        content = content,
    )
}

/** Compatibility wrapper for any legacy screen that still calls the previous theme entry point. */
@Composable
fun ZhixingDshTheme(content: @Composable () -> Unit) = ZhixingSimpleChatTheme(content)

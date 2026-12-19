package us.zhixing.ai.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat

// Adapted from adgry/dsh-mobile (MIT). Fixed palette keeps the interface consistent
// across OEM Material You implementations instead of inheriting device accent colors.
private val BrandBlue = Color(0xFF4D6BFE)

private val DshLightScheme = lightColorScheme(
    primary = BrandBlue,
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFE1E6FF),
    onPrimaryContainer = Color(0xFF06165C),
    secondary = Color(0xFF585E72),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFDDE1F9),
    onSecondaryContainer = Color(0xFF151B2C),
    tertiary = Color(0xFF1C7A6B),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFA8F2E2),
    onTertiaryContainer = Color(0xFF00201B),
    background = Color(0xFFFBFAFF),
    onBackground = Color(0xFF1A1B21),
    surface = Color(0xFFFBFAFF),
    onSurface = Color(0xFF1A1B21),
    surfaceVariant = Color(0xFFE2E1EC),
    onSurfaceVariant = Color(0xFF45464F),
    surfaceContainer = Color(0xFFF0EFF7),
    surfaceContainerHigh = Color(0xFFEAE9F2),
    surfaceContainerHighest = Color(0xFFE4E3EC),
    surfaceContainerLow = Color(0xFFF6F5FD),
    outline = Color(0xFF767680),
    outlineVariant = Color(0xFFC7C5D0),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
)

val DshMonoFamily: FontFamily = FontFamily.Monospace
private val BaseTypography = Typography()

private val DshTypography = BaseTypography.copy(
    headlineSmall = BaseTypography.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
    titleLarge = BaseTypography.titleLarge.copy(fontWeight = FontWeight.SemiBold, fontSize = 20.sp),
    titleMedium = BaseTypography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
    bodyLarge = BaseTypography.bodyLarge.copy(fontSize = 16.sp, lineHeight = 25.sp),
    bodyMedium = BaseTypography.bodyMedium.copy(fontSize = 14.5.sp, lineHeight = 22.sp),
    labelSmall = BaseTypography.labelSmall.copy(letterSpacing = 0.4.sp),
)

val DshCodeTextStyle: TextStyle = TextStyle(
    fontFamily = DshMonoFamily,
    fontSize = 13.sp,
    lineHeight = 19.sp,
)

@Composable
fun ZhixingDshTheme(content: @Composable () -> Unit) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            window.statusBarColor = android.graphics.Color.rgb(251, 250, 255)
            window.navigationBarColor = android.graphics.Color.rgb(251, 250, 255)
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = true
            WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = true
        }
    }
    MaterialTheme(
        colorScheme = DshLightScheme,
        typography = DshTypography,
        content = content,
    )
}

package com.ezcaring.px.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat

// 品牌色
val Primary50 = Color(0xFFEFF6FF)
val Primary100 = Color(0xFFDBEAFE)
val Primary400 = Color(0xFF60A5FA)
val Primary600 = Color(0xFF3B82F6)
val Primary700 = Color(0xFF2563EB)  // 新增
val Primary800 = Color(0xFF1E40AF)

val Grey50 = Color(0xFFF8F9FA)
val Grey100 = Color(0xFFF1F5F9)
val Grey200 = Color(0xFFE2E8F0)
val Grey300 = Color(0xFFCBD5E1)
val Grey400 = Color(0xFF94A3B8)
val Grey500 = Color(0xFF64748B)
val Grey600 = Color(0xFF475569)
val Grey700 = Color(0xFF334155)
val Grey800 = Color(0xFF1E293B)
val Grey900 = Color(0xFF0F172A)

val Error50 = Color(0xFFFEF2F2)
val Error500 = Color(0xFFEF4444)

val Success500 = Color(0xFF22C55E)
val Warning500 = Color(0xFFEDA419)

val GradientStart = Color(0xFF3B82F6)
val GradientEnd = Color(0xFF60A5FA)

private val LightColorScheme = lightColorScheme(
    primary = Primary600,
    onPrimary = Color.White,
    primaryContainer = Primary100,
    onPrimaryContainer = Primary800,
    secondary = Grey500,
    onSecondary = Color.White,
    secondaryContainer = Grey100,
    onSecondaryContainer = Grey800,
    tertiary = Primary400,
    onTertiary = Color.White,
    background = Grey50,
    onBackground = Grey900,
    surface = Color.White,
    onSurface = Grey900,
    surfaceVariant = Grey100,
    onSurfaceVariant = Grey500,
    outline = Grey300,
    error = Error500,
    onError = Color.White,
    errorContainer = Error50,
    onErrorContainer = Error500
)

private val DarkColorScheme = darkColorScheme(
    primary = Primary400,
    onPrimary = Primary800,
    primaryContainer = Primary800,
    onPrimaryContainer = Primary100,
    secondary = Grey400,
    onSecondary = Grey900,
    secondaryContainer = Grey800,
    onSecondaryContainer = Grey100,
    tertiary = Primary400,
    onTertiary = Grey900,
    background = Grey900,
    onBackground = Grey50,
    surface = Grey800,
    onSurface = Grey50,
    surfaceVariant = Grey800,
    onSurfaceVariant = Grey400,
    outline = Grey500,
    error = Error500,
    onError = Color.White
)

val AppTypography = Typography(
    displayLarge = TextStyle(fontSize = 32.sp, fontWeight = FontWeight.Bold, lineHeight = 40.sp),
    displayMedium = TextStyle(fontSize = 28.sp, fontWeight = FontWeight.Bold, lineHeight = 36.sp),
    displaySmall = TextStyle(fontSize = 24.sp, fontWeight = FontWeight.Bold, lineHeight = 32.sp),
    headlineLarge = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.SemiBold, lineHeight = 28.sp),
    headlineMedium = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.SemiBold, lineHeight = 26.sp),
    headlineSmall = TextStyle(fontSize = 18.sp, fontWeight = FontWeight.SemiBold, lineHeight = 24.sp),
    titleLarge = TextStyle(fontSize = 18.sp, fontWeight = FontWeight.Medium, lineHeight = 24.sp),
    titleMedium = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.Medium, lineHeight = 22.sp),
    titleSmall = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Medium, lineHeight = 20.sp),
    bodyLarge = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.Normal, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Normal, lineHeight = 20.sp),
    bodySmall = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Normal, lineHeight = 16.sp),
    labelLarge = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Medium, lineHeight = 20.sp),
    labelMedium = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Medium, lineHeight = 16.sp),
    labelSmall = TextStyle(fontSize = 10.sp, fontWeight = FontWeight.Medium, lineHeight = 14.sp)
)

@Composable
fun EzcaringPxTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = colorScheme.background.toArgb()
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        content = content
    )
}

// 常用尺寸
object Spacing {
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 20.dp
    val xxl = 24.dp
    val xxxl = 32.dp
}

object Radius {
    val sm = 4.dp
    val md = 8.dp
    val lg = 12.dp
    val xl = 16.dp
    val xxl = 20.dp
    val xxxl = 24.dp
    val full = 999.dp
}

// 給 RoundedCornerShape 使用的常數 (避免 overload ambiguity)
object CornerRadius {
    const val SM = 4
    const val MD = 8
    const val LG = 12
    const val XL = 16
    const val XXL = 20
    const val XXXL = 24
}

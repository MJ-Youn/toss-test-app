package kr.co.ymtech.tosstest.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val TossBlue = Color(0xFF3182F6)
val TossBlueLight = Color(0xFFE8F3FF)
val TossDark = Color(0xFF191F28)
val TossGray700 = Color(0xFF4E5968)
val TossGray500 = Color(0xFF8B95A1)
val TossBorder = Color(0xFFE5E8EB)
val TossBg = Color(0xFFF4F6F9)
val TossGreen = Color(0xFF00B87C)
val TossGreenLight = Color(0xFFE6F9F2)
val TossPurple = Color(0xFF6B5CE7)
val TossPurpleLight = Color(0xFFF0EEFF)
val TossRed = Color(0xFFF04452)
val TossOrange = Color(0xFFFF8A00)

private val ModernLightColors = lightColorScheme(
    primary = TossBlue,
    onPrimary = Color.White,
    primaryContainer = TossBlueLight,
    onPrimaryContainer = TossBlue,
    secondary = TossBlue,
    onSecondary = Color.White,
    secondaryContainer = TossBlueLight,
    onSecondaryContainer = TossBlue,
    tertiary = TossPurple,
    background = TossBg,
    surface = Color.White,
    surfaceVariant = Color(0xFFF2F4F6),
    onBackground = TossDark,
    onSurface = TossDark,
    onSurfaceVariant = TossGray700,
    outline = TossBorder,
    outlineVariant = TossBorder
)

private val ModernTypography = Typography(
    headlineSmall = TextStyle(
        fontSize = 22.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.3).sp,
        lineHeight = 30.sp,
        color = TossDark
    ),
    titleMedium = TextStyle(
        fontSize = 16.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.2).sp,
        lineHeight = 22.sp,
        color = TossDark
    ),
    bodyMedium = TextStyle(
        fontSize = 14.sp,
        fontWeight = FontWeight.Normal,
        lineHeight = 20.sp,
        color = TossGray700
    ),
    bodySmall = TextStyle(
        fontSize = 12.sp,
        fontWeight = FontWeight.Normal,
        lineHeight = 17.sp,
        color = TossGray500
    )
)

/**
 * 최신 모던 미니멀 디자인(Bento / Toss 스타일)을 반영한 Material 3 테마
 *
 * @author 윤명준 (MJ Yune)
 */
@Composable
fun TossTestTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ModernLightColors,
        typography = ModernTypography,
        content = content
    )
}

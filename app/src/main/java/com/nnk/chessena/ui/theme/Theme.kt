package com.nnk.chessena.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.nnk.chessena.data.local.BoardTheme

/* Bảng màu tối, nút xanh lá – phong cách giống các app cờ phổ biến */
object AppColors {
    val Background = Color(0xFF302E2B)
    val Surface = Color(0xFF262522)
    val SurfaceHigh = Color(0xFF3C3A37)
    val Primary = Color(0xFF81B64C)
    val PrimaryDark = Color(0xFF45753C)
    val TextPrimary = Color(0xFFFFFFFF)
    val TextSecondary = Color(0xFFBABABA)
    val Danger = Color(0xFFE05545)
    val Gold = Color(0xFFF5C451)
    val ClockActive = Color(0xFFFFFFFF)
    val ClockInactive = Color(0xFF989795)
}

data class BoardColors(val light: Color, val dark: Color, val lastMove: Color, val selected: Color, val hint: Color)

fun BoardTheme.colors(): BoardColors = when (this) {
    BoardTheme.GREEN -> BoardColors(Color(0xFFEBECD0), Color(0xFF739552), Color(0x99F5F682), Color(0xAAF5F682), Color(0x33000000))
    BoardTheme.BROWN -> BoardColors(Color(0xFFF0D9B5), Color(0xFFB58863), Color(0x99CDD26A), Color(0xAACDD26A), Color(0x33000000))
    BoardTheme.BLUE -> BoardColors(Color(0xFFDEE3E6), Color(0xFF8CA2AD), Color(0x99C3D888), Color(0xAAC3D888), Color(0x33000000))
    BoardTheme.GRAY -> BoardColors(Color(0xFFEEEEEE), Color(0xFF555555), Color(0x9981B64C), Color(0xAA81B64C), Color(0x44000000))
}

private val scheme = darkColorScheme(
    primary = AppColors.Primary,
    onPrimary = Color.White,
    secondary = AppColors.Gold,
    background = AppColors.Background,
    onBackground = AppColors.TextPrimary,
    surface = AppColors.Surface,
    onSurface = AppColors.TextPrimary,
    surfaceVariant = AppColors.SurfaceHigh,
    onSurfaceVariant = AppColors.TextSecondary,
    error = AppColors.Danger,
)

private val typography = Typography(
    headlineMedium = TextStyle(fontSize = 26.sp, fontWeight = FontWeight.ExtraBold),
    titleLarge = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.Bold),
    titleMedium = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.SemiBold),
    bodyLarge = TextStyle(fontSize = 16.sp),
    bodyMedium = TextStyle(fontSize = 14.sp),
    labelLarge = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.Bold),
)

@Composable
fun ChessenaTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = scheme, typography = typography, content = content)
}

package com.mohityadav.mohitmusic.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.mohityadav.mohitmusic.core.model.AppThemeMode

private val RoyalGold = Color(0xFFD4AF37)
private val DeepGold = Color(0xFF8C6D1F)
private val ObsidianBg = Color(0xFF0B0C10)
private val ObsidianSurface = Color(0xFF14161D)
private val ObsidianVariant = Color(0xFF1E222D)
private val SoftIvory = Color(0xFFF5F5F7)
private val MutedSlate = Color(0xFFA0A6B5)

private val DarkColors = darkColorScheme(
    primary = RoyalGold,
    onPrimary = Color(0xFF14110A),
    primaryContainer = Color(0xFF3A2E10),
    onPrimaryContainer = Color(0xFFF9E6A2),
    secondary = Color(0xFF7C8CFF),
    onSecondary = Color(0xFF0D1126),
    background = ObsidianBg,
    onBackground = SoftIvory,
    surface = ObsidianSurface,
    onSurface = SoftIvory,
    surfaceVariant = ObsidianVariant,
    onSurfaceVariant = MutedSlate,
    error = Color(0xFFFF6B6B),
    onError = Color(0xFF2B0808)
)

private val LightColors = lightColorScheme(
    primary = DeepGold,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFF6E7B8),
    onPrimaryContainer = Color(0xFF2B2004),
    secondary = Color(0xFF3F51B5),
    onSecondary = Color.White,
    background = Color(0xFFF8F9FC),
    onBackground = Color(0xFF14161D),
    surface = Color.White,
    onSurface = Color(0xFF14161D),
    surfaceVariant = Color(0xFFECEEF4),
    onSurfaceVariant = Color(0xFF525866),
    error = Color(0xFFC62828),
    onError = Color.White
)

private val MohitTypography = Typography(
    headlineSmall = TextStyle(fontWeight = FontWeight.Bold, fontSize = 22.sp, lineHeight = 28.sp),
    titleLarge = TextStyle(fontWeight = FontWeight.Bold, fontSize = 19.sp, lineHeight = 25.sp),
    titleMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 22.sp),
    bodyLarge = TextStyle(fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 21.sp),
    bodyMedium = TextStyle(fontWeight = FontWeight.Normal, fontSize = 13.sp, lineHeight = 18.sp),
    labelMedium = TextStyle(fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp)
)

@Composable
fun MohitMusicTheme(
    themeMode: AppThemeMode,
    content: @Composable () -> Unit
) {
    val useDark = when (themeMode) {
        AppThemeMode.DARK -> true
        AppThemeMode.LIGHT -> false
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    MaterialTheme(
        colorScheme = if (useDark) DarkColors else LightColors,
        typography = MohitTypography,
        content = content
    )
}

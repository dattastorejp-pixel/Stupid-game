package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

// Glitch / Bio-Void Corrupt Core Palette
val AbyssalBlack = Color(0xFF09090B)
val DeepVoid = Color(0xFF0E0E14)
val ObsidianPanel = Color(0xFF14141B)
val AshSlate = Color(0xFF2B2B3D)
val BrightSlate = Color(0xFF52526B)
val AcidLime = Color(0xFFB8FF3B)
val SpectralViolet = Color(0xFF9D4EDD)
val BrightViolet = Color(0xFFC77DFF)
val SignalRed = Color(0xFFFF2E4C)
val BoneWhite = Color(0xFFF1F5F9)
val MutedAsh = Color(0xFFA2A2B8)

// Theme Semantic Tokens (mapped to Glitch / Bio-Void Corrupt)
val VoidBlack = AbyssalBlack
val DeepSpace = DeepVoid
val DrawerBg = Color(0xF70A0A10)
val PanelBg = ObsidianPanel
val ButtonBg = Color(0xFF161620)
val TabBg = Color(0xFF111118)
val TabActiveBg = Color(0xFF221633)
val BorderBlue = AshSlate
val BorderBright = BrightSlate

val NeonCyan = BoneWhite
val ElectricCyan = AcidLime
val BrightCyan = Color(0xFFD4FF7A)
val SoftCyan = MutedAsh
val NeonGreen = AcidLime
val MatrixGreen = Color(0xFF8BE825)
val MintText = BoneWhite
val TelemetryGreen = AcidLime
val MutedTeal = Color(0xFF8C8CA3)
val NeonMagenta = SpectralViolet
val NeonGold = BrightViolet
val AmberGlow = AcidLime
val CrimsonRed = SignalRed
val SoftRed = Color(0xFFFF6B81)
val DarkRedBg = Color(0xFF260B12)
val DarkGreenBg = Color(0xFF14200B)
val DarkGoldBg = Color(0xFF1E112E)

val JetBrainsMono = FontFamily(
    Font(R.font.jetbrains_mono, FontWeight.Normal),
    Font(R.font.jetbrains_mono, FontWeight.Bold)
)

val SpaceGrotesk = FontFamily(
    Font(R.font.space_grotesk, FontWeight.Normal),
    Font(R.font.space_grotesk, FontWeight.Bold)
)

private val AdsGameColorScheme = darkColorScheme(
    primary = AcidLime,
    onPrimary = AbyssalBlack,
    primaryContainer = ButtonBg,
    onPrimaryContainer = BoneWhite,
    secondary = SpectralViolet,
    onSecondary = AbyssalBlack,
    secondaryContainer = DarkGoldBg,
    onSecondaryContainer = BrightViolet,
    tertiary = AcidLime,
    onTertiary = AbyssalBlack,
    background = AbyssalBlack,
    onBackground = BoneWhite,
    surface = ObsidianPanel,
    onSurface = BoneWhite,
    surfaceVariant = TabBg,
    onSurfaceVariant = MutedAsh,
    outline = AshSlate,
    error = SignalRed,
    onError = BoneWhite
)

val AdsGameTypography = Typography(
    headlineSmall = TextStyle(
        fontFamily = SpaceGrotesk,
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp,
        lineHeight = 22.sp
    ),
    titleMedium = TextStyle(
        fontFamily = JetBrainsMono,
        fontWeight = FontWeight.Bold,
        fontSize = 13.sp,
        lineHeight = 18.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = JetBrainsMono,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    bodySmall = TextStyle(
        fontFamily = JetBrainsMono,
        fontWeight = FontWeight.Normal,
        fontSize = 10.sp,
        lineHeight = 14.sp
    ),
    labelMedium = TextStyle(
        fontFamily = JetBrainsMono,
        fontWeight = FontWeight.Bold,
        fontSize = 11.sp,
        lineHeight = 14.sp
    ),
    labelSmall = TextStyle(
        fontFamily = JetBrainsMono,
        fontWeight = FontWeight.Normal,
        fontSize = 10.sp,
        lineHeight = 12.sp
    )
)

@Composable
fun AdsGameTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AdsGameColorScheme,
        typography = AdsGameTypography,
        content = content
    )
}

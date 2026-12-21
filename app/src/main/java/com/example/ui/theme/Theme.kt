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

val VoidBlack = Color(0xFF05070D)
val DeepSpace = Color(0xFF08101C)
val DrawerBg = Color(0xF7060A12)
val PanelBg = Color(0xFF0A1420)
val ButtonBg = Color(0xFF102A44)
val TabBg = Color(0xFF0A1828)
val TabActiveBg = Color(0xFF14324E)
val BorderBlue = Color(0xFF1A3A5A)
val BorderBright = Color(0xFF2A6A9A)

val NeonCyan = Color(0xFF88CCFF)
val ElectricCyan = Color(0xFF44AAFF)
val BrightCyan = Color(0xFF66CCFF)
val SoftCyan = Color(0xFF77AACC)
val NeonGreen = Color(0xFF88FF88)
val MatrixGreen = Color(0xFF66FF66)
val MintText = Color(0xFFCCFFEE)
val TelemetryGreen = Color(0xFF77FFAA)
val MutedTeal = Color(0xFF77AA99)
val NeonMagenta = Color(0xFFFF66FF)
val NeonGold = Color(0xFFFFCC88)
val AmberGlow = Color(0xFFFFCC66)
val CrimsonRed = Color(0xFFFF6666)
val SoftRed = Color(0xFFFF8888)
val DarkRedBg = Color(0xFF2A1010)
val DarkGreenBg = Color(0xFF102A18)
val DarkGoldBg = Color(0xFF2A1E0A)

val JetBrainsMono = FontFamily(
    Font(R.font.jetbrains_mono, FontWeight.Normal),
    Font(R.font.jetbrains_mono, FontWeight.Bold)
)

val SpaceGrotesk = FontFamily(
    Font(R.font.space_grotesk, FontWeight.Normal),
    Font(R.font.space_grotesk, FontWeight.Bold)
)

private val AdsGameColorScheme = darkColorScheme(
    primary = ElectricCyan,
    onPrimary = VoidBlack,
    primaryContainer = ButtonBg,
    onPrimaryContainer = NeonCyan,
    secondary = MatrixGreen,
    onSecondary = VoidBlack,
    secondaryContainer = DarkGreenBg,
    onSecondaryContainer = NeonGreen,
    tertiary = NeonMagenta,
    onTertiary = VoidBlack,
    background = VoidBlack,
    onBackground = MintText,
    surface = PanelBg,
    onSurface = MintText,
    surfaceVariant = TabBg,
    onSurfaceVariant = SoftCyan,
    outline = BorderBlue,
    error = CrimsonRed,
    onError = VoidBlack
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

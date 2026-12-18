package `in`.raahi.app.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * Coherent, professional type scale and design tokens for Raahi mobility components.
 * Enforces strong visual hierarchy, consistent font sizes, balanced line heights,
 * and restrained, accessible colors without introducing new font dependencies.
 */
object RaahiTypeScale {
    // Standard Typography Tokens
    val screenTitle = TextStyle(
        fontFamily = RaahiDisplayFont,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
    )

    val headlineMedium = screenTitle

    val cardHeader = TextStyle(
        fontFamily = RaahiDisplayFont,
        fontWeight = FontWeight.Bold,
        fontSize = 17.sp,
        lineHeight = 22.sp,
    )

    val titleLarge = cardHeader

    val sectionHeader = TextStyle(
        fontFamily = RaahiDisplayFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 18.sp,
    )

    val titleMedium = sectionHeader
    val titleSmall = sectionHeader

    val bodyLarge = TextStyle(
        fontFamily = RaahiBodyFont,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    )

    val bodyMedium = TextStyle(
        fontFamily = RaahiBodyFont,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.sp,
    )

    val bodySmall = TextStyle(
        fontFamily = RaahiBodyFont,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp,
    )

    val caption = TextStyle(
        fontFamily = RaahiBodyFont,
        fontWeight = FontWeight.Normal,
        fontSize = 11.sp,
        lineHeight = 14.sp,
    )

    val labelUppercase = TextStyle(
        fontFamily = RaahiBodyFont,
        fontWeight = FontWeight.Bold,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.8.sp,
    )

    val button = TextStyle(
        fontFamily = RaahiBodyFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    )

    val buttonMedium = TextStyle(
        fontFamily = RaahiBodyFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 18.sp,
    )

    val statNumber = TextStyle(
        fontFamily = RaahiDisplayFont,
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp,
        lineHeight = 22.sp,
    )

    // Aurora Obsidian Cockpit Semantic Colors (read by Hub & Legacy Cards)
    val TextPrimary @androidx.compose.runtime.Composable get() = RaahiText
    val TextSecondary @androidx.compose.runtime.Composable get() = RaahiTextDim
    val TextMuted @androidx.compose.runtime.Composable get() = RaahiTextFaint
    val SurfaceElevated @androidx.compose.runtime.Composable get() = RaahiGlass
    val BackgroundSubtle @androidx.compose.runtime.Composable get() = RaahiBg
    val BorderSubtle @androidx.compose.runtime.Composable get() = RaahiBorderSoft
    val AccentNavy = Color(0xFF131018)
    val AccentTeal = Color(0xFF38BDF8)
    val AccentAmber = Color(0xFFFF8A2B)
    val AccentSecondaryTeal = Color(0xFFA78BFA)
    val AccentButton = Color(0xFFFF4D5A)
    val AccentMint = Color(0x2610B981)
    val AccentLight = Color(0x26FF4D5A)
    val ActionDestructive = Color(0xFFFB3758)
    val StatusOnline = Color(0xFF10B981)
    val StatusWarning = Color(0xFFFF9E2C)
}

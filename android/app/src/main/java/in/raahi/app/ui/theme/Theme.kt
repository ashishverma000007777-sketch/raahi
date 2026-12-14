package `in`.raahi.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.googlefonts.Font
import androidx.compose.ui.text.googlefonts.GoogleFont
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.raahi.app.R

// ---------------------------------------------------------------------------------------
// Raahi Design Tokens — Exact reference mockup styling with full Dark & Light support
// ---------------------------------------------------------------------------------------

data class RaahiColorPalette(
    val bg: Color,
    val bg2: Color,
    val glass: Color,
    val glassStrong: Color,
    val border: Color,
    val borderSoft: Color,
    val text: Color,
    val textDim: Color,
    val textFaint: Color,
    val selectionBg: Color,
    val primary: Color,
    val secondary: Color,
    val mint: Color,
    val isDark: Boolean,
)

val RaahiLightPalette = RaahiColorPalette(
    bg = Color(0xFFF4F7FB),
    bg2 = Color(0xFFFFFFFF),
    glass = Color(0xFFFFFFFF),
    glassStrong = Color(0xFFECF1F8),
    border = Color(0xFFD5DFEC),
    borderSoft = Color(0xFFE3EBF5),
    text = Color(0xFF0F172A),
    textDim = Color(0xFF475569),
    textFaint = Color(0xFF7B8BA3),
    selectionBg = Color(0xFFE8F0FE),
    primary = Color(0xFF2563EB),
    secondary = Color(0xFF0284C7),
    mint = Color(0xFFE0F2FE),
    isDark = false,
)

val RaahiDarkPalette = RaahiColorPalette(
    bg = Color(0xFF080B12),
    bg2 = Color(0xFF0F1420),
    glass = Color(0xFF141B29),
    glassStrong = Color(0xFF1B2436),
    border = Color(0xFF28344E),
    borderSoft = Color(0xFF1E283D),
    text = Color(0xFFF4F7FC),
    textDim = Color(0xFFA3B1C6),
    textFaint = Color(0xFF6E7D96),
    selectionBg = Color(0xFF162544),
    primary = Color(0xFF4F8BFF),
    secondary = Color(0xFF38BDF8),
    mint = Color(0xFF10243A),
    isDark = true,
)

val LocalRaahiColors = staticCompositionLocalOf { RaahiDarkPalette }

// Backgrounds
val RaahiBg: Color @Composable @ReadOnlyComposable get() = LocalRaahiColors.current.bg
val RaahiBg2: Color @Composable @ReadOnlyComposable get() = LocalRaahiColors.current.bg2
val RaahiGlass: Color @Composable @ReadOnlyComposable get() = LocalRaahiColors.current.glass
val RaahiGlassStrong: Color @Composable @ReadOnlyComposable get() = LocalRaahiColors.current.glassStrong
val RaahiBorder: Color @Composable @ReadOnlyComposable get() = LocalRaahiColors.current.border
val RaahiBorderSoft: Color @Composable @ReadOnlyComposable get() = LocalRaahiColors.current.borderSoft

// Text — Crisp off-white #F4F8FF in Obsidian Dark, Deep Space #0B1221 in Light
val RaahiText: Color @Composable @ReadOnlyComposable get() = LocalRaahiColors.current.text
val RaahiTextDim: Color @Composable @ReadOnlyComposable get() = LocalRaahiColors.current.textDim
val RaahiTextFaint: Color @Composable @ReadOnlyComposable get() = LocalRaahiColors.current.textFaint
val RaahiIsDark: Boolean @Composable @ReadOnlyComposable get() = LocalRaahiColors.current.isDark

// ---------------------------------------------------------------------------------------
// Raahi Aurora Cockpit Tokens — Obsidian (#080B12), Hyper Cobalt (#4F8BFF), Ice Cyan (#38BDF8), Ignition Amber (#FF7833)
// ---------------------------------------------------------------------------------------
val RaahiCarbon = Color(0xFF080B12)
val RaahiObsidian = Color(0xFF080B12)
val RaahiNavy = Color(0xFF0F1420)
val RaahiNavyCard = Color(0xFF141B29)
val RaahiNavyTile = Color(0xFF1B2436)
val RaahiNavyMedium = Color(0xFF243047)
val RaahiElectricLime = Color(0xFF4F8BFF)
val RaahiLimeDark = Color(0xFF2563EB)
val RaahiLimeInk = Color(0xFFFFFFFF)
val RaahiHudCyan = Color(0xFF38BDF8)
val RaahiHudCyanSoft = Color(0x2638BDF8)
val RaahiHudViolet = Color(0xFFA78BFA)
val RaahiPlasmaCoral = Color(0xFFFF7833)
val RaahiSoftBlueBg = Color(0xFF151E30)
val RaahiCharcoalHeader = Color(0xFF080B12)
val RaahiDarkSurface = Color(0xFF0F1420)
val RaahiLightBg: Color @Composable @ReadOnlyComposable get() = LocalRaahiColors.current.bg
val RaahiWhiteSurface: Color @Composable @ReadOnlyComposable get() = LocalRaahiColors.current.glass
val RaahiCardWhite: Color @Composable @ReadOnlyComposable get() = LocalRaahiColors.current.glass
val RaahiPriceText: Color @Composable @ReadOnlyComposable get() = LocalRaahiColors.current.text

// Primary Action & Brand Tokens (Hyper Cobalt + Ignition Amber accents)
val RaahiPrimaryBrand = Color(0xFF4F8BFF)
val RaahiPrimaryButton = Color(0xFF4F8BFF)
val RaahiLightAccent = Color(0xFF162544)
val RaahiLightOrange = Color(0xFFFFF1E8)
val RaahiOrangePill = Color(0x33FF7833)
val RaahiButtonOrange = Color(0xFFFF7833)
val RaahiSelectedNav = Color(0xFF4F8BFF)

// Mapped Brand Tokens
val RaahiPrimaryTeal = Color(0xFF38BDF8)
val RaahiLightTeal = Color(0x2638BDF8)
val RaahiPrimaryText: Color @Composable @ReadOnlyComposable get() = LocalRaahiColors.current.text
val RaahiSecondaryText: Color @Composable @ReadOnlyComposable get() = LocalRaahiColors.current.textDim
val RaahiBorderColor: Color @Composable @ReadOnlyComposable get() = LocalRaahiColors.current.border
val RaahiSuccess = Color(0xFF38BDF8)
val RaahiSuccessBg = Color(0x1F38BDF8)
val RaahiSosDanger = Color(0xFFFB3758)
val RaahiSosRed = Color(0xFFFB3758)
val RaahiPrimaryTealDark = Color(0xFF0284C7)

// Backward compatibility tokens
val RaahiCoralPrimary = Color(0xFFFF7833)
val RaahiCoralLight = Color(0x26FF7833)
val RaahiLightCoral = Color(0x26FF7833)
val RaahiCoralDark = Color(0xFFE05A16)
val RaahiCoralSecondary = Color(0xFF38BDF8)
val RaahiDarkText = Color(0xFF0F172A)

// Compatibility aliases
val RaahiDeepTeal = Color(0xFF38BDF8)
val RaahiTeal = Color(0xFF38BDF8)
val RaahiSecondaryTeal = Color(0xFF0F1420)
val RaahiMint = Color(0xFF10243A)
val RaahiDarkNavy = Color(0xFF080B12)

// Semantic State Indicators (zero green: healthy/verified uses Ice Cyan / Sky Blue)
val RaahiGreen = Color(0xFF38BDF8)
val RaahiWarning = Color(0xFFFBBF24)
val RaahiAmber = Color(0xFFFBBF24)
val RaahiError = Color(0xFFFB3758)
val RaahiRed = Color(0xFFFB3758)

// Brand Primary mapping
val RaahiPrimary = Color(0xFF4F8BFF)
val RaahiOrange = Color(0xFFFF7833)
val RaahiCoral = Color(0xFFFF7833)
val RaahiCoralGlow = Color(0x33FF7833)
val RaahiSelectionBg: Color @Composable @ReadOnlyComposable get() = LocalRaahiColors.current.selectionBg
val RaahiSelectionBorder = Color(0xFF4F8BFF)

// Supporting accents
val RaahiPink = Color(0xFFF43F5E)
val RaahiCyan = Color(0xFF38BDF8)
val RaahiBlue = Color(0xFF4F8BFF)
val RaahiVioletAccent = Color(0xFFA78BFA)
val RaahiWarningOrange = RaahiAmber

// Backward-compat aliases
val RaahiNavyBackground: Color @Composable @ReadOnlyComposable get() = LocalRaahiColors.current.bg
val RaahiCardBg: Color @Composable @ReadOnlyComposable get() = LocalRaahiColors.current.glass
val RaahiSurfaceHigh: Color @Composable @ReadOnlyComposable get() = LocalRaahiColors.current.glassStrong
val RaahiSecondaryCard: Color @Composable @ReadOnlyComposable get() = LocalRaahiColors.current.bg2
val RaahiCardBorder: Color @Composable @ReadOnlyComposable get() = LocalRaahiColors.current.border
val RaahiOrangeAccent = Color(0xFFFF7833)
val RaahiOrangeDark = Color(0xFFE05A16)
val RaahiTextPrimary: Color @Composable @ReadOnlyComposable get() = LocalRaahiColors.current.text
val RaahiTextSecondary: Color @Composable @ReadOnlyComposable get() = LocalRaahiColors.current.textDim
val RaahiTextMuted: Color @Composable @ReadOnlyComposable get() = LocalRaahiColors.current.textFaint
val RaahiYellow = RaahiAmber

// Signature Futuristic Gradients (Cobalt, Ice Cyan, Violet & Ignition Amber — zero green)
val RaahiLimeGradient = Brush.horizontalGradient(listOf(Color(0xFF3B82F6), Color(0xFF2563EB)))
val RaahiBrandGradient = Brush.horizontalGradient(listOf(Color(0xFF4F8BFF), Color(0xFF38BDF8)))
val RaahiCoralGradient = Brush.horizontalGradient(listOf(Color(0xFFFF7833), Color(0xFFFF964F)))
val RaahiCyanGradient = Brush.horizontalGradient(listOf(Color(0xFF38BDF8), Color(0xFF2563EB)))
val RaahiTealForestGradient = Brush.linearGradient(listOf(Color(0xFF38BDF8), Color(0xFF4F8BFF)))
val RaahiAiGradient = Brush.linearGradient(listOf(Color(0xFF38BDF8), Color(0xFFA78BFA), Color(0xFF4F8BFF)))
val RaahiGlassBorderBrush = Brush.linearGradient(
    listOf(Color(0x3D4F8BFF), Color(0x18FFFFFF), Color(0x3D38BDF8))
)
fun raahiHeroGradient() = Brush.linearGradient(listOf(Color(0xFF161F33), Color(0xFF0B101B)))

/** Returns high-contrast ink (obsidian vs white) for any filled accent container. */
fun raahiOnColor(container: Color): Color {
    val luminance = container.red * 0.299f + container.green * 0.587f + container.blue * 0.114f
    return if (luminance > 0.62f) Color(0xFF080B12) else Color.White
}

// Shape system: rounded corners 10–28dp, consistent automotive hierarchy matching reference-image.jpg.
val RaahiRadiusSmall = 10.dp
val RaahiRadiusMedium = 16.dp
val RaahiRadiusLarge = 20.dp
val RaahiRadiusSheet = 28.dp
val RaahiShapeSmall = RoundedCornerShape(RaahiRadiusSmall)
val RaahiShapeMedium = RoundedCornerShape(RaahiRadiusMedium)
val RaahiShapeLarge = RoundedCornerShape(RaahiRadiusLarge)
val RaahiCardShape = RoundedCornerShape(20.dp)
val RaahiSheetShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
val RaahiShapePill = RoundedCornerShape(50)
val RaahiCardElevation = 2.dp


// --- Typography: Unified Noto Sans with complete English + Hindi/Devanagari glyphs ---
private val fontProvider = GoogleFont.Provider(
    providerAuthority = "com.google.android.gms.fonts",
    providerPackage = "com.google.android.gms",
    certificates = R.array.com_google_android_gms_fonts_certs,
)

private fun googleFontFamily(name: String): FontFamily {
    val font = GoogleFont(name)
    return FontFamily(
        Font(googleFont = font, fontProvider = fontProvider, weight = FontWeight.Normal),
        Font(googleFont = font, fontProvider = fontProvider, weight = FontWeight.Medium),
        Font(googleFont = font, fontProvider = fontProvider, weight = FontWeight.SemiBold),
        Font(googleFont = font, fontProvider = fontProvider, weight = FontWeight.Bold),
    )
}

/** Space Grotesk for futuristic geometric display + Inter for crisp HUD body */
val RaahiGlobalFont: FontFamily = runCatching { googleFontFamily("Inter") }
    .getOrDefault(FontFamily.Default)

val RaahiDisplayFont: FontFamily = runCatching { googleFontFamily("Space Grotesk") }
    .getOrDefault(RaahiGlobalFont)
val RaahiBodyFont: FontFamily = RaahiGlobalFont

val RaahiTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = RaahiDisplayFont,
        fontWeight = FontWeight.Bold,
        fontSize = 30.sp,
        lineHeight = 36.sp,
    ),
    displayMedium = TextStyle(
        fontFamily = RaahiDisplayFont,
        fontWeight = FontWeight.Bold,
        fontSize = 26.sp,
        lineHeight = 32.sp,
    ),
    displaySmall = TextStyle(
        fontFamily = RaahiDisplayFont,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
    ),
    headlineLarge = TextStyle(
        fontFamily = RaahiDisplayFont,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = RaahiDisplayFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 24.sp,
    ),
    headlineSmall = TextStyle(
        fontFamily = RaahiDisplayFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
    ),
    titleLarge = TextStyle(
        fontFamily = RaahiGlobalFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
    ),
    titleMedium = TextStyle(
        fontFamily = RaahiGlobalFont,
        fontWeight = FontWeight.Medium,
        fontSize = 15.sp,
        lineHeight = 20.sp,
    ),
    titleSmall = TextStyle(
        fontFamily = RaahiGlobalFont,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 18.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = RaahiGlobalFont,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = RaahiGlobalFont,
        fontWeight = FontWeight.Normal,
        fontSize = 13.5.sp,
        lineHeight = 19.sp,
    ),
    bodySmall = TextStyle(
        fontFamily = RaahiGlobalFont,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = RaahiGlobalFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 18.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = RaahiGlobalFont,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = RaahiGlobalFont,
        fontWeight = FontWeight.Medium,
        fontSize = 10.sp,
        lineHeight = 14.sp,
    ),
)

private val RaahiLightColors = lightColorScheme(
    background = Color(0xFFF4F7FB),
    surface = Color(0xFFFFFFFF),
    primary = Color(0xFF2563EB),
    onPrimary = Color.White,
    secondary = Color(0xFF0284C7),
    onSecondary = Color.White,
    tertiary = Color(0xFFECF1F8),
    onTertiary = Color(0xFF0F172A),
    onBackground = Color(0xFF0F172A),
    onSurface = Color(0xFF0F172A),
    outline = Color(0xFFD5DFEC),
    error = RaahiError,
)

private val RaahiDarkColors = darkColorScheme(
    background = Color(0xFF080B12),
    surface = Color(0xFF0F1420),
    primary = Color(0xFF4F8BFF),
    onPrimary = Color.White,
    secondary = Color(0xFF38BDF8),
    onSecondary = Color(0xFF080B12),
    tertiary = Color(0xFF1B2436),
    onTertiary = Color(0xFFF4F7FC),
    onBackground = Color(0xFFF4F7FC),
    onSurface = Color(0xFFF4F7FC),
    outline = Color(0xFF28344E),
    error = RaahiError,
)

@Composable
fun RaahiTheme(content: @Composable () -> Unit) {
    val themePreference by ThemeManager.themeFlow.collectAsState()
    val isSystemDark = isSystemInDarkTheme()
    val isDark = when (themePreference) {
        ThemeManager.THEME_DARK -> true
        ThemeManager.THEME_LIGHT -> false
        else -> isSystemDark
    }

    val view = androidx.compose.ui.platform.LocalView.current
    if (!view.isInEditMode) {
        androidx.compose.runtime.SideEffect {
            val window = (view.context as? android.app.Activity)?.window
            if (window != null) {
                val insets = androidx.core.view.WindowCompat.getInsetsController(window, view)
                insets.isAppearanceLightStatusBars = !isDark
                insets.isAppearanceLightNavigationBars = !isDark
            }
        }
    }

    val palette = if (isDark) RaahiDarkPalette else RaahiLightPalette
    val colorScheme = if (isDark) RaahiDarkColors else RaahiLightColors

    CompositionLocalProvider(
        LocalRaahiColors provides palette
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = RaahiTypography,
            content = content
        )
    }
}

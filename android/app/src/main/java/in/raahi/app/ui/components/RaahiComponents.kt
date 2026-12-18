package `in`.raahi.app.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.foundation.BorderStroke
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Call
import `in`.raahi.app.network.IntercityTripDto
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AltRoute
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.SupportAgent
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import androidx.compose.foundation.MutatePriority
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import `in`.raahi.app.ui.theme.*

/**
 * Shared UI components implementing the new visual design system:
 * Light cream/off-white background, crisp white rounded cards with subtle drop shadows,
 * deep navy typography, and coral-red automotive accents.
 */

// ---------------------------------------------------------------------- Card surfaces ---

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: androidx.compose.ui.graphics.Shape = RaahiCardShape,
    background: Color = RaahiGlass,
    borderColor: Color = RaahiBorderSoft,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val isDark = LocalRaahiColors.current.isDark
    val clickMod = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
    val borderBrush = if (isDark && borderColor == RaahiBorderSoft) {
        RaahiGlassBorderBrush
    } else {
        SolidColor(borderColor)
    }
    Surface(
        modifier = modifier.then(clickMod),
        shape = shape,
        color = background,
        border = BorderStroke(1.dp, borderBrush),
        shadowElevation = if (isDark) 8.dp else 3.dp,
    ) {
        Column { content() }
    }
}

@Composable
fun RowCard(
    modifier: Modifier = Modifier,
    urgent: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable RowScope.() -> Unit,
) {
    val isDark = LocalRaahiColors.current.isDark
    val bg = if (urgent) (if (isDark) Color(0xFF281018) else Color(0xFFFEF2F2)) else RaahiGlass
    val border = if (urgent) RaahiRed.copy(alpha = 0.45f) else RaahiBorder
    val clickMod = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
    Surface(
        modifier = modifier.fillMaxWidth().then(clickMod),
        shape = RaahiShapeMedium,
        color = bg,
        border = BorderStroke(1.dp, border),
        shadowElevation = if (isDark) 6.dp else 2.dp,
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            content = content
        )
    }
}

@Composable
fun OfflineStatusBanner(
    message: String,
    modifier: Modifier = Modifier,
    onRetry: (() -> Unit)? = null,
) {
    val isDark = LocalRaahiColors.current.isDark
    val bg = if (isDark) Color(0xFF1E170A) else Color(0xFFFFFBEB)
    val textColor = if (isDark) Color(0xFFFDE68A) else Color(0xFF92400E)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .shadow(elevation = 1.dp, shape = RaahiShapeMedium, spotColor = Color(0x10000000))
            .background(bg, RaahiShapeMedium)
            .border(1.dp, RaahiAmber.copy(alpha = 0.45f), RaahiShapeMedium)
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(
                imageVector = Icons.Outlined.Info,
                contentDescription = null,
                tint = RaahiAmber,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = message,
                color = textColor,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                lineHeight = 16.sp,
                modifier = Modifier.weight(1f)
            )
            if (onRetry != null) {
                Spacer(Modifier.width(8.dp))
                Row(
                    modifier = Modifier
                        .background(RaahiAmber.copy(alpha = 0.18f), RaahiShapePill)
                        .border(1.dp, RaahiAmber.copy(alpha = 0.45f), RaahiShapePill)
                        .clickable(onClick = onRetry)
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Refresh,
                        contentDescription = "Retry",
                        tint = textColor,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "Retry",
                        color = textColor,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
fun IconBadge(icon: ImageVector, tint: Color, size: Dp = 32.dp, shape: androidx.compose.ui.graphics.Shape = RaahiShapeSmall) {
    Box(
        modifier = Modifier.size(size).background(tint.copy(alpha = 0.12f), shape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(size * 0.52f))
    }
}

@Composable
fun SectionLabel(text: String, trailing: String? = null, onTrailingClick: (() -> Unit)? = null) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(bottom = 9.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text, color = RaahiTextDim, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.3.sp)
        if (trailing != null) {
            Text(
                trailing, color = RaahiText, fontSize = 12.sp, fontWeight = FontWeight.Bold,
                modifier = if (onTrailingClick != null) Modifier.clickable(onClick = onTrailingClick) else Modifier,
            )
        }
    }
}

@Composable
fun RaahiChip(label: String, active: Boolean, icon: ImageVector? = null, onClick: () -> Unit) {
    val activeBg = if (RaahiIsDark) RaahiPrimary else Color(0xFF0F172A)
    val bg = if (active) activeBg else RaahiGlass
    val border = if (active) activeBg else RaahiBorder
    val textColor = if (active) raahiOnColor(activeBg) else RaahiTextDim
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .then(
                if (active) Modifier.shadow(elevation = 4.dp, shape = RaahiShapePill, spotColor = activeBg.copy(alpha = 0.4f))
                else Modifier
            )
            .background(bg, RaahiShapePill)
            .border(1.dp, border, RaahiShapePill)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = textColor, modifier = Modifier.size(13.dp))
            Spacer(Modifier.width(5.dp))
        }
        Text(label, color = textColor, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}

// ------------------------------------------------------------------------- Score ring ----

/** Circular Car Health score indicator matching the reference donut chart design */
@Composable
fun ScoreRing(score: Int, ringSize: Dp = 56.dp, big: Boolean = false) {
    val isDark = LocalRaahiColors.current.isDark
    val healthyColor = if (isDark) Color(0xFF10B981) else Color(0xFF059669)
    val trackColor = if (isDark) Color(0xFF2B2330) else Color(0xFFE8E2E5)
    val color = when {
        score >= 70 -> healthyColor
        score >= 40 -> RaahiAmber
        else -> RaahiRed
    }
    val sweep = (score.coerceIn(0, 100) / 100f) * 360f
    val scoreFontSize = when {
        big -> 18.sp
        ringSize <= 48.dp -> 11.5.sp
        else -> 13.sp
    }
    val labelFontSize = if (big) 9.sp else 7.sp

    Box(modifier = Modifier.size(ringSize), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokeWidth = size.minDimension * 0.12f
            val inset = strokeWidth / 2f
            val arcSize = androidx.compose.ui.geometry.Size(
                size.width - strokeWidth,
                size.height - strokeWidth,
            )
            val stroke = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = stroke,
            )
            drawArc(
                color = color,
                startAngle = -90f,
                sweepAngle = sweep,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = stroke,
            )
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = "$score%",
                color = RaahiText,
                style = TextStyle(
                    fontFamily = RaahiDisplayFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = scoreFontSize,
                    lineHeight = scoreFontSize,
                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                ),
            )
            Text(
                text = if (score >= 70) "Good" else if (score >= 40) "Fair" else "Alert",
                color = color,
                style = TextStyle(
                    fontWeight = FontWeight.Bold,
                    fontSize = labelFontSize,
                    lineHeight = labelFontSize,
                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                ),
            )
        }
    }
}

// ---------------------------------------------------------------------------- Ticker -----

@Composable
fun Ticker(
    items: List<String>,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    if (items.isEmpty()) return

    val scrollState = rememberScrollState()
    var isUserInteracting by remember { mutableStateOf(false) }
    var singleCycleWidthPx by remember { mutableIntStateOf(0) }
    val density = LocalDensity.current
    val speedPxPerSec = with(density) { 36.dp.toPx() } // Constant buttery-smooth speed (~36 dp/s)

    // User drag detection: pause continuous auto-scroll during touch, resume 1.2s after user lifts finger
    LaunchedEffect(scrollState.isScrollInProgress) {
        if (scrollState.isScrollInProgress) {
            isUserInteracting = true
        } else {
            delay(1200)
            isUserInteracting = false
        }
    }

    // Continuous buttery-smooth frame-by-frame loop with zero jumps and zero pauses
    LaunchedEffect(items, singleCycleWidthPx, isUserInteracting) {
        if (singleCycleWidthPx <= 0 || isUserInteracting) return@LaunchedEffect

        var lastNanoTime = 0L
        var subPixelAccumulator = 0f

        while (coroutineContext.isActive && !isUserInteracting) {
            if (scrollState.isScrollInProgress) {
                delay(150)
                continue
            }
            try {
                scrollState.scroll(MutatePriority.Default) {
                    lastNanoTime = 0L
                    while (coroutineContext.isActive && !isUserInteracting) {
                        withFrameNanos { frameTimeNanos ->
                            if (lastNanoTime != 0L) {
                                val dt = (frameTimeNanos - lastNanoTime) / 1_000_000_000f
                                val safeDt = dt.coerceIn(0f, 0.05f)
                                val deltaPx = speedPxPerSec * safeDt + subPixelAccumulator
                                val intDelta = deltaPx.toInt()
                                subPixelAccumulator = deltaPx - intDelta

                                if (intDelta > 0) {
                                    scrollBy(intDelta.toFloat())
                                }

                                // Seamless loop: when scrolled past 1 complete cycle, subtract cycle width.
                                // Because cycle 1 and cycle 2 are identical, this visual shift is completely imperceptible.
                                if (singleCycleWidthPx > 0 && scrollState.value >= singleCycleWidthPx) {
                                    scrollBy(-singleCycleWidthPx.toFloat())
                                }
                            }
                            lastNanoTime = frameTimeNanos
                        }
                    }
                }
            } catch (e: CancellationException) {
                if (!coroutineContext.isActive) throw e
                // Interrupted by UserInput; yield briefly instead of spinning on Main
                delay(200)
            } catch (_: Exception) {
                delay(200)
            }
        }
    }

    val isDark = LocalRaahiColors.current.isDark
    val tickerBg = RaahiGlass
    val tickerBorder = RaahiBorder
    val textColor = RaahiText
    val dividerColor = RaahiBorderSoft
    val dotColor = if (isDark) RaahiCoral else Color(0xFFE11D48)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(44.dp)
            .shadow(
                elevation = if (isDark) 3.dp else 1.5.dp,
                shape = RoundedCornerShape(16.dp),
                spotColor = if (isDark) Color(0x22FF4D5A) else Color(0x14E11D48),
                ambientColor = Color(0x08000000)
            )
            .clip(RoundedCornerShape(16.dp))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = RoundedCornerShape(16.dp),
        color = tickerBg,
        border = BorderStroke(1.dp, tickerBorder),
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Compact LIVE indicator badge anchored to the reddish brand palette
            val liveAccent = if (isDark) RaahiCoral else Color(0xFFE11D48)
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = if (isDark) Color(0xFF2B141D) else Color(0xFFFFE9EE),
                border = BorderStroke(1.dp, if (isDark) Color(0xFF542231) else Color(0xFFFECDD3)),
                modifier = Modifier.padding(end = 10.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(liveAccent)
                    )
                    Text(
                        text = "LIVE",
                        color = liveAccent,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.5.sp
                    )
                }
            }

            Box(
                Modifier
                    .width(1.dp)
                    .height(18.dp)
                    .background(dividerColor)
            )

            val spacingPx = with(density) { 14.dp.roundToPx() }

            Row(
                modifier = Modifier
                    .weight(1f)
                    .clipToBounds()
                    .horizontalScroll(scrollState, enabled = true)
                    .padding(start = 10.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Cycle 1 (Measured for seamless wrap-around)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.onGloballyPositioned { coordinates ->
                        if (coordinates.size.width > 0) {
                            singleCycleWidthPx = coordinates.size.width + spacingPx
                        }
                    }
                ) {
                    items.forEach { item ->
                        Text(
                            text = item,
                            color = textColor,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            softWrap = false
                        )
                        Text(
                            text = "•",
                            color = dotColor,
                            fontSize = 11.sp
                        )
                    }
                }

                // Cycle 2 (Continuous continuation)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    items.forEach { item ->
                        Text(
                            text = item,
                            color = textColor,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            softWrap = false
                        )
                        Text(
                            text = "•",
                            color = dotColor,
                            fontSize = 11.sp
                        )
                    }
                }

                // Cycle 3 (Buffer for wide screens)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    items.forEachIndexed { index, item ->
                        Text(
                            text = item,
                            color = textColor,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            softWrap = false
                        )
                        if (index < items.lastIndex) {
                            Text(
                                text = "•",
                                color = dotColor,
                                fontSize = 11.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

// ------------------------------------------------------------------------ Bottom nav -----

enum class RaahiTab(val label: String) {
    HOME("Home"),
    TRIPS("My Trips"),
    WALLET("Wallet"),
    PROFILE("Account");

    companion object {
        val ACCOUNT: RaahiTab get() = PROFILE
        val SERVICES: RaahiTab get() = HOME
        val ASSISTANCE: RaahiTab get() = HOME
        val MECHANICS: RaahiTab get() = HOME
        val AI_MECHANIC: RaahiTab get() = HOME
        val GARAGE: RaahiTab get() = PROFILE
        val SHOP: RaahiTab get() = WALLET
    }
}

/**
 * Safe bottom spacer for screens where [RaahiBottomNavBar] floats above scrollable content.
 */
@Composable
fun RaahiBottomDockSpacer() {
    Spacer(
        modifier = Modifier
            .navigationBarsPadding()
            .height(94.dp)
    )
}

/**
 * Floating Obsidian-Glass Dock with Hyper Cobalt active pill (zero green).
 */
@Composable
fun RaahiBottomNavBar(
    current: RaahiTab,
    onSelect: (RaahiTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = LocalRaahiColors.current.isDark
    val navBg = if (isDark) Color(0xF5120D14) else Color(0xF8FFFFFF)
    val borderBrush = if (isDark) {
        Brush.horizontalGradient(
            listOf(Color(0x45FF4D5A), Color(0x20FFFFFF), Color(0x45FF8A2B))
        )
    } else {
        SolidColor(Color(0xFFE7D7DC))
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .height(62.dp)
            .shadow(
                elevation = if (isDark) 18.dp else 8.dp,
                shape = RoundedCornerShape(31.dp),
                spotColor = if (isDark) Color(0x38FF4D5A) else Color(0x18000000),
            )
            .clip(RoundedCornerShape(31.dp))
            .background(navBg)
            .border(1.dp, borderBrush, RoundedCornerShape(31.dp)),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            NavItem(RaahiTab.HOME, Icons.Outlined.Home, "Home", current, onSelect, Modifier.weight(1f))
            NavItem(RaahiTab.TRIPS, Icons.Outlined.AltRoute, "Trips", current, onSelect, Modifier.weight(1f))
            NavItem(RaahiTab.WALLET, Icons.Outlined.AccountBalanceWallet, "Wallet", current, onSelect, Modifier.weight(1f))
            NavItem(RaahiTab.PROFILE, Icons.Outlined.Person, "Account", current, onSelect, Modifier.weight(1f))
        }
    }
}

@Composable
private fun NavItem(
    tab: RaahiTab,
    icon: ImageVector,
    label: String,
    current: RaahiTab,
    onSelect: (RaahiTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val active = tab == current
    val isDark = LocalRaahiColors.current.isDark
    val activeContent = Color.White
    val inactiveColor = if (isDark) Color(0xFF8C9AB3) else Color(0xFF56637A)
    val interactionSource = remember { MutableInteractionSource() }
    val scale by animateFloatAsState(
        targetValue = if (active) 1f else 0.96f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "hudNavScale",
    )

    Box(
        modifier = modifier
            .fillMaxHeight()
            .padding(4.dp)
            .scale(scale)
            .clip(RoundedCornerShape(25.dp))
            .background(
                if (active) {
                    if (isDark) RaahiLimeGradient else SolidColor(Color(0xFF0F172A))
                } else SolidColor(Color.Transparent)
            )
            .clickable(interactionSource = interactionSource, indication = null, onClick = { onSelect(tab) }),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(
                icon,
                contentDescription = label,
                tint = if (active) activeContent else inactiveColor,
                modifier = Modifier.size(19.dp),
            )
            if (active) {
                Spacer(Modifier.width(6.dp))
                Text(
                    label,
                    color = activeContent,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                )
            }
        }
    }
}

/**
 * Calm Ambient Aurora Glow Backdrop — clean, subtle Cobalt & Cyan glow without noisy grid clutter.
 */
@Composable
fun FuturisticHudBackdrop(
    modifier: Modifier = Modifier,
) {
    val isDark = LocalRaahiColors.current.isDark
    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        if (isDark) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x16FF4D5A), Color.Transparent),
                    center = Offset(w * 0.14f, h * 0.08f),
                    radius = w * 0.72f,
                ),
                center = Offset(w * 0.14f, h * 0.08f),
                radius = w * 0.72f,
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x128B5CF6), Color.Transparent),
                    center = Offset(w * 0.86f, h * 0.36f),
                    radius = w * 0.68f,
                ),
                center = Offset(w * 0.86f, h * 0.36f),
                radius = w * 0.68f,
            )
        }
    }
}

/**
 * Circular red floating SOS emergency button positioned above the bottom navigation bar.
 */
@Composable
fun RaahiFloatingSosButton(
    onSos: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(50.dp)
            .shadow(elevation = 6.dp, shape = CircleShape, spotColor = Color(0x50D94343))
            .background(Color(0xFFD94343), CircleShape)
            .clickable(onClick = onSos),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = Icons.Filled.Call,
                contentDescription = "Emergency SOS",
                tint = Color.White,
                modifier = Modifier.size(17.dp),
            )
            Text(
                text = "SOS",
                color = Color.White,
                fontSize = 8.5.sp,
                fontWeight = FontWeight.ExtraBold,
                lineHeight = 9.sp,
            )
        }
    }
}

// ----------------------------------------------------------------------- Misc icons ------

object RaahiIcons {
    val Wrench: ImageVector get() = Icons.Filled.Build
    val ArrowRight: ImageVector get() = Icons.AutoMirrored.Outlined.ArrowForward
}

// ------------------------------------------------------------ Shared form / button kit ---
// Generic building blocks of the Raahi design system (peach + coral). Used by every screen that
// needs a primary action or a text field, including the helper flows: there is no separate helper kit.

@Composable
fun RaahiPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    container: Color = RaahiPrimaryButton,
) {
    val onContainer = raahiOnColor(container)
    androidx.compose.material3.Button(
        onClick = onClick,
        enabled = enabled && !loading,
        modifier = modifier
            .fillMaxWidth()
            .height(54.dp)
            .then(if (enabled) Modifier.shadow(elevation = 6.dp, shape = RoundedCornerShape(16.dp), spotColor = container.copy(alpha = 0.45f)) else Modifier),
        shape = RoundedCornerShape(16.dp),
        colors = androidx.compose.material3.ButtonDefaults.buttonColors(
            containerColor = container,
            disabledContainerColor = container.copy(alpha = 0.35f),
        ),
    ) {
        if (loading) {
            androidx.compose.material3.CircularProgressIndicator(
                modifier = Modifier.size(22.dp), color = onContainer, strokeWidth = 2.dp,
            )
        } else {
            Text(text, color = onContainer, fontWeight = FontWeight.Bold, fontSize = 15.sp, letterSpacing = 0.2.sp)
        }
    }
}

@Composable
fun RaahiOutlineButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    tint: Color = RaahiText,
) {
    androidx.compose.material3.OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.fillMaxWidth().height(52.dp),
        shape = RoundedCornerShape(18.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, tint.copy(alpha = if (enabled) 0.6f else 0.25f)),
        colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(containerColor = RaahiGlass, contentColor = tint),
    ) {
        Text(text, color = tint, fontWeight = FontWeight.Bold, fontSize = 14.sp)
    }
}

@Composable
fun RaahiTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    singleLine: Boolean = true,
    minLines: Int = 1,
    keyboardType: androidx.compose.ui.text.input.KeyboardType = androidx.compose.ui.text.input.KeyboardType.Text,
    prefix: String? = null,
) {
    androidx.compose.material3.OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        placeholder = { Text(placeholder, color = RaahiTextFaint, fontSize = 13.5.sp) },
        prefix = prefix?.let { { Text(it, color = RaahiText, fontWeight = FontWeight.Bold) } },
        singleLine = singleLine,
        minLines = minLines,
        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = keyboardType),
        modifier = modifier.fillMaxWidth().shadow(elevation = 1.dp, shape = RoundedCornerShape(14.dp), spotColor = Color(0x0A000000)),
        shape = RoundedCornerShape(14.dp),
        colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
            focusedTextColor = RaahiText, unfocusedTextColor = RaahiText,
            focusedBorderColor = RaahiPrimaryTeal, unfocusedBorderColor = RaahiBorder,
            focusedContainerColor = RaahiGlass, unfocusedContainerColor = RaahiGlass,
            cursorColor = RaahiPrimaryTeal,
        ),
    )
}

/** Standard screen title row: back arrow + bold title (+ optional trailing slot). */
@Composable
fun RaahiScreenHeader(title: String, onBack: (() -> Unit)?, subtitle: String? = null, trailing: @Composable () -> Unit = {}) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) {
            androidx.compose.material3.IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back", tint = RaahiText)
            }
        } else {
            Spacer(Modifier.width(8.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(title, color = RaahiText, fontSize = 20.sp, fontWeight = FontWeight.Bold, fontFamily = RaahiDisplayFont)
            if (subtitle != null) Text(subtitle, color = RaahiTextDim, fontSize = 12.sp)
        }
        trailing()
    }
}

/** Small coloured status pill (job / application status). */
@Composable
fun RaahiStatusPill(label: String, tint: Color) {
    Text(
        label,
        color = tint, fontSize = 10.5.sp, fontWeight = FontWeight.Bold,
        modifier = Modifier.background(tint.copy(alpha = 0.12f), RaahiShapePill).padding(horizontal = 10.dp, vertical = 4.dp),
    )
}

/** Distinct badge for Owner vs Travel Agent rides */
@Composable
fun RaahiRideTypeBadge(rideType: String?, modifier: Modifier = Modifier) {
    val isOwner = rideType == null || rideType.equals("OWNER", ignoreCase = true)
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(6.dp),
        color = RaahiGlassStrong,
        border = BorderStroke(1.dp, RaahiBorder),
    ) {
        Text(
            text = if (isOwner) "By Owner" else "By Agent",
            color = RaahiText,
            fontWeight = FontWeight.Bold,
            fontSize = 10.5.sp,
            letterSpacing = 0.3.sp,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.5.dp),
        )
    }
}

/** Unified surface for premium automotive cards */
@Composable
fun RaahiCard(
    modifier: Modifier = Modifier,
    shape: androidx.compose.ui.graphics.Shape = RaahiCardShape,
    color: Color = RaahiGlass,
    border: BorderStroke? = BorderStroke(1.dp, RaahiBorderSoft),
    elevation: Dp = RaahiCardElevation,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier.then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = shape,
        color = color,
        border = border,
        shadowElevation = elevation,
        content = { Column(content = content) }
    )
}

/** Section header with optional action button */
@Composable
fun RaahiSectionHeader(
    title: String,
    subtitle: String? = null,
    actionText: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f, fill = false)) {
            Text(
                text = title,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = RaahiText,
                fontFamily = RaahiDisplayFont,
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    fontSize = 12.sp,
                    color = RaahiTextDim,
                )
            }
        }
        if (actionText != null && onAction != null) {
            Text(
                text = actionText,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
                color = RaahiText,
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .clickable(onClick = onAction)
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            )
        }
    }
}

private fun formatTripTime(isoTime: String?): String {
    if (isoTime.isNullOrBlank()) return "--"
    return try {
        val instant = java.time.Instant.parse(isoTime)
        val zdt = instant.atZone(java.time.ZoneId.systemDefault())
        zdt.format(java.time.format.DateTimeFormatter.ofPattern("dd MMM • HH:mm"))
    } catch (_: Exception) {
        isoTime.take(16).replace("T", " ")
    }
}

/** Reusable premium intercity trip card */
@Composable
fun RaahiTripCard(
    trip: IntercityTripDto,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = LocalRaahiColors.current.isDark
    val cardBg = RaahiGlass
    val borderCol = RaahiBorder
    val isOwner = trip.rideType == "OWNER"
    val isRoundTrip = trip.tripType == "ROUND_TRIP"
    val skyAccent = if (isDark) RaahiHudCyan else Color(0xFF0284C7)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = cardBg,
        border = BorderStroke(1.dp, if (isOwner) borderCol else RaahiHudViolet.copy(alpha = 0.45f)),
        shadowElevation = if (isDark) 6.dp else 2.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header Row: Route + Ride Type Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    Text(
                        text = trip.pickupCity,
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp,
                        color = RaahiText,
                        maxLines = 1,
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = RaahiCoralPrimary,
                        modifier = Modifier.size(15.dp),
                    )
                    Text(
                        text = trip.destCity,
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp,
                        color = RaahiText,
                        maxLines = 1,
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    RaahiRideTypeBadge(trip.rideType)
                    if (isRoundTrip) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = RaahiCoralLight,
                            border = BorderStroke(1.dp, RaahiCoralPrimary.copy(alpha = 0.3f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(Icons.Outlined.Sync, contentDescription = null, tint = RaahiCoralDark, modifier = Modifier.size(11.dp))
                                Text(
                                    text = "Round Trip",
                                    color = RaahiCoralDark,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp,
                                )
                            }
                        }
                    }
                    if (trip.status != "PUBLISHED") {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = when (trip.status) {
                                "COMPLETED" -> if (isDark) Color(0xFF0F2638) else Color(0xFFE0F2FE)
                                "IN_PROGRESS" -> if (isDark) Color(0xFF2B141D) else Color(0xFFFFE9EE)
                                else -> RaahiGlassStrong
                            }
                        ) {
                            Text(
                                text = trip.status.replace("_", " "),
                                color = when (trip.status) {
                                    "COMPLETED" -> skyAccent
                                    "IN_PROGRESS" -> if (isDark) RaahiPrimary else Color(0xFFE11D48)
                                    else -> RaahiText
                                },
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
            }

            // Route addresses snippet
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(modifier = Modifier.size(7.dp).background(skyAccent, CircleShape))
                    Text(
                        text = trip.pickupAddress.ifBlank { trip.pickupCity },
                        fontSize = 12.sp,
                        color = RaahiTextDim,
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(modifier = Modifier.size(7.dp).background(RaahiCoralPrimary, CircleShape))
                    Text(
                        text = trip.destAddress.ifBlank { trip.destCity },
                        fontSize = 12.sp,
                        color = RaahiTextDim,
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    )
                }
            }

            // Schedule & Tour Details Snippet
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = RaahiGlassStrong,
                border = BorderStroke(1.dp, RaahiBorderSoft)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Outlined.Schedule, contentDescription = null, tint = RaahiTextDim, modifier = Modifier.size(13.dp))
                            Text(
                                text = "Departure: ${formatTripTime(trip.departureTime)}",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = RaahiText
                            )
                        }
                        if (isRoundTrip && trip.returnTime != null) {
                            Text(
                                text = "Return: ${formatTripTime(trip.returnTime)}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = RaahiCoralDark
                            )
                        }
                    }

                    if (isRoundTrip && !trip.specialInstructions.isNullOrBlank()) {
                        Text(
                            text = trip.specialInstructions.lineSequence().firstOrNull() ?: trip.specialInstructions,
                            fontSize = 11.sp,
                            color = RaahiTextDim,
                            maxLines = 1,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Driver benefit badge for OWNER rides
            if (isOwner) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (isDark) Color(0xFF0F2638) else Color(0xFFE0F2FE),
                    border = BorderStroke(1.dp, skyAccent.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(modifier = Modifier.size(6.dp).background(skyAccent, CircleShape))
                        Text(
                            "0% Commission • Driver keeps 100% fare in direct cash",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = skyAccent
                        )
                    }
                }
            }

            // Bottom stats & Action row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    val payoutAmount = if (isOwner) trip.fare else (trip.driverPayout ?: trip.fare)
                    Text(
                        text = "₹${payoutAmount.toInt()}",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 20.sp,
                        color = if (isOwner) skyAccent else RaahiText,
                    )
                    Text(
                        text = if (isOwner) "Net Cash Payout" else "Customer ₹${(trip.customerFare ?: trip.fare).toInt()} • Comm ₹${(trip.agentCommission ?: 0.0).toInt()}",
                        fontSize = 10.5.sp,
                        color = RaahiTextDim,
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = RaahiGlassStrong,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DirectionsCar,
                                contentDescription = null,
                                modifier = Modifier.size(13.dp),
                                tint = RaahiTextDim
                            )
                            Text(
                                text = trip.vehicleCategory,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = RaahiText
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = RaahiCoralPrimary,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "View Trip",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                modifier = Modifier.size(12.dp),
                                tint = Color.White
                            )
                        }
                    }
                }
            }
        }
    }
}

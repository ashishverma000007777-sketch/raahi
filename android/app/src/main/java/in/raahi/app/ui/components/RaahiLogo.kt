package `in`.raahi.app.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.raahi.app.ui.theme.RaahiDisplayFont
import `in`.raahi.app.ui.theme.RaahiHudCyan
import `in`.raahi.app.ui.theme.RaahiIsDark
import `in`.raahi.app.ui.theme.RaahiNavy
import `in`.raahi.app.ui.theme.RaahiOrange
import `in`.raahi.app.ui.theme.RaahiText

/**
 * Futuristic aerodynamic Road-R emblem:
 * - Left vertical obsidian/titanium pillar
 * - Winding S-curve highway with electric cyan dashed telemetry lane
 * - Sweeping ignition-orange-to-amber top arch
 */
@Composable
fun RaahiRoadLogo(
    modifier: Modifier = Modifier,
    size: Dp = 32.dp,
    onDark: Boolean = RaahiIsDark,
) {
    val roadBrush = if (onDark) {
        Brush.linearGradient(listOf(Color(0xFFFFFFFF), Color(0xFFD5E9FF)))
    } else {
        Brush.linearGradient(listOf(Color(0xFF0B1326), Color(0xFF1A2F5A)))
    }
    val dashColor = if (onDark) RaahiHudCyan else Color(0xFF0284C7)
    val archBrush = Brush.linearGradient(listOf(Color(0xFF4F8BFF), Color(0xFF38BDF8)))

    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height

        // 1. Left vertical rounded pillar
        drawRoundRect(
            brush = roadBrush,
            topLeft = Offset(w * 0.14f, h * 0.31f),
            size = Size(w * 0.24f, h * 0.61f),
            cornerRadius = CornerRadius(w * 0.06f, w * 0.06f),
        )

        // 2. Winding S-curve highway leg
        val roadPath = Path().apply {
            moveTo(w * 0.43f, h * 0.27f)
            cubicTo(w * 0.62f, h * 0.36f, w * 0.69f, h * 0.49f, w * 0.56f, h * 0.65f)
            cubicTo(w * 0.48f, h * 0.74f, w * 0.50f, h * 0.84f, w * 0.62f, h * 0.92f)
            lineTo(w * 0.87f, h * 0.92f)
            cubicTo(w * 0.71f, h * 0.81f, w * 0.68f, h * 0.71f, w * 0.75f, h * 0.60f)
            cubicTo(w * 0.86f, h * 0.43f, w * 0.75f, h * 0.28f, w * 0.55f, h * 0.23f)
            close()
        }
        drawPath(path = roadPath, brush = roadBrush)

        // Electric cyan dashed center highway telemetry line
        val dashPath = Path().apply {
            moveTo(w * 0.51f, h * 0.28f)
            cubicTo(w * 0.69f, h * 0.38f, w * 0.73f, h * 0.50f, w * 0.63f, h * 0.63f)
            cubicTo(w * 0.57f, h * 0.73f, w * 0.60f, h * 0.82f, w * 0.74f, h * 0.90f)
        }
        drawPath(
            path = dashPath,
            color = dashColor,
            style = Stroke(
                width = (w * 0.040f).coerceAtLeast(1.4f),
                cap = StrokeCap.Round,
                pathEffect = PathEffect.dashPathEffect(
                    intervals = floatArrayOf(w * 0.065f, w * 0.055f),
                    phase = 0f,
                ),
            ),
        )

        // 3. Sweeping ignition-orange top arch
        val archPath = Path().apply {
            moveTo(w * 0.11f, h * 0.11f)
            lineTo(w * 0.56f, h * 0.11f)
            cubicTo(w * 0.86f, h * 0.11f, w * 0.94f, h * 0.35f, w * 0.81f, h * 0.53f)
            lineTo(w * 0.70f, h * 0.63f)
            lineTo(w * 0.63f, h * 0.50f)
            cubicTo(w * 0.74f, h * 0.37f, w * 0.70f, h * 0.24f, w * 0.50f, h * 0.24f)
            lineTo(w * 0.21f, h * 0.24f)
            cubicTo(w * 0.14f, h * 0.24f, w * 0.11f, h * 0.18f, w * 0.11f, h * 0.11f)
            close()
        }
        drawPath(path = archPath, brush = archBrush)
    }
}

/**
 * Standardized futuristic Raahi brand emblem with ambient dual-tone glow.
 */
@Composable
fun RaahiEmblem(
    modifier: Modifier = Modifier,
    size: Dp = 32.dp,
    glow: Boolean = true,
    animated: Boolean = false,
    onDark: Boolean = RaahiIsDark,
) {
    val infiniteTransition = rememberInfiniteTransition(label = "raahiEmblemAnim")
    val pulseGlow by if (animated) {
        infiniteTransition.animateFloat(
            initialValue = 0.85f,
            targetValue = 1.15f,
            animationSpec = infiniteRepeatable(
                animation = tween(2400, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "emblemPulse"
        )
    } else {
        remember { mutableFloatStateOf(1f) }
    }

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        if (glow) {
            Canvas(modifier = Modifier.size(size * 1.45f)) {
                val w = this.size.width
                val h = this.size.height
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            RaahiHudCyan.copy(alpha = 0.22f * pulseGlow),
                            RaahiOrange.copy(alpha = 0.14f * pulseGlow),
                            Color.Transparent
                        ),
                        center = Offset(w * 0.50f, h * 0.50f),
                        radius = w * 0.50f
                    ),
                    radius = w * 0.50f,
                    center = Offset(w * 0.50f, h * 0.50f),
                    blendMode = BlendMode.Plus
                )
            }
        }

        RaahiRoadLogo(
            size = size,
            onDark = onDark,
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (animated) {
                        Modifier.graphicsLayer {
                            scaleX = 0.98f + 0.02f * pulseGlow
                            scaleY = 0.98f + 0.02f * pulseGlow
                        }
                    } else {
                        Modifier
                    }
                )
        )
    }
}

@Composable
fun RaahiWordmark(
    modifier: Modifier = Modifier,
    fontSize: TextUnit = 16.sp,
    color: Color = RaahiText,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "RAAHI",
            fontFamily = RaahiDisplayFont,
            fontWeight = FontWeight.Bold,
            fontSize = fontSize,
            color = color,
            letterSpacing = 3.2.sp
        )
    }
}

@Composable
fun RaahiBrandHeader(
    modifier: Modifier = Modifier,
    emblemSize: Dp = 28.dp,
    wordmarkSize: TextUnit = 16.sp,
    showWordmark: Boolean = true,
    animated: Boolean = false,
    onDark: Boolean = RaahiIsDark,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        RaahiEmblem(
            size = emblemSize,
            glow = onDark,
            animated = animated,
            onDark = onDark,
        )
        if (showWordmark) {
            Spacer(modifier = Modifier.width(9.dp))
            RaahiWordmark(
                fontSize = wordmarkSize,
                color = if (onDark) Color.White else RaahiNavy,
            )
        }
    }
}

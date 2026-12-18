package `in`.raahi.app.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.raahi.app.R
import `in`.raahi.app.ui.theme.RaahiCoral
import `in`.raahi.app.ui.theme.RaahiDisplayFont
import `in`.raahi.app.ui.theme.RaahiIsDark
import `in`.raahi.app.ui.theme.RaahiNavy
import `in`.raahi.app.ui.theme.RaahiOrange
import `in`.raahi.app.ui.theme.RaahiPink
import `in`.raahi.app.ui.theme.RaahiText

/**
 * Official Raahi reddish tyre-track & arrow emblem rendered from the brand mark.
 */
@Composable
fun RaahiRoadLogo(
    modifier: Modifier = Modifier,
    size: Dp = 32.dp,
    @Suppress("UNUSED_PARAMETER") onDark: Boolean = RaahiIsDark,
) {
    Image(
        painter = painterResource(id = R.drawable.ic_splash_logo),
        contentDescription = "Raahi emblem",
        contentScale = ContentScale.Fit,
        modifier = modifier.size(size),
    )
}

/**
 * Standardized Raahi brand emblem with warm crimson-coral & ignition-amber ambient glow.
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
                            RaahiCoral.copy(alpha = 0.24f * pulseGlow),
                            RaahiOrange.copy(alpha = 0.14f * pulseGlow),
                            RaahiPink.copy(alpha = 0.08f * pulseGlow),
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

package `in`.raahi.app.ui.screens.helper

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.raahi.app.ui.theme.LocalRaahiColors
import `in`.raahi.app.ui.theme.RaahiAmber
import `in`.raahi.app.ui.theme.RaahiBg2
import `in`.raahi.app.ui.theme.RaahiBorderSoft
import `in`.raahi.app.ui.theme.RaahiDisplayFont
import `in`.raahi.app.ui.theme.RaahiGreen
import `in`.raahi.app.ui.theme.RaahiHudCyan
import `in`.raahi.app.ui.theme.RaahiOrange
import `in`.raahi.app.ui.theme.RaahiPrimary
import `in`.raahi.app.ui.theme.RaahiText
import `in`.raahi.app.ui.theme.RaahiTextDim

/**
 * Illustrated banner card rendered at the top of every Earn-with-Raahi onboarding step.
 * Uses pure Compose Canvas vector artwork matched to Raahi's color palette.
 */
@Composable
fun HelperStepIllustrationBanner(
    step: WizardStep,
    badge: String,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
) {
    val palette = LocalRaahiColors.current
    val primary = RaahiPrimary
    val accent = RaahiOrange
    val cyan = RaahiHudCyan
    val green = RaahiGreen

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = RaahiBg2,
        border = BorderStroke(1.dp, RaahiBorderSoft),
        shadowElevation = if (palette.isDark) 6.dp else 2.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            primary.copy(alpha = if (palette.isDark) 0.14f else 0.07f),
                            accent.copy(alpha = if (palette.isDark) 0.06f else 0.03f),
                            Color.Transparent,
                        )
                    )
                )
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(76.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(palette.selectionBg),
                contentAlignment = Alignment.Center,
            ) {
                StepCanvasArtwork(
                    step = step,
                    primary = primary,
                    accent = accent,
                    cyan = cyan,
                    green = green,
                    ink = RaahiText,
                    modifier = Modifier.fillMaxSize().padding(10.dp),
                )
            }
            Spacer(Modifier.width(14.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = badge.uppercase(),
                    color = accent,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.9.sp,
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = title,
                    color = RaahiText,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = RaahiDisplayFont,
                    lineHeight = 22.sp,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = subtitle,
                    color = RaahiTextDim,
                    fontSize = 12.sp,
                    lineHeight = 16.5.sp,
                )
            }
        }
    }
}

@Composable
private fun StepCanvasArtwork(
    step: WizardStep,
    primary: Color,
    accent: Color,
    cyan: Color,
    green: Color,
    ink: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w * 0.5f
        val cy = h * 0.5f

        when (step) {
            WizardStep.BASICS -> {
                // Radar coverage circles + highway pin + verified partner star
                drawCircle(color = cyan.copy(alpha = 0.25f), radius = w * 0.44f, style = Stroke(width = 2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f))))
                drawCircle(color = primary.copy(alpha = 0.28f), radius = w * 0.28f, style = Stroke(width = 1.6.dp.toPx()))
                val shield = Path().apply {
                    moveTo(cx, h * 0.14f)
                    lineTo(w * 0.78f, h * 0.28f)
                    lineTo(w * 0.72f, h * 0.64f)
                    lineTo(cx, h * 0.88f)
                    lineTo(w * 0.28f, h * 0.64f)
                    lineTo(w * 0.22f, h * 0.28f)
                    close()
                }
                drawPath(shield, color = primary.copy(alpha = 0.18f))
                drawPath(shield, color = primary, style = Stroke(width = 2.4.dp.toPx(), join = StrokeJoin.Round))
                // Inner location dot
                drawCircle(color = accent, radius = w * 0.11f, center = Offset(cx, h * 0.47f))
                drawCircle(color = Color.White, radius = w * 0.045f, center = Offset(cx, h * 0.47f))
            }

            WizardStep.SERVICES -> {
                // Two wheels + wrench + spark connecting bike & car assistance
                // Left wheel (Bike)
                drawCircle(color = cyan, radius = w * 0.16f, center = Offset(w * 0.24f, h * 0.68f), style = Stroke(width = 2.4.dp.toPx()))
                drawCircle(color = cyan.copy(alpha = 0.4f), radius = w * 0.05f, center = Offset(w * 0.24f, h * 0.68f))
                // Right wheel (Car)
                drawCircle(color = primary, radius = w * 0.16f, center = Offset(w * 0.76f, h * 0.68f), style = Stroke(width = 2.4.dp.toPx()))
                drawCircle(color = primary.copy(alpha = 0.4f), radius = w * 0.05f, center = Offset(w * 0.76f, h * 0.68f))
                // Connecting chassis / road line
                drawLine(color = ink.copy(alpha = 0.35f), start = Offset(w * 0.12f, h * 0.86f), end = Offset(w * 0.88f, h * 0.86f), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
                // Wrench diagonal across top
                drawLine(color = accent, start = Offset(w * 0.30f, h * 0.44f), end = Offset(w * 0.70f, h * 0.16f), strokeWidth = 4.dp.toPx(), cap = StrokeCap.Round)
                drawCircle(color = accent, radius = w * 0.11f, center = Offset(w * 0.72f, h * 0.16f), style = Stroke(width = 2.4.dp.toPx()))
                drawCircle(color = green, radius = w * 0.08f, center = Offset(w * 0.28f, h * 0.44f))
            }

            WizardStep.EQUIPMENT -> {
                // Toolbox body + handle + bolt/jack indicator
                val boxTop = h * 0.34f
                val boxH = h * 0.50f
                drawRoundRect(
                    color = primary.copy(alpha = 0.18f),
                    topLeft = Offset(w * 0.12f, boxTop),
                    size = Size(w * 0.76f, boxH),
                    cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx()),
                )
                drawRoundRect(
                    color = primary,
                    topLeft = Offset(w * 0.12f, boxTop),
                    size = Size(w * 0.76f, boxH),
                    cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx()),
                    style = Stroke(width = 2.3.dp.toPx()),
                )
                // Handle
                drawRoundRect(
                    color = accent,
                    topLeft = Offset(w * 0.33f, h * 0.18f),
                    size = Size(w * 0.34f, h * 0.16f),
                    cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx()),
                    style = Stroke(width = 2.3.dp.toPx()),
                )
                // Lid seam
                drawLine(color = primary.copy(alpha = 0.6f), start = Offset(w * 0.12f, h * 0.52f), end = Offset(w * 0.88f, h * 0.52f), strokeWidth = 1.8.dp.toPx())
                // Lightning bolt (Jumpstart) inside
                val bolt = Path().apply {
                    moveTo(cx + w * 0.04f, h * 0.44f)
                    lineTo(cx - w * 0.08f, h * 0.62f)
                    lineTo(cx + w * 0.01f, h * 0.62f)
                    lineTo(cx - w * 0.04f, h * 0.77f)
                    lineTo(cx + w * 0.10f, h * 0.57f)
                    lineTo(cx + w * 0.01f, h * 0.57f)
                    close()
                }
                drawPath(bolt, color = accent)
            }

            WizardStep.VEHICLE -> {
                // Service car silhouette + signal wave
                val body = Path().apply {
                    moveTo(w * 0.12f, h * 0.66f)
                    lineTo(w * 0.16f, h * 0.46f)
                    lineTo(w * 0.34f, h * 0.32f)
                    lineTo(w * 0.66f, h * 0.32f)
                    lineTo(w * 0.82f, h * 0.48f)
                    lineTo(w * 0.88f, h * 0.66f)
                    close()
                }
                drawPath(body, color = cyan.copy(alpha = 0.18f))
                drawPath(body, color = cyan, style = Stroke(width = 2.3.dp.toPx(), join = StrokeJoin.Round))
                drawCircle(color = ink, radius = w * 0.10f, center = Offset(w * 0.28f, h * 0.72f))
                drawCircle(color = primary, radius = w * 0.05f, center = Offset(w * 0.28f, h * 0.72f))
                drawCircle(color = ink, radius = w * 0.10f, center = Offset(w * 0.72f, h * 0.72f))
                drawCircle(color = primary, radius = w * 0.05f, center = Offset(w * 0.72f, h * 0.72f))
                // Roof beacon
                drawArc(
                    color = accent,
                    startAngle = 210f,
                    sweepAngle = 120f,
                    useCenter = false,
                    topLeft = Offset(w * 0.34f, h * 0.10f),
                    size = Size(w * 0.32f, h * 0.26f),
                    style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round),
                )
            }

            WizardStep.KYC -> {
                // ID Card frame + photo box + verified check badge
                drawRoundRect(
                    color = cyan.copy(alpha = 0.14f),
                    topLeft = Offset(w * 0.10f, h * 0.22f),
                    size = Size(w * 0.80f, h * 0.56f),
                    cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx()),
                )
                drawRoundRect(
                    color = cyan,
                    topLeft = Offset(w * 0.10f, h * 0.22f),
                    size = Size(w * 0.80f, h * 0.56f),
                    cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx()),
                    style = Stroke(width = 2.2.dp.toPx()),
                )
                // Portrait silhouette square
                drawRoundRect(
                    color = primary.copy(alpha = 0.25f),
                    topLeft = Offset(w * 0.18f, h * 0.34f),
                    size = Size(w * 0.22f, h * 0.30f),
                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                )
                // ID lines
                drawLine(color = ink.copy(alpha = 0.55f), start = Offset(w * 0.48f, h * 0.40f), end = Offset(w * 0.80f, h * 0.40f), strokeWidth = 2.5.dp.toPx(), cap = StrokeCap.Round)
                drawLine(color = ink.copy(alpha = 0.35f), start = Offset(w * 0.48f, h * 0.53f), end = Offset(w * 0.72f, h * 0.53f), strokeWidth = 2.5.dp.toPx(), cap = StrokeCap.Round)
                // Verified green badge at bottom-right
                drawCircle(color = green, radius = w * 0.13f, center = Offset(w * 0.80f, h * 0.74f))
                val tick = Path().apply {
                    moveTo(w * 0.74f, h * 0.74f)
                    lineTo(w * 0.79f, h * 0.79f)
                    lineTo(w * 0.87f, h * 0.69f)
                }
                drawPath(tick, color = Color.White, style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
            }

            WizardStep.PAYOUT -> {
                // Bank/UPI card + instant transfer coin
                drawRoundRect(
                    color = green.copy(alpha = 0.16f),
                    topLeft = Offset(w * 0.12f, h * 0.24f),
                    size = Size(w * 0.76f, h * 0.52f),
                    cornerRadius = CornerRadius(9.dp.toPx(), 9.dp.toPx()),
                )
                drawRoundRect(
                    color = green,
                    topLeft = Offset(w * 0.12f, h * 0.24f),
                    size = Size(w * 0.76f, h * 0.52f),
                    cornerRadius = CornerRadius(9.dp.toPx(), 9.dp.toPx()),
                    style = Stroke(width = 2.2.dp.toPx()),
                )
                // Card magnetic stripe
                drawRect(color = green.copy(alpha = 0.35f), topLeft = Offset(w * 0.12f, h * 0.36f), size = Size(w * 0.76f, h * 0.12f))
                // Coin circle
                drawCircle(color = accent, radius = w * 0.15f, center = Offset(w * 0.72f, h * 0.68f))
                drawCircle(color = Color.White, radius = w * 0.08f, center = Offset(w * 0.72f, h * 0.68f), style = Stroke(width = 1.6.dp.toPx()))
            }

            WizardStep.REVIEW -> {
                // Verified Seal / Rosette + bold checkmark
                drawCircle(color = green.copy(alpha = 0.18f), radius = w * 0.40f)
                drawCircle(color = green, radius = w * 0.36f, style = Stroke(width = 2.5.dp.toPx()))
                drawCircle(color = accent.copy(alpha = 0.35f), radius = w * 0.45f, style = Stroke(width = 1.4.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f))))
                val check = Path().apply {
                    moveTo(w * 0.33f, h * 0.51f)
                    lineTo(w * 0.45f, h * 0.64f)
                    lineTo(w * 0.68f, h * 0.38f)
                }
                drawPath(check, color = green, style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
        }
    }
}

@Composable
fun HelperStatusIllustration(
    status: String,
    modifier: Modifier = Modifier,
) {
    val color = when (status) {
        "APPROVED" -> RaahiGreen
        "PENDING" -> RaahiAmber
        else -> RaahiPrimary
    }
    Canvas(modifier = modifier.size(64.dp)) {
        val w = size.width
        val h = size.height
        drawCircle(color = color.copy(alpha = 0.15f), radius = w * 0.46f)
        drawCircle(color = color, radius = w * 0.38f, style = Stroke(width = 2.5.dp.toPx()))
        when (status) {
            "APPROVED" -> {
                val p = Path().apply {
                    moveTo(w * 0.34f, h * 0.50f)
                    lineTo(w * 0.46f, h * 0.62f)
                    lineTo(w * 0.67f, h * 0.39f)
                }
                drawPath(p, color = color, style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
            "PENDING" -> {
                drawLine(color = color, start = Offset(w * 0.5f, h * 0.32f), end = Offset(w * 0.5f, h * 0.52f), strokeWidth = 2.8.dp.toPx(), cap = StrokeCap.Round)
                drawLine(color = color, start = Offset(w * 0.5f, h * 0.52f), end = Offset(w * 0.64f, h * 0.60f), strokeWidth = 2.8.dp.toPx(), cap = StrokeCap.Round)
            }
            else -> {
                drawLine(color = color, start = Offset(w * 0.5f, h * 0.34f), end = Offset(w * 0.5f, h * 0.54f), strokeWidth = 3.dp.toPx(), cap = StrokeCap.Round)
                drawCircle(color = color, radius = 2.2.dp.toPx(), center = Offset(w * 0.5f, h * 0.65f))
            }
        }
    }
}

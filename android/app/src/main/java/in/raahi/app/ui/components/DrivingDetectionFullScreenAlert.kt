package `in`.raahi.app.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.outlined.AutoMode
import androidx.compose.material.icons.outlined.Route
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import `in`.raahi.app.ui.theme.*

/**
 * Full-screen incoming-ride style popup shown over the mobile screen when
 * continuous vehicle movement (>10 km/h) is detected by [DrivingTrackingService].
 */
@Composable
fun DrivingDetectionFullScreenAlert(
    onConfirmDriving: () -> Unit,
    onDeclineDriving: () -> Unit,
) {
    Dialog(
        onDismissRequest = onDeclineDriving,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = false,
            decorFitsSystemWindows = false,
        )
    ) {
        val infiniteTransition = rememberInfiniteTransition(label = "drive_alert_pulse")
        val pulseAlpha by infiniteTransition.animateFloat(
            initialValue = 0.35f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(900, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "pulseAlpha"
        )
        val beaconScale by infiniteTransition.animateFloat(
            initialValue = 0.94f,
            targetValue = 1.12f,
            animationSpec = infiniteRepeatable(
                animation = tween(1100, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "beaconScale"
        )

        val backdrop = Color(0xFF080B12)
        val surfaceCard = Color(0xFF101726)
        val cobalt = Color(0xFF4F8BFF)
        val iceCyan = Color(0xFF38BDF8)

        Surface(
            modifier = Modifier.fillMaxSize(),
            color = backdrop,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color(0xFF0E1B33),
                                backdrop,
                                Color(0xFF0A0F1A),
                            )
                        )
                    )
                    .systemBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 20.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Top Status Pill (matching IncomingJobFullScreenAlert)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(20.dp))
                                .background(iceCyan.copy(alpha = 0.14f))
                                .border(1.dp, iceCyan.copy(alpha = pulseAlpha), RoundedCornerShape(20.dp))
                                .padding(horizontal = 16.dp, vertical = 8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(iceCyan)
                                )
                                Text(
                                    text = "VEHICLE MOTION DETECTED",
                                    color = iceCyan,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.sp,
                                    fontFamily = RaahiDisplayFont
                                )
                            }
                        }
                    }

                    // Center Telemetry Hero
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(28.dp))
                            .background(surfaceCard)
                            .border(1.dp, Color(0xFF1F2D47), RoundedCornerShape(28.dp))
                            .padding(horizontal = 24.dp, vertical = 28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier.size(116.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(112.dp)
                                    .scale(beaconScale)
                                    .clip(CircleShape)
                                    .background(cobalt.copy(alpha = 0.14f))
                                    .border(1.5.dp, iceCyan.copy(alpha = pulseAlpha * 0.65f), CircleShape)
                            )
                            Box(
                                modifier = Modifier
                                    .size(76.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.linearGradient(listOf(cobalt, iceCyan))
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.DirectionsCar,
                                    contentDescription = null,
                                    tint = Color(0xFF04111E),
                                    modifier = Modifier.size(38.dp)
                                )
                            }
                        }

                        Spacer(Modifier.height(22.dp))

                        Text(
                            text = "Are you driving right now?",
                            color = Color(0xFFF4F7FC),
                            fontSize = 24.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = RaahiDisplayFont,
                            textAlign = TextAlign.Center
                        )

                        Spacer(Modifier.height(10.dp))

                        Text(
                            text = "Raahi detected continuous speed above 10 km/h. Start live KM counting and automatic odometer sync for this drive.",
                            color = Color(0xFFA0AEC6),
                            fontSize = 14.sp,
                            lineHeight = 20.sp,
                            textAlign = TextAlign.Center
                        )

                        Spacer(Modifier.height(22.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            DrivePopupFeaturePill(
                                icon = Icons.Outlined.Route,
                                label = "Live KM",
                                accent = iceCyan,
                                modifier = Modifier.weight(1f)
                            )
                            DrivePopupFeaturePill(
                                icon = Icons.Filled.Speed,
                                label = "Odo Sync",
                                accent = cobalt,
                                modifier = Modifier.weight(1f)
                            )
                            DrivePopupFeaturePill(
                                icon = Icons.Outlined.AutoMode,
                                label = "Auto-Stop",
                                accent = RaahiAmber,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    // Bottom Action Buttons (Clear, thumb-friendly like incoming ride)
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Button(
                            onClick = onConfirmDriving,
                            colors = ButtonDefaults.buttonColors(containerColor = cobalt),
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp)
                        ) {
                            Text(
                                text = "Yes, Start Counting KMs",
                                color = Color(0xFF04111E),
                                fontSize = 16.sp,
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = RaahiDisplayFont
                            )
                        }

                        OutlinedButton(
                            onClick = onDeclineDriving,
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(1.dp, Color(0xFF28354D)),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = Color(0xFF111827),
                                contentColor = Color(0xFFCBD5E1)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                        ) {
                            Text(
                                text = "No, Not Driving",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DrivePopupFeaturePill(
    icon: ImageVector,
    label: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFF0B111E))
            .border(1.dp, Color(0xFF1E293B), RoundedCornerShape(16.dp))
            .padding(vertical = 12.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = label,
            color = Color(0xFFE2E8F0),
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

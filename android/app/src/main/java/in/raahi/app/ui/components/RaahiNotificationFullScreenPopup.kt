package `in`.raahi.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import `in`.raahi.app.data.NotificationPopupCategory
import `in`.raahi.app.data.RaahiNotificationPopupData
import `in`.raahi.app.ui.theme.*
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * Clean, subtle, executive full-size popup shown immediately when a notification arrives.
 * Zero pulsing/sci-fi animations; balanced hierarchy and crisp readability.
 */
@Composable
fun RaahiNotificationFullScreenPopup(
    popup: RaahiNotificationPopupData,
    onPrimaryAction: () -> Unit,
    onDismiss: () -> Unit,
) {
    val (categoryLabel, categoryIcon, accentColor) = when (popup.category) {
        NotificationPopupCategory.INTERCITY_TRIP -> Triple("Intercity Trip", Icons.Outlined.DirectionsCar, RaahiOrange)
        NotificationPopupCategory.JOB_UPDATE -> Triple("Roadside Update", Icons.Outlined.Build, RaahiPrimary)
        NotificationPopupCategory.SOS_ALERT -> Triple("Emergency SOS", Icons.Outlined.Warning, RaahiRed)
        NotificationPopupCategory.GENERAL -> Triple("Raahi Alert", Icons.Outlined.Notifications, RaahiOrange)
    }

    val timeLabel = try {
        DateTimeFormatter.ofPattern("h:mm a")
            .withZone(ZoneId.systemDefault())
            .format(Instant.ofEpochMilli(popup.receivedAtMs))
    } catch (_: Exception) {
        "Just now"
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = false,
            decorFitsSystemWindows = false,
        )
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = RaahiBg.copy(alpha = 0.96f)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .systemBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 20.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Top Header Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = accentColor.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.30f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = categoryIcon,
                                contentDescription = null,
                                tint = accentColor,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = categoryLabel,
                                color = accentColor,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(RaahiGlass)
                            .border(1.dp, RaahiBorderSoft, CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Dismiss",
                            tint = RaahiTextDim,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                // Center Content Card
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    color = RaahiGlass,
                    border = BorderStroke(1.dp, RaahiBorderSoft),
                    shadowElevation = 6.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .background(accentColor.copy(alpha = 0.12f))
                                .border(1.dp, accentColor.copy(alpha = 0.28f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = categoryIcon,
                                contentDescription = null,
                                tint = accentColor,
                                modifier = Modifier.size(30.dp)
                            )
                        }

                        Spacer(Modifier.height(18.dp))

                        Text(
                            text = timeLabel,
                            color = RaahiTextFaint,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )

                        Spacer(Modifier.height(8.dp))

                        Text(
                            text = popup.title,
                            color = RaahiText,
                            fontSize = 22.sp,
                            lineHeight = 28.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = RaahiDisplayFont,
                            textAlign = TextAlign.Center
                        )

                        Spacer(Modifier.height(12.dp))

                        Text(
                            text = popup.body,
                            color = RaahiTextDim,
                            fontSize = 14.5.sp,
                            lineHeight = 21.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                // Bottom Action Buttons
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (!popup.route.isNullOrBlank()) {
                        Button(
                            onClick = onPrimaryAction,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = RaahiPrimary)
                        ) {
                            Text(
                                text = popup.actionLabel,
                                color = Color.White,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, RaahiBorder),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = RaahiGlass,
                            contentColor = RaahiText
                        )
                    ) {
                        Text(
                            text = if (popup.route.isNullOrBlank()) "Okay, Got It" else "Dismiss",
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

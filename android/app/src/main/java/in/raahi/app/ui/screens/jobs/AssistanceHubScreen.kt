package `in`.raahi.app.ui.screens.jobs

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.DonutLarge
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.LocalGasStation
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import `in`.raahi.app.ui.components.FuturisticHudBackdrop
import `in`.raahi.app.ui.components.RaahiBottomNavBar
import `in`.raahi.app.ui.components.RaahiTab
import `in`.raahi.app.ui.theme.RaahiBg
import `in`.raahi.app.ui.theme.RaahiBorder
import `in`.raahi.app.ui.theme.RaahiDisplayFont
import `in`.raahi.app.ui.theme.RaahiElectricLime
import `in`.raahi.app.ui.theme.RaahiGlass
import `in`.raahi.app.ui.theme.RaahiGlassStrong
import `in`.raahi.app.ui.theme.RaahiPrimary
import `in`.raahi.app.ui.theme.RaahiGlassBorderBrush
import `in`.raahi.app.ui.theme.RaahiGreen
import `in`.raahi.app.ui.theme.RaahiHudCyan
import `in`.raahi.app.ui.theme.RaahiHudViolet
import `in`.raahi.app.ui.theme.RaahiIsDark
import `in`.raahi.app.ui.theme.RaahiLimeDark
import `in`.raahi.app.ui.theme.RaahiLimeInk
import `in`.raahi.app.ui.theme.RaahiPlasmaCoral
import `in`.raahi.app.ui.theme.RaahiSosDanger
import `in`.raahi.app.ui.theme.RaahiSuccessBg
import `in`.raahi.app.ui.theme.RaahiText
import `in`.raahi.app.ui.theme.RaahiTextDim
import `in`.raahi.app.ui.theme.RaahiTextFaint

private data class BentoAssistPod(
    val id: String,
    val title: String,
    val eta: String,
    val hint: String,
    val icon: ImageVector,
    val accent: Color,
)

/**
 * Split-Deck Tactical Roadside Dispatch Hub.
 */
@Composable
fun AssistanceHubScreen(
    onBack: () -> Unit = {},
    onRequestHelp: () -> Unit,
    onRequestHelpCategory: (String) -> Unit = { onRequestHelp() },
    onNearbyMechanics: () -> Unit,
    onMyJobs: () -> Unit,
    onOpenJob: (String) -> Unit = { onMyJobs() },
    onSos: () -> Unit,
    onAiMechanic: () -> Unit,
    onCarHealth: () -> Unit = {},
    onFuelRates: () -> Unit = {},
    onMyGarage: () -> Unit = {},
    onExploreIntercity: () -> Unit = {},
    onPostIntercityTrip: () -> Unit = {},
    onAgencyHub: () -> Unit = {},
    onNavigateTab: (RaahiTab) -> Unit,
    jobsViewModel: MyJobsViewModel = hiltViewModel(),
) {
    val jobsState by jobsViewModel.state.collectAsState()
    val scrollState = rememberScrollState()
    val isDark = RaahiIsDark
    val primaryAccent = if (isDark) RaahiPrimary else Color(0xFF2563EB)
    val cyanAccent = if (isDark) RaahiHudCyan else Color(0xFF0284C7)

    val compactPods = listOf(
        BentoAssistPod("puncture", "Flat Tyre", "~12 min", "Stepney swap / repair", Icons.Outlined.DonutLarge, primaryAccent),
        BentoAssistPod("battery", "Jumpstart", "~15 min", "Dead battery boost", Icons.Outlined.BatteryChargingFull, RaahiPlasmaCoral),
        BentoAssistPod("fuel", "Fuel Drop", "~18 min", "Petrol / diesel 5L", Icons.Outlined.LocalGasStation, cyanAccent),
        BentoAssistPod("other", "Other Fault", "~20 min", "Lockout / key / custom", Icons.Outlined.Settings, RaahiHudViolet),
    )

    Box(modifier = Modifier.fillMaxSize().background(RaahiBg)) {
        FuturisticHudBackdrop()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(scrollState)
                .padding(horizontal = 16.dp, vertical = 10.dp),
        ) {
            // Minimalist Top Command Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back", tint = RaahiText)
                    }
                    Column {
                        Text(
                            text = "ROADSIDE HELP",
                            color = primaryAccent,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp,
                        )
                        Text(
                            text = "Assistance Hub",
                            color = RaahiText,
                            fontSize = 21.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = RaahiDisplayFont,
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        modifier = Modifier.clickable(onClick = onNearbyMechanics),
                        shape = RoundedCornerShape(12.dp),
                        color = RaahiGlass,
                        border = BorderStroke(1.dp, RaahiBorder),
                    ) {
                        Box(Modifier.padding(9.dp), contentAlignment = Alignment.Center) {
                            Icon(Icons.Outlined.Map, contentDescription = "Radar map", tint = cyanAccent, modifier = Modifier.size(18.dp))
                        }
                    }
                    Surface(
                        modifier = Modifier.clickable(onClick = onMyJobs),
                        shape = RoundedCornerShape(12.dp),
                        color = RaahiGlass,
                        border = BorderStroke(1.dp, RaahiBorder),
                    ) {
                        Box(Modifier.padding(9.dp), contentAlignment = Alignment.Center) {
                            Icon(Icons.Outlined.History, contentDescription = "Job history", tint = RaahiText, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            // Full-Width Clean Cobalt-Cyan Hero Card (Uncluttered, easy to read)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(12.dp, RoundedCornerShape(22.dp), spotColor = Color(0xFF2563EB).copy(alpha = 0.35f))
                    .clickable(onClick = onRequestHelp),
                shape = RoundedCornerShape(22.dp),
                color = Color.Transparent,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.linearGradient(listOf(Color(0xFF2563EB), Color(0xFF0EA5E9))))
                        .padding(18.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color(0x26FFFFFF),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Box(Modifier.size(7.dp).clip(CircleShape).background(Color.White))
                                    Text(
                                        text = "24/7 LIVE · ~15 MIN",
                                        color = Color.White,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color.White,
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    Text("Start Request", color = Color(0xFF0F172A), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = Color(0xFF0F172A), modifier = Modifier.size(14.dp))
                                }
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = "Need Immediate Help?",
                                color = Color.White,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = RaahiDisplayFont,
                            )
                            Text(
                                text = "We match you with the nearest verified roadside mechanic.",
                                color = Color(0xE6FFFFFF),
                                fontSize = 13.sp,
                                lineHeight = 18.sp,
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            // Balanced 2-Column Row: AI Scan + SOS
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clickable(onClick = onAiMechanic),
                    shape = RoundedCornerShape(18.dp),
                    color = RaahiGlass,
                    border = BorderStroke(1.dp, RaahiBorder),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)).background(RaahiHudViolet.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = RaahiHudViolet, modifier = Modifier.size(19.dp))
                        }
                        Column {
                            Text("AI Scan", color = RaahiHudViolet, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                            Text("Diagnose Fault", color = RaahiText, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clickable(onClick = onSos),
                    shape = RoundedCornerShape(18.dp),
                    color = if (isDark) Color(0xFF280C15) else Color(0xFFFFE4EA),
                    border = BorderStroke(1.dp, RaahiSosDanger.copy(alpha = 0.55f)),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)).background(RaahiSosDanger.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Outlined.Warning, contentDescription = null, tint = RaahiSosDanger, modifier = Modifier.size(19.dp))
                        }
                        Column {
                            Text("Emergency", color = RaahiSosDanger, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                            Text("Trigger SOS", color = if (isDark) Color.White else RaahiSosDanger, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            Spacer(Modifier.height(20.dp))

            // Select Issue Category
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Choose Issue Type", color = RaahiTextDim, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Text("Custom →", color = primaryAccent, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, modifier = Modifier.clickable(onClick = onRequestHelp))
            }

            Spacer(Modifier.height(10.dp))

            // Featured Asymmetric Row: Engine Breakdown (Wide) + Towing (Side)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    modifier = Modifier
                        .weight(1.25f)
                        .fillMaxHeight()
                        .clickable { onRequestHelpCategory("breakdown") },
                    shape = RoundedCornerShape(20.dp),
                    color = RaahiGlass,
                    border = BorderStroke(1.dp, if (isDark) cyanAccent.copy(alpha = 0.35f) else RaahiBorder),
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.SpaceBetween) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)).background(cyanAccent.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Outlined.DirectionsCar, contentDescription = null, tint = cyanAccent, modifier = Modifier.size(19.dp))
                            }
                            Text("20 MIN", color = cyanAccent, fontSize = 10.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.height(12.dp))
                        Text("Engine Breakdown", color = RaahiText, fontSize = 16.sp, fontWeight = FontWeight.Bold, fontFamily = RaahiDisplayFont)
                        Text("On-spot mechanical triage & starter repair", color = RaahiTextDim, fontSize = 11.5.sp, maxLines = 2)
                    }
                }

                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable { onRequestHelpCategory("towing") },
                    shape = RoundedCornerShape(20.dp),
                    color = RaahiGlass,
                    border = BorderStroke(1.dp, if (isDark) RaahiPlasmaCoral.copy(alpha = 0.35f) else RaahiBorder),
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.SpaceBetween) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)).background(RaahiPlasmaCoral.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Outlined.LocalShipping, contentDescription = null, tint = RaahiPlasmaCoral, modifier = Modifier.size(19.dp))
                            }
                            Text("FLATBED", color = RaahiPlasmaCoral, fontSize = 9.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.height(12.dp))
                        Text("Towing Recovery", color = RaahiText, fontSize = 15.5.sp, fontWeight = FontWeight.Bold, fontFamily = RaahiDisplayFont)
                        Text("Safe tow truck pickup", color = RaahiTextDim, fontSize = 11.5.sp, maxLines = 2)
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // 2x2 Bento Grid for Tyre, Battery, Fuel, Other
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                compactPods.chunked(2).forEach { pair ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        pair.forEach { pod ->
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { onRequestHelpCategory(pod.id) },
                                shape = RoundedCornerShape(18.dp),
                                color = RaahiGlass,
                                border = BorderStroke(1.dp, if (isDark) pod.accent.copy(alpha = 0.28f) else RaahiBorder),
                            ) {
                                Row(
                                    modifier = Modifier.padding(13.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Box(
                                        modifier = Modifier.size(38.dp).clip(RoundedCornerShape(11.dp)).background(pod.accent.copy(alpha = 0.16f)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(pod.icon, contentDescription = pod.title, tint = pod.accent, modifier = Modifier.size(20.dp))
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(pod.eta.uppercase(), color = pod.accent, fontSize = 9.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                                        Text(pod.title, color = RaahiText, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(pod.hint, color = RaahiTextDim, fontSize = 10.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(20.dp))

            // Recent / Active Assistance Card
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Recent Activity", color = RaahiTextDim, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Text("Live Radar →", color = cyanAccent, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, modifier = Modifier.clickable(onClick = onNearbyMechanics))
            }

            Spacer(Modifier.height(8.dp))

            val recentJob = (jobsState as? MyJobsUiState.Loaded)?.jobs?.firstOrNull()
            if (recentJob != null) {
                val pInfo = PROBLEM_TYPES.firstOrNull { it.id.equals(recentJob.problemType, ignoreCase = true) }
                val isCompleted = recentJob.status == "COMPLETED"
                val statusColor = if (isCompleted) cyanAccent else primaryAccent
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenJob(recentJob.id) },
                    shape = RoundedCornerShape(18.dp),
                    color = RaahiGlass,
                    border = BorderStroke(1.dp, RaahiBorder),
                ) {
                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier.size(42.dp).clip(RoundedCornerShape(12.dp)).background(statusColor.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Outlined.Build, contentDescription = null, tint = statusColor, modifier = Modifier.size(20.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(pInfo?.label ?: recentJob.problemType, color = RaahiText, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                            val amount = recentJob.finalAmount ?: recentJob.rewardAmount
                            Text("₹${amount.toInt()} · ${recentJob.status.lowercase().replace('_', ' ')}", color = RaahiTextDim, fontSize = 12.sp)
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(statusColor.copy(alpha = 0.16f))
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                        ) {
                            Text(
                                text = if (isCompleted) "Completed" else recentJob.status.replace('_', ' '),
                                color = statusColor,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            } else {
                Surface(
                    modifier = Modifier.fillMaxWidth().clickable(onClick = onMyJobs),
                    shape = RoundedCornerShape(18.dp),
                    color = RaahiGlass,
                    border = BorderStroke(1.dp, RaahiBorder),
                ) {
                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(cyanAccent.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Outlined.History, contentDescription = null, tint = cyanAccent, modifier = Modifier.size(20.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("View Assistance History", color = RaahiText, fontSize = 14.5.sp, fontWeight = FontWeight.Bold)
                            Text("Inspect past rescues, receipts & active alerts", color = RaahiTextDim, fontSize = 12.sp)
                        }
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = RaahiTextFaint, modifier = Modifier.size(16.dp))
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = RaahiGlassStrong,
                border = BorderStroke(1.dp, RaahiBorder),
            ) {
                Row(modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Shield, contentDescription = null, tint = cyanAccent, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(10.dp))
                    Text("Safety tip: Switch on hazard lights and pull off the active lane.", color = RaahiTextDim, fontSize = 12.sp)
                }
            }

            `in`.raahi.app.ui.components.RaahiBottomDockSpacer()
        }

        RaahiBottomNavBar(
            current = RaahiTab.HOME,
            onSelect = onNavigateTab,
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
}

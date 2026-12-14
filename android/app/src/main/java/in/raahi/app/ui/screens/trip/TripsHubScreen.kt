package `in`.raahi.app.ui.screens.trip

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.raahi.app.ui.components.FuturisticHudBackdrop
import `in`.raahi.app.ui.components.RaahiBottomNavBar
import `in`.raahi.app.ui.components.RaahiTab
import `in`.raahi.app.ui.theme.RaahiBg
import `in`.raahi.app.ui.theme.RaahiBorder
import `in`.raahi.app.ui.theme.RaahiDisplayFont
import `in`.raahi.app.ui.theme.RaahiElectricLime
import `in`.raahi.app.ui.theme.RaahiGlass
import `in`.raahi.app.ui.theme.RaahiGlassBorderBrush
import `in`.raahi.app.ui.theme.RaahiGreen
import `in`.raahi.app.ui.theme.RaahiHudCyan
import `in`.raahi.app.ui.theme.RaahiHudViolet
import `in`.raahi.app.ui.theme.RaahiIsDark
import `in`.raahi.app.ui.theme.RaahiLimeDark
import `in`.raahi.app.ui.theme.RaahiLimeInk
import `in`.raahi.app.ui.theme.RaahiPlasmaCoral
import `in`.raahi.app.ui.theme.RaahiPrimary
import `in`.raahi.app.ui.theme.RaahiSosDanger
import `in`.raahi.app.ui.theme.RaahiText
import `in`.raahi.app.ui.theme.RaahiTextDim
import `in`.raahi.app.ui.theme.RaahiTextFaint

/**
 * 2-Mode Split Mobility Hub: Commercial Intercity Marketplace + Highway Trip Planner.
 */
@Composable
fun TripsHubScreen(
    onBack: () -> Unit = {},
    onOpenIntercityMarketplace: () -> Unit,
    onSearchIntercityTrips: (String, String) -> Unit = { _, _ -> },
    onCreateIntercityTrip: () -> Unit = {},
    onAgentIntercityDashboard: () -> Unit = {},
    onDriverIntercityTrips: () -> Unit = {},
    onPlanTrip: () -> Unit = {},
    onTripHistory: () -> Unit = {},
    onNavigateTab: (RaahiTab) -> Unit,
    onSos: (() -> Unit)? = null,
) {
    val scrollState = rememberScrollState()
    val isDark = RaahiIsDark
    val primaryAccent = if (isDark) RaahiPrimary else Color(0xFF2563EB)
    val cyanAccent = if (isDark) RaahiHudCyan else Color(0xFF0284C7)
    var focusMode by remember { mutableIntStateOf(0) } // 0 = All, 1 = Marketplace, 2 = Highway

    Box(modifier = Modifier.fillMaxSize().background(RaahiBg)) {
        FuturisticHudBackdrop()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(scrollState)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Minimalist Command Header + SOS pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = "MOBILITY CORRIDOR",
                        color = cyanAccent,
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.2.sp,
                    )
                    Text(
                        text = "Trips & Highways",
                        color = RaahiText,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = RaahiDisplayFont,
                    )
                }

                if (onSos != null) {
                    Surface(
                        modifier = Modifier.clickable(onClick = onSos),
                        shape = RoundedCornerShape(14.dp),
                        color = if (isDark) Color(0xFF280912) else Color(0xFFFFE4EA),
                        border = BorderStroke(1.dp, RaahiSosDanger.copy(alpha = 0.6f)),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(Icons.Outlined.Warning, contentDescription = null, tint = RaahiSosDanger, modifier = Modifier.size(15.dp))
                            Text("SOS", color = if (isDark) Color.White else RaahiSosDanger, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }

            // Segmented Mode Filter Pills
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf("All Decks", "Intercity", "Highway").forEachIndexed { idx, label ->
                    val active = focusMode == idx
                    val activeBg = if (isDark) primaryAccent else Color(0xFF0F172A)
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { focusMode = idx },
                        shape = RoundedCornerShape(12.dp),
                        color = if (active) activeBg else RaahiGlass,
                        border = BorderStroke(1.dp, if (active) activeBg else RaahiBorder),
                    ) {
                        Box(Modifier.padding(vertical = 9.dp), contentAlignment = Alignment.Center) {
                            Text(
                                text = label,
                                color = if (active) Color.White else RaahiTextDim,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }

            if (focusMode != 2) {
                // INTERCITY MARKETPLACE HERO DECK
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(14.dp, RoundedCornerShape(24.dp), spotColor = cyanAccent.copy(alpha = 0.25f)),
                    shape = RoundedCornerShape(24.dp),
                    color = Color.Transparent,
                    border = BorderStroke(1.dp, if (isDark) RaahiGlassBorderBrush else SolidColor(RaahiBorder)),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                if (isDark) Brush.linearGradient(listOf(Color(0xFF131A2D), Color(0xFF0A0E19)))
                                else Brush.linearGradient(listOf(Color(0xFFFFFFFF), Color(0xFFF3F6FB)))
                            )
                    ) {
                        Canvas(modifier = Modifier.matchParentSize()) {
                            drawCircle(
                                cyanAccent.copy(alpha = if (isDark) 0.08f else 0.05f),
                                radius = 90.dp.toPx(),
                                center = Offset(size.width * 0.9f, size.height * 0.2f),
                            )
                        }
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(cyanAccent.copy(alpha = 0.16f))
                                        .padding(horizontal = 9.dp, vertical = 4.dp),
                                ) {
                                    Text(
                                        text = "COMMERCIAL MARKETPLACE",
                                        color = cyanAccent,
                                        fontSize = 9.5.sp,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.8.sp,
                                    )
                                }
                                Text(
                                    text = "LIVE ROUTES",
                                    color = cyanAccent,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "Intercity Ride Exchange",
                                    color = RaahiText,
                                    fontSize = 21.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = RaahiDisplayFont,
                                )
                                Text(
                                    text = "Post vehicle seat shares, book verified highway cars, or dispatch commercial fleet trips.",
                                    color = RaahiTextDim,
                                    fontSize = 12.5.sp,
                                    lineHeight = 18.sp,
                                )
                            }

                            RouteCorridorTrack(cyanAccent, primaryAccent)

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Button(
                                    onClick = onOpenIntercityMarketplace,
                                    modifier = Modifier
                                        .weight(1.35f)
                                        .height(48.dp),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = primaryAccent,
                                        contentColor = Color.White,
                                    ),
                                ) {
                                    Text("Explore Market", fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                                    Spacer(Modifier.width(6.dp))
                                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                                }
                                OutlinedButton(
                                    onClick = onCreateIntercityTrip,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp),
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, cyanAccent.copy(alpha = 0.55f)),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = cyanAccent),
                                ) {
                                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Post Trip", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                }
                            }

                            // 3-Column Role Access Row
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                TripsQuickChip("Search", Icons.Outlined.Search, cyanAccent, { onSearchIntercityTrips("", "") }, Modifier.weight(1f))
                                TripsQuickChip("Driver", Icons.Outlined.DirectionsCar, primaryAccent, onDriverIntercityTrips, Modifier.weight(1f))
                                TripsQuickChip("Agency", Icons.Outlined.VerifiedUser, RaahiHudViolet, onAgentIntercityDashboard, Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            if (focusMode != 1) {
                // PERSONAL HIGHWAY PLANNER SPLIT DECK
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Surface(
                        modifier = Modifier
                            .weight(1.4f)
                            .fillMaxHeight()
                            .clickable(onClick = onPlanTrip),
                        shape = RoundedCornerShape(22.dp),
                        color = RaahiGlass,
                        border = BorderStroke(1.dp, RaahiBorder),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(11.dp))
                                    .background(primaryAccent.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Outlined.Map, contentDescription = null, tint = primaryAccent, modifier = Modifier.size(20.dp))
                            }
                            Spacer(Modifier.height(12.dp))
                            Column {
                                Text("PERSONAL NAV", color = primaryAccent, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.height(2.dp))
                                Text("Highway Planner", color = RaahiText, fontSize = 17.sp, fontWeight = FontWeight.Bold, fontFamily = RaahiDisplayFont)
                                Spacer(Modifier.height(4.dp))
                                Text("Tolls, fuel estimation & car health check", color = RaahiTextDim, fontSize = 11.5.sp)
                            }
                            Spacer(Modifier.height(12.dp))
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("Plan Route", color = primaryAccent, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = primaryAccent, modifier = Modifier.size(14.dp))
                            }
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clickable(onClick = onTripHistory),
                        shape = RoundedCornerShape(22.dp),
                        color = RaahiGlass,
                        border = BorderStroke(1.dp, if (isDark) RaahiPlasmaCoral.copy(alpha = 0.3f) else RaahiBorder),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(11.dp))
                                    .background(RaahiPlasmaCoral.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Outlined.History, contentDescription = null, tint = RaahiPlasmaCoral, modifier = Modifier.size(20.dp))
                            }
                            Spacer(Modifier.height(12.dp))
                            Column {
                                Text("ARCHIVE", color = RaahiPlasmaCoral, fontSize = 9.5.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.height(2.dp))
                                Text("Trip Logs", color = RaahiText, fontSize = 16.sp, fontWeight = FontWeight.Bold, fontFamily = RaahiDisplayFont)
                                Spacer(Modifier.height(4.dp))
                                Text("Past routes & receipts", color = RaahiTextDim, fontSize = 11.5.sp)
                            }
                            Spacer(Modifier.height(12.dp))
                            Text("Open →", color = RaahiTextDim, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Verification Footer Strip
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = RaahiGlass,
                border = BorderStroke(1.dp, RaahiBorder),
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = cyanAccent, modifier = Modifier.size(18.dp))
                    Text(
                        text = "Every listed intercity driver & vehicle is ID-verified for highway safety.",
                        color = RaahiTextDim,
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                    )
                }
            }

            `in`.raahi.app.ui.components.RaahiBottomDockSpacer()
        }

        RaahiBottomNavBar(
            current = RaahiTab.TRIPS,
            onSelect = onNavigateTab,
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
}

@Composable
private fun RouteCorridorTrack(cyanAccent: Color, limeAccent: Color) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = RaahiGlass,
        border = BorderStroke(1.dp, RaahiBorder),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(Modifier.size(8.dp).clip(CircleShape).background(limeAccent))
                Text("ORIGIN", color = RaahiText, fontSize = 10.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Box(Modifier.width(26.dp).height(1.5.dp).background(limeAccent.copy(alpha = 0.5f)))
                Icon(Icons.Outlined.DirectionsCar, contentDescription = null, tint = cyanAccent, modifier = Modifier.size(15.dp))
                Box(Modifier.width(26.dp).height(1.5.dp).background(cyanAccent.copy(alpha = 0.5f)))
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(Modifier.size(8.dp).clip(CircleShape).background(cyanAccent))
                Text("HUB", color = RaahiText, fontSize = 10.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun TripsQuickChip(
    label: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .height(40.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = RaahiGlass,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.28f)),
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(5.dp))
            Text(label, color = RaahiText, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        }
    }
}

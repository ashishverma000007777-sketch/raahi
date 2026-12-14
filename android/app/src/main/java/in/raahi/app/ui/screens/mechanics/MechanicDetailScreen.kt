package `in`.raahi.app.ui.screens.mechanics

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.Directions
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import `in`.raahi.app.network.MechanicDto
import `in`.raahi.app.ui.theme.RaahiAmber
import `in`.raahi.app.ui.theme.RaahiBg
import `in`.raahi.app.ui.theme.RaahiBg2
import `in`.raahi.app.ui.theme.RaahiBodyFont
import `in`.raahi.app.ui.theme.RaahiBorder
import `in`.raahi.app.ui.theme.RaahiBorderSoft
import `in`.raahi.app.ui.theme.RaahiBrandGradient
import `in`.raahi.app.ui.theme.RaahiDisplayFont
import `in`.raahi.app.ui.theme.RaahiGlass
import `in`.raahi.app.ui.theme.RaahiGlassBorderBrush
import `in`.raahi.app.ui.theme.RaahiGreen
import `in`.raahi.app.ui.theme.RaahiHudCyan
import `in`.raahi.app.ui.theme.RaahiIsDark
import `in`.raahi.app.ui.theme.RaahiNavyCard
import `in`.raahi.app.ui.theme.RaahiNavyMedium
import `in`.raahi.app.ui.theme.RaahiOrange
import `in`.raahi.app.ui.theme.RaahiSoftBlueBg
import `in`.raahi.app.ui.theme.RaahiText
import `in`.raahi.app.ui.theme.RaahiTextDim

/**
 * Helper Profile Detail Screen matching Page 25 of RAAHI.pdf.
 */
@Composable
fun MechanicDetailScreen(
    onBack: () -> Unit,
    onRequestHelp: () -> Unit,
    viewModel: MechanicDetailViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsState()

    Surface(modifier = Modifier.fillMaxSize(), color = RaahiBg) {
        when (val s = state) {
            is MechanicDetailUiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = RaahiOrange)
            }
            is MechanicDetailUiState.Error -> Column(Modifier.fillMaxSize().statusBarsPadding()) {
                IconButton(onClick = onBack, modifier = Modifier.padding(8.dp)) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back", tint = RaahiText)
                }
                Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(s.message, color = RaahiTextDim)
                        Spacer(Modifier.height(12.dp))
                        Button(
                            onClick = viewModel::load,
                            colors = ButtonDefaults.buttonColors(containerColor = RaahiOrange),
                        ) { Text("Retry") }
                    }
                }
            }
            is MechanicDetailUiState.Loaded -> DetailBody(
                m = s.mechanic,
                onBack = onBack,
                onRequestHelp = onRequestHelp,
            )
        }
    }
}

@Composable
private fun DetailBody(
    m: MechanicDto,
    onBack: () -> Unit,
    onRequestHelp: () -> Unit,
) {
    val context = LocalContext.current
    val displayName = m.shopName?.takeIf { it.isNotBlank() } ?: m.name?.takeIf { it.isNotBlank() } ?: "Raahi Helper"
    val firstName = displayName.trim().split("\\s+".toRegex()).firstOrNull() ?: "Helper"
    val initials = displayName.trim()
        .split("\\s+".toRegex())
        .filter { it.isNotBlank() }
        .take(2)
        .joinToString("") { it.first().uppercaseChar().toString() }
        .ifBlank { "RH" }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
        ) {
            // Top Navy Banner + Clean Stats Card (no overlapping offset)
            Column(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.verticalGradient(listOf(Color(0xFF0A142B), Color(0xFF060B18))))
                        .statusBarsPadding()
                        .padding(bottom = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(onClick = onBack) {
                            Icon(
                                Icons.AutoMirrored.Outlined.ArrowBack,
                                contentDescription = "Back",
                                tint = Color.White,
                            )
                        }
                        IconButton(
                            onClick = {
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(
                                        Intent.EXTRA_TEXT,
                                        "Raahi verified helper: $displayName (${m.specializations ?: "Roadside Assistance"})",
                                    )
                                }
                                runCatching { context.startActivity(Intent.createChooser(sendIntent, "Share helper")) }
                            }
                        ) {
                            Icon(
                                Icons.Outlined.Share,
                                contentDescription = "Share",
                                tint = Color.White,
                            )
                        }
                    }

                    // Avatar + Verified Green Check Badge
                    Box(modifier = Modifier.size(86.dp)) {
                        Box(
                            modifier = Modifier
                                .size(82.dp)
                                .align(Alignment.Center)
                                .clip(CircleShape)
                                .background(Color(0xFF102042))
                                .border(2.dp, Brush.linearGradient(listOf(RaahiHudCyan, RaahiOrange)), CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = initials,
                                color = Color.White,
                                fontSize = 26.sp,
                                fontWeight = FontWeight.SemiBold,
                                fontFamily = RaahiDisplayFont,
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .align(Alignment.BottomEnd)
                                .clip(CircleShape)
                                .background(RaahiGreen)
                                .border(2.dp, RaahiNavyCard, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = "Verified",
                                tint = Color.White,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    Text(
                        text = displayName,
                        color = Color.White,
                        fontSize = 21.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = RaahiDisplayFont,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "${m.specializations?.takeIf { it.isNotBlank() } ?: "Roadside specialist"} · Verified",
                        color = Color(0xFF93A3BA),
                        fontSize = 13.5.sp,
                    )
                }

                // Clean 3-column stats card below hero
                Spacer(Modifier.height(14.dp))
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp),
                    shape = RoundedCornerShape(20.dp),
                    color = RaahiGlass,
                    border = BorderStroke(1.dp, if (RaahiIsDark) RaahiGlassBorderBrush else SolidColor(RaahiBorderSoft)),
                    shadowElevation = 6.dp,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "%.1f".format(m.ratingAvg),
                                    color = RaahiText,
                                    fontSize = 19.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = RaahiDisplayFont,
                                )
                                Spacer(Modifier.width(4.dp))
                                Icon(
                                    Icons.Filled.Star,
                                    contentDescription = null,
                                    tint = RaahiAmber,
                                    modifier = Modifier.size(17.dp),
                                )
                            }
                            Spacer(Modifier.height(2.dp))
                            Text("Rating", color = RaahiTextDim, fontSize = 12.sp)
                        }

                        Box(Modifier.width(1.dp).height(34.dp).background(RaahiBorderSoft))

                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                text = if (m.distanceKm >= 0) "${"%.1f".format(m.distanceKm)} km" else "Nearby",
                                color = RaahiText,
                                fontSize = 19.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = RaahiDisplayFont,
                            )
                            Spacer(Modifier.height(2.dp))
                            Text("Distance", color = RaahiTextDim, fontSize = 12.sp)
                        }

                        Box(Modifier.width(1.dp).height(34.dp).background(RaahiBorderSoft))

                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                text = if (m.isAvailable) "Online" else "Busy",
                                color = if (m.isAvailable) RaahiGreen else RaahiTextDim,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = RaahiDisplayFont,
                            )
                            Spacer(Modifier.height(2.dp))
                            Text("Availability", color = RaahiTextDim, fontSize = 12.sp)
                        }
                    }
                }
            }

            Spacer(Modifier.height(18.dp))

            // Details rows
            Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                HelperInfoRow(
                    icon = Icons.Outlined.DirectionsCar,
                    label = "Workshop / Name",
                    value = m.name?.takeIf { it.isNotBlank() } ?: displayName,
                )
                HorizontalDivider(color = RaahiBorderSoft, modifier = Modifier.padding(vertical = 14.dp))
                HelperInfoRow(
                    icon = Icons.Outlined.Build,
                    label = "Specializations",
                    value = m.specializations?.takeIf { it.isNotBlank() } ?: "Tyre, battery, mechanical & towing",
                )
                HorizontalDivider(color = RaahiBorderSoft, modifier = Modifier.padding(vertical = 14.dp))
                HelperInfoRow(
                    icon = Icons.Outlined.LocationOn,
                    label = "Service distance",
                    value = if (m.distanceKm >= 0) "${"%.1f".format(m.distanceKm)} km from your location" else "Within local service zone",
                )

                Spacer(Modifier.height(20.dp))

                // Call & Directions quick row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (!m.phone.isNullOrBlank()) {
                        OutlinedButton(
                            onClick = {
                                runCatching { context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${m.phone}"))) }
                            },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, RaahiBorder),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = RaahiGreen),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp),
                        ) {
                            Icon(Icons.Outlined.Call, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Call", fontWeight = FontWeight.SemiBold)
                        }
                    }
                    if (m.lat != null && m.lng != null) {
                        OutlinedButton(
                            onClick = {
                                val uri = Uri.parse("geo:${m.lat},${m.lng}?q=${m.lat},${m.lng}(${Uri.encode(displayName)})")
                                runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, uri)) }
                            },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, RaahiBorder),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = RaahiText),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp),
                        ) {
                            Icon(Icons.Outlined.Directions, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Directions", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
                Spacer(Modifier.height(20.dp))
            }
        }

        // Bottom Sticky CTA Bar
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = RaahiBg2,
            shadowElevation = 8.dp,
            border = BorderStroke(1.dp, RaahiBorderSoft),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column {
                    Text("Estimated", color = RaahiTextDim, fontSize = 12.5.sp)
                    Text(
                        text = "₹250–₹400",
                        color = RaahiText,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = RaahiDisplayFont,
                    )
                }

                Button(
                    onClick = onRequestHelp,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = RaahiOrange,
                        contentColor = Color.White,
                    ),
                    contentPadding = PaddingValues(horizontal = 24.dp, vertical = 14.dp),
                    modifier = Modifier.height(50.dp),
                ) {
                    Text(
                        text = "Request $firstName",
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = RaahiBodyFont,
                    )
                }
            }
        }
    }
}

@Composable
private fun HelperInfoRow(
    icon: ImageVector,
    label: String,
    value: String,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(if (RaahiIsDark) Color(0xFF1B2B48) else RaahiSoftBlueBg),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (RaahiIsDark) Color.White else RaahiNavyMedium,
                modifier = Modifier.size(20.dp),
            )
        }
        Spacer(Modifier.width(14.dp))
        Column {
            Text(label, color = RaahiTextDim, fontSize = 12.5.sp)
            Spacer(Modifier.height(2.dp))
            Text(value, color = RaahiText, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

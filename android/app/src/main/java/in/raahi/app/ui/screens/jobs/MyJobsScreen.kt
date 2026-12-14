package `in`.raahi.app.ui.screens.jobs

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.DonutLarge
import androidx.compose.material.icons.outlined.LocalGasStation
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import `in`.raahi.app.network.JobDto
import `in`.raahi.app.ui.components.FuturisticHudBackdrop
import `in`.raahi.app.ui.components.OfflineStatusBanner
import `in`.raahi.app.ui.theme.RaahiAmber
import `in`.raahi.app.ui.theme.RaahiBg
import `in`.raahi.app.ui.theme.RaahiBg2
import `in`.raahi.app.ui.theme.RaahiBodyFont
import `in`.raahi.app.ui.theme.RaahiBorder
import `in`.raahi.app.ui.theme.RaahiBorderSoft
import `in`.raahi.app.ui.theme.RaahiDisplayFont
import `in`.raahi.app.ui.theme.RaahiGlass
import `in`.raahi.app.ui.theme.RaahiGreen
import `in`.raahi.app.ui.theme.RaahiHudCyan
import `in`.raahi.app.ui.theme.RaahiIsDark
import `in`.raahi.app.ui.theme.RaahiNavy
import `in`.raahi.app.ui.theme.RaahiNavyMedium
import `in`.raahi.app.ui.theme.RaahiOrange
import `in`.raahi.app.ui.theme.RaahiRed
import `in`.raahi.app.ui.theme.RaahiShapeMedium
import `in`.raahi.app.ui.theme.RaahiShapePill
import `in`.raahi.app.ui.theme.RaahiSoftBlueBg
import `in`.raahi.app.ui.theme.RaahiSuccessBg
import `in`.raahi.app.ui.theme.RaahiText
import `in`.raahi.app.ui.theme.RaahiTextDim
import `in`.raahi.app.ui.theme.RaahiTextFaint
import java.text.SimpleDateFormat
import java.util.Locale

/**
 * Assistance History screen matching Page 35 of RAAHI.pdf.
 */
@Composable
fun MyJobsScreen(
    onBack: () -> Unit,
    onOpenJob: (jobId: String) -> Unit,
    viewModel: MyJobsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsState()
    var filter by remember { mutableStateOf("All") }
    var showSearch by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }

    Box(modifier = Modifier.fillMaxSize().background(RaahiBg)) {
        FuturisticHudBackdrop()
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            // Top bar: Back + "Assistance history" + Search toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "Back",
                            tint = RaahiText,
                        )
                    }
                    Text(
                        text = "Assistance history",
                        color = RaahiText,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = RaahiDisplayFont,
                    )
                }

                IconButton(onClick = {
                    showSearch = !showSearch
                    if (!showSearch) searchQuery = ""
                }) {
                    Icon(
                        imageVector = if (showSearch) Icons.Outlined.Close else Icons.Outlined.Search,
                        contentDescription = "Search history",
                        tint = RaahiText,
                    )
                }
            }

            AnimatedVisibility(visible = showSearch) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search by problem, note or helper...", color = RaahiTextFaint) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = RaahiOrange,
                        unfocusedBorderColor = RaahiBorder,
                        focusedTextColor = RaahiText,
                        unfocusedTextColor = RaahiText,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 6.dp),
                )
            }

            // Filter Pills: All, Completed, Cancelled
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf("All", "Completed", "Cancelled").forEach { tab ->
                    val active = filter == tab
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (active) Color(0x2600E5FF) else RaahiGlass,
                        border = BorderStroke(1.dp, if (active) RaahiHudCyan else RaahiBorder),
                        modifier = Modifier
                            .height(38.dp)
                            .clickable { filter = tab },
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 18.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = tab,
                                color = if (active) RaahiHudCyan else RaahiTextDim,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }

            when (val s = state) {
                is MyJobsUiState.Loading -> MyJobsSkeleton()
                is MyJobsUiState.Error -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(RaahiBg, RoundedCornerShape(20.dp))
                                .border(1.dp, RaahiBorderSoft, RoundedCornerShape(20.dp))
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .background(RaahiRed.copy(alpha = 0.12f), CircleShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Filled.WarningAmber, contentDescription = null, tint = RaahiRed, modifier = Modifier.size(24.dp))
                            }
                            Spacer(Modifier.height(12.dp))
                            Text("Connection Problem", color = RaahiText, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(6.dp))
                            Text(s.message, color = RaahiTextDim, fontSize = 13.sp, textAlign = TextAlign.Center)
                            Spacer(Modifier.height(16.dp))
                            Button(
                                onClick = viewModel::refresh,
                                colors = ButtonDefaults.buttonColors(containerColor = RaahiOrange),
                                shape = RaahiShapeMedium,
                            ) {
                                Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Retry", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
                is MyJobsUiState.Loaded -> {
                    if (s.errorMessage != null) {
                        OfflineStatusBanner(
                            message = s.errorMessage,
                            onRetry = viewModel::refresh,
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 6.dp),
                        )
                    }

                    val filtered = remember(s.jobs, filter, searchQuery) {
                        s.jobs.filter { job ->
                            val matchesFilter = when (filter) {
                                "Completed" -> job.status == "COMPLETED"
                                "Cancelled" -> job.status == "CANCELLED" || job.status == "EXPIRED"
                                else -> true
                            }
                            val q = searchQuery.trim()
                            val matchesSearch = q.isEmpty() ||
                                job.problemType.contains(q, ignoreCase = true) ||
                                (job.problemDesc?.contains(q, ignoreCase = true) == true) ||
                                (job.helperName?.contains(q, ignoreCase = true) == true)
                            matchesFilter && matchesSearch
                        }
                    }

                    if (filtered.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(RaahiBg, RoundedCornerShape(20.dp))
                                    .border(1.dp, RaahiBorderSoft, RoundedCornerShape(20.dp))
                                    .padding(28.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(52.dp)
                                        .background(RaahiOrange.copy(alpha = 0.12f), CircleShape),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(Icons.Filled.Assignment, contentDescription = null, tint = RaahiOrange, modifier = Modifier.size(26.dp))
                                }
                                Spacer(Modifier.height(14.dp))
                                Text("No Assistance Requests", color = RaahiText, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    "Your roadside assistance requests and completed jobs will appear here.",
                                    color = RaahiTextDim,
                                    fontSize = 13.sp,
                                    textAlign = TextAlign.Center,
                                )
                                Spacer(Modifier.height(16.dp))
                                OutlinedButton(onClick = viewModel::refresh, shape = RaahiShapeMedium) {
                                    Icon(Icons.Filled.Refresh, contentDescription = null, tint = RaahiOrange, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Refresh", color = RaahiOrange, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    } else {
                        val grouped = remember(filtered) {
                            filtered.groupBy { formatMonthHeader(it.createdAt) }
                        }
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                        ) {
                            grouped.forEach { (monthLabel, jobsInMonth) ->
                                item(key = "header_$monthLabel") {
                                    Text(
                                        text = monthLabel,
                                        color = RaahiTextDim,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        letterSpacing = 0.8.sp,
                                        modifier = Modifier.padding(top = 12.dp, bottom = 10.dp),
                                    )
                                }
                                items(jobsInMonth.size, key = { idx -> jobsInMonth[idx].id }) { idx ->
                                    val job = jobsInMonth[idx]
                                    HistoryJobRow(
                                        job = job,
                                        showDivider = idx < jobsInMonth.lastIndex,
                                        onClick = { onOpenJob(job.id) },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HistoryJobRow(
    job: JobDto,
    showDivider: Boolean,
    onClick: () -> Unit,
) {
    val isDark = RaahiIsDark
    val problem = PROBLEM_TYPES.firstOrNull { it.id.equals(job.problemType, ignoreCase = true) }
    val isCancelled = job.status == "CANCELLED" || job.status == "EXPIRED"
    val isCompleted = job.status == "COMPLETED"
    val amount = job.finalAmount ?: job.rewardAmount

    val statusText = when {
        isCompleted -> "Completed"
        job.status == "CANCELLED" -> "Cancelled"
        job.status == "EXPIRED" -> "Expired"
        else -> job.status.lowercase().replace('_', ' ').replaceFirstChar { it.uppercase() }
    }
    val statusTextColor = when {
        isCompleted -> RaahiGreen
        isCancelled -> RaahiRed
        else -> RaahiOrange
    }
    val statusBg = when {
        isCompleted -> if (isDark) Color(0xFF0F2638) else RaahiSuccessBg
        isCancelled -> if (isDark) Color(0xFF3A1A1D) else Color(0xFFFDECEC)
        else -> if (isDark) Color(0xFF3A2416) else Color(0xFFFFF4EB)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (isDark) Color(0xFF1B2B48) else RaahiSoftBlueBg),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = historyIconForProblem(job.problemType),
                    contentDescription = null,
                    tint = if (isDark) Color.White else RaahiNavyMedium,
                    modifier = Modifier.size(21.dp),
                )
            }

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = problem?.label ?: job.problemType,
                    color = RaahiText,
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = RaahiDisplayFont,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(3.dp))
                val datePart = formatShortDate(job.createdAt)
                val descPart = job.problemDesc?.takeIf { it.isNotBlank() }
                    ?: if (job.viewerRole == "HELPER") "As helper" else "Roadside request"
                Text(
                    text = listOfNotNull(datePart, descPart).joinToString(" · "),
                    color = RaahiTextDim,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Spacer(Modifier.width(10.dp))

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = if (isCancelled) "—" else "₹${"%,d".format(Locale("en", "IN"), amount.toInt())}",
                    color = RaahiText,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = RaahiDisplayFont,
                )
                Spacer(Modifier.height(4.dp))
                Box(
                    modifier = Modifier
                        .background(statusBg, RoundedCornerShape(8.dp))
                        .padding(horizontal = 10.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = statusText,
                        color = statusTextColor,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
        if (showDivider) {
            HorizontalDivider(
                color = RaahiBorderSoft,
                modifier = Modifier.padding(start = 58.dp),
            )
        }
    }
}

private fun historyIconForProblem(id: String): ImageVector = when (id.lowercase()) {
    "breakdown" -> Icons.Outlined.DirectionsCar
    "puncture" -> Icons.Outlined.DonutLarge
    "battery" -> Icons.Outlined.BatteryChargingFull
    "fuel" -> Icons.Outlined.LocalGasStation
    "towing" -> Icons.Outlined.LocalShipping
    else -> Icons.Outlined.Settings
}

private fun formatMonthHeader(iso: String?): String {
    if (iso.isNullOrBlank()) return "RECENT"
    val parsed = parseIsoDate(iso) ?: return "RECENT"
    return SimpleDateFormat("MMMM yyyy", Locale.ENGLISH).format(parsed).uppercase(Locale.ENGLISH)
}

private fun formatShortDate(iso: String?): String? {
    if (iso.isNullOrBlank()) return null
    val parsed = parseIsoDate(iso) ?: return null
    return SimpleDateFormat("d MMM", Locale.ENGLISH).format(parsed)
}

private fun parseIsoDate(iso: String): java.util.Date? {
    val formats = listOf(
        "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
        "yyyy-MM-dd'T'HH:mm:ss'Z'",
        "yyyy-MM-dd'T'HH:mm:ssXXX",
        "yyyy-MM-dd'T'HH:mm:ss",
    )
    for (fmt in formats) {
        runCatching {
            val sdf = SimpleDateFormat(fmt, Locale.US)
            return sdf.parse(iso)
        }
    }
    return null
}

@Composable
private fun MyJobsSkeleton() {
    val infiniteTransition = rememberInfiniteTransition(label = "jobs_skeleton")
    val alpha by infiniteTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(
            animation = tween(800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "skeleton_alpha",
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        repeat(4) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(RaahiBg, RoundedCornerShape(16.dp))
                    .border(1.dp, RaahiBorderSoft, RoundedCornerShape(16.dp))
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(RaahiBorderSoft.copy(alpha = alpha))
                )
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.55f)
                            .height(16.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(RaahiBorderSoft.copy(alpha = alpha))
                    )
                    Spacer(Modifier.height(6.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.35f)
                            .height(12.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(RaahiBorderSoft.copy(alpha = alpha))
                    )
                }
                Box(
                    modifier = Modifier
                        .size(width = 64.dp, height = 24.dp)
                        .clip(RaahiShapePill)
                        .background(RaahiBorderSoft.copy(alpha = alpha))
                )
            }
        }
    }
}

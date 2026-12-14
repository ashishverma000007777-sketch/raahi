package `in`.raahi.app.ui.screens.jobs

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import `in`.raahi.app.network.JobDto
import `in`.raahi.app.network.WsConnectionState
import `in`.raahi.app.ui.components.GlassCard
import `in`.raahi.app.ui.components.RaahiChip
import `in`.raahi.app.ui.components.RaahiOutlineButton
import `in`.raahi.app.ui.components.RaahiPrimaryButton
import `in`.raahi.app.ui.components.RaahiScreenHeader
import `in`.raahi.app.ui.components.RaahiTextField
import `in`.raahi.app.ui.screens.jobs.JobStatusUiState.Error
import `in`.raahi.app.ui.screens.jobs.JobStatusUiState.Loaded
import `in`.raahi.app.ui.screens.jobs.JobStatusUiState.Loading
import `in`.raahi.app.ui.theme.RaahiAmber
import `in`.raahi.app.ui.theme.RaahiBg
import `in`.raahi.app.ui.theme.RaahiBg2
import `in`.raahi.app.ui.theme.RaahiBodyFont
import `in`.raahi.app.ui.theme.RaahiBorder
import `in`.raahi.app.ui.theme.RaahiBorderSoft
import `in`.raahi.app.ui.theme.RaahiBrandGradient
import `in`.raahi.app.ui.theme.RaahiCyan
import `in`.raahi.app.ui.theme.RaahiDisplayFont
import `in`.raahi.app.ui.theme.RaahiGlassBorderBrush
import `in`.raahi.app.ui.theme.RaahiGreen
import `in`.raahi.app.ui.theme.RaahiHudCyan
import `in`.raahi.app.ui.theme.RaahiIsDark
import `in`.raahi.app.ui.theme.RaahiLightOrange
import `in`.raahi.app.ui.theme.RaahiLimeGradient
import `in`.raahi.app.ui.theme.RaahiLimeInk
import `in`.raahi.app.ui.theme.RaahiNavy
import `in`.raahi.app.ui.theme.RaahiNavyCard
import `in`.raahi.app.ui.theme.RaahiOrange
import `in`.raahi.app.ui.theme.RaahiPrimary
import `in`.raahi.app.ui.theme.RaahiRed
import `in`.raahi.app.ui.theme.RaahiSelectionBg
import `in`.raahi.app.ui.theme.RaahiShapeMedium
import `in`.raahi.app.ui.theme.RaahiShapeSmall
import `in`.raahi.app.ui.theme.RaahiSoftBlueBg
import `in`.raahi.app.ui.theme.RaahiSosDanger
import `in`.raahi.app.ui.theme.RaahiSuccessBg
import `in`.raahi.app.ui.theme.RaahiText
import `in`.raahi.app.ui.theme.RaahiTextDim
import `in`.raahi.app.ui.theme.RaahiTextFaint
import kotlinx.coroutines.delay

private val STEPS = listOf("PENDING", "MATCHED", "EN_ROUTE", "ARRIVED", "IN_PROGRESS", "WORK_DONE", "COMPLETED")
private val STEP_LABELS = mapOf(
    "PENDING" to "Requested",
    "MATCHED" to "Helper assigned",
    "EN_ROUTE" to "Helper on the way",
    "ARRIVED" to "Helper arrived",
    "IN_PROGRESS" to "Work in progress",
    "WORK_DONE" to "Work completed",
    "COMPLETED" to "Job complete",
)

@Composable
fun JobStatusScreen(
    onBack: () -> Unit,
    onDone: () -> Unit,
    viewModel: JobStatusViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsState()
    val wsState by viewModel.wsConnectionState.collectAsState(initial = WsConnectionState.CONNECTING)

    Surface(modifier = Modifier.fillMaxSize(), color = RaahiBg) {
        when (val s = state) {
            is Loading -> Column(Modifier.fillMaxSize().statusBarsPadding()) {
                RaahiScreenHeader(title = "Active job", onBack = onBack, subtitle = "Loading...")
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = RaahiOrange)
                }
            }
            is Error -> Column(Modifier.fillMaxSize().statusBarsPadding()) {
                RaahiScreenHeader(title = "Active job", onBack = onBack)
                Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(s.message, color = RaahiTextDim, textAlign = TextAlign.Center)
                        Spacer(Modifier.height(14.dp))
                        RaahiOutlineButton("Try again", onClick = viewModel::refresh)
                    }
                }
            }
            is Loaded -> {
                val job = s.job
                if (job.viewerRole == "REQUESTER") {
                    RequesterLifecycleView(
                        s = s,
                        wsState = wsState,
                        vm = viewModel,
                        onBack = onBack,
                        onDone = onDone,
                    )
                } else {
                    HelperJobStatusScaffold(
                        s = s,
                        wsState = wsState,
                        vm = viewModel,
                        onBack = onBack,
                        onDone = onDone,
                    )
                }
            }
        }
    }
}

// =================================================================================================
// REQUESTER LIFECYCLE SCREENS (Pages 23 & 26–34 of RAAHI.pdf)
// =================================================================================================

@Composable
private fun RequesterLifecycleView(
    s: Loaded,
    wsState: WsConnectionState,
    vm: JobStatusViewModel,
    onBack: () -> Unit,
    onDone: () -> Unit,
) {
    val job = s.job
    var dialog by remember { mutableStateOf<JobDialog?>(null) }
    var trackLiveMap by remember(job.status) { mutableStateOf(job.status == "EN_ROUTE") }
    var showTimeline by remember { mutableStateOf(false) }

    if (showTimeline) {
        JobStatusTimelineView(
            job = job,
            onBack = { showTimeline = false },
        )
        return
    }

    when (job.status) {
        // Page 23: Finding helpers near you (Radar matching)
        "PENDING" -> {
            RadarMatchingScreen(
                job = job,
                liveLocation = s.liveLocation,
                onBack = onBack,
                onCancel = { dialog = JobDialog.CANCEL },
            )
        }

        // Pages 26–28: Helper accepted / Active job / Track live
        "MATCHED", "EN_ROUTE" -> {
            if (trackLiveMap) {
                LiveTrackingFullMapScreen(
                    job = job,
                    liveLocation = s.liveLocation,
                    onBack = {
                        if (job.status == "MATCHED") trackLiveMap = false else onBack()
                    },
                    onShowTimeline = { showTimeline = true },
                    onCancel = if (job.cancelAllowed == true) ({ dialog = JobDialog.CANCEL }) else null,
                    onReport = { dialog = JobDialog.REPORT },
                )
            } else {
                ActiveJobOverviewScreen(
                    job = job,
                    actionError = s.actionError,
                    onBack = onBack,
                    onTrackLive = { trackLiveMap = true },
                    onShowTimeline = { showTimeline = true },
                    onCancel = if (job.cancelAllowed == true) ({ dialog = JobDialog.CANCEL }) else null,
                )
            }
        }

        // Pages 29 & 31: Helper has arrived + Pickup code verification
        "ARRIVED" -> {
            ArrivedPickupVerificationScreen(
                job = job,
                liveLocation = s.liveLocation,
                actionError = s.actionError,
                onBack = onBack,
                onReport = { dialog = JobDialog.REPORT },
            )
        }

        // Page 32: Assistance in progress
        "IN_PROGRESS" -> {
            AssistanceInProgressScreen(
                job = job,
                actionError = s.actionError,
                onBack = onBack,
                onShowTimeline = { showTimeline = true },
                onReport = { dialog = JobDialog.REPORT },
            )
        }

        // Page 33: Confirm completion
        "WORK_DONE" -> {
            ConfirmCompletionScreen(
                job = job,
                acting = s.acting,
                actionError = s.actionError,
                onBack = onBack,
                onConfirm = vm::confirmCompletion,
                onReport = { dialog = JobDialog.REPORT },
            )
        }

        // Page 34: Assistance completed + Rating
        "COMPLETED" -> {
            AssistanceCompletedRatingScreen(
                job = job,
                acting = s.acting,
                actionError = s.actionError,
                onSubmitRating = vm::rate,
                onDone = onDone,
            )
        }

        // Cancelled / Expired
        else -> {
            Column(Modifier.fillMaxSize().statusBarsPadding()) {
                RaahiScreenHeader(title = "Request closed", onBack = onBack)
                Column(
                    Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(18.dp)
                ) {
                    CancellationResultCard(job = job, isHelper = false, onDone = onDone)
                }
            }
        }
    }

    JobDialogsHost(
        dialog = dialog,
        job = job,
        isHelper = false,
        vm = vm,
        onDismiss = { dialog = null },
    )
}

@Composable
private fun RadarMatchingScreen(
    job: JobDto,
    liveLocation: Pair<Double, Double>?,
    onBack: () -> Unit,
    onCancel: () -> Unit,
) {
    val infiniteTransition = rememberInfiniteTransition(label = "radar")
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0.5f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(1600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "radarPulse",
    )
    val sweepAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(3200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "radarSweep",
    )

    Box(modifier = Modifier.fillMaxSize()) {
        LiveJobTrackingMap(
            customerLat = job.lat,
            customerLng = job.lng,
            helperLocation = liveLocation,
            helperName = null,
            jobStatus = job.status,
            isHelperViewer = false,
            modifier = Modifier.fillMaxSize(),
        )

        // 360° Rotating Cyan Radar Sweep + Concentric Telemetry Rings
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = 260.dp)
        ) {
            val c = center
            rotate(sweepAngle, pivot = c) {
                drawArc(
                    brush = Brush.sweepGradient(
                        0.0f to Color.Transparent,
                        0.72f to Color.Transparent,
                        0.95f to Color(0x5500E5FF),
                        1.0f to Color(0xBB00E5FF),
                        center = c,
                    ),
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = true,
                    topLeft = androidx.compose.ui.geometry.Offset(c.x - 135.dp.toPx(), c.y - 135.dp.toPx()),
                    size = androidx.compose.ui.geometry.Size(270.dp.toPx(), 270.dp.toPx()),
                )
            }
            drawCircle(
                color = RaahiHudCyan.copy(alpha = (0.35f * (1.2f - pulse)).coerceIn(0f, 0.35f)),
                radius = 125.dp.toPx() * pulse,
                center = c,
                style = Stroke(width = 2.dp.toPx()),
            )
            drawCircle(
                color = RaahiOrange.copy(alpha = 0.16f),
                radius = 78.dp.toPx(),
                center = c,
            )
            drawCircle(Color.White, radius = 10.dp.toPx(), center = c)
            drawCircle(RaahiHudCyan, radius = 7.dp.toPx(), center = c)
        }

        // Top floating back button
        Surface(
            modifier = Modifier
                .align(Alignment.TopStart)
                .statusBarsPadding()
                .padding(16.dp)
                .size(46.dp)
                .clickable(onClick = onBack),
            shape = RoundedCornerShape(14.dp),
            color = RaahiBg2,
            shadowElevation = 6.dp,
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back", tint = RaahiText)
            }
        }

        // Bottom Sheet: Finding helpers near you
        Surface(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth(),
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            color = RaahiBg2,
            shadowElevation = 12.dp,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 22.dp, vertical = 14.dp),
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .width(38.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(RaahiBorder)
                )
                Spacer(Modifier.height(16.dp))
                Text(
                    text = "Finding helpers near you",
                    color = RaahiText,
                    fontSize = 21.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = RaahiDisplayFont,
                )
                Spacer(Modifier.height(6.dp))
                val nearbyCount = job.nearbyHelperCount ?: 6
                Text(
                    text = "Contacting $nearbyCount verified helpers near your location.",
                    color = RaahiTextDim,
                    fontSize = 14.sp,
                )
                Spacer(Modifier.height(14.dp))

                // Progress bar
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(CircleShape)
                        .background(RaahiBorderSoft)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.55f)
                            .height(5.dp)
                            .clip(CircleShape)
                            .background(RaahiOrange)
                    )
                }

                Spacer(Modifier.height(18.dp))

                RadarStepRow(done = true, active = false, label = "Request sent")
                Spacer(Modifier.height(12.dp))
                RadarStepRow(done = false, active = true, label = "Matching nearby helpers")
                Spacer(Modifier.height(12.dp))
                RadarStepRow(done = false, active = false, label = "Waiting for a helper to accept")

                Spacer(Modifier.height(22.dp))

                OutlinedButton(
                    onClick = onCancel,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.5.dp, RaahiRed.copy(alpha = 0.55f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = RaahiRed),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                ) {
                    Text(
                        text = "Cancel request",
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }
}

@Composable
private fun RadarStepRow(done: Boolean, active: Boolean, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        when {
            done -> Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(RaahiGreen),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Filled.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
            }
            active -> Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(if (RaahiIsDark) Color(0xFF332111) else Color(0xFFFFE3CF)),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(RaahiOrange)
                )
            }
            else -> Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .border(1.5.dp, RaahiBorder, CircleShape)
            )
        }
        Spacer(Modifier.width(12.dp))
        Text(
            text = label,
            color = if (done || active) RaahiText else RaahiTextDim,
            fontSize = 15.sp,
            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
        )
    }
}

@Composable
private fun ActiveJobOverviewScreen(
    job: JobDto,
    actionError: String?,
    onBack: () -> Unit,
    onTrackLive: () -> Unit,
    onShowTimeline: () -> Unit,
    onCancel: (() -> Unit)?,
) {
    val helperName = job.helperName ?: "Assigned Helper"
    val firstName = helperName.trim().split("\\s+".toRegex()).firstOrNull() ?: "Helper"
    val problemLabel = PROBLEM_TYPES.firstOrNull { it.id.equals(job.problemType, ignoreCase = true) }?.label ?: job.problemType
    val etaMin = job.distanceKm?.let { (it * 3.5).toInt().coerceIn(3, 40) } ?: 8

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        // Header: Back + Active job + short ID + Timeline button
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back", tint = RaahiText)
                }
                Column {
                    Text(
                        text = "Active job",
                        color = RaahiText,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = RaahiDisplayFont,
                    )
                    Text(
                        text = "#${job.id.take(8).uppercase()} · $problemLabel",
                        color = RaahiTextDim,
                        fontSize = 13.sp,
                    )
                }
            }

            IconButton(onClick = onShowTimeline) {
                Icon(Icons.Outlined.MoreVert, contentDescription = "Job timeline", tint = RaahiText)
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Status Card with 5-node Horizontal Stepper (Page 27)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onShowTimeline),
                shape = RoundedCornerShape(18.dp),
                color = RaahiBg2,
                border = BorderStroke(1.dp, RaahiBorderSoft),
                shadowElevation = 2.dp,
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text("Status", color = RaahiTextDim, fontSize = 12.5.sp)
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = if (job.status == "MATCHED") "$firstName accepted" else "Helper on the way",
                                color = RaahiText,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.SemiBold,
                                fontFamily = RaahiDisplayFont,
                            )
                        }
                        Box(
                            modifier = Modifier
                                .background(if (RaahiIsDark) Color(0xFF332111) else Color(0xFFFFE3CF), RoundedCornerShape(10.dp))
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "ETA $etaMin min",
                                color = RaahiOrange,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }

                    Spacer(Modifier.height(18.dp))

                    HorizontalFiveStepProgress(
                        activeStep = when (job.status) {
                            "MATCHED" -> 0
                            "EN_ROUTE" -> 1
                            "ARRIVED" -> 2
                            "IN_PROGRESS" -> 3
                            else -> 4
                        }
                    )
                }
            }

            // Helper Card
            HelperContactSurface(
                name = helperName,
                subtitle = job.helperRatingAvg?.let { "★ ${"%.1f".format(it)} · Verified helper" } ?: "Verified Raahi helper",
                phone = job.helperPhone,
            )

            // 4-Digit Pickup Code Card
            if (!job.helperOtp.isNullOrBlank()) {
                PickupCodeBoxCard(
                    title = "Pickup code · share when $firstName arrives",
                    code = job.helperOtp,
                    borderColor = RaahiBorderSoft,
                    containerColor = if (RaahiIsDark) Color(0xFF3A2416) else RaahiLightOrange,
                )
            }

            // Location & Problem Card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = RaahiBg2,
                border = BorderStroke(1.dp, RaahiBorderSoft),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.Top) {
                        Icon(Icons.Outlined.LocationOn, contentDescription = null, tint = RaahiNavy, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text("Pickup location", color = RaahiText, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold)
                            Text(
                                text = "${"%.4f".format(job.lat)}, ${"%.4f".format(job.lng)}",
                                color = RaahiTextDim,
                                fontSize = 13.sp,
                            )
                        }
                    }
                    HorizontalDivider(color = RaahiBorderSoft, modifier = Modifier.padding(vertical = 12.dp))
                    Row(verticalAlignment = Alignment.Top) {
                        Icon(Icons.Outlined.DirectionsCar, contentDescription = null, tint = RaahiNavy, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(problemLabel, color = RaahiText, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold)
                            if (!job.problemDesc.isNullOrBlank()) {
                                Text(job.problemDesc, color = RaahiTextDim, fontSize = 13.sp)
                            }
                        }
                    }
                }
            }

            if (actionError != null) {
                Text(actionError, color = RaahiRed, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            }
        }

        // Bottom Bar: Cancel + Track live
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = RaahiBg2,
            shadowElevation = 6.dp,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (onCancel != null) {
                    OutlinedButton(
                        onClick = onCancel,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.5.dp, RaahiRed.copy(alpha = 0.55f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = RaahiRed),
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp),
                    ) {
                        Text("Cancel", fontSize = 15.5.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
                Button(
                    onClick = onTrackLive,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = RaahiOrange, contentColor = Color.White),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp),
                ) {
                    Text("Track live", fontSize = 15.5.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun LiveTrackingFullMapScreen(
    job: JobDto,
    liveLocation: Pair<Double, Double>?,
    onBack: () -> Unit,
    onShowTimeline: () -> Unit,
    onCancel: (() -> Unit)?,
    onReport: () -> Unit,
) {
    val context = LocalContext.current
    val helperName = job.helperName ?: "Your Helper"
    val firstName = helperName.trim().split("\\s+".toRegex()).firstOrNull() ?: "Helper"
    val etaMin = job.distanceKm?.let { (it * 3.5).toInt().coerceIn(2, 40) } ?: 6

    Box(modifier = Modifier.fillMaxSize()) {
        LiveJobTrackingMap(
            customerLat = job.lat,
            customerLng = job.lng,
            helperLocation = liveLocation,
            helperName = helperName,
            jobStatus = job.status,
            isHelperViewer = false,
            modifier = Modifier.fillMaxSize(),
        )

        // Top Floating Controls: Back + Navy ETA pill + Red SOS button
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                modifier = Modifier
                    .size(46.dp)
                    .clickable(onClick = onBack),
                shape = RoundedCornerShape(14.dp),
                color = RaahiBg2,
                shadowElevation = 6.dp,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back", tint = RaahiText)
                }
            }

            Surface(
                modifier = Modifier.clickable(onClick = onShowTimeline),
                shape = RoundedCornerShape(50),
                color = RaahiNavy,
                shadowElevation = 6.dp,
            ) {
                Text(
                    text = if (job.status == "MATCHED") "$firstName accepted" else "Arriving in $etaMin min",
                    color = Color.White,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 11.dp),
                )
            }

            Box(
                modifier = Modifier
                    .size(46.dp)
                    .shadow(6.dp, CircleShape)
                    .clip(CircleShape)
                    .background(RaahiSosDanger)
                    .clickable {
                        runCatching { context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:112"))) }
                    },
                contentAlignment = Alignment.Center,
            ) {
                Text("SOS", color = Color.White, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
            }
        }

        // Bottom Sheet: Distance bar + Helper + Share trip / Message / Safety
        Surface(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth(),
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            color = RaahiBg2,
            shadowElevation = 12.dp,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .width(38.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(RaahiBorder)
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    text = job.distanceKm?.let { "${"%.1f".format(it)} km away · on the way" } ?: "$firstName is on the way",
                    color = RaahiText,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.height(8.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(CircleShape)
                        .background(RaahiBorderSoft)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.58f)
                            .height(5.dp)
                            .clip(CircleShape)
                            .background(RaahiOrange)
                    )
                }

                Spacer(Modifier.height(14.dp))

                HelperContactSurface(
                    name = helperName,
                    subtitle = job.helperOtp?.let { "Pickup code: $it" } ?: "Verified Raahi helper",
                    phone = job.helperPhone,
                    showBorder = false,
                )

                Spacer(Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    QuickSheetActionTile(
                        icon = Icons.Outlined.Share,
                        label = "Share trip",
                        onClick = {
                            val share = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(
                                    Intent.EXTRA_TEXT,
                                    "Tracking my Raahi roadside help ($helperName) near ${job.lat}, ${job.lng}.",
                                )
                            }
                            runCatching { context.startActivity(Intent.createChooser(share, "Share live trip")) }
                        },
                        modifier = Modifier.weight(1f),
                    )
                    QuickSheetActionTile(
                        icon = Icons.Outlined.ChatBubbleOutline,
                        label = "Message",
                        onClick = {
                            if (!job.helperPhone.isNullOrBlank()) {
                                runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("sms:${job.helperPhone}"))) }
                            }
                        },
                        modifier = Modifier.weight(1f),
                    )
                    QuickSheetActionTile(
                        icon = Icons.Outlined.Shield,
                        label = "Safety",
                        onClick = onReport,
                        modifier = Modifier.weight(1f),
                    )
                }

                if (onCancel != null) {
                    Spacer(Modifier.height(10.dp))
                    TextButton(
                        onClick = onCancel,
                        modifier = Modifier.align(Alignment.CenterHorizontally),
                    ) {
                        Text("Cancel request", color = RaahiRed, fontSize = 13.5.sp, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }
    }
}

@Composable
private fun ArrivedPickupVerificationScreen(
    job: JobDto,
    liveLocation: Pair<Double, Double>?,
    actionError: String?,
    onBack: () -> Unit,
    onReport: () -> Unit,
) {
    val helperName = job.helperName ?: "Your Helper"
    val firstName = helperName.trim().split("\\s+".toRegex()).firstOrNull() ?: "Helper"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(RaahiBg2)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        // Top Header + Green Arrival Banner (Page 29 + 31)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back", tint = RaahiText)
            }
            Column {
                Text(
                    text = "Pickup verification",
                    color = RaahiText,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = RaahiDisplayFont,
                )
                Text(
                    text = "#${job.id.take(8).uppercase()} · Arrived",
                    color = RaahiTextDim,
                    fontSize = 13.sp,
                )
            }
        }

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp),
            shape = RoundedCornerShape(14.dp),
            color = RaahiGreen,
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(10.dp))
                Column {
                    Text("$firstName has arrived", color = Color.White, fontSize = 15.5.sp, fontWeight = FontWeight.SemiBold)
                    Text("Share your pickup code to start work", color = Color.White.copy(alpha = 0.85f), fontSize = 12.5.sp)
                }
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(if (RaahiIsDark) Color(0xFF332111) else Color(0xFFFFE3CF)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Outlined.Lock, contentDescription = null, tint = RaahiOrange, modifier = Modifier.size(28.dp))
            }

            Spacer(Modifier.height(16.dp))

            Text(
                text = "Share this code with $firstName",
                color = RaahiText,
                fontSize = 21.sp,
                fontWeight = FontWeight.SemiBold,
                fontFamily = RaahiDisplayFont,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "$firstName enters this code in his app to confirm he’s with you and your vehicle before starting work.",
                color = RaahiTextDim,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                textAlign = TextAlign.Center,
            )

            Spacer(Modifier.height(22.dp))

            // 4-6 digit code boxes
            val digits = (job.helperOtp ?: "----").toList()
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                digits.forEach { ch ->
                    Box(
                        modifier = Modifier
                            .size(width = 56.dp, height = 64.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(RaahiBg2)
                            .border(2.dp, RaahiOrange, RoundedCornerShape(14.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = ch.toString(),
                            color = RaahiText,
                            fontSize = 26.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = RaahiDisplayFont,
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            Box(
                modifier = Modifier
                    .background(if (RaahiIsDark) Color(0xFF2D230E) else Color(0xFFFFF8E6), RoundedCornerShape(50))
                    .padding(horizontal = 16.dp, vertical = 7.dp)
            ) {
                Text(
                    text = "● Waiting for verification",
                    color = if (RaahiIsDark) RaahiAmber else Color(0xFFA86A00),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }

            Spacer(Modifier.height(20.dp))

            HelperContactSurface(
                name = helperName,
                subtitle = "With you · Verified helper",
                phone = job.helperPhone,
            )

            Spacer(Modifier.height(14.dp))

            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(Icons.Outlined.Info, contentDescription = null, tint = RaahiTextDim, modifier = Modifier.padding(top = 2.dp).size(16.dp))
                Text(
                    text = "Never share this code over the phone. Only show it in person.",
                    color = RaahiTextDim,
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                )
            }

            if (actionError != null) {
                Spacer(Modifier.height(10.dp))
                Text(actionError, color = RaahiRed, fontSize = 13.sp)
            }

            Spacer(Modifier.height(18.dp))

            OutlinedButton(
                onClick = onReport,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, RaahiBorder),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = RaahiText),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
            ) {
                Text("I can’t see my helper", fontSize = 15.sp, fontWeight = FontWeight.Medium)
            }
        }
    }
}

@Composable
private fun AssistanceInProgressScreen(
    job: JobDto,
    actionError: String?,
    onBack: () -> Unit,
    onShowTimeline: () -> Unit,
    onReport: () -> Unit,
) {
    val helperName = job.helperName ?: "Your Helper"
    val problemLabel = PROBLEM_TYPES.firstOrNull { it.id.equals(job.problemType, ignoreCase = true) }?.label ?: job.problemType
    var elapsedSec by remember { mutableLongStateOf(0L) }

    LaunchedEffect(job.id) {
        while (true) {
            delay(1000)
            elapsedSec++
        }
    }

    val hh = elapsedSec / 3600
    val mm = (elapsedSec % 3600) / 60
    val ss = elapsedSec % 60
    val timerText = "%02d:%02d:%02d".format(hh, mm, ss)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(RaahiBg2)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back", tint = RaahiText)
                }
                Column {
                    Text(
                        text = "Assistance in progress",
                        color = RaahiText,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = RaahiDisplayFont,
                    )
                    Text(
                        text = "#${job.id.take(8).uppercase()} · $problemLabel",
                        color = RaahiTextDim,
                        fontSize = 13.sp,
                    )
                }
            }
            IconButton(onClick = onShowTimeline) {
                Icon(Icons.Outlined.MoreVert, contentDescription = "Timeline", tint = RaahiText)
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            // Luminous Obsidian Timer Card
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(12.dp, RoundedCornerShape(22.dp), spotColor = Color(0x4000E5FF)),
                shape = RoundedCornerShape(22.dp),
                color = Color.Transparent,
                border = BorderStroke(1.dp, RaahiGlassBorderBrush),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.linearGradient(listOf(Color(0xFF0E1D3C), Color(0xFF081022))))
                        .padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column {
                        Text(
                            text = "LIVE ELAPSED TIME",
                            color = RaahiHudCyan,
                            fontSize = 10.5.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = timerText,
                            color = Color.White,
                            fontSize = 34.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text("Repair active · live telemetry synced", color = Color(0xFF93A3BA), fontSize = 12.5.sp)
                    }
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(RaahiOrange.copy(alpha = 0.20f))
                            .border(1.dp, Color(0x55FF6D1F), CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(RaahiLimeGradient),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Outlined.Build, contentDescription = null, tint = RaahiLimeInk, modifier = Modifier.size(19.dp))
                        }
                    }
                }
            }

            // Work progress checklist
            Text(
                text = "Work progress",
                color = RaahiText,
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold,
                fontFamily = RaahiDisplayFont,
            )

            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                RadarStepRow(done = true, active = false, label = "Helper arrived & verified pickup code")
                RadarStepRow(done = true, active = false, label = "Diagnosing $problemLabel")
                RadarStepRow(done = false, active = true, label = "Repair & service in progress")
                RadarStepRow(done = false, active = false, label = "Final inspection & completion code")
            }

            // Helper's quote card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = if (RaahiIsDark) Color(0xFF132038) else Color(0xFFF3F6FA),
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Agreed offer", color = RaahiTextDim, fontSize = 12.5.sp)
                        Spacer(Modifier.height(2.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "₹${(job.finalAmount ?: job.rewardAmount).toInt()}",
                                color = RaahiText,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = RaahiDisplayFont,
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = problemLabel,
                                color = RaahiTextDim,
                                fontSize = 13.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .background(RaahiSuccessBg, RoundedCornerShape(8.dp))
                            .padding(horizontal = 12.dp, vertical = 5.dp)
                    ) {
                        Text("Approved", color = RaahiGreen, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            HelperContactSurface(
                name = helperName,
                subtitle = "Working on your vehicle",
                phone = job.helperPhone,
            )

            if (actionError != null) {
                Text(actionError, color = RaahiRed, fontSize = 13.sp)
            }

            OutlinedButton(
                onClick = onReport,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, RaahiBorder),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = RaahiText),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
            ) {
                Text("Report a problem", fontSize = 14.5.sp, fontWeight = FontWeight.Medium)
            }
        }
    }
}

@Composable
private fun ConfirmCompletionScreen(
    job: JobDto,
    acting: Boolean,
    actionError: String?,
    onBack: () -> Unit,
    onConfirm: (String) -> Unit,
    onReport: () -> Unit,
) {
    val helperName = job.helperName ?: "Your Helper"
    val firstName = helperName.trim().split("\\s+".toRegex()).firstOrNull() ?: "Helper"
    val problemLabel = PROBLEM_TYPES.firstOrNull { it.id.equals(job.problemType, ignoreCase = true) }?.label ?: job.problemType
    val amount = (job.finalAmount ?: job.rewardAmount).toInt()
    var otp by remember(job.completionOtp) { mutableStateOf(job.completionOtp.orEmpty()) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(RaahiBg2)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back", tint = RaahiText)
            }
            Column {
                Text(
                    text = "Confirm completion",
                    color = RaahiText,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = RaahiDisplayFont,
                )
                Text(
                    text = "#${job.id.take(8).uppercase()} · $problemLabel",
                    color = RaahiTextDim,
                    fontSize = 13.sp,
                )
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Column {
                Text(
                    text = "Is the work done?",
                    color = RaahiText,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = RaahiDisplayFont,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Check your vehicle, then confirm with your completion code so $firstName can close the job.",
                    color = RaahiTextDim,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                )
            }

            if (!job.completionOtp.isNullOrBlank()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    job.completionOtp.forEach { ch ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(60.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(RaahiBg2)
                                .border(2.dp, RaahiGreen, RoundedCornerShape(14.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = ch.toString(),
                                color = RaahiText,
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = RaahiDisplayFont,
                            )
                        }
                    }
                }
            }

            // Work summary card (Page 33)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = RaahiBg2,
                border = BorderStroke(1.dp, RaahiBorderSoft),
                shadowElevation = 2.dp,
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = "Work summary",
                        color = RaahiText,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = RaahiDisplayFont,
                    )
                    Spacer(Modifier.height(14.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(problemLabel, color = RaahiTextDim, fontSize = 14.5.sp)
                        Text("₹$amount", color = RaahiText, fontSize = 14.5.sp, fontWeight = FontWeight.Medium)
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Payment mode", color = RaahiTextDim, fontSize = 14.5.sp)
                        Text(job.paymentMode ?: "Cash / Direct", color = RaahiText, fontSize = 14.5.sp, fontWeight = FontWeight.Medium)
                    }
                    HorizontalDivider(color = RaahiBorderSoft, modifier = Modifier.padding(vertical = 12.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Total", color = RaahiText, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                        Text("₹$amount", color = RaahiText, fontSize = 19.sp, fontWeight = FontWeight.Bold, fontFamily = RaahiDisplayFont)
                    }
                }
            }

            // Warning banner
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = if (RaahiIsDark) Color(0xFF2D230E) else Color(0xFFFFF8E6),
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Outlined.WarningAmber, contentDescription = null, tint = if (RaahiIsDark) RaahiAmber else Color(0xFFA86A00), modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "Only share or confirm the code once you’re happy with the repair.",
                        color = if (RaahiIsDark) Color(0xFFFDE68A) else Color(0xFF8A5700),
                        fontSize = 13.5.sp,
                        lineHeight = 19.sp,
                    )
                }
            }

            // Completion OTP confirmation input + CTA
            RaahiTextField(
                value = otp,
                onValueChange = { if (it.length <= 6) otp = it.filter(Char::isDigit) },
                placeholder = "Enter completion code",
                keyboardType = KeyboardType.Number,
            )

            if (actionError != null) {
                Text(actionError, color = RaahiRed, fontSize = 13.sp)
            }

            Button(
                onClick = { onConfirm(otp) },
                enabled = otp.length >= 4 && !acting,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = RaahiPrimary, contentColor = Color.White),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
            ) {
                if (acting) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                } else {
                    Text("Confirm completion", fontSize = 15.5.sp, fontWeight = FontWeight.SemiBold)
                }
            }

            OutlinedButton(
                onClick = onReport,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, RaahiBorder),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = RaahiText),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
            ) {
                Text("Report a problem", fontSize = 15.sp, fontWeight = FontWeight.Medium)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AssistanceCompletedRatingScreen(
    job: JobDto,
    acting: Boolean,
    actionError: String?,
    onSubmitRating: (Int, String?) -> Unit,
    onDone: () -> Unit,
) {
    val helperName = job.helperName ?: "Your Helper"
    val firstName = helperName.trim().split("\\s+".toRegex()).firstOrNull() ?: "Helper"
    val initials = helperName.trim()
        .split("\\s+".toRegex())
        .filter { it.isNotBlank() }
        .take(2)
        .joinToString("") { it.first().uppercaseChar().toString() }
        .ifBlank { "RH" }
    val problemLabel = PROBLEM_TYPES.firstOrNull { it.id.equals(job.problemType, ignoreCase = true) }?.label ?: job.problemType
    val amount = (job.finalAmount ?: job.rewardAmount).toInt()

    var stars by remember { mutableIntStateOf(4) }
    var selectedTags by remember { mutableStateOf(setOf("On time")) }
    var comment by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(RaahiBg2)
            .navigationBarsPadding(),
    ) {
        // Top soft green completion header (Page 34)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(if (RaahiIsDark) Color(0xFF0F2638) else RaahiSuccessBg)
                .statusBarsPadding()
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(RaahiGreen),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Filled.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(36.dp))
            }
            Spacer(Modifier.height(14.dp))
            Text(
                text = "Assistance completed",
                color = RaahiText,
                fontSize = 23.sp,
                fontWeight = FontWeight.SemiBold,
                fontFamily = RaahiDisplayFont,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "$problemLabel · ₹$amount",
                color = RaahiTextDim,
                fontSize = 14.5.sp,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = "Receipt sent to your notifications",
                color = RaahiTextDim,
                fontSize = 13.sp,
            )
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (job.rated == true) {
                InfoCard("Thanks for rating $firstName!", RaahiGreen)
                Spacer(Modifier.height(20.dp))
                RaahiPrimaryButton("Back to Home", onClick = onDone)
            } else {
                Box(
                    modifier = Modifier
                        .size(62.dp)
                        .clip(CircleShape)
                        .background(RaahiNavy),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(initials, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "How was $firstName?",
                    color = RaahiText,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = RaahiDisplayFont,
                )
                Spacer(Modifier.height(12.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    (1..5).forEach { i ->
                        Icon(
                            imageVector = if (i <= stars) Icons.Filled.Star else Icons.Outlined.StarBorder,
                            contentDescription = "$i stars",
                            tint = if (i <= stars) RaahiAmber else RaahiBorder,
                            modifier = Modifier
                                .size(38.dp)
                                .clickable { stars = i },
                        )
                    }
                }

                Spacer(Modifier.height(18.dp))

                val tags = listOf("On time", "Professional", "Fair price", "Explained the work", "Clean job")
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    tags.forEach { tag ->
                        val active = tag in selectedTags
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (active) RaahiNavy else RaahiBg2,
                            border = BorderStroke(1.dp, if (active) RaahiNavy else RaahiBorder),
                            modifier = Modifier.clickable {
                                selectedTags = if (active) selectedTags - tag else selectedTags + tag
                            },
                        ) {
                            Text(
                                text = tag,
                                color = if (active) Color.White else RaahiText,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                            )
                        }
                    }
                }

                Spacer(Modifier.height(18.dp))

                OutlinedTextField(
                    value = comment,
                    onValueChange = { if (it.length <= 500) comment = it },
                    placeholder = { Text("Add a comment (optional)", color = RaahiTextFaint) },
                    minLines = 2,
                    maxLines = 3,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = RaahiOrange,
                        unfocusedBorderColor = RaahiBorder,
                        focusedTextColor = RaahiText,
                        unfocusedTextColor = RaahiText,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )

                if (actionError != null) {
                    Spacer(Modifier.height(8.dp))
                    Text(actionError, color = RaahiRed, fontSize = 13.sp)
                }

                Spacer(Modifier.height(18.dp))

                Button(
                    onClick = {
                        val combined = buildList {
                            if (selectedTags.isNotEmpty()) add(selectedTags.joinToString(", "))
                            if (comment.isNotBlank()) add(comment.trim())
                        }.joinToString(" · ").ifBlank { null }
                        onSubmitRating(stars, combined)
                    },
                    enabled = stars > 0 && !acting,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = RaahiOrange, contentColor = Color.White),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                ) {
                    if (acting) {
                        CircularProgressIndicator(modifier = Modifier.size(22.dp), color = Color.White, strokeWidth = 2.dp)
                    } else {
                        Text("Submit rating", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    }
                }

                Spacer(Modifier.height(8.dp))
                TextButton(onClick = onDone) {
                    Text("Skip for now", color = RaahiTextDim, fontSize = 14.sp)
                }
            }
        }
    }
}

@Composable
private fun JobStatusTimelineView(
    job: JobDto,
    onBack: () -> Unit,
) {
    val problemLabel = PROBLEM_TYPES.firstOrNull { it.id.equals(job.problemType, ignoreCase = true) }?.label ?: job.problemType
    val helperFirst = job.helperName?.trim()?.split("\\s+".toRegex())?.firstOrNull() ?: "Helper"
    val idx = STEPS.indexOf(job.status).coerceAtLeast(0)

    val timelineItems = listOf(
        Triple("Request sent", "You", idx > 0 || job.status == "PENDING"),
        Triple("Accepted the job", helperFirst, idx >= 1),
        Triple("Started navigation", helperFirst, idx >= 2),
        Triple("Arrived at your location", helperFirst, idx >= 3),
        Triple("Pickup code verification", "You & $helperFirst", idx >= 4),
        Triple("Assistance in progress", helperFirst, idx >= 5),
        Triple("Share completion code", "You", idx >= 6),
        Triple("Job completed", "You & $helperFirst", job.status == "COMPLETED"),
    )
    val currentActiveIndex = when (job.status) {
        "PENDING" -> 0
        "MATCHED" -> 1
        "EN_ROUTE" -> 2
        "ARRIVED" -> 4
        "IN_PROGRESS" -> 5
        "WORK_DONE" -> 6
        "COMPLETED" -> 8
        else -> 0
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(RaahiBg2)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back", tint = RaahiText)
            }
            Column {
                Text(
                    text = "Job status",
                    color = RaahiText,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = RaahiDisplayFont,
                )
                Text(
                    text = "#${job.id.take(8).uppercase()} · $problemLabel",
                    color = RaahiTextDim,
                    fontSize = 13.sp,
                )
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 14.dp),
        ) {
            timelineItems.forEachIndexed { i, (title, actor, _) ->
                val isDone = i < currentActiveIndex
                val isNow = i == currentActiveIndex
                Row(modifier = Modifier.fillMaxWidth()) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        when {
                            isDone -> Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(RaahiGreen),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Filled.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
                            }
                            isNow -> Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(if (RaahiIsDark) Color(0xFF332111) else Color(0xFFFFE3CF)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(RaahiOrange)
                                )
                            }
                            else -> Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .border(1.5.dp, RaahiBorder, CircleShape)
                            )
                        }
                        if (i < timelineItems.lastIndex) {
                            Box(
                                modifier = Modifier
                                    .width(2.dp)
                                    .height(34.dp)
                                    .background(if (isDone) RaahiGreen else RaahiBorderSoft)
                            )
                        }
                    }

                    Spacer(Modifier.width(14.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = title,
                                color = if (isDone || isNow) RaahiText else RaahiTextDim,
                                fontSize = 15.5.sp,
                                fontWeight = if (isNow) FontWeight.SemiBold else FontWeight.Medium,
                            )
                            if (isNow) {
                                Text("Now", color = RaahiOrange, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                        Text(actor, color = RaahiTextDim, fontSize = 13.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun HorizontalFiveStepProgress(activeStep: Int) {
    val labels = listOf("Accepted", "On the way", "Arrived", "Working", "Done")
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            labels.forEachIndexed { idx, _ ->
                val done = idx < activeStep
                val active = idx == activeStep
                Box(
                    modifier = Modifier
                        .size(if (active) 22.dp else 12.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                active -> if (RaahiIsDark) Color(0xFF332111) else Color(0xFFFFE3CF)
                                done -> RaahiOrange
                                else -> RaahiBorder
                            }
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    if (active) {
                        Box(
                            modifier = Modifier
                                .size(11.dp)
                                .clip(CircleShape)
                                .background(RaahiOrange)
                        )
                    }
                }
                if (idx < labels.lastIndex) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(2.dp)
                            .background(if (done) RaahiOrange else RaahiBorderSoft)
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            labels.forEachIndexed { idx, label ->
                Text(
                    text = label,
                    color = if (idx == activeStep) RaahiText else RaahiTextDim,
                    fontSize = 11.5.sp,
                    fontWeight = if (idx == activeStep) FontWeight.SemiBold else FontWeight.Normal,
                )
            }
        }
    }
}

@Composable
private fun HelperContactSurface(
    name: String,
    subtitle: String,
    phone: String?,
    showBorder: Boolean = true,
) {
    val context = LocalContext.current
    val initials = name.trim()
        .split("\\s+".toRegex())
        .filter { it.isNotBlank() }
        .take(2)
        .joinToString("") { it.first().uppercaseChar().toString() }
        .ifBlank { "H" }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = RaahiBg2,
        border = if (showBorder) BorderStroke(1.dp, RaahiBorderSoft) else null,
    ) {
        Row(
            modifier = Modifier.padding(if (showBorder) 14.dp else 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(RaahiNavy),
                contentAlignment = Alignment.Center,
            ) {
                Text(initials, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(name, color = RaahiText, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(2.dp))
                Text(subtitle, color = RaahiTextDim, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (!phone.isNullOrBlank()) {
                Surface(
                    modifier = Modifier
                        .size(40.dp)
                        .clickable {
                            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("sms:$phone"))) }
                        },
                    shape = CircleShape,
                    color = RaahiBg2,
                    border = BorderStroke(1.dp, RaahiBorder),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Outlined.ChatBubbleOutline, contentDescription = "Message", tint = RaahiText, modifier = Modifier.size(18.dp))
                    }
                }
                Spacer(Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(RaahiOrange)
                        .clickable {
                            runCatching { context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone"))) }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Filled.Call, contentDescription = "Call", tint = Color.White, modifier = Modifier.size(19.dp))
                }
            }
        }
    }
}

@Composable
private fun PickupCodeBoxCard(
    title: String,
    code: String,
    borderColor: Color,
    containerColor: Color,
) {
    val context = LocalContext.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(title, color = RaahiTextDim, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    code.forEach { ch ->
                        Box(
                            modifier = Modifier
                                .size(width = 46.dp, height = 48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(RaahiBg2)
                                .border(1.dp, RaahiBorderSoft, RoundedCornerShape(10.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = ch.toString(),
                                color = RaahiText,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = RaahiDisplayFont,
                            )
                        }
                    }
                }
                IconButton(
                    onClick = {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        cm?.setPrimaryClip(ClipData.newPlainText("Pickup code", code))
                        Toast.makeText(context, "Pickup code copied", Toast.LENGTH_SHORT).show()
                    }
                ) {
                    Icon(Icons.Outlined.ContentCopy, contentDescription = "Copy code", tint = RaahiOrange, modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}

@Composable
private fun QuickSheetActionTile(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .height(68.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = if (RaahiIsDark) Color(0xFF1B2B48) else RaahiSoftBlueBg,
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(icon, contentDescription = label, tint = RaahiText, modifier = Modifier.size(20.dp))
            Spacer(Modifier.height(5.dp))
            Text(label, color = RaahiText, fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
        }
    }
}

// =================================================================================================
// HELPER SIDE + SHARED DIALOGS (Preserved cleanly)
// =================================================================================================

@Composable
private fun HelperJobStatusScaffold(
    s: Loaded,
    wsState: WsConnectionState,
    vm: JobStatusViewModel,
    onBack: () -> Unit,
    onDone: () -> Unit,
) {
    val job = s.job
    val isHelper = job.viewerRole == "HELPER"
    var dialog by remember { mutableStateOf<JobDialog?>(null) }

    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        RaahiScreenHeader(
            title = "Help Request",
            onBack = onBack,
            subtitle = when (wsState) {
                WsConnectionState.CONNECTED -> "Live"
                WsConnectionState.CONNECTING -> "Connecting…"
                WsConnectionState.DISCONNECTED -> "Reconnecting…"
            },
        )
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp)
                .padding(bottom = 36.dp)
        ) {
            if (job.viewerRole == null && job.status == "PENDING") {
                InfoCard("You are no longer assigned to this request.", RaahiAmber)
                Spacer(Modifier.height(16.dp))
                RaahiPrimaryButton("Back to Home", onClick = onDone)
                return@Column
            }

            if (isHelper && job.status in setOf("PENDING", "MATCHED", "EN_ROUTE", "ARRIVED", "IN_PROGRESS")) {
                LiveJobTrackingMap(
                    customerLat = job.lat,
                    customerLng = job.lng,
                    helperLocation = s.liveLocation,
                    helperName = "You",
                    jobStatus = job.status,
                    isHelperViewer = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(240.dp),
                )
                Spacer(Modifier.height(14.dp))
            }

            StepperCard(job)
            Spacer(Modifier.height(14.dp))
            JobDetailsCard(job)

            val otherName = if (isHelper) job.requesterName else job.helperName
            if (otherName != null) {
                Spacer(Modifier.height(14.dp))
                OtherPartyCard(
                    name = otherName,
                    phone = if (isHelper) job.requesterPhone else job.helperPhone,
                    rating = if (isHelper) null else job.helperRatingAvg,
                    helps = if (isHelper) null else job.helperTotalHelps,
                    label = if (isHelper) "CUSTOMER" else "YOUR HELPER",
                )
            }

            if (s.actionError != null) {
                Spacer(Modifier.height(12.dp))
                Text(s.actionError, color = RaahiRed, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            }

            Spacer(Modifier.height(16.dp))
            if (isHelper) {
                HelperActions(job, s.acting, vm, onDone, onDialog = { dialog = it })
            }

            if (isHelper && job.status in setOf("ARRIVED", "IN_PROGRESS", "WORK_DONE")) {
                Spacer(Modifier.height(10.dp))
                RaahiOutlineButton("Report Issue / Contact Support", onClick = { dialog = JobDialog.REPORT }, tint = RaahiAmber)
            }
        }
    }

    JobDialogsHost(
        dialog = dialog,
        job = job,
        isHelper = isHelper,
        vm = vm,
        onDismiss = { dialog = null },
    )
}

@Composable
private fun JobDialogsHost(
    dialog: JobDialog?,
    job: JobDto,
    isHelper: Boolean,
    vm: JobStatusViewModel,
    onDismiss: () -> Unit,
) {
    when (dialog) {
        JobDialog.CANCEL -> CancellationReasonDialog(
            isHelper = isHelper,
            isEnRoute = job.status == "EN_ROUTE",
            onConfirm = { text, code -> vm.cancel(text, code); onDismiss() },
            onDismiss = onDismiss,
        )
        JobDialog.REPORT -> TextPromptDialog(
            title = "Report an issue",
            body = "Tell us what went wrong. Our support team will review it.",
            hint = "Describe the issue",
            confirm = "Send report",
            dismiss = "Close",
            required = true,
            onConfirm = { vm.report(it); onDismiss() },
            onDismiss = onDismiss,
        )
        JobDialog.WORK_DONE -> WorkDoneDialog(
            suggested = (job.finalAmount ?: job.rewardAmount),
            onConfirm = { amount, mode -> vm.workDone(amount, mode); onDismiss() },
            onDismiss = onDismiss,
        )
        null -> {}
    }
}

private enum class JobDialog { CANCEL, REPORT, WORK_DONE }

@Composable
private fun HelperActions(job: JobDto, acting: Boolean, vm: JobStatusViewModel, onDone: () -> Unit, onDialog: (JobDialog) -> Unit) {
    val context = LocalContext.current
    when (job.status) {
        "MATCHED" -> {
            InfoCard("Job accepted. When you depart, tap 'Start travelling' so the customer can track your route and travel protection is activated.", RaahiAmber)
            Spacer(Modifier.height(12.dp))
            RaahiPrimaryButton("Start travelling / On my way", onClick = vm::startEnRoute, loading = acting)
            Spacer(Modifier.height(10.dp))
            RaahiOutlineButton("Navigate to customer", onClick = {
                runCatching {
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("geo:${job.lat},${job.lng}?q=${job.lat},${job.lng}")))
                }
            })
            Spacer(Modifier.height(12.dp))
            ArrivalCard(acting, onArrive = vm::arrive)
            Spacer(Modifier.height(12.dp))
            RaahiOutlineButton("Cancel job", onClick = { onDialog(JobDialog.CANCEL) }, tint = RaahiRed)
        }
        "EN_ROUTE" -> {
            InfoCard("You are en route to the customer. Travel-loss protection is active.", RaahiGreen)
            Spacer(Modifier.height(12.dp))
            RaahiOutlineButton("Navigate to customer", onClick = {
                runCatching {
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("geo:${job.lat},${job.lng}?q=${job.lat},${job.lng}")))
                }
            })
            Spacer(Modifier.height(12.dp))
            ArrivalCard(acting, onArrive = vm::arrive)
            Spacer(Modifier.height(12.dp))
            RaahiOutlineButton("Cancel job", onClick = { onDialog(JobDialog.CANCEL) }, tint = RaahiRed)
        }
        "ARRIVED" -> RaahiPrimaryButton("Start work", onClick = vm::startWork, loading = acting)
        "IN_PROGRESS" -> RaahiPrimaryButton("Work completed", onClick = { onDialog(JobDialog.WORK_DONE) }, loading = acting, container = RaahiGreen)
        "WORK_DONE" -> InfoCard("Waiting for the customer to confirm completion.", RaahiAmber)
        "COMPLETED" -> {
            InfoCard(
                buildString {
                    append("Job complete.")
                    job.finalAmount?.let { append(" Customer paid you ₹${it.toInt()}${job.paymentMode?.let { m -> " ($m)" } ?: ""}.") }
                    job.commissionAmount?.takeIf { it > 0 }?.let { append(" Raahi commission ₹${"%.2f".format(it)} is due — settle it to keep accepting jobs.") }
                },
                RaahiGreen,
            )
            Spacer(Modifier.height(12.dp))
            RaahiPrimaryButton("Back to dashboard", onClick = onDone)
        }
        "CANCELLED", "EXPIRED" -> {
            CancellationResultCard(job = job, isHelper = true, onDone = onDone)
        }
    }
}

@Composable
private fun StepperCard(job: JobDto) {
    if (job.status == "CANCELLED" || job.status == "EXPIRED") {
        InfoCard(if (job.status == "EXPIRED") "Expired" else "Cancelled", RaahiRed)
        return
    }
    val current = STEPS.indexOf(job.status).coerceAtLeast(0)
    GlassCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp)) {
            STEPS.forEachIndexed { i, step ->
                val done = i < current || (job.status == "COMPLETED")
                val active = i == current && job.status != "COMPLETED"
                val tint = when {
                    done -> RaahiGreen
                    active -> RaahiOrange
                    else -> RaahiTextFaint
                }
                Row(Modifier.padding(vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(12.dp).background(tint, CircleShape))
                    Spacer(Modifier.width(12.dp))
                    Text(
                        STEP_LABELS[step] ?: step,
                        color = if (done || active) RaahiText else RaahiTextFaint,
                        fontSize = 13.sp,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                    )
                }
            }
            if (job.arrivalMethod != null && job.status != "PENDING" && job.status != "MATCHED" && job.status != "EN_ROUTE") {
                Spacer(Modifier.height(4.dp))
                Text("Arrival verified by ${job.arrivalMethod.replace("_", " + ")}", color = RaahiTextDim, fontSize = 11.sp)
            }
        }
    }
}

@Composable
private fun JobDetailsCard(job: JobDto) {
    GlassCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(18.dp)) {
            DetailRow("Problem", PROBLEM_TYPES.firstOrNull { it.id == job.problemType }?.label ?: job.problemType)
            if (!job.problemDesc.isNullOrBlank()) DetailRow("Description", job.problemDesc)
            DetailRow("Offer", "₹${job.rewardAmount.toInt()} cash to helper")
            if (job.finalAmount != null) DetailRow("Final amount", "₹${job.finalAmount.toInt()}${job.paymentMode?.let { " · $it" } ?: ""}")
            DetailRow("Job ID", "#${job.id.take(8).uppercase()}")
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
        Text(label, color = RaahiTextDim, fontSize = 12.sp)
        Spacer(Modifier.weight(1f))
        Text(value, color = RaahiText, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun OtherPartyCard(name: String, phone: String?, rating: Double?, helps: Int?, label: String) {
    val context = LocalContext.current
    GlassCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(18.dp)) {
            Text(label, color = RaahiTextFaint, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.6.sp)
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(50.dp).background(RaahiSelectionBg, CircleShape), contentAlignment = Alignment.Center) {
                    Text(name.firstOrNull()?.uppercaseChar()?.toString() ?: "?", color = RaahiOrange, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(name, color = RaahiText, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    if (rating != null && helps != null) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Star, contentDescription = null, tint = RaahiAmber, modifier = Modifier.size(13.dp))
                            Text(" ${"%.1f".format(rating)} · $helps helps", color = RaahiTextDim, fontSize = 12.sp)
                        }
                    }
                    if (!phone.isNullOrBlank()) Text(phone, color = RaahiTextDim, fontSize = 11.sp)
                }
                if (!phone.isNullOrBlank()) {
                    Box(
                        Modifier
                            .size(38.dp)
                            .background(RaahiGreen.copy(alpha = 0.14f), CircleShape)
                            .clickable { runCatching { context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone"))) } },
                        contentAlignment = Alignment.Center,
                    ) { Icon(Icons.Filled.Call, contentDescription = "Call", tint = RaahiGreen, modifier = Modifier.size(18.dp)) }
                }
            }
        }
    }
}

@Composable
private fun InfoCard(text: String, tint: Color) {
    Row(
        Modifier
            .fillMaxWidth()
            .background(tint.copy(alpha = 0.10f), RaahiShapeMedium)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(12.dp))
        Text(text, color = RaahiText, fontSize = 13.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun ArrivalCard(acting: Boolean, onArrive: (String?) -> Unit) {
    var otp by remember { mutableStateOf("") }
    GlassCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp)) {
            Text("Arrived at the location?", color = RaahiText, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            Spacer(Modifier.height(4.dp))
            Text(
                "We confirm arrival with your GPS position. If GPS is weak, enter the arrival code the customer shows you.",
                color = RaahiTextDim,
                fontSize = 12.sp,
            )
            Spacer(Modifier.height(12.dp))
            RaahiTextField(
                value = otp,
                onValueChange = { if (it.length <= 6) otp = it.filter(Char::isDigit) },
                placeholder = "Arrival code (optional)",
                keyboardType = KeyboardType.Number,
            )
            Spacer(Modifier.height(12.dp))
            RaahiPrimaryButton("I've arrived", onClick = { onArrive(otp.ifBlank { null }) }, loading = acting)
        }
    }
}

@Composable
private fun TextPromptDialog(
    title: String,
    body: String,
    hint: String,
    confirm: String,
    dismiss: String,
    required: Boolean,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var text by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = RaahiBg2,
        title = { Text(title, color = RaahiText, fontWeight = FontWeight.Bold) },
        text = {
            Column {
                Text(body, color = RaahiTextDim, fontSize = 13.sp)
                Spacer(Modifier.height(12.dp))
                RaahiTextField(value = text, onValueChange = { if (it.length <= 500) text = it }, placeholder = hint, singleLine = false, minLines = 2)
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(text.trim()) }, enabled = !required || text.isNotBlank()) {
                Text(confirm, color = RaahiOrange, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(dismiss, color = RaahiTextDim) } },
    )
}

@Composable
private fun WorkDoneDialog(suggested: Double, onConfirm: (Double?, String) -> Unit, onDismiss: () -> Unit) {
    var amount by remember { mutableStateOf(suggested.toInt().toString()) }
    var mode by remember { mutableStateOf("CASH") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = RaahiBg2,
        title = { Text("Work completed", color = RaahiText, fontWeight = FontWeight.Bold) },
        text = {
            Column {
                Text("Enter what the customer pays you. Raahi never holds this money — the customer pays you directly.", color = RaahiTextDim, fontSize = 13.sp)
                Spacer(Modifier.height(12.dp))
                RaahiTextField(
                    value = amount,
                    onValueChange = { if (it.length <= 6) amount = it.filter(Char::isDigit) },
                    placeholder = "Final amount",
                    keyboardType = KeyboardType.Number,
                    prefix = "₹ ",
                )
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    RaahiChip("Cash", active = mode == "CASH") { mode = "CASH" }
                    RaahiChip("UPI", active = mode == "UPI") { mode = "UPI" }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(amount.toDoubleOrNull(), mode) }, enabled = amount.isNotBlank()) {
                Text("Send for confirmation", color = RaahiOrange, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Back", color = RaahiTextDim) } },
    )
}

@Composable
private fun CancellationReasonDialog(
    isHelper: Boolean,
    isEnRoute: Boolean,
    onConfirm: (reason: String, reasonCode: String) -> Unit,
    onDismiss: () -> Unit,
) {
    val reasons = if (isHelper) listOf(
        "VEHICLE_EMERGENCY" to "Vehicle issue / Breakdown",
        "UNSAFE_CONDITIONS" to "Unsafe conditions / Road hazard",
        "CUSTOMER_UNREACHABLE" to "Customer unreachable / No response",
        "INCORRECT_LOCATION" to "Incorrect or inaccessible location",
        "HELPER_CANCELLED" to "Unable to assist at this time",
        "OTHER" to "Other reason",
    ) else listOf(
        "CUSTOMER_CANCELLED" to "Change of plans / No longer needed",
        "CUSTOMER_CANCELLED" to "Found alternate help",
        "CUSTOMER_CANCELLED" to "Helper taking too long",
        "INCORRECT_LOCATION" to "Entered incorrect location / address",
        "VEHICLE_EMERGENCY" to "Emergency resolved",
        "OTHER" to "Other reason",
    )

    var selectedIndex by remember { mutableIntStateOf(0) }
    var explanation by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = RaahiBg2,
        title = {
            Text(
                if (isHelper) "Cancel Roadside Job?" else "Cancel Help Request?",
                color = RaahiText,
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                if (isEnRoute && !isHelper) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .background(RaahiAmber.copy(alpha = 0.12f), RaahiShapeMedium)
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "Helper is already en route. Raahi's En-Route Protection Policy applies to reimburse verified travel expenses.",
                            color = RaahiAmber,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                } else if (isHelper) {
                    Text(
                        "Vehicle emergencies and hazardous conditions are exempt from reliability penalties.",
                        color = RaahiTextDim,
                        fontSize = 12.sp,
                    )
                    Spacer(Modifier.height(10.dp))
                }

                Text("Select cancellation reason:", color = RaahiText, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(8.dp))

                reasons.forEachIndexed { i, (_, label) ->
                    val selected = i == selectedIndex
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .background(
                                if (selected) RaahiOrange.copy(alpha = 0.14f) else Color.Transparent,
                                RaahiShapeSmall,
                            )
                            .clickable { selectedIndex = i }
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            Modifier
                                .size(14.dp)
                                .background(if (selected) RaahiOrange else RaahiTextFaint, CircleShape)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            label,
                            color = if (selected) RaahiOrange else RaahiText,
                            fontSize = 12.5.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))
                RaahiTextField(
                    value = explanation,
                    onValueChange = { if (it.length <= 250) explanation = it },
                    placeholder = "Additional explanation (optional)",
                    singleLine = false,
                    minLines = 2,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val (code, label) = reasons[selectedIndex]
                val fullReason = if (explanation.isNotBlank()) "$label: ${explanation.trim()}" else label
                onConfirm(fullReason, code)
            }) {
                Text("Confirm Cancellation", color = RaahiRed, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Keep Job", color = RaahiTextDim)
            }
        },
    )
}

@Composable
private fun CancellationResultCard(job: JobDto, isHelper: Boolean, onDone: () -> Unit) {
    GlassCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = RaahiRed, modifier = Modifier.size(24.dp))
                Spacer(Modifier.width(10.dp))
                Text(
                    if (job.status == "EXPIRED") "Request Expired" else "Request Cancelled",
                    color = RaahiText,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                )
            }

            if (!job.cancellationReasonCode.isNullOrBlank() || !job.cancellationStage.isNullOrBlank()) {
                Spacer(Modifier.height(12.dp))
                val reasonTitle = when (job.cancellationReasonCode) {
                    "VEHICLE_EMERGENCY" -> "Vehicle Issue / Emergency"
                    "UNSAFE_CONDITIONS" -> "Unsafe / Hazardous Conditions"
                    "CUSTOMER_UNREACHABLE" -> "Customer Unreachable"
                    "INCORRECT_LOCATION" -> "Incorrect Location"
                    "CUSTOMER_CANCELLED" -> "Cancelled by Customer"
                    "HELPER_CANCELLED" -> "Cancelled by Helper"
                    else -> job.cancellationReasonCode ?: "Cancelled"
                }
                DetailRow("Reason", reasonTitle)
                if (!job.cancellationStage.isNullOrBlank()) {
                    DetailRow("Stage", if (job.cancellationStage == "EN_ROUTE") "En-Route Travel" else "Pre-Dispatch")
                }
            }

            if (job.travelLossStatus != null) {
                Spacer(Modifier.height(14.dp))
                val badgeColor = when (job.travelLossStatus) {
                    "ADMIN_APPROVED" -> RaahiGreen
                    "ELIGIBLE_PENDING_REVIEW" -> RaahiAmber
                    "REJECTED" -> RaahiRed
                    else -> RaahiTextDim
                }
                val badgeText = when (job.travelLossStatus) {
                    "ADMIN_APPROVED" -> {
                        if (job.payoutStatus == "PAID") "Reimbursement Paid: ₹${job.travelLossApproved?.toInt() ?: 0}"
                        else "Approved by Admin (₹${job.travelLossApproved?.toInt() ?: 0} approved, settlement pending)"
                    }
                    "ELIGIBLE_PENDING_REVIEW" -> "Pending Admin Review (₹${job.travelLossEstimate?.toInt() ?: 0} est.)"
                    "REJECTED" -> "Reimbursement Claim Rejected"
                    "NOT_ELIGIBLE" -> "Travel Reimbursement Ineligible"
                    else -> "Travel Protection Evaluated"
                }

                Row(
                    Modifier
                        .fillMaxWidth()
                        .background(badgeColor.copy(alpha = 0.12f), RaahiShapeMedium)
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(8.dp).background(badgeColor, CircleShape))
                    Spacer(Modifier.width(8.dp))
                    Text(badgeText, color = badgeColor, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                }

                if (job.travelDistanceKm != null && job.travelDistanceKm > 0) {
                    Spacer(Modifier.height(8.dp))
                    Text("${job.travelDistanceKm} km verified travel distance", color = RaahiTextDim, fontSize = 11.5.sp)
                }

                if (!job.travelLossNotes.isNullOrBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        when (job.travelLossStatus) {
                            "REJECTED" -> "Decision: ${job.travelLossNotes}"
                            "ADMIN_APPROVED" -> "Admin Note: ${job.travelLossNotes}"
                            else -> job.travelLossNotes
                        },
                        color = RaahiTextDim,
                        fontSize = 11.5.sp,
                        lineHeight = 16.sp,
                    )
                }

                Spacer(Modifier.height(8.dp))
                Text(
                    if (isHelper) "Under Raahi's Roadside Assistance Cancellation Policy, travel-loss claims are reviewed by support admins. Payout settlement is processed separately upon review approval."
                    else "Under Raahi's Roadside Assistance Protection Policy, helper dispatch costs are covered by Raahi's protection fund. No late cancellation fee has been charged to your account.",
                    color = RaahiTextDim,
                    fontSize = 11.5.sp,
                    lineHeight = 16.sp,
                )
            } else if (job.status == "CANCELLED") {
                Spacer(Modifier.height(8.dp))
                Text("This roadside assistance request was closed before travel was incurred.", color = RaahiTextDim, fontSize = 12.sp)
            }

            Spacer(Modifier.height(16.dp))
            RaahiPrimaryButton(if (isHelper) "Back to Dashboard" else "Back to Home", onClick = onDone)
        }
    }
}

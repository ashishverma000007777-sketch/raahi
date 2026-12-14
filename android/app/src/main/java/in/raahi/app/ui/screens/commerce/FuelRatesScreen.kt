package `in`.raahi.app.ui.screens.commerce

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import `in`.raahi.app.data.CommerceRepository
import `in`.raahi.app.network.FuelRateDto
import `in`.raahi.app.network.toUserFriendlyMessage
import `in`.raahi.app.ui.theme.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.inject.Inject

sealed class FuelUiState {
    data object Loading : FuelUiState()
    data class Loaded(val rates: List<FuelRateDto>) : FuelUiState()
    data class Error(val message: String) : FuelUiState()
}

@HiltViewModel
class FuelRatesViewModel @Inject constructor(
    private val repository: CommerceRepository,
) : ViewModel() {
    private val _state = MutableStateFlow<FuelUiState>(FuelUiState.Loading)
    val state: StateFlow<FuelUiState> = _state.asStateFlow()

    init { refresh() }

    fun refresh(forceRefresh: Boolean = false) {
        _state.value = FuelUiState.Loading
        viewModelScope.launch {
            runCatching { repository.fuelRates(forceRefresh = forceRefresh) }
                .onSuccess { list ->
                    val uniqueRates = list.distinctBy { it.state.trim().lowercase(Locale.ENGLISH) }
                    _state.value = FuelUiState.Loaded(uniqueRates)
                }
                .onFailure { e ->
                    _state.value = FuelUiState.Error(
                        e.toUserFriendlyMessage("Could not load fuel rates. Check your connection.")
                    )
                }
        }
    }
}

@Composable
fun FuelRatesScreen(onBack: () -> Unit, viewModel: FuelRatesViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsState()

    Surface(modifier = Modifier.fillMaxSize(), color = RaahiBg) {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = RaahiText)
                }
                Text(
                    "Fuel Rates",
                    color = RaahiText,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { viewModel.refresh(forceRefresh = true) }) {
                    Icon(Icons.Filled.Refresh, contentDescription = "Refresh live rates", tint = RaahiText)
                }
            }

            when (val s = state) {
                is FuelUiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = RaahiPrimaryTeal)
                }
                is FuelUiState.Error -> Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(s.message, color = RaahiTextDim)
                        Spacer(Modifier.height(12.dp))
                        Button(
                            onClick = { viewModel.refresh(forceRefresh = true) },
                            colors = ButtonDefaults.buttonColors(containerColor = RaahiPrimaryTeal)
                        ) { Text("Retry") }
                    }
                }
                is FuelUiState.Loaded -> LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(
                        items = s.rates,
                        key = { it.state.trim().lowercase(Locale.ENGLISH) }
                    ) { rate -> FuelRateCard(rate) }
                }
            }
        }
    }
}

@Composable
private fun FuelRateCard(rate: FuelRateDto) {
    val isLive = rate.source == "LIVE_FEED"
    Column(
        Modifier
            .fillMaxWidth()
            .background(RaahiGlass, RoundedCornerShape(18.dp))
            .border(1.dp, RaahiBorderSoft, RoundedCornerShape(18.dp))
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(rate.state, color = RaahiText, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            if (isLive) {
                Row(
                    modifier = Modifier
                        .background(Color(0xFF0E2236), RoundedCornerShape(6.dp))
                        .border(1.dp, Color(0xFF1D4366), RoundedCornerShape(6.dp))
                        .padding(horizontal = 7.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Box(Modifier.size(6.dp).clip(CircleShape).background(RaahiHudCyan))
                    Text("LIVE", color = RaahiHudCyan, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
            RateColumn("Petrol", rate.petrol)
            RateColumn("Diesel", rate.diesel)
            rate.cng?.let { RateColumn("CNG", it) }
        }
        Spacer(Modifier.height(8.dp))
        Text("Updated: ${formatFuelUpdatedAt(rate.updatedAt)}", color = RaahiTextDim, fontSize = 11.sp)
    }
}

private fun formatFuelUpdatedAt(iso: String?): String {
    if (iso.isNullOrBlank()) return "Just now"
    return runCatching {
        val instant = Instant.parse(iso)
        DateTimeFormatter.ofPattern("d MMM yyyy, hh:mm a", Locale.ENGLISH)
            .withZone(ZoneId.systemDefault())
            .format(instant)
    }.getOrElse { iso.take(10) }
}

@Composable
private fun RateColumn(label: String, value: Double) {
    Column {
        Text(label, color = RaahiTextDim, fontSize = 11.sp)
        Text("₹%.2f".format(value), color = RaahiPriceText, fontWeight = FontWeight.Bold, fontSize = 15.sp)
    }
}

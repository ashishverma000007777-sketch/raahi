package `in`.raahi.app.ui.screens.notifications

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import `in`.raahi.app.data.HomeRepository
import `in`.raahi.app.data.AuthRepository
import `in`.raahi.app.network.NotificationDto
import `in`.raahi.app.network.toUserFriendlyMessage
import `in`.raahi.app.ui.theme.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import javax.inject.Inject

sealed class NotificationsState {
    data object Loading : NotificationsState()
    data class Loaded(val items: List<NotificationDto>) : NotificationsState()
    data class Error(val message: String) : NotificationsState()
}

@HiltViewModel
class NotificationsViewModel @Inject constructor(
    private val repository: HomeRepository,
    private val authRepository: AuthRepository,
) : ViewModel() {
    private val _state = MutableStateFlow<NotificationsState>(NotificationsState.Loading)
    val state: StateFlow<NotificationsState> = _state.asStateFlow()

    init { load() }

    fun load() {
        if (!authRepository.hasAuthToken()) return
        _state.value = NotificationsState.Loading
        viewModelScope.launch {
            runCatching { repository.notifications() }
                .onSuccess { list ->
                    _state.value = NotificationsState.Loaded(list)
                    // Opening the inbox counts as seeing everything in it; Home's badge refreshes on resume.
                    if (list.any { !it.read }) runCatching { repository.markAllNotificationsRead() }
                }
                .onFailure { _state.value = NotificationsState.Error(it.toUserFriendlyMessage("Could not load notifications. Check your connection.")) }
        }
    }
}

@Composable
fun NotificationsScreen(onBack: () -> Unit, viewModel: NotificationsViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsState()
    Surface(modifier = Modifier.fillMaxSize(), color = RaahiBg) {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, contentDescription = "Back", tint = RaahiText) }
                Text("Notifications", color = RaahiText, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            }
            when (val s = state) {
                NotificationsState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = RaahiOrange) }
                is NotificationsState.Error -> Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(s.message, color = RaahiTextDim)
                        Spacer(Modifier.height(12.dp))
                        Button(onClick = viewModel::load, colors = ButtonDefaults.buttonColors(containerColor = RaahiOrange)) { Text("Retry") }
                    }
                }
                is NotificationsState.Loaded ->
                    if (s.items.isEmpty()) Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                        Text("No notifications yet", color = RaahiTextDim)
                    } else LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                        items(s.items, key = { it.id }) { n ->
                            Column(
                                Modifier
                                    .fillMaxWidth()
                                    .background(
                                        if (n.read) RaahiGlass
                                        else if (RaahiIsDark) Color(0xFF1F1915) else Color(0xFFFFF5F0),
                                        RaahiShapeMedium
                                    )
                                    .border(
                                        1.dp,
                                        if (n.read) RaahiBorderSoft
                                        else RaahiSelectionBorder,
                                        RaahiShapeMedium
                                    )
                                    .padding(horizontal = 15.dp, vertical = 14.dp),
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        n.title,
                                        modifier = Modifier.weight(1f),
                                        color = RaahiText,
                                        fontWeight = if (n.read) FontWeight.Medium else FontWeight.Bold,
                                        fontSize = 14.sp
                                    )
                                    if (!n.read) {
                                        Box(
                                            Modifier
                                                .padding(start = 8.dp)
                                                .size(8.dp)
                                                .background(RaahiOrange, androidx.compose.foundation.shape.CircleShape)
                                        )
                                    }
                                }
                                Spacer(Modifier.height(5.dp))
                                Text(n.body, color = RaahiTextDim, fontSize = 12.sp, lineHeight = 18.sp)
                                Spacer(Modifier.height(8.dp))
                                Text(formatWhen(n.createdAt), color = RaahiTextFaint, fontSize = 10.sp)
                            }
                        }
                    }
            }
        }
    }
}

private fun formatWhen(iso: String): String =
    runCatching { DateTimeFormatter.ofPattern("d MMM, h:mm a").withZone(ZoneId.systemDefault()).format(Instant.parse(iso)) }.getOrDefault(iso)

package `in`.raahi.app.ui.screens.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import `in`.raahi.app.data.AuthRepository
import `in`.raahi.app.data.EmergencyContact
import `in`.raahi.app.data.EmergencyContactsManager
import `in`.raahi.app.network.UserDto
import `in`.raahi.app.network.toUserFriendlyMessage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed class ProfileSetupState {
    data object Editing : ProfileSetupState()
    data object Saving : ProfileSetupState()
    data object Saved : ProfileSetupState()
    data class Error(val message: String) : ProfileSetupState()
}

@HiltViewModel
class ProfileSetupViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val emergencyContactsManager: EmergencyContactsManager,
) : ViewModel() {

    private val _state = MutableStateFlow<ProfileSetupState>(ProfileSetupState.Editing)
    val state: StateFlow<ProfileSetupState> = _state.asStateFlow()

    // Populated for the "edit existing profile" entry point (from the new Profile screen) so
    // the form starts with the user's real current values instead of blank fields — leaving
    // it blank there risked a blank vehicle field being saved as a real null, wiping out
    // whatever vehicle info was already on file. Stays null (unused) for first-time setup.
    private val _prefill = MutableStateFlow<UserDto?>(null)
    val prefill: StateFlow<UserDto?> = _prefill.asStateFlow()

    fun loadForEdit() {
        if (!authRepository.hasAuthToken()) return
        viewModelScope.launch {
            runCatching { authRepository.currentUser() }.onSuccess { _prefill.value = it }
        }
    }

    fun save(
        name: String,
        role: String,
        agencyName: String? = null,
        emergencyName: String? = null,
        emergencyPhone: String? = null,
        vehicleType: String? = null,
        vehicleReg: String? = null,
    ) {
        if (!authRepository.hasAuthToken()) return
        if (name.isBlank()) {
            _state.value = ProfileSetupState.Error("Please enter your name")
            return
        }
        val cleanEmergencyPhone = emergencyPhone?.trim().orEmpty()
        val cleanEmergencyName = emergencyName?.trim().orEmpty()
        _state.value = ProfileSetupState.Saving
        viewModelScope.launch {
            runCatching {
                val existing = _prefill.value
                authRepository.updateProfile(
                    name = name.trim(),
                    vehicleType = vehicleType?.trim()?.ifBlank { null } ?: existing?.vehicleType,
                    vehicleReg = vehicleReg?.trim()?.ifBlank { null } ?: existing?.vehicleReg,
                    role = role.trim().ifBlank { null },
                    agencyName = agencyName?.trim()?.ifBlank { null },
                )
                if (cleanEmergencyPhone.isNotBlank()) {
                    val existingContacts = emergencyContactsManager.contacts.first()
                    val normalizedNew = cleanEmergencyPhone.filter(Char::isDigit).takeLast(10)
                    val alreadyExists = existingContacts.any {
                        it.phone.filter(Char::isDigit).takeLast(10) == normalizedNew && normalizedNew.isNotEmpty()
                    }
                    if (!alreadyExists) {
                        emergencyContactsManager.add(
                            EmergencyContact(
                                name = cleanEmergencyName.ifBlank { "Emergency Contact" },
                                phone = cleanEmergencyPhone,
                            )
                        )
                    }
                }
            }.onSuccess {
                _state.value = ProfileSetupState.Saved
            }.onFailure { e ->
                _state.value = ProfileSetupState.Error(e.toUserFriendlyMessage("Could not update profile."))
            }
        }
    }

    fun saveRoleOnly(role: String, onDone: () -> Unit) {
        if (!authRepository.hasAuthToken()) {
            onDone()
            return
        }
        viewModelScope.launch {
            runCatching {
                authRepository.updateProfile(
                    name = null,
                    vehicleType = null,
                    vehicleReg = null,
                    role = role.trim().ifBlank { null },
                    agencyName = null,
                )
            }
            onDone()
        }
    }
}


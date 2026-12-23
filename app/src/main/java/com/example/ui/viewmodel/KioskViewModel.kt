package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.KioskOptions
import com.example.data.OrganizationProfile
import com.example.data.VolunteerRepository
import com.example.data.VolunteerSubmission
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class KioskUiState(
    val firstName: String = "",
    val phoneNumber: String = "",
    val selectedDays: Set<String> = emptySet(),
    val selectedTimes: Set<String> = emptySet(),
    val selectedSkills: Set<String> = emptySet(),
    val notes: String = "",
    val firstNameError: String? = null,
    val phoneError: String? = null,
    val availabilityError: String? = null,
    val submitError: String? = null,
    val isSubmitting: Boolean = false,
    val submittedVolunteer: VolunteerSubmission? = null,
    val whatsappShared: Boolean = false
)

@OptIn(ExperimentalCoroutinesApi::class)
class KioskViewModel(
    private val organizationUid: String,
    private val repository: VolunteerRepository
) : ViewModel() {

    private val _sessionActive = MutableStateFlow(true)

    private val _uiState = MutableStateFlow(KioskUiState())
    val uiState: StateFlow<KioskUiState> = _uiState.asStateFlow()

    val organizationProfile: StateFlow<OrganizationProfile?> =
        _sessionActive
            .flatMapLatest { active ->
                if (!active) {
                    emptyFlow()
                } else {
                    repository.observeOrganization(organizationUid)
                        .catch { error ->
                            val firestoreError = generateSequence(error) { it.cause }
                                .filterIsInstance<FirebaseFirestoreException>()
                                .firstOrNull()
                            if (firestoreError == null && error is CancellationException) throw error
                            emit(null)
                        }
                }
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = null
            )

    fun prepareForSignOut() {
        _sessionActive.value = false
    }

    fun onFirstNameChange(value: String) {
        _uiState.update {
            it.copy(
                firstName = value.take(60),
                firstNameError = null,
                submitError = null
            )
        }
    }

    fun onPhoneChange(value: String) {
        val filtered = value.filter { it.isDigit() || it in "+- ()" }.take(30)
        _uiState.update {
            it.copy(
                phoneNumber = filtered,
                phoneError = null,
                submitError = null
            )
        }
    }

    fun toggleDay(day: String) {
        _uiState.update { current ->
            val updated = current.selectedDays.toMutableSet()
            if (!updated.add(day)) updated.remove(day)
            current.copy(
                selectedDays = updated,
                availabilityError = null,
                submitError = null
            )
        }
    }

    fun applyWeekdaysPreset() {
        _uiState.update { current ->
            val allSelected = KioskOptions.weekdays.all { it in current.selectedDays }
            val updated = current.selectedDays.toMutableSet()
            if (allSelected) {
                updated.removeAll(KioskOptions.weekdays.toSet())
            } else {
                updated.addAll(KioskOptions.weekdays)
            }
            current.copy(
                selectedDays = updated,
                availabilityError = null,
                submitError = null
            )
        }
    }

    fun applyWeekendsPreset() {
        _uiState.update { current ->
            val allSelected = KioskOptions.weekends.all { it in current.selectedDays }
            val updated = current.selectedDays.toMutableSet()
            if (allSelected) {
                updated.removeAll(KioskOptions.weekends.toSet())
            } else {
                updated.addAll(KioskOptions.weekends)
            }
            current.copy(
                selectedDays = updated,
                availabilityError = null,
                submitError = null
            )
        }
    }

    fun toggleTimeSlot(slot: String) {
        _uiState.update { current ->
            val updated = current.selectedTimes.toMutableSet()
            if (!updated.add(slot)) updated.remove(slot)
            current.copy(
                selectedTimes = updated,
                availabilityError = null,
                submitError = null
            )
        }
    }

    fun toggleSkill(skill: String) {
        _uiState.update { current ->
            val updated = current.selectedSkills.toMutableSet()
            if (!updated.add(skill)) updated.remove(skill)
            current.copy(selectedSkills = updated)
        }
    }

    fun onNotesChange(value: String) {
        _uiState.update { it.copy(notes = value.take(500)) }
    }

    fun submitSignup() {
        val current = _uiState.value
        if (current.isSubmitting) return

        val firstNameTrimmed = current.firstName.trim()
        val phoneTrimmed = current.phoneNumber.trim()
        val phoneDigits = phoneTrimmed.count { it.isDigit() }

        val firstNameErr = if (firstNameTrimmed.isEmpty()) "required" else null
        val phoneErr = if (phoneDigits < 7) "invalid" else null
        val availErr = if (current.selectedDays.isEmpty() && current.selectedTimes.isEmpty()) "required" else null

        if (firstNameErr != null || phoneErr != null || availErr != null) {
            _uiState.update {
                it.copy(
                    firstNameError = firstNameErr,
                    phoneError = phoneErr,
                    availabilityError = availErr
                )
            }
            return
        }

        _uiState.update { it.copy(isSubmitting = true, submitError = null) }
        val orderedDays = KioskOptions.allDays.filter { it in current.selectedDays }
        val orderedTimes = KioskOptions.timeSlots.filter { it in current.selectedTimes }
        val orderedSkills = KioskOptions.skills.filter { it in current.selectedSkills }

        viewModelScope.launch {
            val result = repository.submitVolunteer(
                firstName = firstNameTrimmed,
                phoneNumber = phoneTrimmed,
                availabilityDays = orderedDays,
                availabilityTimes = orderedTimes,
                skills = orderedSkills,
                notes = current.notes
            )
            result.onSuccess { submission ->
                _uiState.update {
                    it.copy(
                        isSubmitting = false,
                        submittedVolunteer = submission,
                        whatsappShared = false,
                        submitError = null
                    )
                }
            }.onFailure { error ->
                _uiState.update {
                    it.copy(
                        isSubmitting = false,
                        submitError = error.localizedMessage ?: "Failed to save signup"
                    )
                }
            }
        }
    }

    fun markSharedToWhatsApp() {
        val submitted = _uiState.value.submittedVolunteer ?: return
        _uiState.update { it.copy(whatsappShared = true) }
        if (submitted.id.isNotBlank()) {
            viewModelScope.launch {
                repository.markWhatsappShared(submitted.id)
            }
        }
    }

    fun resetForNextVolunteer() {
        _uiState.value = KioskUiState()
    }
}

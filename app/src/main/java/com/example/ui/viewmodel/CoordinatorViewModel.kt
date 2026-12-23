package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CoordinatorPrefsStore
import com.example.data.OrganizationProfile
import com.example.data.UiState
import com.example.data.VolunteerRepository
import com.example.data.VolunteerStatus
import com.example.data.VolunteerSubmission
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class PinGateMode {
    LOADING,
    CREATE,
    CONFIRM,
    UNLOCK,
    CHANGE_CREATE,
    CHANGE_CONFIRM,
    UNLOCKED
}

enum class VolunteerFilter(val labelResName: String) {
    ALL("all"),
    PENDING("pending"),
    REVIEWED("reviewed"),
    ADDED("added")
}

data class DashboardStats(
    val total: Int = 0,
    val pending: Int = 0,
    val added: Int = 0
)

data class PinUiState(
    val mode: PinGateMode = PinGateMode.LOADING,
    val enteredDigits: String = "",
    val pendingNewPin: String = "",
    val errorKey: String? = null,
    val infoKey: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class CoordinatorViewModel(
    private val organizationUid: String,
    private val repository: VolunteerRepository,
    private val prefsStore: CoordinatorPrefsStore
) : ViewModel() {

    private val _sessionActive = MutableStateFlow(true)
    private val _retryTrigger = MutableStateFlow(0)

    private val _pinState = MutableStateFlow(PinUiState())
    val pinState: StateFlow<PinUiState> = _pinState.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedFilter = MutableStateFlow(VolunteerFilter.ALL)
    val selectedFilter: StateFlow<VolunteerFilter> = _selectedFilter.asStateFlow()

    private val _selectedVolunteerId = MutableStateFlow<String?>(null)
    val selectedVolunteerId: StateFlow<String?> = _selectedVolunteerId.asStateFlow()

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    private val _isSavingSettings = MutableStateFlow(false)
    val isSavingSettings: StateFlow<Boolean> = _isSavingSettings.asStateFlow()

    val organizationProfile: StateFlow<OrganizationProfile?> =
        combine(_sessionActive, _retryTrigger) { active, _ -> active }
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

    val volunteersState: StateFlow<UiState<List<VolunteerSubmission>>> =
        combine(_sessionActive, _retryTrigger) { active, _ -> active }
            .flatMapLatest { active ->
                if (!active) {
                    emptyFlow()
                } else {
                    repository.observeVolunteers(organizationUid)
                        .map<List<VolunteerSubmission>, UiState<List<VolunteerSubmission>>> {
                            UiState.Success(it)
                        }
                        .onStart { emit(UiState.Loading) }
                        .catch { error ->
                            val firestoreError = generateSequence(error) { it.cause }
                                .filterIsInstance<FirebaseFirestoreException>()
                                .firstOrNull()
                            if (firestoreError == null && error is CancellationException) throw error
                            val rootError = firestoreError ?: error
                            if (_sessionActive.value) {
                                emit(
                                    UiState.Error(
                                        rootError.message ?: "Could not load volunteer submissions"
                                    )
                                )
                            }
                        }
                }
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    fun retryLoading() {
        _retryTrigger.update { it + 1 }
    }

    fun prepareForSignOut() {
        _sessionActive.value = false
        _selectedVolunteerId.value = null
    }

    val stats: StateFlow<DashboardStats> = volunteersState
        .map { state ->
            when (state) {
                is UiState.Success -> {
                    val items = state.data
                    DashboardStats(
                        total = items.size,
                        pending = items.count { it.parsedStatus == VolunteerStatus.PENDING },
                        added = items.count { it.parsedStatus == VolunteerStatus.ADDED_TO_GROUP }
                    )
                }
                else -> DashboardStats()
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = DashboardStats()
        )

    val filteredVolunteers: StateFlow<UiState<List<VolunteerSubmission>>> = combine(
        volunteersState,
        _searchQuery,
        _selectedFilter
    ) { state, query, filter ->
        when (state) {
            UiState.Loading -> UiState.Loading
            is UiState.Error -> state
            is UiState.Success -> {
                val trimmed = query.trim().lowercase()
                val matches = state.data.filter { item ->
                    val statusMatch = when (filter) {
                        VolunteerFilter.ALL -> true
                        VolunteerFilter.PENDING -> item.parsedStatus == VolunteerStatus.PENDING
                        VolunteerFilter.REVIEWED -> item.parsedStatus == VolunteerStatus.REVIEWED
                        VolunteerFilter.ADDED -> item.parsedStatus == VolunteerStatus.ADDED_TO_GROUP
                    }
                    val queryMatch = trimmed.isEmpty() ||
                        item.firstName.lowercase().contains(trimmed) ||
                        item.phoneNumber.lowercase().contains(trimmed) ||
                        item.skills.any { it.lowercase().contains(trimmed) } ||
                        item.notes.lowercase().contains(trimmed)
                    statusMatch && queryMatch
                }
                UiState.Success(matches)
            }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = UiState.Loading
    )

    init {
        refreshPinMode()
    }

    private fun refreshPinMode() {
        viewModelScope.launch {
            val hasPin = prefsStore.hasPinConfigured.first()
            _pinState.value = PinUiState(
                mode = if (hasPin) PinGateMode.UNLOCK else PinGateMode.CREATE
            )
        }
    }

    fun onPinDigitPressed(digit: String) {
        val current = _pinState.value
        if (current.enteredDigits.length >= 4 || current.mode == PinGateMode.LOADING || current.mode == PinGateMode.UNLOCKED) {
            return
        }
        val nextDigits = current.enteredDigits + digit
        _pinState.update { it.copy(enteredDigits = nextDigits, errorKey = null, infoKey = null) }
        if (nextDigits.length == 4) {
            processCompletePin(nextDigits, current.mode, current.pendingNewPin)
        }
    }

    fun onPinBackspace() {
        _pinState.update { current ->
            if (current.enteredDigits.isEmpty()) current
            else current.copy(enteredDigits = current.enteredDigits.dropLast(1), errorKey = null)
        }
    }

    private fun processCompletePin(pin: String, mode: PinGateMode, pendingPin: String) {
        viewModelScope.launch {
            when (mode) {
                PinGateMode.CREATE -> {
                    _pinState.value = PinUiState(
                        mode = PinGateMode.CONFIRM,
                        pendingNewPin = pin
                    )
                }
                PinGateMode.CONFIRM -> {
                    if (pin == pendingPin) {
                        prefsStore.savePin(pin)
                        _pinState.value = PinUiState(mode = PinGateMode.UNLOCKED)
                    } else {
                        _pinState.value = PinUiState(
                            mode = PinGateMode.CREATE,
                            errorKey = "mismatch"
                        )
                    }
                }
                PinGateMode.CHANGE_CREATE -> {
                    _pinState.value = PinUiState(
                        mode = PinGateMode.CHANGE_CONFIRM,
                        pendingNewPin = pin
                    )
                }
                PinGateMode.CHANGE_CONFIRM -> {
                    if (pin == pendingPin) {
                        prefsStore.savePin(pin)
                        _pinState.value = PinUiState(mode = PinGateMode.UNLOCKED)
                        _actionMessage.value = "PIN updated"
                    } else {
                        _pinState.value = PinUiState(
                            mode = PinGateMode.CHANGE_CREATE,
                            errorKey = "mismatch"
                        )
                    }
                }
                PinGateMode.UNLOCK -> {
                    val valid = prefsStore.verifyPin(pin)
                    if (valid) {
                        _pinState.value = PinUiState(mode = PinGateMode.UNLOCKED)
                    } else {
                        _pinState.value = PinUiState(
                            mode = PinGateMode.UNLOCK,
                            errorKey = "wrong"
                        )
                    }
                }
                PinGateMode.LOADING, PinGateMode.UNLOCKED -> Unit
            }
        }
    }

    fun startChangePin() {
        _pinState.value = PinUiState(mode = PinGateMode.CHANGE_CREATE)
    }

    fun cancelChangePin() {
        _pinState.value = PinUiState(mode = PinGateMode.UNLOCKED)
    }

    fun lockKiosk() {
        _selectedVolunteerId.value = null
        refreshPinMode()
    }

    fun resetPinAfterGoogleVerify() {
        viewModelScope.launch {
            prefsStore.clearPin()
            _pinState.value = PinUiState(
                mode = PinGateMode.CREATE,
                infoKey = "reset"
            )
        }
    }

    fun onSearchQueryChange(query: String) {
        _searchQuery.value = query
    }

    fun onFilterSelected(filter: VolunteerFilter) {
        _selectedFilter.value = filter
    }

    fun selectVolunteer(id: String?) {
        _selectedVolunteerId.value = id
    }

    fun clearActionMessage() {
        _actionMessage.value = null
    }

    fun updateStatus(volunteerId: String, newStatus: VolunteerStatus) {
        viewModelScope.launch {
            val result = repository.updateVolunteerStatus(volunteerId, newStatus)
            result.onSuccess {
                _actionMessage.value = "Marked as ${newStatus.label}"
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Could not update status"
            }
        }
    }

    fun deleteVolunteer(volunteerId: String) {
        viewModelScope.launch {
            val result = repository.deleteVolunteer(volunteerId)
            result.onSuccess {
                if (_selectedVolunteerId.value == volunteerId) {
                    _selectedVolunteerId.value = null
                }
                _actionMessage.value = "Submission removed"
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Could not remove submission"
            }
        }
    }

    fun saveOrganizationSettings(
        orgName: String,
        coordinatorWhatsApp: String,
        whatsappGroupName: String,
        onComplete: (Boolean) -> Unit
    ) {
        val cleanOrg = orgName.trim()
        if (cleanOrg.isEmpty()) {
            _actionMessage.value = "Organization name is required"
            onComplete(false)
            return
        }
        _isSavingSettings.value = true
        viewModelScope.launch {
            val result = repository.saveOrganization(
                orgName = cleanOrg,
                coordinatorWhatsApp = coordinatorWhatsApp,
                whatsappGroupName = whatsappGroupName
            )
            _isSavingSettings.value = false
            result.onSuccess {
                _actionMessage.value = "Organization settings saved"
                onComplete(true)
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Could not save settings"
                onComplete(false)
            }
        }
    }
}

package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.VolunteerActivism
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.VolunteerActivism
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.CoordinatorPrefsStore
import com.example.data.VolunteerRepository
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.signOutOrganization
import com.example.ui.coordinator.CoordinatorDashboardScreen
import com.example.ui.coordinator.PinGateScreen
import com.example.ui.kiosk.KioskSignupScreen
import com.example.ui.theme.GreenHandsTheme
import com.example.ui.viewmodel.CoordinatorViewModel
import com.example.ui.viewmodel.KioskViewModel
import com.example.ui.viewmodel.PinGateMode
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private enum class AppDestination {
    KIOSK,
    COORDINATOR
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            GreenHandsTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    GreenHandsRoot()
                }
            }
        }
    }
}

@Composable
private fun GreenHandsRoot() {
    val context = LocalContext.current
    val rootScope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        val uid = user.uid
        key(uid) {
            AuthenticatedAppShell(
                organizationUid = uid,
                userEmail = user.email,
                onPerformSignOut = {
                    signOutOrganization(credentialManager, rootScope)
                }
            )
        }
    }
}

private class SessionViewModelStoreOwner : ViewModelStoreOwner {
    override val viewModelStore: ViewModelStore = ViewModelStore()
    fun clear() = viewModelStore.clear()
}

@Composable
private fun AuthenticatedAppShell(
    organizationUid: String,
    userEmail: String?,
    onPerformSignOut: () -> Unit
) {
    val context = LocalContext.current
    val sessionStoreOwner = remember(organizationUid) { SessionViewModelStoreOwner() }
    DisposableEffect(sessionStoreOwner) {
        onDispose { sessionStoreOwner.clear() }
    }

    val repository = remember(organizationUid) {
        val dbId = context.applicationContext.getString(R.string.firestore_database_id)
        VolunteerRepository(FirebaseFirestore.getInstance(dbId))
    }
    val prefsStore = remember(context) {
        CoordinatorPrefsStore(context.applicationContext)
    }

    val kioskViewModel: KioskViewModel = viewModel(
        viewModelStoreOwner = sessionStoreOwner,
        key = "kiosk_$organizationUid",
        factory = viewModelFactory {
            initializer { KioskViewModel(organizationUid, repository) }
        }
    )

    val coordinatorViewModel: CoordinatorViewModel = viewModel(
        viewModelStoreOwner = sessionStoreOwner,
        key = "coord_$organizationUid",
        factory = viewModelFactory {
            initializer { CoordinatorViewModel(organizationUid, repository, prefsStore) }
        }
    )

    val handleSignOut: () -> Unit = {
        kioskViewModel.prepareForSignOut()
        coordinatorViewModel.prepareForSignOut()
        onPerformSignOut()
    }

    var activeDestination by remember { mutableStateOf(AppDestination.KIOSK) }
    val snackbarHostState = remember { SnackbarHostState() }

    val kioskState by kioskViewModel.uiState.collectAsStateWithLifecycle()
    val orgProfile by kioskViewModel.organizationProfile.collectAsStateWithLifecycle()

    val pinState by coordinatorViewModel.pinState.collectAsStateWithLifecycle()
    val filteredVolunteers by coordinatorViewModel.filteredVolunteers.collectAsStateWithLifecycle()
    val stats by coordinatorViewModel.stats.collectAsStateWithLifecycle()
    val searchQuery by coordinatorViewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedFilter by coordinatorViewModel.selectedFilter.collectAsStateWithLifecycle()
    val selectedVolunteerId by coordinatorViewModel.selectedVolunteerId.collectAsStateWithLifecycle()
    val isSavingSettings by coordinatorViewModel.isSavingSettings.collectAsStateWithLifecycle()
    val actionMessage by coordinatorViewModel.actionMessage.collectAsStateWithLifecycle()

    LaunchedEffect(actionMessage) {
        val msg = actionMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        coordinatorViewModel.clearActionMessage()
    }

    BackHandler(enabled = activeDestination == AppDestination.COORDINATOR) {
        activeDestination = AppDestination.KIOSK
    }

    val navigateTo: (AppDestination) -> Unit = { dest ->
        activeDestination = dest
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 840.dp

        if (useRail) {
            Scaffold(
                snackbarHost = { SnackbarHost(snackbarHostState) },
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets.safeDrawing
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        Spacer(Modifier.weight(1f))
                        NavigationRailItem(
                            selected = activeDestination == AppDestination.KIOSK,
                            onClick = { navigateTo(AppDestination.KIOSK) },
                            icon = {
                                Icon(
                                    imageVector = if (activeDestination == AppDestination.KIOSK) {
                                        Icons.Rounded.VolunteerActivism
                                    } else {
                                        Icons.Outlined.VolunteerActivism
                                    },
                                    contentDescription = stringResource(R.string.nav_kiosk)
                                )
                            },
                            label = { Text(stringResource(R.string.nav_kiosk)) },
                            modifier = Modifier.testTag("nav_kiosk_tab")
                        )
                        NavigationRailItem(
                            selected = activeDestination == AppDestination.COORDINATOR,
                            onClick = { navigateTo(AppDestination.COORDINATOR) },
                            icon = {
                                Icon(
                                    imageVector = if (activeDestination == AppDestination.COORDINATOR) {
                                        Icons.Rounded.AdminPanelSettings
                                    } else {
                                        Icons.Outlined.AdminPanelSettings
                                    },
                                    contentDescription = stringResource(R.string.nav_coordinator)
                                )
                            },
                            label = { Text(stringResource(R.string.nav_coordinator)) },
                            modifier = Modifier.testTag("nav_coordinator_tab")
                        )
                        Spacer(Modifier.weight(1f))
                    }

                    Box(modifier = Modifier.weight(1f)) {
                        DestinationContent(
                            activeDestination = activeDestination,
                            kioskState = kioskState,
                            orgProfile = orgProfile,
                            userEmail = userEmail,
                            pinState = pinState,
                            filteredVolunteers = filteredVolunteers,
                            stats = stats,
                            searchQuery = searchQuery,
                            selectedFilter = selectedFilter,
                            selectedVolunteerId = selectedVolunteerId,
                            isSavingSettings = isSavingSettings,
                            kioskViewModel = kioskViewModel,
                            coordinatorViewModel = coordinatorViewModel,
                            onSignOut = handleSignOut
                        )
                    }
                }
            }
        } else {
            Scaffold(
                snackbarHost = { SnackbarHost(snackbarHostState) },
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets.safeDrawing,
                bottomBar = {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        NavigationBarItem(
                            selected = activeDestination == AppDestination.KIOSK,
                            onClick = { navigateTo(AppDestination.KIOSK) },
                            icon = {
                                Icon(
                                    imageVector = if (activeDestination == AppDestination.KIOSK) {
                                        Icons.Rounded.VolunteerActivism
                                    } else {
                                        Icons.Outlined.VolunteerActivism
                                    },
                                    contentDescription = stringResource(R.string.nav_kiosk)
                                )
                            },
                            label = { Text(stringResource(R.string.nav_kiosk)) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer
                            ),
                            modifier = Modifier.testTag("nav_kiosk_tab")
                        )
                        NavigationBarItem(
                            selected = activeDestination == AppDestination.COORDINATOR,
                            onClick = { navigateTo(AppDestination.COORDINATOR) },
                            icon = {
                                Icon(
                                    imageVector = if (activeDestination == AppDestination.COORDINATOR) {
                                        Icons.Rounded.AdminPanelSettings
                                    } else {
                                        Icons.Outlined.AdminPanelSettings
                                    },
                                    contentDescription = stringResource(R.string.nav_coordinator)
                                )
                            },
                            label = { Text(stringResource(R.string.nav_coordinator)) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer
                            ),
                            modifier = Modifier.testTag("nav_coordinator_tab")
                        )
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    DestinationContent(
                        activeDestination = activeDestination,
                        kioskState = kioskState,
                        orgProfile = orgProfile,
                        userEmail = userEmail,
                        pinState = pinState,
                        filteredVolunteers = filteredVolunteers,
                        stats = stats,
                        searchQuery = searchQuery,
                        selectedFilter = selectedFilter,
                        selectedVolunteerId = selectedVolunteerId,
                        isSavingSettings = isSavingSettings,
                        kioskViewModel = kioskViewModel,
                        coordinatorViewModel = coordinatorViewModel,
                        onSignOut = handleSignOut
                    )
                }
            }
        }
    }
}

@Composable
private fun DestinationContent(
    activeDestination: AppDestination,
    kioskState: com.example.ui.viewmodel.KioskUiState,
    orgProfile: com.example.data.OrganizationProfile?,
    userEmail: String?,
    pinState: com.example.ui.viewmodel.PinUiState,
    filteredVolunteers: com.example.data.UiState<List<com.example.data.VolunteerSubmission>>,
    stats: com.example.ui.viewmodel.DashboardStats,
    searchQuery: String,
    selectedFilter: com.example.ui.viewmodel.VolunteerFilter,
    selectedVolunteerId: String?,
    isSavingSettings: Boolean,
    kioskViewModel: KioskViewModel,
    coordinatorViewModel: CoordinatorViewModel,
    onSignOut: () -> Unit
) {
    when (activeDestination) {
        AppDestination.KIOSK -> {
            KioskSignupScreen(
                uiState = kioskState,
                organization = orgProfile,
                onFirstNameChange = kioskViewModel::onFirstNameChange,
                onPhoneChange = kioskViewModel::onPhoneChange,
                onToggleDay = kioskViewModel::toggleDay,
                onWeekdaysPreset = kioskViewModel::applyWeekdaysPreset,
                onWeekendsPreset = kioskViewModel::applyWeekendsPreset,
                onToggleTimeSlot = kioskViewModel::toggleTimeSlot,
                onToggleSkill = kioskViewModel::toggleSkill,
                onNotesChange = kioskViewModel::onNotesChange,
                onSubmit = kioskViewModel::submitSignup,
                onMarkSharedToWhatsApp = kioskViewModel::markSharedToWhatsApp,
                onRegisterNext = kioskViewModel::resetForNextVolunteer
            )
        }
        AppDestination.COORDINATOR -> {
            if (pinState.mode == PinGateMode.UNLOCKED) {
                CoordinatorDashboardScreen(
                    volunteersState = filteredVolunteers,
                    stats = stats,
                    searchQuery = searchQuery,
                    selectedFilter = selectedFilter,
                    selectedVolunteerId = selectedVolunteerId,
                    organization = orgProfile,
                    userEmail = userEmail,
                    isSavingSettings = isSavingSettings,
                    onSearchQueryChange = coordinatorViewModel::onSearchQueryChange,
                    onFilterSelected = coordinatorViewModel::onFilterSelected,
                    onSelectVolunteer = coordinatorViewModel::selectVolunteer,
                    onUpdateStatus = coordinatorViewModel::updateStatus,
                    onDeleteVolunteer = coordinatorViewModel::deleteVolunteer,
                    onSaveSettings = coordinatorViewModel::saveOrganizationSettings,
                    onChangePin = coordinatorViewModel::startChangePin,
                    onLockKiosk = coordinatorViewModel::lockKiosk,
                    onSignOut = onSignOut,
                    onRetry = coordinatorViewModel::retryLoading
                )
            } else {
                PinGateScreen(
                    pinState = pinState,
                    onDigitPressed = coordinatorViewModel::onPinDigitPressed,
                    onBackspace = coordinatorViewModel::onPinBackspace,
                    onGoogleResetVerified = coordinatorViewModel::resetPinAfterGoogleVerify,
                    onCancelChangePin = coordinatorViewModel::cancelChangePin
                )
            }
        }
    }
}

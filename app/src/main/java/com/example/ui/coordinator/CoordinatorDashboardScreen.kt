package com.example.ui.coordinator

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.OrganizationProfile
import com.example.data.UiState
import com.example.data.VolunteerStatus
import com.example.data.VolunteerSubmission
import com.example.ui.theme.LocalBotanicalColors
import com.example.ui.viewmodel.DashboardStats
import com.example.ui.viewmodel.VolunteerFilter

@Composable
fun CoordinatorDashboardScreen(
    volunteersState: UiState<List<VolunteerSubmission>>,
    stats: DashboardStats,
    searchQuery: String,
    selectedFilter: VolunteerFilter,
    selectedVolunteerId: String?,
    organization: OrganizationProfile?,
    userEmail: String?,
    isSavingSettings: Boolean,
    onSearchQueryChange: (String) -> Unit,
    onFilterSelected: (VolunteerFilter) -> Unit,
    onSelectVolunteer: (String?) -> Unit,
    onUpdateStatus: (String, VolunteerStatus) -> Unit,
    onDeleteVolunteer: (String) -> Unit,
    onSaveSettings: (orgName: String, coordinatorWhatsApp: String, whatsappGroupName: String, onDone: (Boolean) -> Unit) -> Unit,
    onChangePin: () -> Unit,
    onLockKiosk: () -> Unit,
    onSignOut: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showSettings by remember { mutableStateOf(false) }
    var deleteDialogTarget by remember { mutableStateOf<VolunteerSubmission?>(null) }

    val allItems = (volunteersState as? UiState.Success)?.data.orEmpty()
    val selectedVolunteer = remember(selectedVolunteerId, allItems) {
        allItems.firstOrNull { it.id == selectedVolunteerId }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isExpanded = maxWidth >= 840.dp

        if (isExpanded) {
            Row(modifier = Modifier.fillMaxSize()) {
                DashboardListPane(
                    volunteersState = volunteersState,
                    stats = stats,
                    searchQuery = searchQuery,
                    selectedFilter = selectedFilter,
                    selectedVolunteerId = selectedVolunteerId,
                    orgName = organization?.orgName,
                    onSearchQueryChange = onSearchQueryChange,
                    onFilterSelected = onFilterSelected,
                    onSelectVolunteer = onSelectVolunteer,
                    onOpenSettings = { showSettings = true },
                    onLockKiosk = onLockKiosk,
                    onRetry = onRetry,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )

                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp,
                    modifier = Modifier
                        .width(380.dp)
                        .fillMaxHeight()
                ) {
                    if (selectedVolunteer != null) {
                        VolunteerDetailContent(
                            volunteer = selectedVolunteer,
                            organization = organization,
                            onUpdateStatus = { status ->
                                onUpdateStatus(selectedVolunteer.id, status)
                            },
                            onRequestDelete = { deleteDialogTarget = selectedVolunteer },
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(24.dp)
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(28.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Select a volunteer to review details or message them on WhatsApp.",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        } else {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.TopCenter
            ) {
                DashboardListPane(
                    volunteersState = volunteersState,
                    stats = stats,
                    searchQuery = searchQuery,
                    selectedFilter = selectedFilter,
                    selectedVolunteerId = selectedVolunteerId,
                    orgName = organization?.orgName,
                    onSearchQueryChange = onSearchQueryChange,
                    onFilterSelected = onFilterSelected,
                    onSelectVolunteer = onSelectVolunteer,
                    onOpenSettings = { showSettings = true },
                    onLockKiosk = onLockKiosk,
                    onRetry = onRetry,
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 640.dp)
                )
            }

            if (selectedVolunteer != null) {
                VolunteerDetailSheet(
                    volunteer = selectedVolunteer,
                    organization = organization,
                    onDismiss = { onSelectVolunteer(null) },
                    onUpdateStatus = { status ->
                        onUpdateStatus(selectedVolunteer.id, status)
                    },
                    onDelete = {
                        onDeleteVolunteer(selectedVolunteer.id)
                    }
                )
            }
        }
    }

    if (deleteDialogTarget != null) {
        val target = deleteDialogTarget!!
        DeleteVolunteerDialog(
            firstName = target.firstName,
            onDismiss = { deleteDialogTarget = null },
            onConfirm = {
                deleteDialogTarget = null
                onDeleteVolunteer(target.id)
            }
        )
    }

    if (showSettings) {
        OrganizationSettingsSheet(
            organization = organization,
            userEmail = userEmail,
            isSaving = isSavingSettings,
            onDismiss = { showSettings = false },
            onSave = { org, wa, group ->
                onSaveSettings(org, wa, group) { ok ->
                    if (ok) showSettings = false
                }
            },
            onChangePin = {
                showSettings = false
                onChangePin()
            },
            onLockKiosk = {
                showSettings = false
                onLockKiosk()
            },
            onSignOut = {
                showSettings = false
                onSignOut()
            }
        )
    }
}

@Composable
private fun DashboardListPane(
    volunteersState: UiState<List<VolunteerSubmission>>,
    stats: DashboardStats,
    searchQuery: String,
    selectedFilter: VolunteerFilter,
    selectedVolunteerId: String?,
    orgName: String?,
    onSearchQueryChange: (String) -> Unit,
    onFilterSelected: (VolunteerFilter) -> Unit,
    onSelectVolunteer: (String?) -> Unit,
    onOpenSettings: () -> Unit,
    onLockKiosk: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    val botanical = LocalBotanicalColors.current

    Column(modifier = modifier) {
        // Header Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.coord_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                if (!orgName.isNullOrBlank()) {
                    Text(
                        text = orgName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            IconButton(
                onClick = onLockKiosk,
                modifier = Modifier.testTag("coord_lock_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = stringResource(R.string.coord_lock_cd),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            IconButton(
                onClick = onOpenSettings,
                modifier = Modifier.testTag("coord_settings_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Settings,
                    contentDescription = stringResource(R.string.coord_settings_cd),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Summary Stats Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            StatCard(
                label = stringResource(R.string.coord_stat_total),
                count = stats.total,
                accentColor = MaterialTheme.colorScheme.primary,
                containerColor = MaterialTheme.colorScheme.surface,
                modifier = Modifier.weight(1f)
            )
            StatCard(
                label = stringResource(R.string.coord_stat_pending),
                count = stats.pending,
                accentColor = botanical.pending,
                containerColor = botanical.pendingContainer.copy(alpha = 0.45f),
                modifier = Modifier.weight(1f)
            )
            StatCard(
                label = stringResource(R.string.coord_stat_added),
                count = stats.added,
                accentColor = botanical.added,
                containerColor = botanical.addedContainer.copy(alpha = 0.55f),
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(Modifier.height(14.dp))

        // Search Bar
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchQueryChange,
            placeholder = { Text(stringResource(R.string.coord_search_placeholder)) },
            leadingIcon = {
                Icon(Icons.Rounded.Search, contentDescription = null)
            },
            trailingIcon = if (searchQuery.isNotEmpty()) {
                {
                    IconButton(onClick = { onSearchQueryChange("") }) {
                        Icon(
                            Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.cd_clear_search)
                        )
                    }
                }
            } else null,
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedContainerColor = MaterialTheme.colorScheme.surface
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .testTag("coord_search_input")
        )

        Spacer(Modifier.height(10.dp))

        // Filter Chips
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(VolunteerFilter.entries) { filter ->
                val label = when (filter) {
                    VolunteerFilter.ALL -> stringResource(R.string.coord_filter_all)
                    VolunteerFilter.PENDING -> stringResource(R.string.coord_filter_pending)
                    VolunteerFilter.REVIEWED -> stringResource(R.string.coord_filter_reviewed)
                    VolunteerFilter.ADDED -> stringResource(R.string.coord_filter_added)
                }
                FilterChip(
                    selected = selectedFilter == filter,
                    onClick = { onFilterSelected(filter) },
                    label = { Text(label) },
                    shape = RoundedCornerShape(50),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier.testTag("coord_filter_${filter.labelResName}")
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        // List Content
        when (volunteersState) {
            UiState.Loading -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            }

            is UiState.Error -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.errorContainer,
                            contentColor = MaterialTheme.colorScheme.onErrorContainer
                        ) {
                            Text(
                                text = volunteersState.message,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                        Button(
                            onClick = onRetry,
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier.testTag("coord_retry_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.retry))
                        }
                    }
                }
            }

            is UiState.Success -> {
                if (volunteersState.data.isEmpty()) {
                    val isFiltering = searchQuery.isNotBlank() || selectedFilter != VolunteerFilter.ALL
                    EmptyVolunteersView(
                        isFiltering = isFiltering,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        items(
                            items = volunteersState.data,
                            key = { it.id }
                        ) { volunteer ->
                            VolunteerCard(
                                volunteer = volunteer,
                                isSelected = volunteer.id == selectedVolunteerId,
                                onClick = { onSelectVolunteer(volunteer.id) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatCard(
    label: String,
    count: Int,
    accentColor: Color,
    containerColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = containerColor,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.headlineMedium,
                color = accentColor
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun VolunteerCard(
    volunteer: VolunteerSubmission,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val botanical = LocalBotanicalColors.current
    Card(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
            } else {
                MaterialTheme.colorScheme.surface
            }
        ),
        border = BorderStroke(
            width = if (isSelected) 1.5.dp else 1.dp,
            color = if (isSelected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outlineVariant
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("volunteer_card_${volunteer.id}")
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = volunteer.firstName.firstOrNull()?.uppercase() ?: "V",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = volunteer.firstName,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    StatusPill(status = volunteer.parsedStatus)
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Phone,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = volunteer.phoneNumber,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CalendarMonth,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = volunteer.formattedAvailability,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = if (volunteer.whatsappShared) {
                            Icons.Rounded.CheckCircle
                        } else {
                            Icons.Rounded.Forum
                        },
                        contentDescription = null,
                        tint = if (volunteer.whatsappShared) {
                            botanical.whatsapp
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = if (volunteer.whatsappShared) {
                            stringResource(R.string.coord_wa_shared)
                        } else {
                            stringResource(R.string.coord_wa_pending)
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (volunteer.whatsappShared) {
                            botanical.whatsapp
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun StatusPill(status: VolunteerStatus) {
    val botanical = LocalBotanicalColors.current
    val (bg, fg, label) = when (status) {
        VolunteerStatus.PENDING -> Triple(
            botanical.pendingContainer,
            botanical.pending,
            stringResource(R.string.status_pending)
        )
        VolunteerStatus.REVIEWED -> Triple(
            botanical.reviewedContainer,
            botanical.reviewed,
            stringResource(R.string.status_reviewed)
        )
        VolunteerStatus.ADDED_TO_GROUP -> Triple(
            botanical.addedContainer,
            botanical.added,
            stringResource(R.string.status_added)
        )
    }

    Surface(
        shape = RoundedCornerShape(50),
        color = bg,
        contentColor = fg
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun EmptyVolunteersView(
    isFiltering: Boolean,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 32.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Image(
            painter = painterResource(R.drawable.img_empty_volunteers),
            contentDescription = stringResource(R.string.cd_empty_illustration),
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(180.dp)
                .clip(MaterialTheme.shapes.large)
        )
        Spacer(Modifier.height(18.dp))
        Text(
            text = if (isFiltering) {
                stringResource(R.string.coord_empty_filtered_title)
            } else {
                stringResource(R.string.coord_empty_title)
            },
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = if (isFiltering) {
                stringResource(R.string.coord_empty_filtered_subtitle)
            } else {
                stringResource(R.string.coord_empty_subtitle)
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

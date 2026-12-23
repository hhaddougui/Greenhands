package com.example.ui.kiosk

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.VolunteerActivism
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.KioskOptions
import com.example.data.OrganizationProfile
import com.example.data.VolunteerSubmission
import com.example.ui.theme.LocalBotanicalColors
import com.example.ui.viewmodel.KioskUiState
import com.example.util.WhatsAppHelper

@Composable
fun KioskSignupScreen(
    uiState: KioskUiState,
    organization: OrganizationProfile?,
    onFirstNameChange: (String) -> Unit,
    onPhoneChange: (String) -> Unit,
    onToggleDay: (String) -> Unit,
    onWeekdaysPreset: () -> Unit,
    onWeekendsPreset: () -> Unit,
    onToggleTimeSlot: (String) -> Unit,
    onToggleSkill: (String) -> Unit,
    onNotesChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onMarkSharedToWhatsApp: () -> Unit,
    onRegisterNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    val submitted = uiState.submittedVolunteer

    BackHandler(enabled = submitted != null) {
        onRegisterNext()
    }

    AnimatedContent(
        targetState = submitted,
        transitionSpec = {
            (fadeIn(spring(stiffness = Spring.StiffnessMediumLow)) +
                scaleIn(initialScale = 0.96f)) togetherWith fadeOut()
        },
        label = "kiosk_transition",
        modifier = modifier.fillMaxSize()
    ) { confirmation ->
        if (confirmation != null) {
            VolunteerConfirmationView(
                submission = confirmation,
                organization = organization,
                whatsappShared = uiState.whatsappShared,
                onMarkShared = onMarkSharedToWhatsApp,
                onRegisterNext = onRegisterNext
            )
        } else {
            VolunteerFormView(
                uiState = uiState,
                organization = organization,
                onFirstNameChange = onFirstNameChange,
                onPhoneChange = onPhoneChange,
                onToggleDay = onToggleDay,
                onWeekdaysPreset = onWeekdaysPreset,
                onWeekendsPreset = onWeekendsPreset,
                onToggleTimeSlot = onToggleTimeSlot,
                onToggleSkill = onToggleSkill,
                onNotesChange = onNotesChange,
                onSubmit = onSubmit
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun VolunteerFormView(
    uiState: KioskUiState,
    organization: OrganizationProfile?,
    onFirstNameChange: (String) -> Unit,
    onPhoneChange: (String) -> Unit,
    onToggleDay: (String) -> Unit,
    onWeekdaysPreset: () -> Unit,
    onWeekendsPreset: () -> Unit,
    onToggleTimeSlot: (String) -> Unit,
    onToggleSkill: (String) -> Unit,
    onNotesChange: (String) -> Unit,
    onSubmit: () -> Unit
) {
    val focusManager = LocalFocusManager.current
    val scrollState = rememberScrollState()
    val weekdaysSelected = KioskOptions.weekdays.all { it in uiState.selectedDays }
    val weekendsSelected = KioskOptions.weekends.all { it in uiState.selectedDays }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .imePadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 620.dp)
                .verticalScroll(scrollState)
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Hero Banner Card
            KioskHeroCard(
                orgName = organization?.orgName?.takeIf { it.isNotBlank() }
                    ?: stringResource(R.string.app_name)
            )

            // Card 1: About You (First Name + Phone Number)
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    SectionHeading(
                        icon = Icons.Rounded.Person,
                        title = stringResource(R.string.kiosk_section_basics)
                    )

                    OutlinedTextField(
                        value = uiState.firstName,
                        onValueChange = onFirstNameChange,
                        label = { Text(stringResource(R.string.kiosk_first_name_label)) },
                        placeholder = { Text(stringResource(R.string.kiosk_first_name_placeholder)) },
                        leadingIcon = {
                            Icon(Icons.Rounded.Person, contentDescription = null)
                        },
                        singleLine = true,
                        isError = uiState.firstNameError != null,
                        supportingText = uiState.firstNameError?.let {
                            { Text(stringResource(R.string.error_first_name_required)) }
                        },
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Words,
                            imeAction = ImeAction.Next
                        ),
                        keyboardActions = KeyboardActions(
                            onNext = { focusManager.moveFocus(FocusDirection.Down) }
                        ),
                        shape = MaterialTheme.shapes.medium,
                        colors = botanicalTextFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("kiosk_first_name_input")
                    )

                    OutlinedTextField(
                        value = uiState.phoneNumber,
                        onValueChange = onPhoneChange,
                        label = { Text(stringResource(R.string.kiosk_phone_label)) },
                        placeholder = { Text(stringResource(R.string.kiosk_phone_placeholder)) },
                        leadingIcon = {
                            Icon(Icons.Rounded.Phone, contentDescription = null)
                        },
                        singleLine = true,
                        isError = uiState.phoneError != null,
                        supportingText = {
                            if (uiState.phoneError != null) {
                                Text(stringResource(R.string.error_phone_invalid))
                            } else {
                                Text(stringResource(R.string.kiosk_phone_helper))
                            }
                        },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Phone,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = { focusManager.clearFocus() }
                        ),
                        shape = MaterialTheme.shapes.medium,
                        colors = botanicalTextFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("kiosk_phone_input")
                    )
                }
            }

            // Card 2: Availability Chips
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                border = BorderStroke(
                    width = 1.dp,
                    color = if (uiState.availabilityError != null) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.outlineVariant
                    }
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SectionHeading(
                        icon = Icons.Rounded.CalendarMonth,
                        title = stringResource(R.string.kiosk_section_availability)
                    )

                    // Quick Presets Row
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        FilterChip(
                            selected = weekdaysSelected,
                            onClick = onWeekdaysPreset,
                            label = { Text(stringResource(R.string.kiosk_preset_weekdays)) },
                            leadingIcon = if (weekdaysSelected) {
                                {
                                    Icon(
                                        Icons.Rounded.Check,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            } else null,
                            shape = RoundedCornerShape(50),
                            colors = botanicalPresetChipColors(),
                            modifier = Modifier.testTag("kiosk_preset_weekdays")
                        )
                        FilterChip(
                            selected = weekendsSelected,
                            onClick = onWeekendsPreset,
                            label = { Text(stringResource(R.string.kiosk_preset_weekends)) },
                            leadingIcon = if (weekendsSelected) {
                                {
                                    Icon(
                                        Icons.Rounded.Check,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            } else null,
                            shape = RoundedCornerShape(50),
                            colors = botanicalPresetChipColors(),
                            modifier = Modifier.testTag("kiosk_preset_weekends")
                        )
                    }

                    Text(
                        text = stringResource(R.string.kiosk_days_label),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        KioskOptions.allDays.forEach { day ->
                            val selected = day in uiState.selectedDays
                            FilterChip(
                                selected = selected,
                                onClick = { onToggleDay(day) },
                                label = { Text(day) },
                                shape = MaterialTheme.shapes.small,
                                colors = botanicalSelectionChipColors(),
                                modifier = Modifier.testTag("kiosk_day_${day.lowercase()}")
                            )
                        }
                    }

                    Spacer(Modifier.height(2.dp))

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Schedule,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.kiosk_times_label),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        KioskOptions.timeSlots.forEach { slot ->
                            val selected = slot in uiState.selectedTimes
                            FilterChip(
                                selected = selected,
                                onClick = { onToggleTimeSlot(slot) },
                                label = { Text(slot) },
                                leadingIcon = if (selected) {
                                    {
                                        Icon(
                                            Icons.Rounded.Check,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                } else null,
                                shape = MaterialTheme.shapes.small,
                                colors = botanicalSelectionChipColors(),
                                modifier = Modifier.testTag("kiosk_time_${slot.lowercase()}")
                            )
                        }
                    }

                    if (uiState.availabilityError != null) {
                        Text(
                            text = stringResource(R.string.error_availability_required),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            // Card 3: Optional Skills & Notes
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SectionHeading(
                        icon = Icons.Rounded.VolunteerActivism,
                        title = stringResource(R.string.kiosk_section_skills)
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        KioskOptions.skills.forEach { skill ->
                            val selected = skill in uiState.selectedSkills
                            FilterChip(
                                selected = selected,
                                onClick = { onToggleSkill(skill) },
                                label = { Text(skill) },
                                leadingIcon = if (selected) {
                                    {
                                        Icon(
                                            Icons.Rounded.Check,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                } else null,
                                shape = RoundedCornerShape(50),
                                colors = botanicalSelectionChipColors(),
                                modifier = Modifier.testTag("kiosk_skill_${skill.lowercase().replace(" ", "_")}")
                            )
                        }
                    }

                    OutlinedTextField(
                        value = uiState.notes,
                        onValueChange = onNotesChange,
                        label = { Text(stringResource(R.string.kiosk_notes_label)) },
                        placeholder = { Text(stringResource(R.string.kiosk_notes_placeholder)) },
                        minLines = 2,
                        maxLines = 4,
                        shape = MaterialTheme.shapes.medium,
                        colors = botanicalTextFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("kiosk_notes_input")
                    )
                }
            }

            if (uiState.submitError != null) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = uiState.submitError,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }

            Button(
                onClick = onSubmit,
                enabled = !uiState.isSubmitting,
                shape = MaterialTheme.shapes.medium,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp)
                    .testTag("kiosk_submit_button")
            ) {
                if (uiState.isSubmitting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.5.dp
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = stringResource(R.string.kiosk_submitting),
                        style = MaterialTheme.typography.titleMedium
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Eco,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.kiosk_submit_button),
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun KioskHeroCard(orgName: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(176.dp)
            .clip(MaterialTheme.shapes.large)
            .background(MaterialTheme.colorScheme.primaryContainer)
    ) {
        Image(
            painter = painterResource(R.drawable.img_hero_community_garden),
            contentDescription = stringResource(R.string.cd_hero_illustration),
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        0.0f to MaterialTheme.colorScheme.background.copy(alpha = 0.96f),
                        0.52f to MaterialTheme.colorScheme.background.copy(alpha = 0.85f),
                        0.85f to Color.Transparent
                    )
                )
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Eco,
                        contentDescription = null,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = orgName.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.kiosk_hero_title),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.fillMaxWidth(0.72f)
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.kiosk_hero_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth(0.62f)
            )
        }
    }
}

@Composable
private fun VolunteerConfirmationView(
    submission: VolunteerSubmission,
    organization: OrganizationProfile?,
    whatsappShared: Boolean,
    onMarkShared: () -> Unit,
    onRegisterNext: () -> Unit
) {
    val context = LocalContext.current
    val botanical = LocalBotanicalColors.current
    val groupName = organization?.whatsappGroupName?.takeIf { it.isNotBlank() }
        ?: stringResource(R.string.confirm_default_group)

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 560.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Surface(
                shape = CircleShape,
                color = botanical.addedContainer,
                contentColor = botanical.added,
                modifier = Modifier.size(84.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        modifier = Modifier.size(46.dp)
                    )
                }
            }

            Spacer(Modifier.height(18.dp))

            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
            ) {
                Text(
                    text = stringResource(R.string.confirm_badge),
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                )
            }

            Spacer(Modifier.height(14.dp))

            Text(
                text = stringResource(R.string.confirm_title, submission.firstName),
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(8.dp))

            Text(
                text = stringResource(R.string.confirm_subtitle, submission.firstName, groupName),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(24.dp))

            // Submission Summary Card
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SummaryRow(
                        label = stringResource(R.string.confirm_summary_phone),
                        value = submission.phoneNumber
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SummaryRow(
                        label = stringResource(R.string.confirm_summary_availability),
                        value = submission.formattedAvailability
                    )
                    if (submission.skills.isNotEmpty()) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        SummaryRow(
                            label = stringResource(R.string.confirm_summary_skills),
                            value = submission.skills.joinToString(", ")
                        )
                    }
                    if (submission.notes.isNotBlank()) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        SummaryRow(
                            label = stringResource(R.string.confirm_summary_notes),
                            value = submission.notes
                        )
                    }
                }
            }

            Spacer(Modifier.height(24.dp))

            Button(
                onClick = {
                    val message = WhatsAppHelper.formatVolunteerShareMessage(submission, organization)
                    val launched = WhatsAppHelper.launchWhatsApp(
                        context = context,
                        targetPhone = organization?.coordinatorWhatsApp,
                        message = message
                    )
                    onMarkShared()
                    if (!launched) {
                        Toast.makeText(
                            context,
                            context.getString(R.string.whatsapp_copied_fallback),
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                },
                shape = MaterialTheme.shapes.medium,
                colors = ButtonDefaults.buttonColors(
                    containerColor = botanical.whatsapp,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp)
                    .testTag("confirm_share_whatsapp_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Forum,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = if (whatsappShared) {
                        stringResource(R.string.confirm_shared_badge)
                    } else {
                        stringResource(R.string.confirm_share_whatsapp)
                    },
                    style = MaterialTheme.typography.titleMedium
                )
            }

            Spacer(Modifier.height(12.dp))

            OutlinedButton(
                onClick = onRegisterNext,
                shape = MaterialTheme.shapes.medium,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("confirm_next_volunteer_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.AddCircleOutline,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.confirm_next_volunteer),
                    style = MaterialTheme.typography.titleMedium
                )
            }
        }
    }
}

@Composable
private fun SectionHeading(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(32.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        Spacer(Modifier.width(10.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun SummaryRow(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun botanicalTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = MaterialTheme.colorScheme.primary,
    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
    focusedContainerColor = MaterialTheme.colorScheme.surface,
    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.5f)
)

@Composable
private fun botanicalSelectionChipColors() = FilterChipDefaults.filterChipColors(
    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
    selectedLeadingIconColor = MaterialTheme.colorScheme.primary,
    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
)

@Composable
private fun botanicalPresetChipColors() = FilterChipDefaults.filterChipColors(
    selectedContainerColor = MaterialTheme.colorScheme.primary,
    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
    selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary,
    containerColor = MaterialTheme.colorScheme.surfaceVariant
)

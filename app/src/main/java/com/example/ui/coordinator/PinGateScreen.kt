package com.example.ui.coordinator

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.ui.auth.onGoogleSignInClicked
import com.example.ui.viewmodel.PinGateMode
import com.example.ui.viewmodel.PinUiState

@Composable
fun PinGateScreen(
    pinState: PinUiState,
    onDigitPressed: (String) -> Unit,
    onBackspace: () -> Unit,
    onGoogleResetVerified: () -> Unit,
    onCancelChangePin: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    var isVerifyingGoogle by remember { mutableStateOf(false) }

    BackHandler(
        enabled = pinState.mode == PinGateMode.CHANGE_CREATE || pinState.mode == PinGateMode.CHANGE_CONFIRM
    ) {
        onCancelChangePin()
    }

    if (pinState.mode == PinGateMode.LOADING) {
        Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
        }
        return
    }

    val title = when (pinState.mode) {
        PinGateMode.CREATE -> stringResource(R.string.pin_create_title)
        PinGateMode.CONFIRM, PinGateMode.CHANGE_CONFIRM -> stringResource(R.string.pin_confirm_title)
        PinGateMode.CHANGE_CREATE -> stringResource(R.string.pin_change_title)
        else -> stringResource(R.string.pin_unlock_title)
    }
    val subtitle = when (pinState.mode) {
        PinGateMode.CREATE, PinGateMode.CHANGE_CREATE -> stringResource(R.string.pin_create_subtitle)
        PinGateMode.CONFIRM, PinGateMode.CHANGE_CONFIRM -> stringResource(R.string.pin_confirm_subtitle)
        else -> stringResource(R.string.pin_unlock_subtitle)
    }
    val errorText = when (pinState.errorKey) {
        "mismatch" -> stringResource(R.string.pin_mismatch_error)
        "wrong" -> stringResource(R.string.pin_wrong_error)
        else -> null
    }
    val infoText = when (pinState.infoKey) {
        "reset" -> stringResource(R.string.pin_reset_success)
        else -> null
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 360.dp)
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(64.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (pinState.mode == PinGateMode.CREATE || pinState.mode == PinGateMode.CHANGE_CREATE) {
                            Icons.Rounded.Shield
                        } else {
                            Icons.Rounded.Lock
                        },
                        contentDescription = null,
                        modifier = Modifier.size(30.dp)
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(8.dp))

            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(24.dp))

            // 4-Dot Indicator
            Row(
                horizontalArrangement = Arrangement.spacedBy(18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(4) { index ->
                    val filled = index < pinState.enteredDigits.length
                    val dotColor by animateColorAsState(
                        targetValue = when {
                            errorText != null -> MaterialTheme.colorScheme.error
                            filled -> MaterialTheme.colorScheme.primary
                            else -> MaterialTheme.colorScheme.outlineVariant
                        },
                        label = "pin_dot_$index"
                    )
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(dotColor)
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            Box(
                modifier = Modifier.height(24.dp),
                contentAlignment = Alignment.Center
            ) {
                when {
                    errorText != null -> Text(
                        text = errorText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.Medium
                    )
                    infoText != null -> Text(
                        text = infoText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            // Numeric Keypad
            val rows = listOf(
                listOf("1", "2", "3"),
                listOf("4", "5", "6"),
                listOf("7", "8", "9"),
                listOf("", "0", "back")
            )

            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                rows.forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        row.forEach { key ->
                            when (key) {
                                "" -> Spacer(Modifier.size(68.dp))
                                "back" -> Surface(
                                    onClick = onBackspace,
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    modifier = Modifier
                                        .size(68.dp)
                                        .testTag("pin_backspace")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.Backspace,
                                            contentDescription = stringResource(R.string.cd_backspace),
                                            tint = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                                else -> Surface(
                                    onClick = { onDigitPressed(key) },
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier
                                        .size(68.dp)
                                        .testTag("pin_digit_$key")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = key,
                                            style = MaterialTheme.typography.headlineSmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(20.dp))

            if (pinState.mode == PinGateMode.UNLOCK) {
                TextButton(
                    enabled = !isVerifyingGoogle,
                    onClick = {
                        isVerifyingGoogle = true
                        onGoogleSignInClicked(
                            context = context,
                            credentialManager = credentialManager,
                            onAuthSuccess = {
                                isVerifyingGoogle = false
                                onGoogleResetVerified()
                            },
                            onAuthError = {
                                isVerifyingGoogle = false
                            },
                            scope = scope,
                            onAuthCancelled = {
                                isVerifyingGoogle = false
                            }
                        )
                    },
                    modifier = Modifier.testTag("pin_forgot_button")
                ) {
                    if (isVerifyingGoogle) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text(text = stringResource(R.string.pin_forgot_action))
                    }
                }
            } else if (pinState.mode == PinGateMode.CHANGE_CREATE || pinState.mode == PinGateMode.CHANGE_CONFIRM) {
                TextButton(
                    onClick = onCancelChangePin,
                    modifier = Modifier.testTag("pin_cancel_change_button")
                ) {
                    Text(text = stringResource(R.string.detail_cancel))
                }
            }
        }
    }
}

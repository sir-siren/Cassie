package com.cashcounter.ledger.feature.settings

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.cashcounter.ledger.core.designsystem.CaisseIcons
import com.cashcounter.ledger.core.designsystem.ExpressiveConnectedButtonGroup
import com.cashcounter.ledger.core.designsystem.ExpressiveMorphButton
import com.cashcounter.ledger.core.designsystem.ExpressiveTheme
import com.cashcounter.ledger.core.model.HapticIntensity
import com.cashcounter.ledger.core.ui.CaisseHaptics
import com.cashcounter.ledger.core.ui.HapticsDeviceStatus
import com.cashcounter.ledger.core.ui.SafePlatformActions
import com.cashcounter.ledger.domain.settings.backup.BackupCodec

private val CalibratorShape = RoundedCornerShape(8.dp)
private val DialogShape = RoundedCornerShape(8.dp)
private val DialogButtonShape = RoundedCornerShape(8.dp)
private val StatusBadgeShape = RoundedCornerShape(4.dp)

/**
 * Interactive Hardware-Native Haptics Calibrator & Live Diagnostic Card inside Settings.
 * Displays the active motor tier (API 36 Envelope / LRA Primitives / Amplitude / Classic ERM),
 * lets users pick Light / Medium / Strong strength, run a 3-pulse wave test, and jump straight
 * to Android Sound & Vibration Settings if the OS touch-vibration master switch is off.
 */
@Composable
internal fun HapticsCalibratorPanel(
    hapticsEnabled: Boolean,
    intensity: HapticIntensity,
    onIntensityChange: (HapticIntensity) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val view = LocalView.current
    val palette = ExpressiveTheme.palette
    val cs = MaterialTheme.colorScheme
    var status by remember { mutableStateOf(CaisseHaptics.inspectDevice(context)) }

    Surface(
        shape = CalibratorShape,
        color = cs.surfaceContainerLow,
        border = BorderStroke(1.dp, palette.border),
        modifier = modifier
            .fillMaxWidth()
            .testTag("settings_haptics_calibrator"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "HAPTIC STRENGTH",
                    style = ExpressiveTheme.typography.labelSmallEmphasized,
                    color = cs.onSurfaceVariant,
                )
                Surface(
                    shape = StatusBadgeShape,
                    color = if (status.hasVibrator && status.systemTouchFeedbackEnabled) {
                        palette.creditContainer
                    } else {
                        palette.debitContainer
                    },
                    border = BorderStroke(
                        1.dp,
                        if (status.hasVibrator && status.systemTouchFeedbackEnabled) {
                            palette.credit.copy(alpha = 0.55f)
                        } else {
                            palette.debit.copy(alpha = 0.55f)
                        },
                    ),
                ) {
                    Text(
                        text = buildHapticStatusLabel(status),
                        style = ExpressiveTheme.typography.labelSmallEmphasized,
                        color = if (status.hasVibrator && status.systemTouchFeedbackEnabled) {
                            palette.onCreditContainer
                        } else {
                            palette.onDebitContainer
                        },
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                    )
                }
            }

            ExpressiveConnectedButtonGroup(
                options = HapticIntensity.entries,
                selected = intensity,
                labelOf = { it.label },
                onSelect = { chosen ->
                    CaisseHaptics.setActiveIntensity(chosen)
                    onIntensityChange(chosen)
                    if (hapticsEnabled) {
                        CaisseHaptics.confirm(view, true)
                    }
                },
                selectedContainerColor = cs.primaryContainer,
                selectedContentColor = cs.onPrimaryContainer,
                itemTestTag = { "settings_haptic_intensity_${it.name.lowercase()}" },
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ExpressiveMorphButton(
                    onClick = {
                        status = CaisseHaptics.inspectDevice(context)
                        val played = CaisseHaptics.playTestWave(view, intensity)
                        if (!played) {
                            SafePlatformActions.safeToast(
                                context = context,
                                message = "No vibration motor reported on this device",
                            )
                        }
                    },
                    containerColor = cs.secondaryContainer,
                    contentColor = cs.onSecondaryContainer,
                    border = BorderStroke(1.dp, palette.border),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("settings_haptics_test_button"),
                ) {
                    Icon(
                        imageVector = CaisseIcons.Vibration,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Test Wave Haptics",
                        style = ExpressiveTheme.typography.labelMediumEmphasized,
                    )
                }

                if (!status.systemTouchFeedbackEnabled) {
                    ExpressiveMorphButton(
                        onClick = {
                            runCatching {
                                context.startActivity(
                                    Intent(Settings.ACTION_SOUND_SETTINGS).apply {
                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    },
                                )
                            }.onFailure {
                                SafePlatformActions.safeToast(
                                    context = context,
                                    message = "Open Android Settings > Sound & vibration > Touch feedback",
                                    longDuration = true,
                                )
                            }
                        },
                        containerColor = palette.debitContainer,
                        contentColor = palette.onDebitContainer,
                        border = BorderStroke(1.dp, palette.debit.copy(alpha = 0.55f)),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        modifier = Modifier.testTag("settings_haptics_os_settings_button"),
                    ) {
                        Text(
                            text = "Sound Settings",
                            style = ExpressiveTheme.typography.labelMediumEmphasized,
                        )
                    }
                }
            }

            if (!status.systemTouchFeedbackEnabled) {
                Text(
                    text = "Android system Touch Feedback is turned off. Caisse still drives the motor directly when haptics are enabled, or enable Touch Feedback in Android Sound Settings.",
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant,
                )
            }
        }
    }
}

private fun buildHapticStatusLabel(status: HapticsDeviceStatus): String = when {
    !status.hasVibrator -> "No Motor"
    !status.systemTouchFeedbackEnabled -> "OS Touch OFF • ${status.tier.label}"
    else -> "${status.tier.label} • Ready"
}

/**
 * Dialog shown before exporting a `.caisse` backup allowing the user to protect the file with
 * post-quantum-resistant AES-256-GCM + PBKDF2-HMAC-SHA512 encryption (schema v3), or export
 * a plain SHA-256 verified JSON v2 backup.
 */
@Composable
internal fun BackupExportPassphraseDialog(
    onDismiss: () -> Unit,
    onExportPlain: () -> Unit,
    onExportEncrypted: (CharArray) -> Unit,
) {
    var passphrase by remember { mutableStateOf("") }
    var confirmPassphrase by remember { mutableStateOf("") }
    var localError by remember { mutableStateOf<String?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            passphrase = ""
            confirmPassphrase = ""
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = DialogShape,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        titleContentColor = MaterialTheme.colorScheme.onSurface,
        textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.testTag("settings_backup_passphrase_dialog"),
        icon = {
            Icon(
                imageVector = CaisseIcons.Security,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
        },
        title = {
            Text(
                text = "Protect Backup (.caisse)",
                style = ExpressiveTheme.typography.titleLargeEmphasized,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Set a passphrase (${BackupCodec.MIN_PASSPHRASE_LENGTH}+ chars) to lock this backup file, or save a standard backup without a passphrase.",
                    style = MaterialTheme.typography.bodySmall,
                )
                OutlinedTextField(
                    value = passphrase,
                    onValueChange = {
                        passphrase = it
                        localError = null
                    },
                    label = { Text("Backup Passphrase") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Next,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_backup_passphrase_input"),
                )
                OutlinedTextField(
                    value = confirmPassphrase,
                    onValueChange = {
                        confirmPassphrase = it
                        localError = null
                    },
                    label = { Text("Confirm Passphrase") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Done,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_backup_passphrase_confirm_input"),
                )
                val err = localError
                if (err != null) {
                    Text(
                        text = err,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    when {
                        passphrase.length < BackupCodec.MIN_PASSPHRASE_LENGTH -> {
                            localError = "Use at least ${BackupCodec.MIN_PASSPHRASE_LENGTH} characters."
                        }
                        passphrase != confirmPassphrase -> {
                            localError = "Passphrases do not match."
                        }
                        else -> {
                            val chars = passphrase.toCharArray()
                            passphrase = ""
                            confirmPassphrase = ""
                            onExportEncrypted(chars)
                        }
                    }
                },
                shape = DialogButtonShape,
                modifier = Modifier.testTag("settings_backup_export_encrypted_confirm"),
            ) {
                Text(
                    text = "Lock & Save",
                    color = MaterialTheme.colorScheme.primary,
                    style = ExpressiveTheme.typography.labelLargeEmphasized,
                )
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(
                    onClick = {
                        passphrase = ""
                        confirmPassphrase = ""
                        onExportPlain()
                    },
                    shape = DialogButtonShape,
                    modifier = Modifier.testTag("settings_backup_export_plain_confirm"),
                ) {
                    Text(
                        text = "Plain v2",
                        color = MaterialTheme.colorScheme.secondary,
                        style = ExpressiveTheme.typography.labelLargeEmphasized,
                    )
                }
                TextButton(
                    onClick = onDismiss,
                    shape = DialogButtonShape,
                ) {
                    Text(
                        text = "Cancel",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = ExpressiveTheme.typography.labelLargeEmphasized,
                    )
                }
            }
        },
    )
}

/**
 * Dialog shown when importing an AES-256-GCM encrypted `.caisse` v3 backup file.
 */
@Composable
internal fun BackupRestorePassphraseDialog(
    errorMessage: String?,
    onDismiss: () -> Unit,
    onUnlock: (CharArray) -> Unit,
) {
    var passphrase by remember { mutableStateOf("") }

    DisposableEffect(Unit) {
        onDispose { passphrase = "" }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = DialogShape,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        titleContentColor = MaterialTheme.colorScheme.onSurface,
        textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.testTag("settings_restore_passphrase_dialog"),
        icon = {
            Icon(
                imageVector = CaisseIcons.Security,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
        },
        title = {
            Text(
                text = "Unlock Protected Backup",
                style = ExpressiveTheme.typography.titleLargeEmphasized,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "This .caisse backup is protected with a passphrase. Enter it to verify and preview your records.",
                    style = MaterialTheme.typography.bodySmall,
                )
                OutlinedTextField(
                    value = passphrase,
                    onValueChange = { passphrase = it },
                    label = { Text("Backup Passphrase") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Done,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_restore_passphrase_input"),
                )
                if (!errorMessage.isNullOrBlank()) {
                    Text(
                        text = errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val chars = passphrase.toCharArray()
                    passphrase = ""
                    onUnlock(chars)
                },
                shape = DialogButtonShape,
                modifier = Modifier.testTag("settings_restore_passphrase_unlock_button"),
            ) {
                Text(
                    text = "Decrypt",
                    color = MaterialTheme.colorScheme.primary,
                    style = ExpressiveTheme.typography.labelLargeEmphasized,
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                shape = DialogButtonShape,
            ) {
                Text(
                    text = "Cancel",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = ExpressiveTheme.typography.labelLargeEmphasized,
                )
            }
        },
    )
}

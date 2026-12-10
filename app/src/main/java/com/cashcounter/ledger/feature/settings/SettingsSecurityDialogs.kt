package com.cashcounter.ledger.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.cashcounter.ledger.core.designsystem.CaisseIcons
import com.cashcounter.ledger.core.designsystem.ExpressiveTheme
import com.cashcounter.ledger.core.ui.ApplyWindowBlurBehind
import com.cashcounter.ledger.core.ui.RegisterBackdropBlurEffect
import com.cashcounter.ledger.domain.settings.backup.BackupCodec

private val DialogShape = RoundedCornerShape(10.dp)
private val DialogButtonShape = RoundedCornerShape(8.dp)

/**
 * Dialog shown before exporting a `.caisse` backup allowing the user to lock the file with
 * a passphrase (schema v3), or save a standard backup without a passphrase (schema v2).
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

    RegisterBackdropBlurEffect()

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = DialogShape,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        titleContentColor = MaterialTheme.colorScheme.onSurface,
        textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.testTag("settings_backup_passphrase_dialog"),
        icon = {
            ApplyWindowBlurBehind()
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
                        text = "Standard",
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
 * Dialog shown when importing a passphrase-protected `.caisse` v3 backup file.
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

    RegisterBackdropBlurEffect()

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = DialogShape,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        titleContentColor = MaterialTheme.colorScheme.onSurface,
        textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.testTag("settings_restore_passphrase_dialog"),
        icon = {
            ApplyWindowBlurBehind()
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
                    text = "Unlock",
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

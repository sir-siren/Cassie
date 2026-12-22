/**
 * Standalone recovery screen shown after an uncaught process exception.
 *
 * Avoids Room, SQLCipher, and DataStore so relaunching works even if storage failed.
 * Offers copy-code, relaunch, and prefilled GitHub issue reporting without user data.
 *
 * @module core/safety/CrashRecoveryActivity
 * @fileoverview Display crash summary and relaunch actions
 * @version 3.3.0
 * @since 3.2.0
 * @license MIT
 */
package com.cashcounter.ledger.core.safety

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.cashcounter.ledger.MainActivity
import com.cashcounter.ledger.core.designsystem.CashLedgerTheme
import com.cashcounter.ledger.core.designsystem.ExpressiveTheme
import com.cashcounter.ledger.core.ui.SafePlatformActions
import com.cashcounter.ledger.core.ui.ShareUtils

class CrashRecoveryActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        runCatching { enableEdgeToEdge() }
        val diagnostic = sanitizeDiagnosticExtra(intent)

        setContent {
            CashLedgerTheme(themeMode = "SYSTEM", hapticsEnabled = false) {
                CrashRecoveryScreen(
                    diagnosticSummary = diagnostic,
                    onRelaunch = {
                        val launchIntent = Intent(this, MainActivity::class.java).apply {
                            addFlags(
                                Intent.FLAG_ACTIVITY_NEW_TASK or
                                    Intent.FLAG_ACTIVITY_CLEAR_TASK,
                            )
                        }
                        startActivity(launchIntent)
                        finish()
                    },
                    onCopyDiagnostic = {
                        ShareUtils.copyToClipboard(
                            context = this,
                            label = "Caisse Diagnostic",
                            text = diagnostic,
                            toastMessage = "Sanitized diagnostic copied",
                        )
                    },
                    onReportGitHub = {
                        val issueUrl = CaisseCrashShield.buildGitHubIssueUrl(diagnosticSummary = diagnostic)
                        val opened = runCatching {
                            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(issueUrl)))
                            true
                        }.getOrDefault(false)
                        if (!opened) {
                            ShareUtils.copyToClipboard(
                                context = this,
                                label = "Caisse Diagnostic",
                                text = diagnostic,
                                toastMessage = "No browser found: diagnostic copied",
                            )
                            SafePlatformActions.safeToast(this, "Copied crash code. Open GitHub Issues to report.")
                        }
                    },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
    }

    private fun sanitizeDiagnosticExtra(sourceIntent: Intent?): String {
        val raw = runCatching { sourceIntent?.getStringExtra(EXTRA_DIAGNOSTIC_SUMMARY) }.getOrNull()
        val cleaned = raw
            ?.filter { ch -> ch == '\n' || (!ch.isISOControl() && ch != '\u0000') }
            ?.trim()
            ?.take(1200)
        return cleaned?.takeIf { it.isNotEmpty() }
            ?: "Caisse recovered safely from an unexpected error."
    }

    companion object {
        const val EXTRA_DIAGNOSTIC_SUMMARY = "extra_diagnostic_summary"
    }
}

@Composable
private fun CrashRecoveryScreen(
    diagnosticSummary: String,
    onRelaunch: () -> Unit,
    onCopyDiagnostic: () -> Unit,
    onReportGitHub: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val palette = ExpressiveTheme.palette

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(cs.background)
            .safeDrawingPadding()
            .padding(20.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "Caisse Protected Your Ledger",
                style = ExpressiveTheme.typography.headlineMediumEmphasized,
                color = cs.onBackground,
                textAlign = TextAlign.Center,
            )
            Text(
                text = "An unexpected error occurred. Your saved slips stay safe and your active draft was preserved for relaunch.",
                style = MaterialTheme.typography.bodyMedium,
                color = cs.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = cs.surfaceContainerLow,
                border = BorderStroke(1.dp, palette.border),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = diagnosticSummary,
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                    color = cs.onSurface,
                    modifier = Modifier.padding(12.dp),
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = onCopyDiagnostic,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("crash_recovery_copy_button"),
                ) {
                    Text("Copy Code")
                }
                Button(
                    onClick = onRelaunch,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("crash_recovery_relaunch_button"),
                ) {
                    Text("Relaunch Caisse")
                }
            }
            OutlinedButton(
                onClick = onReportGitHub,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("crash_recovery_github_button"),
            ) {
                Text("Report Issue on GitHub")
            }
        }
    }
}

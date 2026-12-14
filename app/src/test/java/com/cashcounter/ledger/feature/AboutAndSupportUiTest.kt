package com.cashcounter.ledger.feature

import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToKey
import androidx.compose.ui.test.performTextInput
import com.cashcounter.ledger.BuildConfig
import com.cashcounter.ledger.core.designsystem.CashLedgerTheme
import com.cashcounter.ledger.core.ui.WindowSizeTier
import com.cashcounter.ledger.feature.settings.SettingsScreen
import com.cashcounter.ledger.feature.settings.SettingsUiState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp-xxhdpi")
class AboutAndSupportUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun mountSettingsScreen() {
        composeRule.setContent {
            CashLedgerTheme(themeMode = "DARK", compactDensity = false) {
                SettingsScreen(
                    state = SettingsUiState(),
                    windowTier = WindowSizeTier.COMPACT,
                    listState = rememberLazyListState(),
                    showWipeConfirm = false,
                    onThemeModeChange = {},
                    onCompactDensityChange = {},
                    onShopNameChange = {},
                    onShowCoinsChange = {},
                    onHapticsEnabledChange = {},
                    onKeepScreenAwakeChange = {},
                    onConfirmBeforeClearChange = {},
                    onAutoDetectShiftChange = {},
                    onDefaultGstChange = {},
                    onWordsLanguageChange = {},
                    onPrivacyScreenChange = {},
                    onAppLockChange = {},
                    onBackupReminderDaysChange = {},
                    onExportCashPdf = {},
                    onExportCsv = {},
                    onExportCalcPdf = {},
                    onExportBackup = {},
                    onRestoreBackup = {},
                    onRequestWipe = {},
                    onDismissWipe = {},
                    onConfirmWipe = {},
                    onCheckForUpdates = {},
                    onDownloadUpdate = {},
                    onInstallUpdate = {},
                )
            }
        }
        composeRule.waitForIdle()
    }

    private fun assertNoTechnicalStorageJargonDisplayed() {
        val forbidden = listOf("SQLite", "SQLCipher", "AES-256", "Keystore", "Encrypted")
        forbidden.forEach { term ->
            assertEquals(
                "UI must not display '$term'",
                0,
                composeRule.onAllNodesWithText(term, substring = true, ignoreCase = true)
                    .fetchSemanticsNodes().size,
            )
        }
    }

    @Test
    fun settingsBottomButton_opensAboutAndSupport_andSupportsSearchLicensesPoliciesAndBack() {
        mountSettingsScreen()

        // Scroll to the bottom of Settings and tap About & Support.
        composeRule.onNodeWithTag("settings_list").performScrollToKey("settings_about_support")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_about_support_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        // Verify About and support screen rows match the requested layout.
        composeRule.onNodeWithTag("about_and_support_screen").assertIsDisplayed()
        composeRule.onNodeWithText("About and support").assertIsDisplayed()
        composeRule.onNodeWithTag("about_version_row").assertIsDisplayed()
        composeRule.onNodeWithText(BuildConfig.VERSION_NAME).assertIsDisplayed()
        composeRule.onNodeWithTag("about_release_row").assertIsDisplayed()
        composeRule.onNodeWithText(BuildConfig.VERSION_CODE.toString()).assertIsDisplayed()

        composeRule.onNodeWithTag("about_row_privacy_policy").assertIsDisplayed()
        composeRule.onNodeWithTag("about_row_third_party_licenses").assertIsDisplayed()
        composeRule.onNodeWithTag("about_row_terms_of_use").assertIsDisplayed()
        composeRule.onNodeWithTag("about_row_platform_rules").assertIsDisplayed()
        composeRule.onNodeWithTag("about_row_cookie_policy").assertIsDisplayed()
        composeRule.onNodeWithTag("about_row_support").assertIsDisplayed()
        assertNoTechnicalStorageJargonDisplayed()

        // Open Privacy Policy bottom sheet and close it.
        composeRule.onNodeWithTag("about_row_privacy_policy").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("about_policy_sheet").assertIsDisplayed()
        assertNoTechnicalStorageJargonDisplayed()
        composeRule.onNodeWithTag("about_policy_close_button").performClick()
        composeRule.waitForIdle()

        // Open Support bottom sheet and verify diagnostics & external support actions exist.
        composeRule.onNodeWithTag("about_row_support").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("about_copy_diagnostics_button").assertIsDisplayed()
        composeRule.onNodeWithTag("about_external_link_button").assertIsDisplayed()
        composeRule.onNodeWithTag("about_policy_close_button").performClick()
        composeRule.waitForIdle()

        // Open Third-party Licenses, expand an item, and navigate back.
        composeRule.onNodeWithTag("about_row_third_party_licenses").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("about_licenses_list").assertIsDisplayed()
        composeRule.onNodeWithTag("about_license_caisse_mit").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        assertNoTechnicalStorageJargonDisplayed()
        composeRule.onNodeWithTag("about_back_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("about_and_support_list").assertIsDisplayed()

        // Filter items with inline Search and then clear/close search.
        composeRule.onNodeWithTag("about_search_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("about_search_input").performTextInput("Cookie")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("about_row_cookie_policy").assertIsDisplayed()
        assertEquals(
            0,
            composeRule.onAllNodesWithText("Terms of Use").fetchSemanticsNodes().size,
        )

        // Back once closes search, back again returns to Settings.
        composeRule.onNodeWithTag("about_back_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("about_row_terms_of_use").assertIsDisplayed()

        composeRule.onNodeWithTag("about_back_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_list").assertIsDisplayed()
    }
}

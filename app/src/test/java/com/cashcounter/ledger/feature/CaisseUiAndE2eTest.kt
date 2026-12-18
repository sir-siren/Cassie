package com.cashcounter.ledger.feature

import android.content.Context
import android.os.Looper
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToKey
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.cashcounter.ledger.CashLedgerAppContent
import com.cashcounter.ledger.core.database.AppDatabase
import com.cashcounter.ledger.core.designsystem.CashLedgerTheme
import com.cashcounter.ledger.core.model.ShiftTag
import com.cashcounter.ledger.core.model.TillVarianceStatus
import com.cashcounter.ledger.core.model.UserSettings
import com.cashcounter.ledger.core.model.WordsLanguage
import com.cashcounter.ledger.core.safety.FailsafeEventBus
import com.cashcounter.ledger.core.testing.FakePreferencesRepository
import com.cashcounter.ledger.data.calculator.RoomCalculatorHistoryRepository
import com.cashcounter.ledger.data.counter.RoomCashCountRepository
import com.cashcounter.ledger.data.settings.RoomBackupRestoreExecutor
import com.cashcounter.ledger.feature.calculator.CalculatorViewModel
import com.cashcounter.ledger.feature.counter.CashCounterViewModel
import com.cashcounter.ledger.feature.history.HistoryViewModel
import com.cashcounter.ledger.feature.history.SummaryWindow
import com.cashcounter.ledger.feature.settings.SettingsViewModel
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import java.math.BigInteger

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp-xxhdpi")
class CaisseUiAndE2eTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var db: AppDatabase
    private lateinit var cashRepo: RoomCashCountRepository
    private lateinit var calcRepo: RoomCalculatorHistoryRepository
    private lateinit var prefsRepo: FakePreferencesRepository
    private lateinit var counterVm: CashCounterViewModel
    private lateinit var calcVm: CalculatorViewModel
    private lateinit var historyVm: HistoryViewModel
    private lateinit var settingsVm: SettingsViewModel

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        cashRepo = RoomCashCountRepository { db }
        calcRepo = RoomCalculatorHistoryRepository { db }
    }

    @After
    fun tearDown() {
        db.close()
    }

    private fun waitForCondition(timeoutMillis: Long = 5_000L, condition: () -> Boolean) {
        composeRule.waitUntil(timeoutMillis) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            condition()
        }
        Shadows.shadowOf(Looper.getMainLooper()).idle()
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

    private fun mountApp(initialSettings: UserSettings) {
        prefsRepo = FakePreferencesRepository(initialSettings)
        counterVm = CashCounterViewModel(cashRepo, prefsRepo)
        calcVm = CalculatorViewModel(calcRepo, prefsRepo)
        historyVm = HistoryViewModel(cashRepo, prefsRepo)
        settingsVm = SettingsViewModel(
            preferencesRepository = prefsRepo,
            cashCountRepository = cashRepo,
            calculatorHistoryRepository = calcRepo,
            backupRestoreExecutor = RoomBackupRestoreExecutor { db },
            wipeAllAction = {
                cashRepo.clearAll()
                calcRepo.clearAll()
                prefsRepo.clearDraft()
            },
        )
        composeRule.setContent {
            val settings by prefsRepo.state.collectAsStateWithLifecycle()
            CashLedgerTheme(
                themeMode = settings.themeMode,
                hapticsEnabled = settings.hapticsEnabled,
            ) {
                CashLedgerAppContent(
                    settings = settings,
                    counterViewModel = counterVm,
                    calculatorViewModel = calcVm,
                    historyViewModel = historyVm,
                    settingsViewModel = settingsVm,
                )
            }
        }
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        composeRule.waitForIdle()
    }

    @Test
    fun counterUnlimitedInputSeparateNotesAndCoinsContainersAndStandardNavbar() {
        mountApp(UserSettings(themeMode = "LIGHT", onboardingCompleted = true))

        // Light Theme Figma bottom navigation bar (icon-only with lime rounded pill) and Counter header
        composeRule.onNodeWithTag("bottom_navbar").assertIsDisplayed()
        assertEquals(0, composeRule.onAllNodesWithTag("floating_bottom_navbar").fetchSemanticsNodes().size)
        composeRule.onNodeWithTag("nav_calculator").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Calculator").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("History").assertIsDisplayed()
        composeRule.onNodeWithText("Counter").assertIsDisplayed()
        composeRule.onNodeWithTag("counter_notes_container").assertIsDisplayed()
        assertEquals(0, composeRule.onAllNodesWithTag("currency_status_badge").fetchSemanticsNodes().size)
        // Verify removed drawer switcher, opening float, and dock tag/step buttons are absent
        assertEquals(0, composeRule.onAllNodesWithTag("counter_drawer_bar").fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithTag("counter_float_toggle").fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithTag("counter_dock_step").fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithTag("counter_dock_details").fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithText("Main Till").fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithText("Counter 2").fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithText("Float").fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithTag("counter_thumb_dock").fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithTag("counter_quick_save_button").fetchSemanticsNodes().size)
        assertNoTechnicalStorageJargonDisplayed()

        // Enter 50,000 notes of ₹500 -> ₹2,50,00,000
        composeRule.onNodeWithTag("denom_input_N500").performTextInput("50000")
        waitForCondition {
            counterVm.uiState.value.grandTotal == BigInteger.valueOf(25_000_000L)
        }
        composeRule.onNodeWithTag("counter_grand_total_text")
            .assertIsDisplayed()
            .assertTextContains("₹2,50,00,000")
        composeRule.onNodeWithTag("counter_notes_count_text")
            .assertIsDisplayed()
            .assertTextContains("50,000")

        // Enter 12,500,000 notes of ₹500 (far above old 100,000 limit!) -> ₹6,25,00,00,000
        composeRule.onNodeWithTag("denom_input_N500").performTextClearance()
        composeRule.onNodeWithTag("denom_input_N500").performTextInput("12500000")
        waitForCondition {
            counterVm.uiState.value.grandTotal == BigInteger("6250000000")
        }
        composeRule.onNodeWithTag("counter_grand_total_text")
            .assertIsDisplayed()
            .assertTextContains("₹6,25,00,00,000")

        // Add ₹200 x 5, then clear ₹500 row -> ₹500 resets while ₹200 stays ₹1,000
        composeRule.onNodeWithTag("denom_input_N200").performTextInput("5")
        waitForCondition {
            counterVm.uiState.value.noteRows.firstOrNull { it.spec.id == "N200" }?.count == BigInteger.valueOf(5L)
        }
        composeRule.onNodeWithTag("denom_clear_N500").performScrollTo().performClick()
        waitForCondition { counterVm.uiState.value.grandTotal == BigInteger.valueOf(1_000L) }
        composeRule.onNodeWithTag("counter_grand_total_text").assertTextContains("₹1,000")

        // Scroll to separate Coins container -> verify ₹20 Coin and ₹10 Coin work independently
        composeRule.onNodeWithTag("counter_denomination_list").performScrollToKey("coins_container")
        composeRule.onNodeWithTag("counter_coins_container").assertIsDisplayed()
        composeRule.onNodeWithTag("denom_inc_C20").performScrollTo().performClick()
        composeRule.onNodeWithTag("denom_inc_C10").performScrollTo().performClick()
        waitForCondition { counterVm.uiState.value.grandTotal == BigInteger.valueOf(1_030L) }
        assertEquals(BigInteger.valueOf(30L), counterVm.uiState.value.coinsTotal)
        assertEquals(BigInteger.valueOf(1_000L), counterVm.uiState.value.notesTotal)

        // Scroll to Register Entry footer
        composeRule.onNodeWithTag("counter_denomination_list").performScrollToKey("counter_footer")
        composeRule.onNodeWithTag("register_entry_card").assertIsDisplayed()
        composeRule.onNodeWithText("REGISTER ENTRY").assertIsDisplayed()
    }

    @Test
    fun calculatorRemovesPrecisionBadgeSupportsGstAndOffersPdfExportInTape() {
        mountApp(UserSettings(themeMode = "DARK", onboardingCompleted = true, confirmBeforeClear = true))

        // Put a count in Counter to test Reset Counts quick action
        composeRule.onNodeWithTag("denom_input_N500").performTextInput("4")
        waitForCondition { counterVm.uiState.value.grandTotal == BigInteger.valueOf(2_000L) }

        // Navigate to Calculator
        composeRule.onNodeWithTag("nav_calculator").performClick()
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        composeRule.waitForIdle()

        // Word "PRECISION" must NOT appear anywhere in Calculator
        assertEquals(
            0,
            composeRule.onAllNodesWithText("PRECISION", substring = true, ignoreCase = true)
                .fetchSemanticsNodes().size,
        )
        assertNoTechnicalStorageJargonDisplayed()

        // Verify Quick Actions Row contains ONLY +GST and Round (top Clear chip removed; AC lives on keypad)
        composeRule.onNodeWithTag("calc_quick_actions_row").assertIsDisplayed()
        assertEquals(0, composeRule.onAllNodesWithTag("calc_quick_clear_all").fetchSemanticsNodes().size)
        composeRule.onNodeWithTag("calc_quick_gst").assertIsDisplayed().assertIsNotEnabled()
        composeRule.onNodeWithTag("calc_quick_round").assertIsDisplayed().assertIsNotEnabled()
        assertEquals(0, composeRule.onAllNodesWithTag("calc_quick_reset_counts").fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithTag("calc_split_notes_button").fetchSemanticsNodes().size)

        // Enter 1000 -> chips activate, tap +18% GST -> 1,180, and keypad AC clears cleanly
        composeRule.onNodeWithTag("calc_key_1").performClick()
        composeRule.onNodeWithTag("calc_key_0").performClick()
        composeRule.onNodeWithTag("calc_key_0").performClick()
        composeRule.onNodeWithTag("calc_key_0").performClick()
        waitForCondition { calcVm.uiState.value.numericValue != null }
        composeRule.onNodeWithTag("calc_quick_gst").assertIsEnabled().performClick()
        waitForCondition { calcVm.uiState.value.expression == "1180" && calcVm.uiState.value.history.isNotEmpty() }
        composeRule.onNodeWithTag("calc_display_text").assertTextContains("1,180")
        composeRule.onNodeWithTag("calc_key_ac").performClick()
        waitForCondition { calcVm.uiState.value.expression.isEmpty() }
        composeRule.onNodeWithTag("calc_display_text").assertTextContains("0")
        composeRule.onNodeWithTag("calc_key_1").performClick()
        composeRule.onNodeWithTag("calc_key_0").performClick()
        composeRule.onNodeWithTag("calc_key_0").performClick()
        composeRule.onNodeWithTag("calc_key_0").performClick()
        waitForCondition { calcVm.uiState.value.expression == "1000" }

        // Open Calculation History sheet -> verify History wording (no "Tape"), PDF export button & Confirm Clear dialog
        composeRule.onNodeWithTag("calc_tape_button").performClick()
        waitForCondition {
            composeRule.onAllNodesWithTag("calc_export_pdf_button").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Calculation History").assertIsDisplayed()
        assertEquals(
            0,
            composeRule.onAllNodesWithText("Tape", substring = true, ignoreCase = true)
                .fetchSemanticsNodes().size,
        )
        composeRule.onNodeWithTag("calc_export_pdf_button").assertIsDisplayed()
        composeRule.onNodeWithTag("calc_clear_tape_button").assertIsDisplayed().performClick()
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("calc_clear_history_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("calc_clear_history_cancel_button").performClick()
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        composeRule.waitForIdle()
        assertTrue(calcVm.uiState.value.history.isNotEmpty())
        assertNoTechnicalStorageJargonDisplayed()
    }

    @Test
    fun fullEndToEndSmokeTest_onboardingSaveHistoryNoCsvInHistorySettingsCsvAndPdfExports() {
        // Start as brand new user -> Onboarding must appear with zero technical storage jargon or 120fps hype
        mountApp(UserSettings(themeMode = "DARK", onboardingCompleted = false))
        composeRule.onNodeWithTag("onboarding_screen").assertIsDisplayed()
        assertNoTechnicalStorageJargonDisplayed()
        assertEquals(
            0,
            composeRule.onAllNodesWithText("fps", substring = true, ignoreCase = true)
                .fetchSemanticsNodes().size,
        )

        // Walk through 3-step onboarding and verify page 2 also has zero SQLite/encryption text
        composeRule.onNodeWithTag("onboarding_next").performClick()
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        composeRule.waitForIdle()
        assertNoTechnicalStorageJargonDisplayed()

        composeRule.onNodeWithTag("onboarding_next").performClick()
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("onboarding_get_started").performClick()
        waitForCondition { prefsRepo.state.value.onboardingCompleted }

        // Counter tab -> rapid sequential keystrokes must stay in order at end without cursor jumping
        composeRule.onNodeWithTag("denom_input_N500").performTextInput("1")
        composeRule.onNodeWithTag("denom_input_N500").performTextInput("0")
        waitForCondition { counterVm.uiState.value.grandTotal == BigInteger.valueOf(5_000L) }

        // Scroll to Register Entry, fill party name, and tap Save
        composeRule.onNodeWithTag("counter_denomination_list").performScrollToKey("counter_footer")
        composeRule.onNodeWithTag("counter_party_input").performTextInput("Kochi Jewelers")
        waitForCondition { counterVm.uiState.value.partyName == "Kochi Jewelers" }
        composeRule.onNodeWithTag("counter_save_button").performScrollTo().performClick()
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        composeRule.waitForIdle()

        // Switch to History tab -> verify saved slip, NO CSV export button in History, and no encryption text
        composeRule.onNodeWithTag("nav_history").performClick()
        waitForCondition { historyVm.uiState.value.totalCount == 1 }
        assertEquals(0, composeRule.onAllNodesWithTag("history_export_csv_button").fetchSemanticsNodes().size)
        composeRule.onNodeWithText("Kochi Jewelers").assertIsDisplayed()
        assertNoTechnicalStorageJargonDisplayed()

        // Switch to Settings tab -> verify zero encryption/SQLite/cipher copy, 5 languages, CSV + PDF exports
        composeRule.onNodeWithTag("nav_settings").performClick()
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        composeRule.waitForIdle()
        assertNoTechnicalStorageJargonDisplayed()

        composeRule.onNodeWithTag("settings_theme_light").performScrollTo().performClick()
        waitForCondition { prefsRepo.state.value.themeMode == "LIGHT" }

        composeRule.onNodeWithTag("settings_words_en_in").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("settings_words_en_intl").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("settings_words_hi").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("settings_words_ml").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("settings_words_ta").performScrollTo().performClick()
        waitForCondition { prefsRepo.state.value.wordsLanguage == WordsLanguage.TA }

        composeRule.onNodeWithTag("settings_list").performScrollToKey("settings_privacy")
        composeRule.onNodeWithTag("settings_export_button_group").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("settings_export_cash_pdf_button").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("settings_export_csv_button").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("settings_export_pdf_button").performScrollTo().assertIsDisplayed()
        assertNoTechnicalStorageJargonDisplayed()

        // Return to Counter -> verify Tamil words render in Light Theme
        composeRule.onNodeWithTag("nav_counter").performClick()
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("counter_denomination_list").performScrollToKey("notes_container")
        composeRule.onNodeWithTag("denom_input_N500").performTextClearance()
        composeRule.onNodeWithTag("denom_input_N500").performTextInput("2")
        waitForCondition {
            counterVm.uiState.value.grandTotal == BigInteger.valueOf(1_000L) &&
                counterVm.uiState.value.amountInWords.contains("ஆயிரம்")
        }
        assertTrue(counterVm.uiState.value.amountInWords.contains("ரூபாய்"))
    }

    @Test
    fun v22FeaturesE2e_reconciliationBundlePresetsBridgeShiftTagsHistoryWindowsAndAppLock() {
        mountApp(UserSettings(themeMode = "LIGHT", onboardingCompleted = true))

        // 1. Select +10 bundle preset and increment ₹500 -> ₹5,000
        composeRule.onNodeWithTag("notes_bundle_10").performScrollTo().performClick()
        waitForCondition { counterVm.uiState.value.noteStepSize == 10 }
        composeRule.onNodeWithTag("denom_inc_N500").performScrollTo().performClick()
        waitForCondition { counterVm.uiState.value.grandTotal == BigInteger.valueOf(5_000L) }
        composeRule.onNodeWithTag("counter_grand_total_text").assertTextContains("₹5,000")

        // 2. Open Till Reconciliation and enter ₹5,000 target -> Exact Match
        composeRule.onNodeWithTag("counter_reconcile_toggle").performClick()
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("counter_expected_input").performTextInput("5000")
        waitForCondition {
            counterVm.uiState.value.varianceStatus == TillVarianceStatus.EXACT_MATCH
        }
        composeRule.onNodeWithTag("counter_variance_banner")
            .assertIsDisplayed()
            .assertTextContains("Exact Match", substring = true)

        // 3. Verify Send to Calc button is removed from Counter, then switch to Calculator and enter 5000
        assertEquals(0, composeRule.onAllNodesWithTag("counter_send_to_calc_button").fetchSemanticsNodes().size)
        composeRule.onNodeWithTag("nav_calculator").performClick()
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("calc_key_5").performClick()
        composeRule.onNodeWithTag("calc_key_0").performClick()
        composeRule.onNodeWithTag("calc_key_0").performClick()
        composeRule.onNodeWithTag("calc_key_0").performClick()
        waitForCondition { calcVm.uiState.value.expression == "5000" }
        composeRule.onNodeWithTag("calc_display_text").assertTextContains("5000")

        // 4. Add +18% GST (= 5900) and send back to Counter as Till Target via Calc -> Counter bridge
        composeRule.onNodeWithTag("calc_quick_gst").performClick()
        waitForCondition { calcVm.uiState.value.expression == "5900" }
        composeRule.onNodeWithTag("calc_send_to_counter_button").performClick()
        waitForCondition { counterVm.uiState.value.expectedAmount == BigInteger.valueOf(5_900L) }
        composeRule.onNodeWithTag("counter_variance_banner")
            .assertIsDisplayed()
            .assertTextContains("Shortage", substring = true)

        // 5. Scroll to Register Entry, verify 2-button Copy + Share row & Share Drawer options, then Save
        composeRule.onNodeWithTag("counter_denomination_list").performScrollToKey("counter_footer")
        if (counterVm.uiState.value.shiftTag != ShiftTag.MORNING) {
            composeRule.onNodeWithTag("shift_tag_morning").performScrollTo().performClick()
        }
        waitForCondition { counterVm.uiState.value.shiftTag == ShiftTag.MORNING }
        composeRule.onNodeWithTag("counter_copy_button").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("counter_share_button").performScrollTo().assertIsDisplayed()
        assertEquals(0, composeRule.onAllNodesWithTag("counter_share_image_button").fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithTag("counter_export_pdf_button").fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithTag("counter_export_csv_button").fetchSemanticsNodes().size)

        // Open Share drawer and verify all 3 export buttons + close X button
        composeRule.onNodeWithTag("counter_share_button").performClick()
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("counter_share_drawer").assertIsDisplayed()
        composeRule.onNodeWithTag("counter_share_image_button").assertIsDisplayed()
        composeRule.onNodeWithTag("counter_export_pdf_button").assertIsDisplayed()
        composeRule.onNodeWithTag("counter_export_csv_button").assertIsDisplayed()
        composeRule.onNodeWithTag("counter_share_drawer_close").assertIsDisplayed().performClick()
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        composeRule.waitForIdle()
        assertEquals(0, composeRule.onAllNodesWithTag("counter_share_drawer").fetchSemanticsNodes().size)

        composeRule.onNodeWithTag("counter_party_input").performScrollTo().performTextInput("Desk A")
        waitForCondition { counterVm.uiState.value.partyName == "Desk A" }
        composeRule.onNodeWithTag("counter_save_button").performScrollTo().performClick()
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        composeRule.waitForIdle()

        // 6. Switch to History -> verify Ledger hides date-range chips & bar chart, while Analytics owns them
        composeRule.onNodeWithTag("nav_history").performClick()
        waitForCondition { historyVm.uiState.value.totalCount == 1 }
        assertEquals(0, composeRule.onAllNodesWithTag("history_window_selector").fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithTag("history_window_seven_days").fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithTag("history_flow_chart").fetchSemanticsNodes().size)
        composeRule.onNodeWithText("Morning Shift").assertIsDisplayed()

        // Switch to Analytics -> verify Net Flow hero card is HIDDEN and only period selector + trend graph show
        composeRule.onNodeWithTag("history_mode_analytics").assertIsDisplayed().performClick()
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("history_window_selector").assertIsDisplayed()
        composeRule.onNodeWithTag("history_window_today").assertIsDisplayed()
        composeRule.onNodeWithTag("history_flow_chart").assertIsDisplayed()
        assertEquals(0, composeRule.onAllNodesWithTag("history_audit_pdf_button").fetchSemanticsNodes().size)
        assertEquals(
            0,
            composeRule.onAllNodesWithText("Net Flow", substring = true, ignoreCase = true)
                .fetchSemanticsNodes().size,
        )
        composeRule.onNodeWithTag("history_window_seven_days").assertIsDisplayed().performClick()
        waitForCondition {
            historyVm.uiState.value.filterState.summaryWindow == SummaryWindow.SEVEN_DAYS
        }
        composeRule.onNodeWithTag("history_flow_chart").assertIsDisplayed()
        composeRule.onNodeWithTag("history_window_thirty_days").assertIsDisplayed().performClick()
        waitForCondition {
            historyVm.uiState.value.filterState.summaryWindow == SummaryWindow.THIRTY_DAYS
        }
        composeRule.onNodeWithTag("history_flow_chart").assertIsDisplayed()
        composeRule.onNodeWithTag("history_window_this_month").performScrollTo().performClick()
        waitForCondition {
            historyVm.uiState.value.filterState.summaryWindow == SummaryWindow.THIS_MONTH
        }
        composeRule.onNodeWithTag("history_flow_chart").assertIsDisplayed()
        composeRule.onNodeWithTag("history_window_all_time").performScrollTo().performClick()
        waitForCondition {
            historyVm.uiState.value.filterState.summaryWindow == SummaryWindow.ALL_TIME
        }
        composeRule.onNodeWithTag("history_flow_chart").assertIsDisplayed()

        // Return to Ledger -> verify chips & chart disappear again and open detail sheet for Slip PDF
        composeRule.onNodeWithTag("history_mode_ledger").assertIsDisplayed().performClick()
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        composeRule.waitForIdle()
        assertEquals(0, composeRule.onAllNodesWithTag("history_window_selector").fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithTag("history_flow_chart").fetchSemanticsNodes().size)

        val savedId = historyVm.uiState.value.dayGroups.first().items.first().record.id
        composeRule.onNodeWithTag("history_record_$savedId").performClick()
        waitForCondition { historyVm.uiState.value.selectedRecord != null }
        composeRule.onNodeWithTag("history_detail_pdf_button").performScrollTo().assertIsDisplayed()
        assertNoTechnicalStorageJargonDisplayed()
        historyVm.selectRecord(null)
        waitForCondition { historyVm.uiState.value.selectedRecord == null }

        // 7. Switch to Settings -> verify App Lock toggle & Cash History PDF export button
        composeRule.onNodeWithTag("nav_settings").performClick()
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_list").performScrollToKey("settings_privacy")
        composeRule.onNodeWithTag("settings_app_lock_switch").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("settings_export_cash_pdf_button").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("settings_list").performScrollToKey("settings_brand_hero")
        composeRule.onNodeWithTag("settings_version_chip").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_check_updates_button").assertIsDisplayed()
        assertNoTechnicalStorageJargonDisplayed()
    }

    @Test
    fun coinsStepSelectorAndV3SettingsControlsUiTest() {
        mountApp(UserSettings(themeMode = "DARK", onboardingCompleted = true))

        // Scroll to Coins section, tap +10 coin step preset, and increment ₹20 Coin
        composeRule.onNodeWithTag("counter_denomination_list").performScrollToKey("coins_container")
        composeRule.onNodeWithTag("coins_bundle_10").performScrollTo().performClick()
        waitForCondition { counterVm.uiState.value.coinStepSize == 10 }
        assertEquals(1, counterVm.uiState.value.noteStepSize)

        composeRule.onNodeWithTag("denom_inc_C20").performScrollTo().performClick()
        waitForCondition { counterVm.uiState.value.coinsTotal == BigInteger.valueOf(200L) }
        assertEquals(BigInteger.ZERO, counterVm.uiState.value.notesTotal)

        // Open Settings -> verify What's New, Row Density, GST Rate & Keep Awake (and removed controls are absent)
        composeRule.onNodeWithTag("nav_settings").performClick()
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("settings_whats_new_button").assertIsDisplayed().performClick()
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_changelog_sheet").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_changelog_drag_handle").performTouchInput { swipeUp() }
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_changelog_close").performClick()
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        composeRule.waitForIdle()
        assertEquals(0, composeRule.onAllNodesWithTag("settings_changelog_sheet").fetchSemanticsNodes().size)

        composeRule.onNodeWithTag("settings_list").performScrollToKey("settings_appearance")
        assertEquals(0, composeRule.onAllNodesWithText("ACCENT COLOR", substring = true, ignoreCase = true).fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithText("DEFAULT STARTUP", substring = true, ignoreCase = true).fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithTag("settings_shop_name_input").fetchSemanticsNodes().size)
        composeRule.onNodeWithTag("settings_density_compact").performScrollTo().performClick()
        waitForCondition { settingsVm.uiState.value.settings.compactDensity }

        composeRule.onNodeWithTag("settings_list").performScrollToKey("settings_counter_calc")
        assertEquals(0, composeRule.onAllNodesWithText("VISIBLE DENOMINATIONS", substring = true, ignoreCase = true).fetchSemanticsNodes().size)
        composeRule.onNodeWithTag("settings_keep_awake_switch").performScrollTo().performClick()
        waitForCondition { settingsVm.uiState.value.settings.keepScreenAwake }
        composeRule.onNodeWithTag("settings_gst_12").performScrollTo().performClick()
        waitForCondition { settingsVm.uiState.value.settings.defaultGstPercent == 12 }
        assertNoTechnicalStorageJargonDisplayed()

        // Verify Failsafe Info Chip Card displays a clear notice and closes cleanly without crashing
        FailsafeEventBus.report(
            title = "Export paused safely",
            detail = "No storage folder was available.",
        )
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("failsafe_info_chip_card").assertIsDisplayed()
        composeRule.onNodeWithTag("failsafe_chip_close").assertIsDisplayed().performClick()
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        composeRule.waitForIdle()
        assertEquals(0, composeRule.onAllNodesWithTag("failsafe_info_chip_card").fetchSemanticsNodes().size)
    }

    @Test
    fun v306Regression_liveRegisterHeightStableWarmTabsAndAmountInWordsInsideCounterCalc() {
        mountApp(UserSettings(themeMode = "LIGHT", onboardingCompleted = true))

        // 1. Live Register card height must stay rock-solid as words grow from 1 line to 2 lines
        val initialBounds = composeRule.onNodeWithTag("counter_total_card").getUnclippedBoundsInRoot()
        val initialHeight = initialBounds.bottom - initialBounds.top

        // ₹79,68,000 ("Seventy Nine Lakh Sixty Eight Thousand Rupees Only" -> 1 line)
        composeRule.onNodeWithTag("denom_input_N500").performTextInput("15936")
        waitForCondition { counterVm.uiState.value.grandTotal == BigInteger.valueOf(7_968_000L) }
        val midBounds = composeRule.onNodeWithTag("counter_total_card").getUnclippedBoundsInRoot()
        val midHeight = midBounds.bottom - midBounds.top
        assertEquals("Live Register card height must not jump at ₹79,68,000", initialHeight, midHeight)

        // ₹1,49,68,000 ("One Crore Forty Nine Lakh Sixty Eight Thousand Rupees Only" -> 2 lines)
        composeRule.onNodeWithTag("denom_input_N500").performTextClearance()
        composeRule.onNodeWithTag("denom_input_N500").performTextInput("29936")
        waitForCondition { counterVm.uiState.value.grandTotal == BigInteger.valueOf(14_968_000L) }
        val largeBounds = composeRule.onNodeWithTag("counter_total_card").getUnclippedBoundsInRoot()
        val largeHeight = largeBounds.bottom - largeBounds.top
        assertEquals("Live Register card height must not jump when amount-in-words wraps to 2 lines", initialHeight, largeHeight)

        // 2. Warm-mounted tab switching preserves Counter state without leaking inactive tab semantics
        composeRule.onNodeWithTag("nav_calculator").performClick()
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        composeRule.waitForIdle()
        assertEquals(0, composeRule.onAllNodesWithTag("counter_total_card").fetchSemanticsNodes().size)
        composeRule.onNodeWithTag("calc_display_text").assertIsDisplayed()

        composeRule.onNodeWithTag("nav_settings").performClick()
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        composeRule.waitForIdle()
        assertEquals(0, composeRule.onAllNodesWithTag("calc_display_text").fetchSemanticsNodes().size)

        // 3. Amount in Words lives inside Counter & Calculator section in Settings
        composeRule.onNodeWithTag("settings_list").performScrollToKey("settings_counter_calc")
        composeRule.onNodeWithTag("settings_words_en_in").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("settings_gst_18").performScrollTo().assertIsDisplayed()

        // Switch back to Counter -> previous ₹1,49,68,000 count is instantly preserved
        composeRule.onNodeWithTag("nav_counter").performClick()
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("counter_grand_total_text")
            .assertIsDisplayed()
            .assertTextContains("₹1,49,68,000")
    }

    @Test
    fun rollingOdometerAndExpectedCashMinimizeExpandFlow() {
        mountApp(UserSettings(themeMode = "LIGHT", onboardingCompleted = true))

        // 1. Odometer total updates smoothly upward and downward while exposing unified text semantics
        composeRule.onNodeWithTag("counter_grand_total_text").assertTextContains("₹0")

        composeRule.onNodeWithTag("denom_inc_N500").performScrollTo().performClick()
        waitForCondition { counterVm.uiState.value.grandTotal == BigInteger.valueOf(500L) }
        composeRule.onNodeWithTag("counter_grand_total_text").assertTextContains("₹500")

        composeRule.onNodeWithTag("denom_inc_N500").performScrollTo().performClick()
        waitForCondition { counterVm.uiState.value.grandTotal == BigInteger.valueOf(1_000L) }
        composeRule.onNodeWithTag("counter_grand_total_text").assertTextContains("₹1,000")

        composeRule.onNodeWithTag("denom_dec_N500").performScrollTo().performClick()
        waitForCondition { counterVm.uiState.value.grandTotal == BigInteger.valueOf(500L) }
        composeRule.onNodeWithTag("counter_grand_total_text").assertTextContains("₹500")

        // 2. Open Expected Cash, set target ₹500 -> Exact Match banner visible
        composeRule.onNodeWithTag("counter_reconcile_toggle").performClick()
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("counter_expected_input").performTextInput("500")
        waitForCondition {
            counterVm.uiState.value.expectedAmount == BigInteger.valueOf(500L) &&
                counterVm.uiState.value.varianceStatus == TillVarianceStatus.EXACT_MATCH
        }
        composeRule.onNodeWithTag("counter_expected_input").assertIsDisplayed()
        composeRule.onNodeWithTag("counter_variance_banner").assertIsDisplayed()

        // 3. Minimize using the inline minimize button -> panel hides while Target ₹500 remains active
        composeRule.onNodeWithTag("counter_expected_minimize").assertIsDisplayed().performClick()
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        composeRule.waitForIdle()
        assertEquals(0, composeRule.onAllNodesWithTag("counter_expected_input").fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithTag("counter_variance_banner").fetchSemanticsNodes().size)
        assertEquals(BigInteger.valueOf(500L), counterVm.uiState.value.expectedAmount)
        composeRule.onNodeWithTag("counter_reconcile_toggle").assertTextContains("Target ₹500", substring = true)

        // 4. Tap Target pill to expand back, then tap Target pill again to minimize
        composeRule.onNodeWithTag("counter_reconcile_toggle").performClick()
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("counter_expected_input").assertIsDisplayed()
        composeRule.onNodeWithTag("counter_variance_banner").assertIsDisplayed()

        composeRule.onNodeWithTag("counter_reconcile_toggle").performClick()
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        composeRule.waitForIdle()
        assertEquals(0, composeRule.onAllNodesWithTag("counter_expected_input").fetchSemanticsNodes().size)
        assertEquals(BigInteger.valueOf(500L), counterVm.uiState.value.expectedAmount)

        // 5. Applying a new target from Calculator auto-expands the panel and can still be minimized again
        counterVm.applyExpectedFromCalculator(BigInteger.valueOf(2_000L))
        waitForCondition { counterVm.uiState.value.expectedAmount == BigInteger.valueOf(2_000L) }
        composeRule.onNodeWithTag("counter_expected_input").assertIsDisplayed()
        composeRule.onNodeWithTag("counter_variance_banner")
            .assertIsDisplayed()
            .assertTextContains("Shortage", substring = true)

        composeRule.onNodeWithTag("counter_reconcile_toggle").performClick()
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        composeRule.waitForIdle()
        assertEquals(0, composeRule.onAllNodesWithTag("counter_expected_input").fetchSemanticsNodes().size)
        assertEquals(BigInteger.valueOf(2_000L), counterVm.uiState.value.expectedAmount)
    }

    @Test
    fun wipeAllState_clearsCounterUndoRedoExpectedAndDraftMetadata() {
        mountApp(UserSettings(themeMode = "LIGHT", onboardingCompleted = true))
        composeRule.onNodeWithTag("denom_inc_N500").performScrollTo().performClick()
        composeRule.onNodeWithTag("denom_inc_N500").performScrollTo().performClick()
        waitForCondition {
            counterVm.uiState.value.grandTotal == BigInteger.valueOf(1_000L) &&
                counterVm.uiState.value.canUndo
        }
        counterVm.setExpectedAmount("1500")
        counterVm.setPartyName("Test Party")
        waitForCondition {
            counterVm.uiState.value.expectedAmount == BigInteger.valueOf(1_500L) &&
                counterVm.uiState.value.partyName == "Test Party"
        }

        // Undo once so redo stack is also populated
        counterVm.undo()
        waitForCondition { counterVm.uiState.value.canRedo }

        counterVm.wipeAllState()
        waitForCondition {
            counterVm.uiState.value.grandTotal == BigInteger.ZERO &&
                counterVm.uiState.value.expectedAmount == null &&
                counterVm.uiState.value.partyName.isEmpty() &&
                !counterVm.uiState.value.canUndo &&
                !counterVm.uiState.value.canRedo
        }
    }
}

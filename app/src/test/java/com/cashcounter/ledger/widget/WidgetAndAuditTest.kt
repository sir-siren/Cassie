package com.cashcounter.ledger.widget

import android.content.Intent
import androidx.glance.appwidget.SizeMode
import com.cashcounter.ledger.MainActivity
import com.cashcounter.ledger.core.model.CashCountRecord
import com.cashcounter.ledger.core.model.UserSettings
import com.cashcounter.ledger.core.model.WordsLanguage
import com.cashcounter.ledger.navigation.AppDestination
import java.math.BigInteger
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class WidgetAndAuditTest {

    @Test
    fun widgetSnapshot_emptyRegister_showsZeroState() {
        val snapshot = CaisseWidgetUpdater.buildSnapshot(
            settings = UserSettings(appLockEnabled = false, privacyScreenEnabled = false),
            latestRecord = null,
            totalSlips = 0,
        )
        assertEquals("₹0", snapshot.totalDisplay)
        assertEquals("0 PCS", snapshot.piecesLabel)
        assertEquals("No slips yet", snapshot.slipCountLabel)
        assertFalse(snapshot.isProtected)
    }

    @Test
    fun widgetSnapshot_populatedRecord_formatsIndianAndInternationalGrouping() {
        val record = CashCountRecord(
            id = 42L,
            cashTotal = BigInteger("125500"),
            grandTotal = BigInteger("125500"),
            totalPieces = BigInteger("1250"),
            partyName = "Rajesh Traders",
            drawerName = "Counter 2",
        )

        val indianSnapshot = CaisseWidgetUpdater.buildSnapshot(
            settings = UserSettings(wordsLanguage = WordsLanguage.EN_IN),
            latestRecord = record,
            totalSlips = 1,
        )
        assertEquals("₹1,25,500", indianSnapshot.totalDisplay)
        assertEquals("1,250 PCS", indianSnapshot.piecesLabel)
        assertEquals("Rajesh Traders • Counter 2", indianSnapshot.subtitle)
        assertEquals("1 slip", indianSnapshot.slipCountLabel)
        assertFalse(indianSnapshot.isProtected)

        val intlSnapshot = CaisseWidgetUpdater.buildSnapshot(
            settings = UserSettings(wordsLanguage = WordsLanguage.EN_INTL),
            latestRecord = record,
            totalSlips = 4,
        )
        assertEquals("₹125,500", intlSnapshot.totalDisplay)
        assertEquals("1,250 PCS", intlSnapshot.piecesLabel)
        assertEquals("4 slips", intlSnapshot.slipCountLabel)
    }

    @Test
    fun widgetSnapshot_appLockOrPrivacyScreen_redactsAllSensitiveAmountsAndNames() {
        val record = CashCountRecord(
            id = 7L,
            cashTotal = BigInteger("987654"),
            grandTotal = BigInteger("987654"),
            totalPieces = BigInteger("500"),
            partyName = "Confidential Party",
            drawerName = "Vault Drawer",
        )

        val locked = CaisseWidgetUpdater.buildSnapshot(
            settings = UserSettings(appLockEnabled = true),
            latestRecord = record,
            totalSlips = 3,
        )
        assertTrue(locked.isProtected)
        assertEquals("Protected", locked.totalDisplay)
        assertEquals("Locked", locked.piecesLabel)
        assertFalse(locked.subtitle.contains("Confidential"))
        assertFalse(locked.totalDisplay.contains("987"))

        val privacy = CaisseWidgetUpdater.buildSnapshot(
            settings = UserSettings(privacyScreenEnabled = true),
            latestRecord = record,
            totalSlips = 1,
        )
        assertTrue(privacy.isProtected)
        assertEquals("Protected", privacy.totalDisplay)
        assertEquals("1 slip", privacy.slipCountLabel)
    }

    @Test
    fun widgetActionCallback_hasPublicZeroArgConstructorAndExactSizeMode() {
        val callback = RefreshCaisseWidgetAction::class.java.getDeclaredConstructor().newInstance()
        assertNotNull(callback)
        val widget = CaisseQuickRegisterWidget()
        assertEquals(SizeMode.Exact, widget.sizeMode)
    }

    @Test
    fun mainActivityLaunchTabAllowlist_acceptsValidTabsAndRejectsUntrustedIntents() {
        AppDestination.entries.forEach { destination ->
            val validIntent = Intent(MainActivity.ACTION_OPEN_TAB).apply {
                putExtra(MainActivity.EXTRA_LAUNCH_TAB, destination.name)
            }
            assertEquals(destination, MainActivity.parseAllowedLaunchTab(validIntent))
        }

        // Reject null intent
        assertNull(MainActivity.parseAllowedLaunchTab(null))

        // Reject wrong action even with valid extra
        val wrongAction = Intent(Intent.ACTION_VIEW).apply {
            putExtra(MainActivity.EXTRA_LAUNCH_TAB, AppDestination.HISTORY.name)
        }
        assertNull(MainActivity.parseAllowedLaunchTab(wrongAction))

        // Reject unknown / injected tab value
        val spoofedTab = Intent(MainActivity.ACTION_OPEN_TAB).apply {
            putExtra(MainActivity.EXTRA_LAUNCH_TAB, "../../admin_shell")
        }
        assertNull(MainActivity.parseAllowedLaunchTab(spoofedTab))

        // Reject missing extra
        val missingExtra = Intent(MainActivity.ACTION_OPEN_TAB)
        assertNull(MainActivity.parseAllowedLaunchTab(missingExtra))
    }
}

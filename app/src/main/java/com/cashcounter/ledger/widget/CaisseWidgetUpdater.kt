package com.cashcounter.ledger.widget

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.state.updateAppWidgetState
import com.cashcounter.ledger.CaisseApplication
import com.cashcounter.ledger.core.common.CurrencyFormatter
import com.cashcounter.ledger.core.model.CashCountRecord
import com.cashcounter.ledger.core.model.Currencies
import com.cashcounter.ledger.core.model.UserSettings
import com.cashcounter.ledger.di.AppContainer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

/**
 * Immutable display snapshot rendered by [CaisseQuickRegisterWidget].
 * Automatically redacts financial totals when App Lock or Privacy Screen is active.
 */
data class CaisseWidgetSnapshot(
    val totalDisplay: String,
    val piecesLabel: String,
    val subtitle: String,
    val slipCountLabel: String,
    val isProtected: Boolean,
)

object CaisseWidgetStateKeys {
    val TOTAL_DISPLAY = stringPreferencesKey("caisse_widget_total_display")
    val PIECES_LABEL = stringPreferencesKey("caisse_widget_pieces_label")
    val SUBTITLE = stringPreferencesKey("caisse_widget_subtitle")
    val SLIP_COUNT_LABEL = stringPreferencesKey("caisse_widget_slip_count")
    val IS_PROTECTED = booleanPreferencesKey("caisse_widget_is_protected")
    val REVISION = intPreferencesKey("caisse_widget_revision")
}

object CaisseWidgetUpdater {

    fun buildSnapshot(
        settings: UserSettings,
        latestRecord: CashCountRecord?,
        totalSlips: Int,
    ): CaisseWidgetSnapshot {
        val protected = settings.appLockEnabled || settings.privacyScreenEnabled
        if (protected) {
            return CaisseWidgetSnapshot(
                totalDisplay = "Protected",
                piecesLabel = "Locked",
                subtitle = "Open Caisse to view cash totals",
                slipCountLabel = if (totalSlips == 1) "1 slip" else "$totalSlips slips",
                isProtected = true,
            )
        }
        if (latestRecord == null) {
            return CaisseWidgetSnapshot(
                totalDisplay = "${settings.currency.symbol}0",
                piecesLabel = "0 PCS",
                subtitle = "Ready for your next cash count",
                slipCountLabel = "No slips yet",
                isProtected = false,
            )
        }
        val recordCurrency = Currencies.byCode(latestRecord.currencyCode)
        val indianGrouping = recordCurrency.useIndianGrouping && settings.wordsLanguage.usesIndianGrouping
        val formattedTotal = CurrencyFormatter.formatMinorUnits(
            amountMinor = latestRecord.exactGrandTotalMinor(),
            currency = recordCurrency,
            useIndianGrouping = indianGrouping,
        )
        val pieces = "${CurrencyFormatter.formatDigits(latestRecord.totalPieces, indianGrouping)} PCS"
        val contextBits = listOfNotNull(
            latestRecord.partyName.trim().takeIf { it.isNotEmpty() },
            latestRecord.drawerName.trim().takeIf { it.isNotEmpty() },
            latestRecord.shiftTag.trim().takeIf { it.isNotEmpty() },
        )
        val subtitle = if (contextBits.isNotEmpty()) {
            contextBits.take(2).joinToString(" • ").take(42)
        } else {
            "Latest saved cash slip"
        }
        return CaisseWidgetSnapshot(
            totalDisplay = formattedTotal,
            piecesLabel = pieces,
            subtitle = subtitle,
            slipCountLabel = if (totalSlips == 1) "1 slip" else "$totalSlips slips",
            isProtected = false,
        )
    }

    /**
     * Pushes fresh state into Glance Preferences DataStore and explicitly triggers
     * [CaisseQuickRegisterWidget.update] for every active widget instance.
     */
    suspend fun syncFromApp(
        context: Context,
        container: AppContainer,
    ) = withContext(Dispatchers.IO) {
        runCatching {
            val appContext = context.applicationContext
            val manager = GlanceAppWidgetManager(appContext)
            val glanceIds = manager.getGlanceIds(CaisseQuickRegisterWidget::class.java)
            if (glanceIds.isEmpty()) return@runCatching

            val settings = runCatching { container.preferencesRepository.settings.first() }
                .getOrElse { container.readCachedStartupSettings() ?: UserSettings() }
            val recentRecords = if (settings.appLockEnabled || settings.privacyScreenEnabled) {
                emptyList()
            } else {
                runCatching { container.cashCountRepository.observeRecent(1).first() }.getOrDefault(emptyList())
            }
            val totalSlips = runCatching { container.cashCountRepository.observeCount().first() }.getOrDefault(0)
            val snapshot = buildSnapshot(
                settings = settings,
                latestRecord = recentRecords.firstOrNull(),
                totalSlips = totalSlips,
            )
            pushSnapshot(appContext, glanceIds, snapshot)
        }
    }

    suspend fun pushSnapshot(
        context: Context,
        glanceIds: List<GlanceId>,
        snapshot: CaisseWidgetSnapshot,
    ) = withContext(Dispatchers.IO) {
        val widget = CaisseQuickRegisterWidget()
        for (glanceId in glanceIds) {
            updateAppWidgetState(context, glanceId) { prefs ->
                prefs[CaisseWidgetStateKeys.TOTAL_DISPLAY] = snapshot.totalDisplay
                prefs[CaisseWidgetStateKeys.PIECES_LABEL] = snapshot.piecesLabel
                prefs[CaisseWidgetStateKeys.SUBTITLE] = snapshot.subtitle
                prefs[CaisseWidgetStateKeys.SLIP_COUNT_LABEL] = snapshot.slipCountLabel
                prefs[CaisseWidgetStateKeys.IS_PROTECTED] = snapshot.isProtected
                prefs[CaisseWidgetStateKeys.REVISION] =
                    (prefs[CaisseWidgetStateKeys.REVISION] ?: 0) + 1
            }
            widget.update(context, glanceId)
        }
    }
}

/**
 * Zero-argument Glance [ActionCallback] (constructor preserved via ProGuard keep rule)
 * that refreshes all pinned Caisse Quick Register widgets from local storage.
 */
class RefreshCaisseWidgetAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters,
    ) {
        val app = context.applicationContext as? CaisseApplication ?: return
        CaisseWidgetUpdater.syncFromApp(app, app.appContainer)
    }
}

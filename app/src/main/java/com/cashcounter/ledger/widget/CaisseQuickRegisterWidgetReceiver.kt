package com.cashcounter.ledger.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import com.cashcounter.ledger.CaisseApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Manifest-registered receiver for [CaisseQuickRegisterWidget].
 * Syncs the widget snapshot asynchronously on `Dispatchers.IO` when added or updated.
 */
class CaisseQuickRegisterWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = CaisseQuickRegisterWidget()

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        super.onUpdate(context, appWidgetManager, appWidgetIds)
        val app = context.applicationContext as? CaisseApplication ?: return
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                CaisseWidgetUpdater.syncFromApp(app, app.appContainer)
            } finally {
                runCatching { pendingResult.finish() }
            }
        }
    }
}

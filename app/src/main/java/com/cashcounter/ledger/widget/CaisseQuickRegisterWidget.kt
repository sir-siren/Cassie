/**
 * Jetpack Glance home screen widget for quick access to Caisse tabs.
 *
 * Uses `SizeMode.Exact` with vector graphics, privacy-safe masking, and a
 * text-only `RemoteViews` fallback when widget composition fails.
 *
 * @module widget/CaisseQuickRegisterWidget
 * @fileoverview Render adaptive home screen register widget
 * @version 3.4.0
 * @since 2.0.0
 * @license MIT
 */
package com.cashcounter.ledger.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import androidx.annotation.DrawableRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.Preferences
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
import androidx.glance.action.Action
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.state.GlanceStateDefinition
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.cashcounter.ledger.MainActivity
import com.cashcounter.ledger.R
import com.cashcounter.ledger.navigation.AppDestination

class CaisseQuickRegisterWidget : GlanceAppWidget() {

    override val stateDefinition: GlanceStateDefinition<*> = PreferencesGlanceStateDefinition

    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val openCounterAction = buildTabLaunchAction(context, AppDestination.COUNTER)
        val openCalculatorAction = buildTabLaunchAction(context, AppDestination.CALCULATOR)
        val openHistoryAction = buildTabLaunchAction(context, AppDestination.HISTORY)
        val refreshAction = actionRunCallback<RefreshCaisseWidgetAction>()

        provideContent {
            val prefs = currentState<Preferences>()
            val totalDisplay = prefs[CaisseWidgetStateKeys.TOTAL_DISPLAY] ?: "₹0"
            val piecesLabel = prefs[CaisseWidgetStateKeys.PIECES_LABEL] ?: "0 PCS"
            val subtitle = prefs[CaisseWidgetStateKeys.SUBTITLE] ?: "Ready for your next cash count"
            val slipCountLabel = prefs[CaisseWidgetStateKeys.SLIP_COUNT_LABEL] ?: "Tap to count"

            GlanceTheme(colors = CaisseWidgetTheme.colors) {
                CaisseWidgetContent(
                    totalDisplay = totalDisplay,
                    piecesLabel = piecesLabel,
                    subtitle = subtitle,
                    slipCountLabel = slipCountLabel,
                    onOpenCounter = openCounterAction,
                    onOpenCalculator = openCalculatorAction,
                    onOpenHistory = openHistoryAction,
                    onRefresh = refreshAction,
                )
            }
        }
    }

    override fun onCompositionError(
        context: Context,
        glanceId: GlanceId,
        appWidgetId: Int,
        throwable: Throwable,
    ) {
        // Zero-bitmap text-only fallback per Glance memory & reliability guidelines.
        val fallback = RemoteViews(context.packageName, android.R.layout.simple_list_item_1).apply {
            setTextViewText(android.R.id.text1, "Caisse: tap to open register")
        }
        AppWidgetManager.getInstance(context).updateAppWidget(appWidgetId, fallback)
    }

    private fun buildTabLaunchAction(
        context: Context,
        destination: AppDestination,
    ): Action {
        val launchIntent = Intent(context, MainActivity::class.java).apply {
            action = MainActivity.ACTION_OPEN_TAB
            putExtra(MainActivity.EXTRA_LAUNCH_TAB, destination.name)
            addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        return actionStartActivity(launchIntent)
    }
}

@Composable
private fun CaisseWidgetContent(
    totalDisplay: String,
    piecesLabel: String,
    subtitle: String,
    slipCountLabel: String,
    onOpenCounter: Action,
    onOpenCalculator: Action,
    onOpenHistory: Action,
    onRefresh: Action,
) {
    val size = LocalSize.current
    val isCompactBar = size.height < 110.dp
    val isWideEnoughForLabels = size.width >= 240.dp

    if (isCompactBar) {
        CompactToolbarWidget(
            totalDisplay = totalDisplay,
            onOpenCounter = onOpenCounter,
            onOpenCalculator = onOpenCalculator,
            onOpenHistory = onOpenHistory,
        )
    } else {
        ExpandedRegisterWidget(
            totalDisplay = totalDisplay,
            piecesLabel = piecesLabel,
            subtitle = subtitle,
            slipCountLabel = slipCountLabel,
            showActionLabels = isWideEnoughForLabels,
            onOpenCounter = onOpenCounter,
            onOpenCalculator = onOpenCalculator,
            onOpenHistory = onOpenHistory,
            onRefresh = onRefresh,
        )
    }
}

@Composable
private fun CompactToolbarWidget(
    totalDisplay: String,
    onOpenCounter: Action,
    onOpenCalculator: Action,
    onOpenHistory: Action,
) {
    Row(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(GlanceTheme.colors.primaryContainer)
            .cornerRadius(20.dp)
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .clickable(onOpenCounter),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = GlanceModifier.defaultWeight()) {
            Text(
                text = "CAISSE",
                style = TextStyle(
                    color = GlanceTheme.colors.onPrimaryContainer,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                ),
                maxLines = 1,
            )
            Text(
                text = totalDisplay,
                style = TextStyle(
                    color = GlanceTheme.colors.onPrimaryContainer,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                ),
                maxLines = 1,
            )
        }
        Spacer(modifier = GlanceModifier.width(8.dp))
        WidgetIconPill(
            iconRes = R.drawable.ic_widget_counter,
            contentDescription = "Open Counter",
            onClick = onOpenCounter,
        )
        Spacer(modifier = GlanceModifier.width(6.dp))
        WidgetIconPill(
            iconRes = R.drawable.ic_widget_calculator,
            contentDescription = "Open Calculator",
            onClick = onOpenCalculator,
        )
        Spacer(modifier = GlanceModifier.width(6.dp))
        WidgetIconPill(
            iconRes = R.drawable.ic_widget_history,
            contentDescription = "Open History",
            onClick = onOpenHistory,
        )
    }
}

@Composable
private fun ExpandedRegisterWidget(
    totalDisplay: String,
    piecesLabel: String,
    subtitle: String,
    slipCountLabel: String,
    showActionLabels: Boolean,
    onOpenCounter: Action,
    onOpenCalculator: Action,
    onOpenHistory: Action,
    onRefresh: Action,
) {
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(GlanceTheme.colors.surface)
            .cornerRadius(22.dp)
            .padding(12.dp),
    ) {
        // Top Live Register card
        Column(
            modifier = GlanceModifier
                .fillMaxWidth()
                .defaultWeight()
                .background(GlanceTheme.colors.primaryContainer)
                .cornerRadius(14.dp)
                .padding(horizontal = 12.dp, vertical = 10.dp)
                .clickable(onOpenCounter),
        ) {
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "CAISSE REGISTER",
                    style = TextStyle(
                        color = GlanceTheme.colors.onPrimaryContainer,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    maxLines = 1,
                    modifier = GlanceModifier.defaultWeight(),
                )
                Box(
                    modifier = GlanceModifier
                        .background(GlanceTheme.colors.primary)
                        .cornerRadius(8.dp)
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                ) {
                    Text(
                        text = piecesLabel,
                        style = TextStyle(
                            color = GlanceTheme.colors.onPrimary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        maxLines = 1,
                    )
                }
                Spacer(modifier = GlanceModifier.width(6.dp))
                Box(
                    modifier = GlanceModifier
                        .size(28.dp)
                        .background(GlanceTheme.colors.secondaryContainer)
                        .cornerRadius(8.dp)
                        .clickable(onRefresh),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        provider = ImageProvider(R.drawable.ic_widget_refresh),
                        contentDescription = "Refresh widget",
                        colorFilter = ColorFilter.tint(GlanceTheme.colors.onSecondaryContainer),
                        modifier = GlanceModifier.size(16.dp),
                    )
                }
            }

            Spacer(modifier = GlanceModifier.height(6.dp))

            Text(
                text = totalDisplay,
                style = TextStyle(
                    color = GlanceTheme.colors.onPrimaryContainer,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                ),
                maxLines = 1,
            )

            Spacer(modifier = GlanceModifier.height(2.dp))

            Text(
                text = "$subtitle • $slipCountLabel",
                style = TextStyle(
                    color = GlanceTheme.colors.onPrimaryContainer,
                    fontSize = 11.sp,
                ),
                maxLines = 1,
            )
        }

        Spacer(modifier = GlanceModifier.height(8.dp))

        // Quick-launch action row
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            WidgetActionChip(
                iconRes = R.drawable.ic_widget_counter,
                label = "Counter",
                showLabel = showActionLabels,
                onClick = onOpenCounter,
                modifier = GlanceModifier.defaultWeight(),
            )
            Spacer(modifier = GlanceModifier.width(6.dp))
            WidgetActionChip(
                iconRes = R.drawable.ic_widget_calculator,
                label = "Calc",
                showLabel = showActionLabels,
                onClick = onOpenCalculator,
                modifier = GlanceModifier.defaultWeight(),
            )
            Spacer(modifier = GlanceModifier.width(6.dp))
            WidgetActionChip(
                iconRes = R.drawable.ic_widget_history,
                label = "History",
                showLabel = showActionLabels,
                onClick = onOpenHistory,
                modifier = GlanceModifier.defaultWeight(),
            )
        }
    }
}

@Composable
private fun WidgetIconPill(
    @DrawableRes iconRes: Int,
    contentDescription: String,
    onClick: Action,
) {
    Box(
        modifier = GlanceModifier
            .size(40.dp)
            .background(GlanceTheme.colors.primary)
            .cornerRadius(12.dp)
            .clickable(onClick),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            provider = ImageProvider(iconRes),
            contentDescription = contentDescription,
            colorFilter = ColorFilter.tint(GlanceTheme.colors.onPrimary),
            modifier = GlanceModifier.size(20.dp),
        )
    }
}

@Composable
private fun WidgetActionChip(
    @DrawableRes iconRes: Int,
    label: String,
    showLabel: Boolean,
    onClick: Action,
    modifier: GlanceModifier = GlanceModifier,
) {
    Row(
        modifier = modifier
            .height(40.dp)
            .background(GlanceTheme.colors.secondaryContainer)
            .cornerRadius(12.dp)
            .padding(horizontal = 8.dp)
            .clickable(onClick),
        verticalAlignment = Alignment.CenterVertically,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Image(
            provider = ImageProvider(iconRes),
            contentDescription = label,
            colorFilter = ColorFilter.tint(GlanceTheme.colors.onSecondaryContainer),
            modifier = GlanceModifier.size(18.dp),
        )
        if (showLabel) {
            Spacer(modifier = GlanceModifier.width(5.dp))
            Text(
                text = label,
                style = TextStyle(
                    color = GlanceTheme.colors.onSecondaryContainer,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                ),
                maxLines = 1,
            )
        }
    }
}

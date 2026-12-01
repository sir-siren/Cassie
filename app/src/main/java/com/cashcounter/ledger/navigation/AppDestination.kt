package com.cashcounter.ledger.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.ui.graphics.vector.ImageVector
import com.cashcounter.ledger.core.designsystem.CaisseIcons

/** Top-level destinations in the Caisse navigation shell. */
enum class AppDestination(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
) {
    COUNTER("Counter", CaisseIcons.PaymentsFilled, CaisseIcons.PaymentsOutlined, "nav_counter"),
    CALCULATOR("Calculator", CaisseIcons.CalculateFilled, CaisseIcons.CalculateOutlined, "nav_calculator"),
    HISTORY("History", CaisseIcons.History, CaisseIcons.History, "nav_history"),
    SETTINGS("Settings", Icons.Filled.Settings, Icons.Outlined.Settings, "nav_settings"),
}

package com.cashcounter.ledger.core.ui

import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PersistableBundle
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cashcounter.ledger.core.designsystem.Coin10Swatch
import com.cashcounter.ledger.core.designsystem.Coin1Swatch
import com.cashcounter.ledger.core.designsystem.Coin20Swatch
import com.cashcounter.ledger.core.designsystem.Coin2Swatch
import com.cashcounter.ledger.core.designsystem.Coin5Swatch
import com.cashcounter.ledger.core.designsystem.ExpressiveCookieBadge
import com.cashcounter.ledger.core.designsystem.ExpressiveTheme
import com.cashcounter.ledger.core.designsystem.GoogleSansFlexNumeric
import com.cashcounter.ledger.core.designsystem.LocalLedgerPalette
import com.cashcounter.ledger.core.designsystem.Note100Swatch
import com.cashcounter.ledger.core.designsystem.Note10Swatch
import com.cashcounter.ledger.core.designsystem.Note200Swatch
import com.cashcounter.ledger.core.designsystem.Note20Swatch
import com.cashcounter.ledger.core.designsystem.Note500Swatch
import com.cashcounter.ledger.core.designsystem.Note50Swatch

private val CardShape8 = RoundedCornerShape(8.dp)

/**
 * Optional extra bottom clearance for scrollable lists when docked overlays are used.
 * With the standard Material 3 NavigationBar in Scaffold, this resolves to 0.dp.
 */
val LocalBottomBarClearance = compositionLocalOf { 0.dp }

enum class WindowSizeTier {
    COMPACT,
    MEDIUM,
    EXPANDED,
    ;

    val isDualPane: Boolean get() = this != COMPACT

    companion object {
        fun fromWidth(width: Dp): WindowSizeTier = when {
            width >= 840.dp -> EXPANDED
            width >= 600.dp -> MEDIUM
            else -> COMPACT
        }
    }
}

enum class WindowPosture {
    STANDARD,
    BOOK_FOLD,
    TABLETOP_FOLD,
    DESKTOP_FREEFORM,
    ;

    companion object {
        fun resolve(width: Dp, height: Dp): WindowPosture = when {
            width >= 960.dp && height >= 560.dp -> DESKTOP_FREEFORM
            width >= 600.dp && height in 360.dp..540.dp -> TABLETOP_FOLD
            width in 600.dp..839.dp && height > width * 0.72f -> BOOK_FOLD
            else -> STANDARD
        }
    }
}

val LocalWindowPosture = compositionLocalOf { WindowPosture.STANDARD }

/**
 * Synchronous, cursor-safe [TextFieldValue] controller that eliminates Compose's async
 * StateFlow cursor-jumping bug across all text inputs (numeric, party, remark, search).
 */
@Stable
class CursorSafeTextFieldState(
    val value: TextFieldValue,
    val onValueChange: (TextFieldValue) -> Unit,
    val moveCursorToEnd: () -> Unit,
    val clear: () -> Unit,
)

fun filterAsciiDigits(raw: String): String = buildString(raw.length) {
    for (ch in raw) {
        if (ch in '0'..'9') append(ch)
    }
}

fun sanitizeDenominationDigits(raw: String): String {
    val digits = filterAsciiDigits(raw)
    if (digits.isEmpty()) return ""
    var firstNonZero = 0
    while (firstNonZero < digits.length && digits[firstNonZero] == '0') {
        firstNonZero++
    }
    return if (firstNonZero >= digits.length) "" else digits.substring(firstNonZero)
}

@Composable
fun rememberCursorSafeTextFieldState(
    externalValue: String,
    key: Any = Unit,
    sanitize: ((String) -> String)? = null,
    onValueChange: (String) -> Unit,
): CursorSafeTextFieldState {
    var localValue by remember(key) {
        mutableStateOf(
            TextFieldValue(
                text = externalValue,
                selection = TextRange(externalValue.length),
            ),
        )
    }
    val pendingEchoes = remember(key) { ArrayDeque<String>() }
    var lastObservedExternal by remember(key) { mutableStateOf(externalValue) }

    LaunchedEffect(key, externalValue) {
        if (externalValue == lastObservedExternal) return@LaunchedEffect
        lastObservedExternal = externalValue

        val echoIdx = pendingEchoes.indexOf(externalValue)
        if (echoIdx >= 0) {
            repeat(echoIdx + 1) { pendingEchoes.removeFirst() }
            return@LaunchedEffect
        }

        if (externalValue == localValue.text) {
            pendingEchoes.clear()
            return@LaunchedEffect
        }

        pendingEchoes.clear()
        localValue = TextFieldValue(
            text = externalValue,
            selection = TextRange(externalValue.length),
            composition = null,
        )
    }

    val latestOnValueChange by rememberUpdatedState(onValueChange)
    val latestSanitize by rememberUpdatedState(sanitize)

    val handleValueChange: (TextFieldValue) -> Unit = remember(key) {
        { incoming ->
            val sanitizer = latestSanitize
            val cleanText = if (sanitizer != null) sanitizer(incoming.text) else incoming.text
            val nextValue = if (cleanText == incoming.text) {
                incoming
            } else {
                val rawEnd = incoming.selection.end.coerceIn(0, incoming.text.length)
                val prefixBeforeCursor = incoming.text.substring(0, rawEnd)
                val cleanPrefix = sanitizer?.invoke(prefixBeforeCursor) ?: prefixBeforeCursor
                val cursor = cleanPrefix.length.coerceIn(0, cleanText.length)
                TextFieldValue(
                    text = cleanText,
                    selection = TextRange(cursor),
                    composition = null,
                )
            }

            val previousText = localValue.text
            localValue = nextValue
            if (nextValue.text != previousText) {
                if (pendingEchoes.size >= 32) pendingEchoes.removeFirst()
                pendingEchoes.addLast(nextValue.text)
                latestOnValueChange(nextValue.text)
            }
        }
    }

    val moveCursorToEnd: () -> Unit = remember(key) {
        {
            val end = localValue.text.length
            if (localValue.selection.start != end || localValue.selection.end != end) {
                localValue = localValue.copy(selection = TextRange(end))
            }
        }
    }

    val clearField: () -> Unit = remember(key) {
        {
            pendingEchoes.clear()
            if (localValue.text.isNotEmpty()) {
                localValue = TextFieldValue(text = "", selection = TextRange(0))
                pendingEchoes.addLast("")
                latestOnValueChange("")
            }
        }
    }

    return CursorSafeTextFieldState(
        value = localValue,
        onValueChange = handleValueChange,
        moveCursorToEnd = moveCursorToEnd,
        clear = clearField,
    )
}

@Composable
fun LedgerCard(
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerLowest,
    borderColor: Color = LocalLedgerPalette.current.border,
    shape: Shape = CardShape8,
    contentPadding: Dp = 16.dp,
    tonalElevation: Dp = ExpressiveTheme.elevation.level0,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier,
        shape = shape,
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        tonalElevation = tonalElevation,
        shadowElevation = 0.dp,
    ) {
        Column(
            modifier = Modifier.padding(contentPadding),
            content = content,
        )
    }
}

/**
 * Polished M3 OutlinedTextField colors with high-contrast Light & Dark Theme borders and surfaces.
 */
@Composable
fun caisseTextFieldColors(): TextFieldColors {
    val cs = MaterialTheme.colorScheme
    val palette = LocalLedgerPalette.current
    return OutlinedTextFieldDefaults.colors(
        focusedContainerColor = cs.surface,
        unfocusedContainerColor = cs.surface,
        focusedBorderColor = if (palette.isDark) cs.primary else palette.strongBorder,
        unfocusedBorderColor = palette.strongBorder,
        focusedLabelColor = if (palette.isDark) cs.primary else palette.strongBorder,
        unfocusedLabelColor = cs.onSurfaceVariant,
        focusedTextColor = cs.onSurface,
        unfocusedTextColor = cs.onSurface,
        cursorColor = if (palette.isDark) cs.primary else palette.strongBorder,
    )
}

/**
 * Auto-sizing tabular currency amount text powered by Compose's native [TextAutoSize.StepBased].
 * NEVER truncates with an ellipsis: smoothly scales down font size and wraps cleanly if needed.
 */
@Composable
fun AutoSizeAmountText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.onSurface,
    maxFontSize: TextUnit = 20.sp,
    minFontSize: TextUnit = 13.sp,
    fontWeight: FontWeight = FontWeight.Bold,
    maxLines: Int = 2,
    textAlign: TextAlign = TextAlign.Start,
    style: TextStyle = ExpressiveTheme.typography.numericBody,
) {
    BasicText(
        text = text,
        modifier = modifier,
        style = style.copy(
            fontFamily = GoogleSansFlexNumeric,
            color = color,
            fontSize = maxFontSize,
            fontWeight = fontWeight,
            textAlign = textAlign,
            fontFeatureSettings = "tnum",
        ),
        maxLines = maxLines,
        softWrap = maxLines > 1,
        overflow = TextOverflow.Clip,
        autoSize = TextAutoSize.StepBased(
            minFontSize = minFontSize,
            maxFontSize = maxFontSize,
            stepSize = 1.sp,
        ),
    )
}

@Composable
fun TabularAmountText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.onSurface,
    fontSize: TextUnit = 16.sp,
    minFontSize: TextUnit = 12.sp,
    fontWeight: FontWeight = FontWeight.SemiBold,
    textAlign: TextAlign = TextAlign.Start,
) {
    AutoSizeAmountText(
        text = text,
        modifier = modifier,
        color = color,
        maxFontSize = fontSize,
        minFontSize = minFontSize,
        fontWeight = fontWeight,
        maxLines = 2,
        textAlign = textAlign,
    )
}

@Composable
fun EmptyStateBox(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
) {
    val palette = LocalLedgerPalette.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        ExpressiveCookieBadge(
            containerColor = palette.calc.limeFill,
            shape = RoundedCornerShape(28.dp),
            modifier = Modifier.size(96.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = palette.heroCardFg,
                modifier = Modifier.size(42.dp),
            )
        }
        Spacer(modifier = Modifier.height(20.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge.copy(
                fontSize = 23.sp,
                fontWeight = FontWeight.Bold,
            ),
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyLarge.copy(
                fontSize = 15.5.sp,
                lineHeight = 22.sp,
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

fun denominationAccentColor(value: Long, isCoin: Boolean, isSubUnit: Boolean = false): Color {
    if (isCoin) {
        if (isSubUnit) {
            return when (value) {
                50L -> Color(0xFF1E40AF)
                25L -> Color(0xFF115E59)
                20L -> Color(0xFF5B21B6)
                10L -> Color(0xFF334155)
                5L -> Color(0xFF92400E)
                2L -> Color(0xFF9A3412)
                else -> Color(0xFF991B1B)
            }
        }
        return when (value) {
            20L -> Coin20Swatch
            10L -> Coin10Swatch
            5L -> Coin5Swatch
            2L -> Coin2Swatch
            1L -> Coin1Swatch
            else -> Coin20Swatch
        }
    }
    return when (value) {
        500L -> Note500Swatch
        200L -> Note200Swatch
        100L -> Note100Swatch
        50L -> Note50Swatch
        20L -> Note20Swatch
        10L -> Note10Swatch
        5L -> Color(0xFF3730A3)
        2L -> Color(0xFF166534)
        1L -> Color(0xFF374151)
        else -> Note500Swatch
    }
}

data class DenominationBadgeColors(val fill: Color, val content: Color, val border: Color)

fun denominationBadgeColors(
    value: Long,
    isCoin: Boolean,
    isDark: Boolean = false,
    isSubUnit: Boolean = false,
): DenominationBadgeColors {
    if (isDark) {
        if (isCoin) {
            if (isSubUnit) {
                return when (value) {
                    50L -> DenominationBadgeColors(Color(0xFF1A2533), Color(0xFF93C5FD), Color(0xFF3B82F6))
                    25L -> DenominationBadgeColors(Color(0xFF132928), Color(0xFF5EEAD4), Color(0xFF14B8A6))
                    20L -> DenominationBadgeColors(Color(0xFF211C35), Color(0xFFC4B5FD), Color(0xFF7C3AED))
                    10L -> DenominationBadgeColors(Color(0xFF1D2430), Color(0xFFCBD5E1), Color(0xFF64748B))
                    5L -> DenominationBadgeColors(Color(0xFF2A2416), Color(0xFFFDE68A), Color(0xFFD97706))
                    2L -> DenominationBadgeColors(Color(0xFF2D1B14), Color(0xFFFDBA74), Color(0xFFC2410C))
                    else -> DenominationBadgeColors(Color(0xFF2C1814), Color(0xFFFCA5A5), Color(0xFFB45309))
                }
            }
            return when (value) {
                20L -> DenominationBadgeColors(Color(0xFF2C200C), Color(0xFFF6C667), Color(0xFF9E7022))
                10L -> DenominationBadgeColors(Color(0xFF2D1910), Color(0xFFFFB28A), Color(0xFFA85B32))
                5L -> DenominationBadgeColors(Color(0xFF2A2309), Color(0xFFF5D867), Color(0xFF9E811B))
                2L -> DenominationBadgeColors(Color(0xFF102230), Color(0xFF8FD0F8), Color(0xFF2E7FB2))
                1L -> DenominationBadgeColors(Color(0xFF2C1320), Color(0xFFFF9EC9), Color(0xFFA93A6B))
                else -> DenominationBadgeColors(Color(0xFF2C200C), Color(0xFFF6C667), Color(0xFF9E7022))
            }
        }
        return when (value) {
            500L -> DenominationBadgeColors(Color(0xFF0E2920), Color(0xFF6EE7B7), Color(0xFF158764))
            200L -> DenominationBadgeColors(Color(0xFF2C180B), Color(0xFFFDBA74), Color(0xFFC25A10))
            100L -> DenominationBadgeColors(Color(0xFF1A1433), Color(0xFFC4B5FD), Color(0xFF6B4FE8))
            50L -> DenominationBadgeColors(Color(0xFF0C242B), Color(0xFF67E8F9), Color(0xFF147D91))
            20L -> DenominationBadgeColors(Color(0xFF1E280A), Color(0xFFC6E86B), Color(0xFF6B910C))
            10L -> DenominationBadgeColors(Color(0xFF2D1111), Color(0xFFFCA5A5), Color(0xFFC9362B))
            5L -> DenominationBadgeColors(Color(0xFF1E2233), Color(0xFFA5B4FC), Color(0xFF6366F1))
            2L -> DenominationBadgeColors(Color(0xFF102820), Color(0xFF86EFAC), Color(0xFF16A34A))
            1L -> DenominationBadgeColors(Color(0xFF262626), Color(0xFFE5E5E5), Color(0xFF737373))
            else -> DenominationBadgeColors(Color(0xFF0E2920), Color(0xFF6EE7B7), Color(0xFF158764))
        }
    }
    if (isCoin) {
        if (isSubUnit) {
            return when (value) {
                50L -> DenominationBadgeColors(Color(0xFFDBEAFE), Color(0xFF1E40AF), Color(0xFF1E40AF))
                25L -> DenominationBadgeColors(Color(0xFFCCFBF1), Color(0xFF115E59), Color(0xFF115E59))
                20L -> DenominationBadgeColors(Color(0xFFEDE9FE), Color(0xFF5B21B6), Color(0xFF5B21B6))
                10L -> DenominationBadgeColors(Color(0xFFE2E8F0), Color(0xFF334155), Color(0xFF334155))
                5L -> DenominationBadgeColors(Color(0xFFFEF3C7), Color(0xFF92400E), Color(0xFF92400E))
                2L -> DenominationBadgeColors(Color(0xFFFFEDD5), Color(0xFF9A3412), Color(0xFF9A3412))
                else -> DenominationBadgeColors(Color(0xFFFEE2E2), Color(0xFF991B1B), Color(0xFF991B1B))
            }
        }
        return when (value) {
            20L -> DenominationBadgeColors(Color(0xFFFFE8BA), Color(0xFF855000), Color(0xFF855000))
            10L -> DenominationBadgeColors(Color(0xFFA85B32), Color(0xFFFFFFFF), Color(0xFFA85B32))
            5L -> DenominationBadgeColors(Color(0xFF8A6D00), Color(0xFFFFFFFF), Color(0xFF8A6D00))
            2L -> DenominationBadgeColors(Color(0xFF256F9E), Color(0xFFFFFFFF), Color(0xFF256F9E))
            1L -> DenominationBadgeColors(Color(0xFFA93A6B), Color(0xFFFFFFFF), Color(0xFFA93A6B))
            else -> DenominationBadgeColors(Color(0xFFFFE8BA), Color(0xFF855000), Color(0xFF855000))
        }
    }
    return when (value) {
        500L -> DenominationBadgeColors(Color(0xFFD3F2E4), Color(0xFF067A5B), Color(0xFF067A5B))
        200L -> DenominationBadgeColors(Color(0xFFFFE3CE), Color(0xFFB44A00), Color(0xFFB44A00))
        100L -> DenominationBadgeColors(Color(0xFFE4DEFF), Color(0xFF4B2ED6), Color(0xFF4B2ED6))
        50L -> DenominationBadgeColors(Color(0xFFD5F1F6), Color(0xFF086779), Color(0xFF086779))
        20L -> DenominationBadgeColors(Color(0xFFEDF4CF), Color(0xFF486600), Color(0xFF486600))
        10L -> DenominationBadgeColors(Color(0xFFFFE0DA), Color(0xFFB42318), Color(0xFFB42318))
        5L -> DenominationBadgeColors(Color(0xFFE0E7FF), Color(0xFF3730A3), Color(0xFF3730A3))
        2L -> DenominationBadgeColors(Color(0xFFDCFCE7), Color(0xFF166534), Color(0xFF166534))
        1L -> DenominationBadgeColors(Color(0xFFE5E7EB), Color(0xFF1F2937), Color(0xFF1F2937))
        else -> DenominationBadgeColors(Color(0xFFD3F2E4), Color(0xFF067A5B), Color(0xFF067A5B))
    }
}

object ShareUtils {
    fun copyToClipboard(
        context: Context,
        label: String,
        text: String,
        toastMessage: String,
    ) {
        val appContext = context.applicationContext ?: context
        val copied = runCatching {
            val clipboard = appContext.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                ?: return@runCatching false
            val clipData = ClipData.newPlainText(label, text)
            if (Build.VERSION.SDK_INT >= 33) {
                clipData.description.extras = PersistableBundle().apply {
                    putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true)
                }
            }
            clipboard.setPrimaryClip(clipData)
            true
        }.getOrDefault(false)
        SafePlatformActions.safeToast(
            context = context,
            message = if (copied) toastMessage else "Could not copy to clipboard",
        )
    }

    fun shareText(context: Context, subject: String, text: String) {
        val launched = runCatching {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, subject)
                putExtra(Intent.EXTRA_TEXT, text)
            }
            val chooser = Intent.createChooser(intent, subject).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            true
        }.getOrDefault(false)
        if (!launched) {
            SafePlatformActions.safeToast(context, "No app available to share text")
        }
    }
}

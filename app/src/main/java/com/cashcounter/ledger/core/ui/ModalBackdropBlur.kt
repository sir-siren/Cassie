package com.cashcounter.ledger.core.ui

import android.os.Build
import android.view.WindowManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.DialogWindowProvider

/**
 * Reference-counted backdrop blur coordinator so nested or overlapping dialogs,
 * drawers, and modal bottom sheets cleanly blur the root app surface while open
 * and incur zero GPU blur cost when no overlay is active.
 */
@Stable
class BackdropBlurState {
    private var activeCount by mutableIntStateOf(0)

    val isBlurred: Boolean
        get() = activeCount > 0

    fun acquire() {
        activeCount += 1
    }

    fun release() {
        activeCount = (activeCount - 1).coerceAtLeast(0)
    }
}

val LocalBackdropBlurState = staticCompositionLocalOf<BackdropBlurState?> { null }

/**
 * Registers an active popup/drawer/dialog with the root backdrop blur coordinator
 * and deterministically releases it when the popup leaves composition.
 */
@Composable
fun RegisterBackdropBlurEffect() {
    val controller = LocalBackdropBlurState.current
    DisposableEffect(controller) {
        controller?.acquire()
        onDispose {
            controller?.release()
        }
    }
}

/**
 * Applies native Android 12+ (API 31+) window behind-blur and subtle dim scrim
 * to any Dialog or ModalBottomSheet window safely (no-op on older APIs).
 */
@Composable
fun ApplyWindowBlurBehind(
    radiusPx: Int = 36,
    dimAmount: Float = 0.40f,
) {
    val view = LocalView.current
    SideEffect {
        runCatching {
            val dialogWindow = (view.parent as? DialogWindowProvider)?.window ?: return@runCatching
            dialogWindow.setDimAmount(dimAmount.coerceIn(0f, 1f))
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                dialogWindow.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
                dialogWindow.attributes = dialogWindow.attributes.apply {
                    blurBehindRadius = radiusPx.coerceAtLeast(0)
                }
            }
        }
    }
}

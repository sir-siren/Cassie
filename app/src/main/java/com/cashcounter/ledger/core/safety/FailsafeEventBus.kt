package com.cashcounter.ledger.core.safety

import androidx.compose.runtime.Immutable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.IOException
import java.util.concurrent.atomic.AtomicLong

@Immutable
data class FailsafeNotice(
    val id: Long,
    val title: String,
    val detail: String,
)

/**
 * Zero-leak, process-safe failsafe notification bus.
 * Whenever a recoverable runtime issue is caught, it surfaces a calm, human-readable
 * info chip card with a Close button instead of crashing the app or failing silently.
 * Never records or exposes financial amounts, counts, or raw stack traces.
 */
object FailsafeEventBus {
    private val nextId = AtomicLong(1L)
    private val _notice = MutableStateFlow<FailsafeNotice?>(null)
    val notice: StateFlow<FailsafeNotice?> = _notice.asStateFlow()

    fun report(
        title: String,
        detail: String,
    ) {
        val safeTitle = title.trim().take(60).ifEmpty { "Action Interrupted" }
        val safeDetail = detail.trim().take(160).ifEmpty {
            "Caisse recovered safely so your work stays intact."
        }
        _notice.value = FailsafeNotice(
            id = nextId.getAndIncrement(),
            title = safeTitle,
            detail = safeDetail,
        )
    }

    fun reportThrowable(
        actionLabel: String,
        throwable: Throwable,
    ) {
        val detail = when (throwable) {
            is OutOfMemoryError -> "Device memory ran low during $actionLabel. Your saved data is safe—try again."
            is SecurityException -> "Permission was unavailable for $actionLabel. Please check access and retry."
            is IOException -> "Could not read or write the file during $actionLabel. Please check storage space."
            is ArithmeticException -> "Number was outside safe calculation limits during $actionLabel."
            is IllegalArgumentException, is IllegalStateException ->
                "$actionLabel could not be completed with the current input. Caisse recovered safely."
            else -> "$actionLabel ran into an unexpected snag and was safely contained."
        }
        report(
            title = "Recovered Safely",
            detail = detail,
        )
    }

    fun dismiss() {
        _notice.value = null
    }
}

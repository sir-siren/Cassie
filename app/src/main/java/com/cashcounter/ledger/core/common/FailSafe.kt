package com.cashcounter.ledger.core.common

import com.cashcounter.ledger.core.safety.FailsafeEventBus
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineExceptionHandler

/**
 * Structured-concurrency-safe catch helper that always propagates [CancellationException]
 * while safely containing all other failures so UI flows and background tasks never crash.
 */
inline fun <T> runSuspendCatching(block: () -> T): Result<T> = try {
    Result.success(block())
} catch (cancelled: CancellationException) {
    throw cancelled
} catch (throwable: Throwable) {
    Result.failure(throwable)
}

/**
 * Creates a lightweight [CoroutineExceptionHandler] that prevents uncaught coroutine failures
 * from terminating the app process, surfaces a calm failsafe info chip card to the user,
 * and optionally forwards a safe callback.
 */
fun safeCoroutineExceptionHandler(
    actionLabel: String = "This action",
    onError: ((Throwable) -> Unit)? = null,
): CoroutineExceptionHandler = CoroutineExceptionHandler { _, throwable ->
    if (throwable is CancellationException) throw throwable
    runCatching { FailsafeEventBus.reportThrowable(actionLabel, throwable) }
    runCatching { onError?.invoke(throwable) }
}

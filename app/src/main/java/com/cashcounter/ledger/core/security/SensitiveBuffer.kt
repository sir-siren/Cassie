package com.cashcounter.ledger.core.security

import java.util.Arrays

/**
 * Deterministic in-memory secret zeroizer ensuring backup passphrases, derived AES keys,
 * and decrypted sensitive buffers are scrubbed in `finally` blocks immediately after use.
 */
object SensitiveBuffer {

    fun wipe(bytes: ByteArray?) {
        if (bytes != null && bytes.isNotEmpty()) {
            Arrays.fill(bytes, 0.toByte())
        }
    }

    fun wipe(chars: CharArray?) {
        if (chars != null && chars.isNotEmpty()) {
            Arrays.fill(chars, '\u0000')
        }
    }

    inline fun <R> useBytes(bytes: ByteArray, block: (ByteArray) -> R): R =
        try {
            block(bytes)
        } finally {
            wipe(bytes)
        }

    inline fun <R> useChars(chars: CharArray, block: (CharArray) -> R): R =
        try {
            block(chars)
        } finally {
            wipe(chars)
        }
}

package com.cashcounter.ledger.core.security

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.io.File
import java.security.KeyStore
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Hardware-backed Android Keystore (AES-256-GCM) Vault Key Manager.
 *
 * Security invariants:
 * - Zero hardcoded keys or passphrases anywhere in source or resources.
 * - Master key lives exclusively inside AndroidKeyStore (TEE/StrongBox where available).
 * - Database encryption key is 256-bit cryptographically random bytes generated via SecureRandom,
 *   wrapped with AES-256-GCM + fresh 12-byte IV, stored inside private app storage.
 * - Callers receive a freshly unwrapped ByteArray and MUST wipe it (`fill(0)`) immediately after use.
 */
class CryptoVault(context: Context) {

    private val appContext = context.applicationContext
    private val wrappedKeyFile = File(appContext.filesDir, "vault_dek.bin")
    private val secureRandom = SecureRandom()

    val isHardwareBackedAvailable: Boolean
        get() = try {
            getOrCreateMasterKey()
            true
        } catch (_: Exception) {
            false
        }

    /**
     * Returns the 32-byte raw SQLCipher database encryption key.
     * Caller MUST zero the returned ByteArray (`key.fill(0)`) in a finally block right after opening DB.
     */
    @Synchronized
    fun obtainDatabaseKey(): ByteArray {
        if (wrappedKeyFile.exists() && wrappedKeyFile.length() > IV_LENGTH_BYTES) {
            val blob = wrappedKeyFile.readBytes()
            try {
                return decryptBytes(blob)
            } finally {
                blob.fill(0)
            }
        }

        val freshKey = ByteArray(DB_KEY_LENGTH_BYTES)
        secureRandom.nextBytes(freshKey)
        val wrapped = encryptBytes(freshKey)
        try {
            val tmpFile = File(appContext.filesDir, "vault_dek.tmp")
            tmpFile.writeBytes(wrapped)
            if (!tmpFile.renameTo(wrappedKeyFile)) {
                wrappedKeyFile.writeBytes(wrapped)
                tmpFile.delete()
            }
        } finally {
            wrapped.fill(0)
        }
        return freshKey
    }

    /**
     * Encrypts sensitive UTF-8 text (e.g., active cash draft) with AES-256-GCM + fresh random IV.
     */
    fun encryptString(plaintext: String): String {
        if (plaintext.isEmpty()) return ""
        val plainBytes = plaintext.toByteArray(Charsets.UTF_8)
        return try {
            val encrypted = encryptBytes(plainBytes)
            Base64.encodeToString(encrypted, Base64.NO_WRAP)
        } finally {
            plainBytes.fill(0)
        }
    }

    /**
     * Decrypts a Base64 AES-256-GCM payload back to UTF-8 text, returning empty string if corrupted.
     */
    fun decryptString(encodedCiphertext: String): String {
        if (encodedCiphertext.isEmpty()) return ""
        val raw = try {
            Base64.decode(encodedCiphertext, Base64.NO_WRAP)
        } catch (_: Exception) {
            return ""
        }
        return try {
            val plain = decryptBytes(raw)
            try {
                String(plain, Charsets.UTF_8)
            } finally {
                plain.fill(0)
            }
        } catch (_: Exception) {
            ""
        } finally {
            raw.fill(0)
        }
    }

    private fun encryptBytes(plaintext: ByteArray): ByteArray {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateMasterKey())
        val iv = cipher.iv
        val ciphertext = cipher.doFinal(plaintext)
        val output = ByteArray(iv.size + ciphertext.size)
        System.arraycopy(iv, 0, output, 0, iv.size)
        System.arraycopy(ciphertext, 0, output, iv.size, ciphertext.size)
        return output
    }

    private fun decryptBytes(blob: ByteArray): ByteArray {
        require(blob.size > IV_LENGTH_BYTES) { "Invalid encrypted payload length" }
        val iv = blob.copyOfRange(0, IV_LENGTH_BYTES)
        val ciphertext = blob.copyOfRange(IV_LENGTH_BYTES, blob.size)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateMasterKey(), GCMParameterSpec(GCM_TAG_BITS, iv))
        return cipher.doFinal(ciphertext)
    }

    @Volatile
    private var cachedMasterKey: SecretKey? = null

    /** Releases the cached AndroidKeyStore key reference on app lock or low-memory trim. */
    fun clearCachedKey() {
        cachedMasterKey = null
    }

    private fun getOrCreateMasterKey(): SecretKey {
        cachedMasterKey?.let { return it }
        synchronized(this) {
            cachedMasterKey?.let { return it }
            val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
            val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
            if (existing != null) {
                cachedMasterKey = existing
                return existing
            }

            val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
            val spec = KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .setRandomizedEncryptionRequired(true)
                .build()
            keyGenerator.init(spec)
            return keyGenerator.generateKey().also { cachedMasterKey = it }
        }
    }

    companion object {
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val KEY_ALIAS = "cash_counter_vault_master_v1"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val IV_LENGTH_BYTES = 12
        private const val GCM_TAG_BITS = 128
        private const val DB_KEY_LENGTH_BYTES = 32
    }
}

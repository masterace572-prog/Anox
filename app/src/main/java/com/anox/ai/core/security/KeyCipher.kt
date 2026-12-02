package com.anox.ai.core.security

import java.security.GeneralSecurityException
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import javax.inject.Inject
import javax.inject.Singleton

/**
 * AES-GCM encryption for the user's Arena API key, with the encryption key
 * held in the Android Keystore (PRD 20).
 *
 * The Keystore key is hardware-backed when available and non-exportable; the
 * API key itself only exists in memory or as ciphertext. As stated in the PRD,
 * Keystore improves protection but cannot guarantee security on a rooted or
 * compromised device.
 *
 * Payload format: Base64(12-byte IV || ciphertext) — unique IV per encryption.
 */
@Singleton
class KeyCipher @Inject constructor() {

    private val keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }

    fun encrypt(plainText: String): String {
        val cipher = Cipher.getInstance(CIPHER_TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, obtainKey())
        val ciphertext = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))
        val iv = cipher.iv
        val payload = ByteArray(iv.size + ciphertext.size)
        iv.copyInto(payload, 0)
        ciphertext.copyInto(payload, iv.size)
        return android.util.Base64.encodeToString(payload, android.util.Base64.NO_WRAP)
    }

    fun decrypt(payload: String): String {
        val raw = android.util.Base64.decode(payload, android.util.Base64.NO_WRAP)
        require(raw.size > IV_SIZE_BYTES) { "Malformed key payload" }
        val iv = raw.copyOfRange(0, IV_SIZE_BYTES)
        val ciphertext = raw.copyOfRange(IV_SIZE_BYTES, raw.size)
        val cipher = Cipher.getInstance(CIPHER_TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, obtainKey(), GCMParameterSpec(TAG_BITS, iv))
        return String(cipher.doFinal(ciphertext), Charsets.UTF_8)
    }

    fun hasKey(): Boolean = keyStore.containsAlias(KEY_ALIAS)

    private fun obtainKey(): SecretKey {
        val existing = keyStore.getEntry(KEY_ALIAS, null) as? KeyStore.SecretKeyEntry
        if (existing != null) return existing.secretKey

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .setRandomizedEncryptionRequired(true)
            .build()
        generator.init(spec)
        return try {
            generator.generateKey()
        } catch (e: GeneralSecurityException) {
            throw IllegalStateException("Unable to initialize secure key storage", e)
        }
    }

    companion object {
        private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
        private const val KEY_ALIAS = "anox.api_key.v1"
        private const val CIPHER_TRANSFORMATION = "AES/GCM/NoPadding"
        private const val TAG_BITS = 128
        private const val IV_SIZE_BYTES = 12
    }
}

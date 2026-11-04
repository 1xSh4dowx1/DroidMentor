package com.example.droidmentor.data.settings

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.io.IOException
import java.security.GeneralSecurityException
import java.security.KeyStore
import java.security.ProviderException
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * AES-256-GCM with a key that lives inside the Android Keystore, so the key material never
 * reaches the app process or the DataStore file. The token is Base64(iv + ciphertext).
 *
 * If the Keystore key is lost or invalidated (backup restore, lock screen change, ...) the old
 * token simply cannot be decrypted: [decrypt] returns null and the user types the API key again.
 */
class AndroidKeystoreCipher(
    private val alias: String = DEFAULT_ALIAS,
) : KeyCipher {

    override fun encrypt(plain: String): String =
        try {
            keystoreCall { doEncrypt(plain) }
        } catch (ignored: IOException) {
            // The stored key may be unusable: replace it once and try again.
            keystoreCall {
                deleteKey()
                doEncrypt(plain)
            }
        }

    override fun decrypt(token: String): String? {
        return try {
            val bytes = Base64.decode(token, Base64.NO_WRAP)
            if (bytes.size <= IV_SIZE_BYTES) return null
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(
                Cipher.DECRYPT_MODE,
                secretKey(),
                GCMParameterSpec(TAG_SIZE_BITS, bytes, 0, IV_SIZE_BYTES),
            )
            String(cipher.doFinal(bytes, IV_SIZE_BYTES, bytes.size - IV_SIZE_BYTES), Charsets.UTF_8)
        } catch (ignored: GeneralSecurityException) {
            null
        } catch (ignored: ProviderException) {
            null
        } catch (ignored: IllegalArgumentException) {
            null
        }
    }

    private fun doEncrypt(plain: String): String {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, secretKey())
        val encrypted = cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
        return Base64.encodeToString(cipher.iv + encrypted, Base64.NO_WRAP)
    }

    @Synchronized
    private fun secretKey(): SecretKey {
        val store = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        (store.getKey(alias, null) as? SecretKey)?.let { return it }

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        generator.init(
            KeyGenParameterSpec.Builder(
                alias,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(KEY_SIZE_BITS)
                .build(),
        )
        return generator.generateKey()
    }

    @Synchronized
    private fun deleteKey() {
        KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }.deleteEntry(alias)
    }

    private inline fun <T> keystoreCall(block: () -> T): T =
        try {
            block()
        } catch (e: GeneralSecurityException) {
            throw IOException("Android Keystore operation failed", e)
        } catch (e: ProviderException) {
            throw IOException("Android Keystore operation failed", e)
        }

    private companion object {
        const val ANDROID_KEYSTORE = "AndroidKeyStore"
        const val DEFAULT_ALIAS = "droidmentor_api_key"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val KEY_SIZE_BITS = 256
        const val IV_SIZE_BYTES = 12
        const val TAG_SIZE_BITS = 128
    }
}

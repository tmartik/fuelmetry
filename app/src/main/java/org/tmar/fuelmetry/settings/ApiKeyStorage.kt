package org.tmar.fuelmetry.settings

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

object ApiKeyStorage {

    private const val KEY_ALIAS = "fuelmetry_api_key"
    private const val PREFS_NAME = "secure_settings"
    private const val API_KEY = "openai_api_key"
    private const val API_KEY_IV = "openai_api_key_iv"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"

    private fun getSecretKey(): SecretKey {

        val keyStore = KeyStore
            .getInstance("AndroidKeyStore")
            .apply {
                load(null)
            }

        val existingKey = keyStore.getKey(
            KEY_ALIAS,
            null
        ) as? SecretKey

        if (existingKey != null) {
            return existingKey
        }

        val keyGenerator = KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_AES,
            "AndroidKeyStore"
        )

        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or
                    KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(
                KeyProperties.BLOCK_MODE_GCM
            )
            .setEncryptionPaddings(
                KeyProperties.ENCRYPTION_PADDING_NONE
            )
            .setKeySize(256)
            .build()

        keyGenerator.init(spec)

        return keyGenerator.generateKey()
    }

    fun save(context: Context, apiKey: String) {

        require(apiKey.isNotBlank())

        val cipher = Cipher.getInstance(
            TRANSFORMATION
        )

        cipher.init(
            Cipher.ENCRYPT_MODE,
            getSecretKey()
        )

        val encrypted = cipher.doFinal(
            apiKey.trim().toByteArray(Charsets.UTF_8)
        )

        val prefs = context.getSharedPreferences(
            PREFS_NAME,
            Context.MODE_PRIVATE
        )

        val saved = prefs.edit()
            .putString(
                API_KEY,
                Base64.encodeToString(
                    encrypted,
                    Base64.NO_WRAP
                )
            )
            .putString(
                API_KEY_IV,
                Base64.encodeToString(
                    cipher.iv,
                    Base64.NO_WRAP
                )
            )
            .commit()

        check(saved) {
            "Failed to save API key"
        }
    }

    fun get(context: Context): String? {

        val prefs = context.getSharedPreferences(
            PREFS_NAME,
            Context.MODE_PRIVATE
        )

        val encrypted = prefs.getString(
            API_KEY,
            null
        ) ?: return null

        val iv = prefs.getString(
            API_KEY_IV,
            null
        ) ?: return null

        val cipher = Cipher.getInstance(
            TRANSFORMATION
        )

        cipher.init(
            Cipher.DECRYPT_MODE,
            getSecretKey(),
            GCMParameterSpec(
                128,
                Base64.decode(iv, Base64.NO_WRAP)
            )
        )

        val decrypted = cipher.doFinal(
            Base64.decode(
                encrypted,
                Base64.NO_WRAP
            )
        )

        return String(
            decrypted,
            Charsets.UTF_8
        )
    }

    fun remove(context: Context) {

        val removed = context.getSharedPreferences(
            PREFS_NAME,
            Context.MODE_PRIVATE
        )
            .edit()
            .remove(API_KEY)
            .remove(API_KEY_IV)
            .commit()

        check(removed) {
            "Failed to remove API key"
        }
    }
}
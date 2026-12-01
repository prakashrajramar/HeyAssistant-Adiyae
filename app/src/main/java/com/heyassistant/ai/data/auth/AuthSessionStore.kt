package com.heyassistant.ai.data.auth

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import org.json.JSONObject
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

class AuthSessionStore(context: Context) {

    private val prefs = context.getSharedPreferences(
        "secure_auth_session",
        Context.MODE_PRIVATE
    )

    private val alias = "heyassistant_auth_key"

    @Synchronized
    private fun getKey(): SecretKey {
        val store = KeyStore.getInstance("AndroidKeyStore")
        store.load(null)

        val existing = store.getKey(alias, null) as? SecretKey
        if (existing != null) return existing

        val generator = KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_AES,
            "AndroidKeyStore"
        )

        generator.init(
            KeyGenParameterSpec.Builder(
                alias,
                KeyProperties.PURPOSE_ENCRYPT or
                    KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(
                    KeyProperties.ENCRYPTION_PADDING_NONE
                )
                .setKeySize(256)
                .build()
        )

        return generator.generateKey()
    }

    fun save(session: AuthSession) {
        val json = JSONObject().apply {
            put("accessToken", session.accessToken)
            put("refreshToken", session.refreshToken)
            put("userId", session.userId)
            put("email", session.email)
            put("expiresAt", session.expiresAt)
        }

        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, getKey())

        val encrypted = cipher.doFinal(
            json.toString().toByteArray(Charsets.UTF_8)
        )

        check(
            prefs.edit()
                .putString("iv", Base64.encodeToString(
                    cipher.iv, Base64.NO_WRAP
                ))
                .putString("session", Base64.encodeToString(
                    encrypted, Base64.NO_WRAP
                ))
                .commit()
        ) { "Unable to save authentication session." }
    }

    fun load(): AuthSession? {
        return try {
            val iv = prefs.getString("iv", null) ?: return null
            val encrypted = prefs.getString(
                "session", null
            ) ?: return null

            val cipher = Cipher.getInstance("AES/GCM/NoPadding")

            cipher.init(
                Cipher.DECRYPT_MODE,
                getKey(),
                GCMParameterSpec(
                    128,
                    Base64.decode(iv, Base64.NO_WRAP)
                )
            )

            val decrypted = cipher.doFinal(
                Base64.decode(encrypted, Base64.NO_WRAP)
            )

            val json = JSONObject(
                String(decrypted, Charsets.UTF_8)
            )

            AuthSession(
                accessToken = json.getString("accessToken"),
                refreshToken = json.getString("refreshToken"),
                userId = json.getString("userId"),
                email = json.getString("email"),
                expiresAt = json.getLong("expiresAt")
            )
        } catch (e: Exception) {
            clear()
            null
        }
    }

    fun clear() {
        prefs.edit().clear().commit()
    }
}
package com.prebot.forgepilot.data

import android.content.Context
import android.util.Base64
import java.security.KeyStore
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties

interface SecretBox {
    fun seal(plain: String): String
    fun open(sealed: String): String?
}

object KeystoreBox : SecretBox {
    private const val alias = "forgepilot_secrets_v1"
    private const val provider = "AndroidKeyStore"

    private fun key(): SecretKey {
        val store = KeyStore.getInstance(provider).apply { load(null) }
        (store.getKey(alias, null) as? SecretKey)?.let { return it }
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, provider).apply {
            init(KeyGenParameterSpec.Builder(alias, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build())
        }.generateKey()
    }

    override fun seal(plain: String): String {
        val iv = ByteArray(12).also { SecureRandom().nextBytes(it) }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding").apply {
            init(Cipher.ENCRYPT_MODE, key(), GCMParameterSpec(128, iv))
        }
        return Base64.encodeToString(iv + cipher.doFinal(plain.toByteArray(Charsets.UTF_8)), Base64.NO_WRAP)
    }

    override fun open(sealed: String): String? = try {
        val all = Base64.decode(sealed, Base64.DEFAULT)
        if (all.size <= 12) return null
        Cipher.getInstance("AES/GCM/NoPadding").apply {
            init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, all.copyOf(12)))
        }.doFinal(all.copyOfRange(12, all.size)).toString(Charsets.UTF_8)
    } catch (_: Exception) {
        null
    }
}

object Secrets {
    private const val file = "oc_secrets"
    var box: SecretBox = KeystoreBox

    private fun prefs(ctx: Context) = ctx.getSharedPreferences(file, Context.MODE_PRIVATE)

    fun put(ctx: Context, key: String, value: String) {
        val stored = try { box.seal(value) } catch (_: Exception) { "plain:$value" }
        prefs(ctx).edit().putString(key, stored).apply()
    }

    fun get(ctx: Context, key: String): String? {
        val stored = prefs(ctx).getString(key, null) ?: return null
        return if (stored.startsWith("plain:")) stored.removePrefix("plain:") else box.open(stored)
    }

    fun remove(ctx: Context, key: String) {
        prefs(ctx).edit().remove(key).apply()
    }
}

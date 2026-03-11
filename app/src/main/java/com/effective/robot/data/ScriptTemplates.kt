package com.effective.robot.data

import android.content.Context
import android.util.Base64
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.security.SecureRandom
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class ScriptTemplate(
    val id: String,
    val name: String,
    val targetId: String = "",
    val host: String = "",
    val port: Int = 22,
    val username: String = "",
    val authType: String = "password",
    val password: String = "",
    val privateKey: String = "",
    val passphrase: String = "",
    val scriptType: String,
    val scriptBody: String,
    val args: String,
    val instructions: String = ""
)

class ScriptsRepository(context: Context) {
    private val prefs = context.getSharedPreferences("script_templates", Context.MODE_PRIVATE)
    private val json = Json {
        encodeDefaults = true
        ignoreUnknownKeys = true
        isLenient = true
    }
    private val key = "templates"

    fun loadAll(): List<ScriptTemplate> {
        val raw = prefs.getString(key, null) ?: return emptyList()
        val decrypted = LocalCrypto.decrypt(raw) ?: return emptyList()
        return runCatching { json.decodeFromString<List<ScriptTemplate>>(decrypted) }
            .getOrDefault(emptyList())
    }

    fun saveAll(templates: List<ScriptTemplate>) {
        val raw = json.encodeToString(templates)
        val encrypted = LocalCrypto.encrypt(raw) ?: return
        prefs.edit().putString(key, encrypted).apply()
    }

    fun upsert(template: ScriptTemplate): List<ScriptTemplate> {
        val items = loadAll().toMutableList()
        val idx = items.indexOfFirst {
            it.id == template.id || it.name.equals(template.name, ignoreCase = true)
        }
        if (idx >= 0) {
            items[idx] = template
        } else {
            items.add(template)
        }
        saveAll(items)
        return items
    }

    fun deleteById(id: String): List<ScriptTemplate> {
        val items = loadAll().filterNot { it.id == id }
        saveAll(items)
        return items
    }
}

private object LocalCrypto {
    private const val ANDROID_KEY_STORE = "AndroidKeyStore"
    private const val KEY_ALIAS = "script_templates_key"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val IV_SIZE_BYTES = 12
    private const val TAG_LENGTH_BITS = 128

    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEY_STORE).apply { load(null) }
        val existing = keyStore.getKey(KEY_ALIAS, null)
        if (existing is SecretKey) return existing

        val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEY_STORE)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        keyGenerator.init(spec)
        return keyGenerator.generateKey()
    }

    fun encrypt(plainText: String): String? {
        return runCatching {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
            val iv = cipher.iv ?: SecureRandom().generateSeed(IV_SIZE_BYTES)
            val encrypted = cipher.doFinal(plainText.toByteArray(StandardCharsets.UTF_8))
            val combined = ByteArray(iv.size + encrypted.size)
            System.arraycopy(iv, 0, combined, 0, iv.size)
            System.arraycopy(encrypted, 0, combined, iv.size, encrypted.size)
            Base64.encodeToString(combined, Base64.NO_WRAP)
        }.getOrNull()
    }

    fun decrypt(encoded: String): String? {
        return runCatching {
            val combined = Base64.decode(encoded, Base64.NO_WRAP)
            if (combined.size <= IV_SIZE_BYTES) return null
            val iv = combined.copyOfRange(0, IV_SIZE_BYTES)
            val cipherText = combined.copyOfRange(IV_SIZE_BYTES, combined.size)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            val spec = GCMParameterSpec(TAG_LENGTH_BITS, iv)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), spec)
            val decoded = cipher.doFinal(cipherText)
            String(decoded, StandardCharsets.UTF_8)
        }.getOrNull()
    }
}

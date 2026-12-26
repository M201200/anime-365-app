package io.github.m201200.anime365.core.auth

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import io.github.m201200.anime365.core.api.ApiErrorKind
import io.github.m201200.anime365.core.api.ApiException
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.security.KeyStore
import javax.crypto.AEADBadTagException
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

private const val KEY_ALIAS = "anime365.token"
private const val IV_BYTES = 12
private const val TAG_BYTES = 16
private const val READ_ATTEMPTS = 2

class TokenStore(private val file: File, private val deleteKey: () -> Unit = {}, private val key: () -> SecretKey) {
    constructor(context: Context) :
        this(File(context.noBackupFilesDir, "token"), ::deleteKeystoreKey, ::keystoreKey)

    private var token: String? = null
    private var isUnreadable = false

    @Synchronized
    fun read(): String? {
        if (token == null && !isUnreadable) token = load()
        return token
    }

    private fun load(): String? {
        repeat(READ_ATTEMPTS) {
            if (!file.exists()) return null
            try {
                return decrypt(file.readBytes())
            } catch (_: AEADBadTagException) {
                clear()
                return null
            } catch (_: Exception) {
                isUnreadable = it == READ_ATTEMPTS - 1
            }
        }
        return null
    }

    private fun decrypt(bytes: ByteArray): String {
        if (bytes.size <= IV_BYTES + TAG_BYTES) throw AEADBadTagException()
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(TAG_BYTES * 8, bytes, 0, IV_BYTES))
        return cipher.doFinal(bytes, IV_BYTES, bytes.size - IV_BYTES).decodeToString()
    }

    @Synchronized
    fun write(token: String) {
        try {
            val encrypted = try {
                encrypt(token)
            } catch (_: Exception) {
                deleteKey()
                encrypt(token)
            }
            val unfinished = File(file.path + ".part")
            unfinished.writeBytes(encrypted)
            Files.move(unfinished.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING)
        } catch (_: Exception) {
            throw ApiException(ApiErrorKind.UNEXPECTED)
        }
        this.token = token
    }

    private fun encrypt(token: String): ByteArray {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key())
        return cipher.iv + cipher.doFinal(token.encodeToByteArray())
    }

    @Synchronized
    fun clear() {
        file.delete()
        token = null
    }
}

private fun deleteKeystoreKey() =
    KeyStore.getInstance("AndroidKeyStore").apply { load(null) }.deleteEntry(KEY_ALIAS)

private fun keystoreKey(): SecretKey {
    val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
    (keyStore.getKey(KEY_ALIAS, null) as SecretKey?)?.let { return it }
    val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
    generator.init(
        KeyGenParameterSpec.Builder(KEY_ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build(),
    )
    return generator.generateKey()
}

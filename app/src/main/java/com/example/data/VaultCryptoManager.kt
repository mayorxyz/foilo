package com.example.data

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.security.KeyStore
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.CipherInputStream
import javax.crypto.CipherOutputStream
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

class VaultCryptoManager {

    companion object {
        private const val KEYSTORE_ALIAS = "folio_vault_aes_key_v1"
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val IV_LENGTH = 12
        private const val TAG_BIT_LENGTH = 128
        private const val PBKDF2_ITERATIONS = 12_000
    }

    private val random = SecureRandom()

    fun createPinHash(pin: String): Pair<String, String> {
        val salt = ByteArray(16).apply { random.nextBytes(this) }
        val hash = derivePinHash(pin, salt)
        return Base64.encodeToString(hash, Base64.NO_WRAP) to
            Base64.encodeToString(salt, Base64.NO_WRAP)
    }

    fun verifyPin(pin: String, storedHashBase64: String, storedSaltBase64: String): Boolean {
        val salt = Base64.decode(storedSaltBase64, Base64.NO_WRAP)
        val expectedHash = Base64.decode(storedHashBase64, Base64.NO_WRAP)
        val actualHash = derivePinHash(pin, salt)
        return MessageDigest.isEqual(expectedHash, actualHash)
    }

    private fun derivePinHash(pin: String, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(pin.toCharArray(), salt, PBKDF2_ITERATIONS, 256)
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        return factory.generateSecret(spec).encoded
    }

    fun encryptToFile(input: InputStream, destFile: File, fallbackPinSecret: String) {
        val key = getOrCreateVaultKey(fallbackPinSecret)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, key)
        val iv = cipher.iv
        destFile.outputStream().use { fileOut ->
            fileOut.write(iv.size)
            fileOut.write(iv)
            CipherOutputStream(fileOut, cipher).use { cipherOut ->
                input.copyTo(cipherOut)
            }
        }
    }

    fun decryptFromFile(encryptedFile: File, output: OutputStream, fallbackPinSecret: String) {
        val key = getOrCreateVaultKey(fallbackPinSecret)
        encryptedFile.inputStream().use { fileIn ->
            val ivLen = fileIn.read()
            require(ivLen in 12..16) { "Corrupted vault header" }
            val iv = ByteArray(ivLen)
            val readCount = fileIn.read(iv)
            require(readCount == ivLen) { "Incomplete vault IV" }
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(TAG_BIT_LENGTH, iv))
            CipherInputStream(fileIn, cipher).use { cipherIn ->
                cipherIn.copyTo(output)
            }
        }
    }

    private fun getOrCreateVaultKey(fallbackSecret: String): SecretKey {
        return runCatching {
            val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
            val existing = keyStore.getKey(KEYSTORE_ALIAS, null) as? SecretKey
            if (existing != null) return existing

            val keyGen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
            val spec = KeyGenParameterSpec.Builder(
                KEYSTORE_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
            keyGen.init(spec)
            keyGen.generateKey()
        }.getOrElse {
            // Fallback for environments where AndroidKeyStore is unavailable (e.g., JVM Robolectric tests)
            val digest = MessageDigest.getInstance("SHA-256").digest(fallbackSecret.toByteArray())
            SecretKeySpec(digest, "AES")
        }
    }
}

package com.keytap.vault.vault

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

data class EncryptedBlob(
    val iv: ByteArray,
    val ciphertext: ByteArray
) {
    fun toByteArray(): ByteArray {
        val out = ByteArrayOutputStream()
        DataOutputStream(out).use { dos ->
            dos.writeInt(iv.size)
            dos.write(iv)
            dos.writeInt(ciphertext.size)
            dos.write(ciphertext)
        }
        return out.toByteArray()
    }

    companion object {
        fun fromByteArray(bytes: ByteArray): EncryptedBlob {
            DataInputStream(ByteArrayInputStream(bytes)).use { dis ->
                val ivSize = dis.readInt()
                require(ivSize in 12..32) { "Invalid IV size: $ivSize" }
                val iv = ByteArray(ivSize)
                dis.readFully(iv)

                val cipherSize = dis.readInt()
                require(cipherSize in 16..(1024 * 1024)) { "Invalid ciphertext size: $cipherSize" }
                val ciphertext = ByteArray(cipherSize)
                dis.readFully(ciphertext)

                return EncryptedBlob(iv = iv, ciphertext = ciphertext)
            }
        }
    }
}

/**
 * Pure AES-256-GCM encryption/decryption used with the in-memory vault Data Encryption Key (DEK).
 */
object AesGcmCipher {
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val KEY_SIZE_BYTES = 32
    private const val IV_SIZE_BYTES = 12
    private const val TAG_SIZE_BITS = 128

    private val secureRandom = SecureRandom()

    fun generateKeyBytes(): ByteArray = ByteArray(KEY_SIZE_BYTES).also {
        secureRandom.nextBytes(it)
    }

    fun encrypt(keyBytes: ByteArray, plaintext: ByteArray): EncryptedBlob {
        require(keyBytes.size == KEY_SIZE_BYTES) { "Expected 256-bit AES key" }
        val iv = ByteArray(IV_SIZE_BYTES).also { secureRandom.nextBytes(it) }
        val cipher = Cipher.getInstance(TRANSFORMATION)
        val keySpec = SecretKeySpec(keyBytes, "AES")
        cipher.init(Cipher.ENCRYPT_MODE, keySpec, GCMParameterSpec(TAG_SIZE_BITS, iv))
        val ciphertext = cipher.doFinal(plaintext)
        return EncryptedBlob(iv = iv, ciphertext = ciphertext)
    }

    fun decrypt(keyBytes: ByteArray, blob: EncryptedBlob): ByteArray {
        require(keyBytes.size == KEY_SIZE_BYTES) { "Expected 256-bit AES key" }
        val cipher = Cipher.getInstance(TRANSFORMATION)
        val keySpec = SecretKeySpec(keyBytes, "AES")
        cipher.init(Cipher.DECRYPT_MODE, keySpec, GCMParameterSpec(TAG_SIZE_BITS, blob.iv))
        return cipher.doFinal(blob.ciphertext)
    }
}

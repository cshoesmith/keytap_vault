package com.keytap.vault.vault

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import javax.crypto.AEADBadTagException

class VaultCryptoAndCodecTest {

    @Test
    fun `payload codec round trips all 9 slots including special characters`() {
        val slots = VaultPayloadCodec.createEmptySlots().toMutableList()
        slots[0] = PasswordSlot(
            index = 0,
            label = "Windows PC",
            password = "P@ssw0rd!#\$%^&*()_+-=[]{}|;:'\",.<>/?`~",
            pressEnterAfter = true
        )
        slots[8] = PasswordSlot(
            index = 8,
            label = "Slot Nine",
            password = "simple-password-9",
            pressEnterAfter = false
        )

        val encoded = VaultPayloadCodec.encode(slots)
        val decoded = VaultPayloadCodec.decode(encoded)

        assertEquals(MAX_PASSWORD_SLOTS, decoded.size)
        assertEquals(slots, decoded)
        assertTrue(decoded[0].isConfigured)
        assertTrue(decoded[0].pressEnterAfter)
        assertFalse(decoded[4].isConfigured)
    }

    @Test
    fun `aes gcm encrypts and decrypts vault payload and uses unique IVs`() {
        val key = AesGcmCipher.generateKeyBytes()
        val plaintext = "SuperSecret!123".toByteArray()

        val blob1 = AesGcmCipher.encrypt(key, plaintext)
        val blob2 = AesGcmCipher.encrypt(key, plaintext)

        assertFalse("Each encryption must use a fresh random IV", blob1.iv.contentEquals(blob2.iv))

        val serialized = blob1.toByteArray()
        val restored = EncryptedBlob.fromByteArray(serialized)
        val decrypted = AesGcmCipher.decrypt(key, restored)

        assertArrayEquals(plaintext, decrypted)
    }

    @Test
    fun `aes gcm rejects tampered ciphertext`() {
        val key = AesGcmCipher.generateKeyBytes()
        val blob = AesGcmCipher.encrypt(key, "DoNotTamper".toByteArray())
        val tampered = blob.copy(
            ciphertext = blob.ciphertext.copyOf().apply {
                this[0] = (this[0].toInt() xor 0xFF).toByte()
            }
        )

        try {
            AesGcmCipher.decrypt(key, tampered)
            fail("Expected AEADBadTagException for tampered ciphertext")
        } catch (_: AEADBadTagException) {
            // Expected
        }
    }
}

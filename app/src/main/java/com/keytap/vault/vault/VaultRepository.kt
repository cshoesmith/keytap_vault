package com.keytap.vault.vault

import android.content.Context
import java.io.File
import javax.crypto.Cipher

/**
 * Encrypted vault repository using envelope encryption:
 * - A hardware-backed Android Keystore KEK wraps a random 256-bit Data Encryption Key (DEK).
 * - The KEK can only be used via BiometricPrompt's CryptoObject.
 * - While unlocked, the unwrapped DEK encrypts/decrypts the 9 password slots in app-private storage.
 * - Calling lock() immediately zeros the DEK in memory.
 */
class VaultRepository(
    context: Context,
    private val keystoreManager: KeystoreManager = KeystoreManager()
) {
    private val appFilesDir: File = context.filesDir
    private val wrappedDekFile: File = File(appFilesDir, WRAPPED_DEK_FILENAME)
    private val vaultSlotsFile: File = File(appFilesDir, VAULT_SLOTS_FILENAME)

    private var activeDek: ByteArray? = null

    fun hasExistingVault(): Boolean = wrappedDekFile.exists()

    fun isUnlocked(): Boolean = activeDek != null

    /**
     * Prepares a hardware-backed encrypt Cipher to wrap a newly generated DEK on first setup.
     */
    fun prepareSetupCipher(): Cipher = keystoreManager.createEncryptCipher()

    /**
     * Completes first-time vault creation after BiometricPrompt authenticates the encrypt Cipher.
     */
    fun completeSetup(authenticatedEncryptCipher: Cipher): List<PasswordSlot> {
        val newDek = AesGcmCipher.generateKeyBytes()
        val wrappedDekCiphertext = authenticatedEncryptCipher.doFinal(newDek)
        val wrappedBlob = EncryptedBlob(
            iv = authenticatedEncryptCipher.iv,
            ciphertext = wrappedDekCiphertext
        )
        writeFileAtomically(wrappedDekFile, wrappedBlob.toByteArray())

        setActiveDek(newDek)
        val initialSlots = VaultPayloadCodec.createEmptySlots()
        saveSlots(initialSlots)
        return initialSlots
    }

    /**
     * Prepares a hardware-backed decrypt Cipher using the stored IV so BiometricPrompt can unlock the DEK.
     */
    fun prepareUnlockCipher(): Cipher {
        val wrappedBlob = EncryptedBlob.fromByteArray(wrappedDekFile.readBytes())
        return keystoreManager.createDecryptCipher(wrappedBlob.iv)
    }

    /**
     * Completes unlock after BiometricPrompt authenticates the decrypt Cipher, then decrypts the 9 slots.
     */
    fun completeUnlock(authenticatedDecryptCipher: Cipher): List<PasswordSlot> {
        val wrappedBlob = EncryptedBlob.fromByteArray(wrappedDekFile.readBytes())
        val unwrappedDek = authenticatedDecryptCipher.doFinal(wrappedBlob.ciphertext)
        setActiveDek(unwrappedDek)

        if (!vaultSlotsFile.exists()) {
            val empty = VaultPayloadCodec.createEmptySlots()
            saveSlots(empty)
            return empty
        }

        val encryptedVault = EncryptedBlob.fromByteArray(vaultSlotsFile.readBytes())
        val plaintext = AesGcmCipher.decrypt(unwrappedDek, encryptedVault)
        return try {
            VaultPayloadCodec.decode(plaintext)
        } finally {
            plaintext.fill(0)
        }
    }

    fun saveSlots(slots: List<PasswordSlot>) {
        val dek = activeDek ?: throw IllegalStateException("Vault is locked")
        val plaintext = VaultPayloadCodec.encode(slots)
        try {
            val encrypted = AesGcmCipher.encrypt(dek, plaintext)
            writeFileAtomically(vaultSlotsFile, encrypted.toByteArray())
        } finally {
            plaintext.fill(0)
        }
    }

    fun lock() {
        activeDek?.fill(0)
        activeDek = null
    }

    fun resetVault() {
        lock()
        wrappedDekFile.delete()
        vaultSlotsFile.delete()
        keystoreManager.deleteKey()
    }

    private fun setActiveDek(dek: ByteArray) {
        activeDek?.fill(0)
        activeDek = dek
    }

    private fun writeFileAtomically(target: File, data: ByteArray) {
        val tempFile = File(target.parentFile, "${target.name}.tmp")
        tempFile.writeBytes(data)
        if (!tempFile.renameTo(target)) {
            target.writeBytes(data)
            tempFile.delete()
        }
    }

    companion object {
        private const val WRAPPED_DEK_FILENAME = "vault_dek.bin"
        private const val VAULT_SLOTS_FILENAME = "vault_slots.bin"
    }
}

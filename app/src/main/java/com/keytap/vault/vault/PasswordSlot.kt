package com.keytap.vault.vault

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream

const val MAX_PASSWORD_SLOTS = 9

data class PasswordSlot(
    val index: Int,
    val label: String = "",
    val password: String = "",
    val pressEnterAfter: Boolean = false
) {
    val slotNumber: Int
        get() = index + 1

    val isConfigured: Boolean
        get() = password.isNotEmpty()
}

/**
 * Versioned binary codec for the 9 password slots.
 * Keeps serialization deterministic, dependency-free, and immune to character-escaping issues.
 */
object VaultPayloadCodec {
    private const val MAGIC = 0x4B545631 // "KTV1"
    private const val VERSION = 1

    fun createEmptySlots(): List<PasswordSlot> =
        List(MAX_PASSWORD_SLOTS) { index -> PasswordSlot(index = index) }

    fun encode(slots: List<PasswordSlot>): ByteArray {
        require(slots.size == MAX_PASSWORD_SLOTS) {
            "Expected $MAX_PASSWORD_SLOTS slots, got ${slots.size}"
        }
        val out = ByteArrayOutputStream()
        DataOutputStream(out).use { dos ->
            dos.writeInt(MAGIC)
            dos.writeByte(VERSION)
            dos.writeInt(slots.size)
            for (slot in slots.sortedBy { it.index }) {
                dos.writeInt(slot.index)
                dos.writeUTF(slot.label)
                dos.writeUTF(slot.password)
                dos.writeBoolean(slot.pressEnterAfter)
            }
        }
        return out.toByteArray()
    }

    fun decode(bytes: ByteArray): List<PasswordSlot> {
        val slots = createEmptySlots().toMutableList()
        DataInputStream(ByteArrayInputStream(bytes)).use { dis ->
            val magic = dis.readInt()
            require(magic == MAGIC) { "Invalid vault payload header" }
            val version = dis.readByte().toInt()
            require(version == VERSION) { "Unsupported vault payload version: $version" }
            val count = dis.readInt()
            require(count in 0..MAX_PASSWORD_SLOTS) { "Invalid slot count: $count" }
            repeat(count) {
                val index = dis.readInt()
                val label = dis.readUTF()
                val password = dis.readUTF()
                val pressEnterAfter = dis.readBoolean()
                if (index in 0 until MAX_PASSWORD_SLOTS) {
                    slots[index] = PasswordSlot(
                        index = index,
                        label = label,
                        password = password,
                        pressEnterAfter = pressEnterAfter
                    )
                }
            }
        }
        return slots
    }
}

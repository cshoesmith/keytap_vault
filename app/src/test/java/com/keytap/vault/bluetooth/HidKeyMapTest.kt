package com.keytap.vault.bluetooth

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HidKeyMapTest {

    @Test
    fun `all printable US ASCII characters are supported`() {
        for (code in 0x20..0x7E) {
            val ch = code.toChar()
            assertTrue("Expected ASCII '$ch' (0x${code.toString(16)}) to be supported", HidKeyMap.isSupported(ch))
        }
    }

    @Test
    fun `encodes letters digits symbols and optional enter accurately`() {
        val strokes = HidKeyMap.encode("aZ0!", pressEnterAfter = true)

        assertEquals(5, strokes.size)
        // 'a' -> 0x04, no shift
        assertEquals(HidKeyMap.KeyStroke(HidKeyMap.MODIFIER_NONE, 0x04), strokes[0])
        // 'Z' -> 0x1D, left shift
        assertEquals(HidKeyMap.KeyStroke(HidKeyMap.MODIFIER_LEFT_SHIFT, 0x1D), strokes[1])
        // '0' -> 0x27, no shift
        assertEquals(HidKeyMap.KeyStroke(HidKeyMap.MODIFIER_NONE, 0x27), strokes[2])
        // '!' -> 0x1E (1 key), left shift
        assertEquals(HidKeyMap.KeyStroke(HidKeyMap.MODIFIER_LEFT_SHIFT, 0x1E), strokes[3])
        // Enter -> 0x28, no shift
        assertEquals(HidKeyMap.KeyStroke(HidKeyMap.MODIFIER_NONE, HidKeyMap.KEY_ENTER), strokes[4])
    }

    @Test
    fun `detects unsupported non-ASCII characters`() {
        val unsupported = HidKeyMap.findUnsupportedChars("abc£€123")
        assertEquals(listOf('£', '€'), unsupported)
    }

    @Test
    fun `normalizes multiline text blocks and smart punctuation`() {
        val raw = "Line 1\r\n“Hello” — it’s\u00A0ok\rLine 3"
        val normalized = HidKeyMap.normalizeForTextBlock(raw)
        assertEquals("Line 1\n\"Hello\" - it's ok\nLine 3", normalized)
        assertTrue(HidKeyMap.findUnsupportedChars(normalized).isEmpty())

        val strokes = HidKeyMap.encode(normalized, pressEnterAfter = false)
        assertEquals(normalized.length, strokes.size)
        assertEquals(HidKeyMap.KeyStroke(HidKeyMap.MODIFIER_NONE, HidKeyMap.KEY_ENTER), strokes[6])
    }

    @Test
    fun `hid keyboard descriptor ends with end collection`() {
        val descriptor = BluetoothHidController.KEYBOARD_REPORT_DESCRIPTOR
        assertTrue(descriptor.isNotEmpty())
        assertEquals(0xC0.toByte(), descriptor.last())
    }
}

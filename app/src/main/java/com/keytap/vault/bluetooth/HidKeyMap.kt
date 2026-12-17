package com.keytap.vault.bluetooth

/**
 * Maps printable US-QWERTY ASCII characters (plus Enter and Tab) to USB/Bluetooth HID Keyboard
 * Usage IDs (Page 0x07) and modifier bitmasks.
 */
object HidKeyMap {
    const val MODIFIER_NONE: Byte = 0x00
    const val MODIFIER_LEFT_SHIFT: Byte = 0x02

    const val KEY_ENTER: Byte = 0x28
    const val KEY_TAB: Byte = 0x2B

    data class KeyStroke(
        val modifier: Byte,
        val keyCode: Byte
    )

    private val charMap: Map<Char, KeyStroke> = buildMap {
        // Lowercase a-z -> 0x04..0x1D
        for (i in 0 until 26) {
            val code = (0x04 + i).toByte()
            put(('a' + i), KeyStroke(MODIFIER_NONE, code))
            put(('A' + i), KeyStroke(MODIFIER_LEFT_SHIFT, code))
        }

        // Digits 1-9 -> 0x1E..0x26, 0 -> 0x27
        val shiftedDigits = "!@#$%^&*("
        for (i in 0 until 9) {
            val code = (0x1E + i).toByte()
            put(('1' + i), KeyStroke(MODIFIER_NONE, code))
            put(shiftedDigits[i], KeyStroke(MODIFIER_LEFT_SHIFT, code))
        }
        put('0', KeyStroke(MODIFIER_NONE, 0x27))
        put(')', KeyStroke(MODIFIER_LEFT_SHIFT, 0x27))

        // Whitespace / control
        put('\n', KeyStroke(MODIFIER_NONE, KEY_ENTER))
        put('\t', KeyStroke(MODIFIER_NONE, KEY_TAB))
        put(' ', KeyStroke(MODIFIER_NONE, 0x2C))

        // Punctuation & symbols (US QWERTY)
        put('-', KeyStroke(MODIFIER_NONE, 0x2D))
        put('_', KeyStroke(MODIFIER_LEFT_SHIFT, 0x2D))

        put('=', KeyStroke(MODIFIER_NONE, 0x2E))
        put('+', KeyStroke(MODIFIER_LEFT_SHIFT, 0x2E))

        put('[', KeyStroke(MODIFIER_NONE, 0x2F))
        put('{', KeyStroke(MODIFIER_LEFT_SHIFT, 0x2F))

        put(']', KeyStroke(MODIFIER_NONE, 0x30))
        put('}', KeyStroke(MODIFIER_LEFT_SHIFT, 0x30))

        put('\\', KeyStroke(MODIFIER_NONE, 0x31))
        put('|', KeyStroke(MODIFIER_LEFT_SHIFT, 0x31))

        put(';', KeyStroke(MODIFIER_NONE, 0x33))
        put(':', KeyStroke(MODIFIER_LEFT_SHIFT, 0x33))

        put('\'', KeyStroke(MODIFIER_NONE, 0x34))
        put('"', KeyStroke(MODIFIER_LEFT_SHIFT, 0x34))

        put('`', KeyStroke(MODIFIER_NONE, 0x35))
        put('~', KeyStroke(MODIFIER_LEFT_SHIFT, 0x35))

        put(',', KeyStroke(MODIFIER_NONE, 0x36))
        put('<', KeyStroke(MODIFIER_LEFT_SHIFT, 0x36))

        put('.', KeyStroke(MODIFIER_NONE, 0x37))
        put('>', KeyStroke(MODIFIER_LEFT_SHIFT, 0x37))

        put('/', KeyStroke(MODIFIER_NONE, 0x38))
        put('?', KeyStroke(MODIFIER_LEFT_SHIFT, 0x38))
    }

    fun isSupported(char: Char): Boolean = char in charMap

    /**
     * Normalizes pasted multiline text for US HID typing: converts CRLF/CR to LF and replaces
     * common smart punctuation (smart quotes, dashes, non-breaking spaces) with ASCII equivalents.
     */
    fun normalizeForTextBlock(text: String): String {
        val unifiedLines = text.replace("\r\n", "\n").replace('\r', '\n')
        return buildString(unifiedLines.length) {
            for (ch in unifiedLines) {
                when (ch) {
                    '\u2018', '\u2019' -> append('\'')
                    '\u201C', '\u201D' -> append('"')
                    '\u2013', '\u2014' -> append('-')
                    '\u00A0' -> append(' ')
                    else -> append(ch)
                }
            }
        }
    }

    fun findUnsupportedChars(text: String): List<Char> =
        text.filterNot(::isSupported).toList().distinct()

    fun encode(text: String, pressEnterAfter: Boolean = false): List<KeyStroke> {
        val strokes = ArrayList<KeyStroke>(text.length + if (pressEnterAfter) 1 else 0)
        for (ch in text) {
            val stroke = charMap[ch]
                ?: throw IllegalArgumentException("Unsupported character for US HID keyboard: '$ch'")
            strokes.add(stroke)
        }
        if (pressEnterAfter) {
            strokes.add(KeyStroke(MODIFIER_NONE, KEY_ENTER))
        }
        return strokes
    }
}

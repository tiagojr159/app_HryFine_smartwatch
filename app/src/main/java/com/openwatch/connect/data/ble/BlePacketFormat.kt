package com.openwatch.connect.data.ble

object BlePacketFormat {
    fun bytesToHex(bytes: ByteArray): String =
        bytes.joinToString(separator = " ") { byte -> "%02X".format(byte) }

    fun String.hexToBytes(): ByteArray {
        val clean = replace(" ", "").replace("\n", "").replace("\t", "")
        require(clean.length % 2 == 0) { "HEX precisa ter quantidade par de caracteres." }
        return clean.chunked(2).map { it.toInt(16).toByte() }.toByteArray()
    }

    fun bytesToAscii(bytes: ByteArray): String =
        bytes.map { byte ->
            val value = byte.toInt() and 0xFF
            if (value in 32..126) value.toChar() else '.'
        }.joinToString("")
}

package org.apwlabs.krypton.data

import java.nio.ByteBuffer

class DocSecret(val name: String, val mime: String, val size: Long, val notes: String) {
    fun pack(): ByteArray {
        val n = name.toByteArray()
        val m = mime.toByteArray()
        val t = notes.toByteArray()
        return ByteBuffer.allocate(1 + 4 + n.size + 4 + m.size + 8 + 4 + t.size).put(1.toByte())
            .putInt(n.size).put(n).putInt(m.size).put(m).putLong(size).putInt(t.size).put(t).array()
    }

    companion object {
        fun unpack(plain: ByteArray): DocSecret {
            val b = ByteBuffer.wrap(plain)
            require(b.get().toInt() == 1) { "Unknown document format" }
            fun text() = ByteArray(b.int).also { b.get(it) }.decodeToString()
            val name = text()
            val mime = text()
            val size = b.long
            return DocSecret(name, mime, size, text())
        }
    }
}
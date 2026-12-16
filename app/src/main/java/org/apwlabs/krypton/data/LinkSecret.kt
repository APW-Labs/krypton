package org.apwlabs.krypton.data

import java.nio.ByteBuffer

class LinkSecret(val url: ByteArray, val notes: ByteArray = ByteArray(0)) {
    fun pack(): ByteArray =
        ByteBuffer.allocate(1 + 8 + url.size + notes.size).put(1.toByte()).putInt(url.size).put(url)
            .putInt(notes.size).put(notes).array()

    fun wipe() {
        url.fill(0)
        notes.fill(0)
    }

    companion object {
        fun unpack(plain: ByteArray): LinkSecret {
            val b = ByteBuffer.wrap(plain)
            require(b.get().toInt() == 1) { "Unknown link format" }
            fun field() = ByteArray(b.int).also { b.get(it) }
            return LinkSecret(field(), field())
        }
    }
}
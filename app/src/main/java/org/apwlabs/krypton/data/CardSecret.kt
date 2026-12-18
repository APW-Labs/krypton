package org.apwlabs.krypton.data

import java.nio.ByteBuffer

class CardSecret(
    val holder: ByteArray,
    val number: ByteArray,
    val expiry: ByteArray,
    val cvv: ByteArray = ByteArray(0),
    val notes: ByteArray = ByteArray(0)
) {
    private val all get() = listOf(holder, number, expiry, cvv, notes)

    fun pack(): ByteArray {
        val out = ByteBuffer.allocate(1 + all.sumOf { 4 + it.size }).put(1.toByte())
        all.forEach { item ->
            out.putInt(item.size).put(item)
        }
        return out.array()
    }

    fun wipe() = all.forEach { it.fill(0) }

    companion object {
        fun unpack(plain: ByteArray): CardSecret {
            val b = ByteBuffer.wrap(plain)
            require(b.get().toInt() == 1) { "Unknown card format" }
            fun field() = ByteArray(b.int).also { b.get(it) }
            return CardSecret(field(), field(), field(), field(), field())
        }
    }
}
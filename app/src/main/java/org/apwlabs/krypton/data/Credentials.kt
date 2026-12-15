package org.apwlabs.krypton.data

import java.nio.ByteBuffer

class Credentials(
    val user: ByteArray,
    val password: ByteArray,
    val website: ByteArray = ByteArray(0),
    val notes: ByteArray = ByteArray(0)
) {
    private val all get() = listOf(user, password, website, notes)

    fun pack(): ByteArray {
        val out = ByteBuffer.allocate(1 + all.sumOf { 4 + it.size }).put(2.toByte())
        all.forEach { out.putInt(it.size).put(it) }
        return out.array()
    }

    fun wipe() = all.forEach { it.fill(0) }

    companion object {
        fun unpack(plain: ByteArray): Credentials {
            val b = ByteBuffer.wrap(plain)
            if (plain[0].toInt() != 2) {
                val user = ByteArray(b.int).also { b.get(it) }
                return Credentials(
                    user = user, password = ByteArray(b.remaining()).also { b.get(it) })
            }
            b.get()
            fun field() = ByteArray(b.int).also { b.get(it) }
            return Credentials(
                user = field(), password = field(), website = field(), notes = field()
            )
        }
    }
}
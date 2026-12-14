package org.apwlabs.krypton.data

import java.nio.ByteBuffer

class Credentials(
    val user: ByteArray,
    val password: ByteArray
) {
    fun pack(): ByteArray =
        ByteBuffer.allocate(4 + user.size + password.size)
            .putInt(user.size)
            .put(user)
            .put(password)
            .array()

    fun wipe() {
        user.fill(0)
        password.fill(0)
    }

    companion object {
        fun unpack(plain: ByteArray): Credentials {
            val buffer = ByteBuffer.wrap(plain)
            val user = ByteArray(buffer.int).also { buffer.get(it) }
            val password = ByteArray(buffer.remaining()).also { buffer.get(it) }

            return Credentials(user, password)
        }
    }
}
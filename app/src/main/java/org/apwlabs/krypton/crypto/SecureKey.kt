package org.apwlabs.krypton.crypto

class SecureKey private constructor(private var handle: Long) : AutoCloseable {

    val isOpen: Boolean @Synchronized get() = handle != 0L

    @Synchronized
    fun derive(label: String): ByteArray =
        SecureKeyNative.derive(live(), label.toByteArray()) ?: error("Key derivation failed")

    @Synchronized
    fun same(candidate: ByteArray): Boolean = SecureKeyNative.same(live(), candidate)

    @Synchronized
    fun export(): ByteArray = SecureKeyNative.export(live()) ?: error("Export failed")

    @Synchronized
    override fun close() {
        if (handle != 0L) {
            SecureKeyNative.destroy(handle)
            handle = 0L
        }
    }

    private fun live(): Long {
        check(handle != 0L) { "The key is closed" }
        return handle
    }

    companion object {
        fun from(key: ByteArray): SecureKey {
            val handle = SecureKeyNative.create(key)
            check(handle != 0L) { "Couldn't allocate protected memory" }
            return SecureKey(handle)
        }
    }
}
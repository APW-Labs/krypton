package org.apwlabs.krypton.data

import org.apwlabs.krypton.crypto.IdRules.Type
import java.nio.ByteBuffer

class IdSecret(val type: Type, val values: Map<String, String>) {
    fun pack(): ByteArray {
        val name = type.name.toByteArray()
        val pairs = values.map { it.key.toByteArray() to it.value.toByteArray() }
        val out =
            ByteBuffer.allocate(1 + 4 + name.size + 4 + pairs.sumOf { 8 + it.first.size + it.second.size })
        out.put(1.toByte()).putInt(name.size).put(name).putInt(pairs.size)
        pairs.forEach { (k, v) -> out.putInt(k.size).put(k).putInt(v.size).put(v) }
        return out.array()
    }

    companion object {
        fun unpack(plain: ByteArray): IdSecret {
            val b = ByteBuffer.wrap(plain)
            require(b.get().toInt() == 1) { "Unknown ID format" }
            fun text() = ByteArray(b.int).also { b.get(it) }.decodeToString()
            val type = runCatching { Type.valueOf(text()) }.getOrDefault(Type.OTHER)
            val values = LinkedHashMap<String, String>()
            repeat(b.int) { val key = text(); values[key] = text() }
            return IdSecret(type, values)
        }
    }
}
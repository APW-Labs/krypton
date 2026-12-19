package org.apwlabs.krypton.data

import android.content.Context
import org.apwlabs.krypton.crypto.DocCrypto
import java.io.File
import java.io.FilterInputStream
import java.io.IOException
import java.io.InputStream

object DocFiles {
    const val MAX = 100L * 1024 * 1024

    enum class Side(val slot: Int, val tag: String) { Front(1, "front"), Back(2, "back") }

    private fun dir(c: Context) = File(c.noBackupFilesDir, "docs").also { it.mkdirs() }

    fun file(c: Context, id: Long, side: Side? = null) =
        File(dir(c), if (side == null) "$id.kdoc" else "$id-${side.tag}.kdoc")

    fun kindOf(side: Side?) = if (side == null) Kind.Document else Kind.Identity

    fun bindId(id: Long, side: Side?) = if (side == null) id else (id shl 2) or side.slot.toLong()

    fun delete(c: Context, id: Long) {
        dir(c).listFiles()?.filter {
            it.name.startsWith("$id.") || it.name.startsWith("$id-")
        }?.forEach {
            it.delete()
        }
    }

    fun write(c: Context, key: ByteArray, id: Long, input: InputStream, side: Side? = null): Long {
        var count = 0L
        val counted = object : FilterInputStream(input) {
            private fun add(n: Int): Int {
                if (n > 0) count += n
                if (count > MAX) throw IOException("File too large")
                return n
            }

            override fun read(): Int = super.read().also { if (it >= 0) add(1) }
            override fun read(b: ByteArray, off: Int, len: Int): Int = add(super.read(b, off, len))
        }
        val target = file(c, id, side)
        val tmp = File(dir(c), target.name.substringBeforeLast('.') + ".tmp")
        try {
            tmp.outputStream().buffered().use {
                DocCrypto.encrypt(key, kindOf(side).ordinal, bindId(id, side), counted, it)
            }
            if (!tmp.renameTo(target)) throw IOException("Couldn't save the file")
        } catch (e: Exception) {
            tmp.delete()
            throw e
        }
        return count
    }

    fun sweep(c: Context, keep: Set<Long>) {
        dir(c).listFiles()?.forEach { f ->
            val id = f.name.substringBefore('.').substringBefore('-').toLongOrNull()
            if (f.extension == "tmp" || id == null || id !in keep) f.delete()
        }
    }
}
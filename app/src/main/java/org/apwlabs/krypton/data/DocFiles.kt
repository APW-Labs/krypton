package org.apwlabs.krypton.data

import android.content.Context
import org.apwlabs.krypton.crypto.DocCrypto
import java.io.File
import java.io.FilterInputStream
import java.io.IOException
import java.io.InputStream

object DocFiles {
    const val MAX = 100L * 1024 * 1024

    private fun dir(c: Context) = File(c.noBackupFilesDir, "docs").also { it.mkdirs() }
    fun file(c: Context, id: Long) = File(dir(c), "$id.kdoc")
    fun delete(c: Context, id: Long) {
        file(c, id).delete(); File(dir(c), "$id.tmp").delete()
    }

    fun write(c: Context, key: ByteArray, id: Long, input: InputStream): Long {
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
        val tmp = File(dir(c), "$id.tmp")
        try {
            tmp.outputStream().buffered()
                .use { DocCrypto.encrypt(key, Kind.Document.ordinal, id, counted, it) }
            if (!tmp.renameTo(file(c, id))) throw IOException("Couldn't save the file")
        } catch (e: Exception) {
            tmp.delete()
            throw e
        }
        return count
    }

    fun sweep(c: Context, keep: Set<Long>) {
        dir(c).listFiles()?.forEach { f ->
            val id = f.name.substringBefore('.').toLongOrNull()
            if (f.extension == "tmp" || id == null || id !in keep) f.delete()
        }
    }
}
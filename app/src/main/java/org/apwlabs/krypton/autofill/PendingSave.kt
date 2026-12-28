package org.apwlabs.krypton.autofill

import android.content.Context
import org.apwlabs.krypton.data.DeviceSeal
import java.io.File
import java.nio.ByteBuffer
import java.util.UUID

object PendingSave {
    class Data(val host: String, val username: String, val password: String)

    private val aad = "krypton/pending-save/v1".toByteArray()
    private val idPattern = Regex("^[0-9a-f-]{36}$")
    private const val MAX_AGE = 10 * 60_000L

    private fun dir(c: Context) = File(c.noBackupFilesDir, "autofill").also { it.mkdirs() }

    fun write(c: Context, data: Data): String {
        sweep(c)
        val parts = listOf(data.host, data.username, data.password).map { it.toByteArray() }
        val plain = ByteBuffer.allocate(parts.sumOf { 4 + it.size })
            .also { b -> parts.forEach { b.putInt(it.size).put(it) } }.array()
        val id = UUID.randomUUID().toString()
        try {
            File(dir(c), "$id.pending").writeBytes(DeviceSeal.seal(plain, aad))
        } finally {
            plain.fill(0)
        }
        return id
    }

    fun read(c: Context, id: String?): Data? {
        if (id == null || !idPattern.matches(id)) return null
        val file = File(dir(c), "$id.pending")
        if (!file.exists()) return null
        return runCatching {
            val b = ByteBuffer.wrap(DeviceSeal.open(file.readBytes(), aad))
            fun field() = ByteArray(b.int).also { b.get(it) }.decodeToString()
            Data(field(), field(), field())
        }.getOrNull()
    }

    fun delete(c: Context, id: String?) {
        if (id != null && idPattern.matches(id)) File(dir(c), "$id.pending").delete()
    }

    private fun sweep(c: Context) {
        val cutoff = System.currentTimeMillis() - MAX_AGE
        dir(c).listFiles()?.filter { it.lastModified() < cutoff }?.forEach { it.delete() }
    }
}
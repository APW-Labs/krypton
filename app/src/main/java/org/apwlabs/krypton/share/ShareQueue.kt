package org.apwlabs.krypton.share

import android.content.Context
import org.apwlabs.krypton.data.DeviceSeal
import java.io.File
import java.nio.ByteBuffer
import java.util.UUID

object ShareQueue {
    class Item(val url: String, val title: String, val notes: String)

    private val aad = "krypton/share-queue/v1".toByteArray()
    private const val MAX = 50

    private fun dir(c: Context) = File(c.noBackupFilesDir, "share").also { it.mkdirs() }

    fun add(c: Context, item: Item): Boolean {
        return try {
            val folder = dir(c)
            if ((folder.list()?.size ?: 0) >= MAX) return false
            val parts = listOf(item.url, item.title, item.notes).map { it.toByteArray() }
            val plain = ByteBuffer.allocate(parts.sumOf { 4 + it.size })
                .also { b -> parts.forEach { b.putInt(it.size).put(it) } }.array()
            try {
                File(
                    folder,
                    "${System.currentTimeMillis()}-${UUID.randomUUID()}.queued"
                ).writeBytes(DeviceSeal.seal(plain, aad))
            } finally {
                plain.fill(0)
            }
            true
        } catch (e: Exception) {
            false
        }
    }

    fun process(c: Context, save: (Item) -> Boolean): Int {
        var saved = 0
        dir(c).listFiles { f -> f.extension == "queued" }?.sortedBy { it.name }?.forEach { file ->
            val item = runCatching {
                val b = ByteBuffer.wrap(DeviceSeal.open(file.readBytes(), aad))
                fun field() = ByteArray(b.int).also { b.get(it) }.decodeToString()
                Item(field(), field(), field())
            }.getOrNull()
            if (item == null) {
                file.delete()
                return@forEach
            }
            if (save(item)) {
                file.delete()
                saved++
            }
        }
        return saved
    }
}
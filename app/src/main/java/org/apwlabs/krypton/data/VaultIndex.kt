package org.apwlabs.krypton.data

import android.content.ContentValues
import android.content.Context
import net.zetetic.database.sqlcipher.SQLiteDatabase
import java.io.File
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

enum class Kind(
    val label: String
) {
    Link("Links"), Password("Passwords"), Card("Cards"), Document("Documents")
}

data class Item(
    val id: Long, val kind: Kind, val title: String, val tags: String
)

class VaultIndex(
    context: Context, vmk: ByteArray
) : AutoCloseable {
    private val key = rawKey(vmk)
    private val db: SQLiteDatabase

    init {
        System.loadLibrary("sqlcipher")
        db = SQLiteDatabase.openOrCreateDatabase(
            File(context.noBackupFilesDir, "index.db"), key, null, null, null
        )

        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS items(id INTEGER PRIMARY KEY, kind INTEGER NOT NULL, text TEXT NOT NULL, tags TEXT NOT NULL DEFAULT '', updated INTEGER NOT NULL)
        """.trimIndent()
        )
    }

    fun counts(): Map<Kind, Int> =
        db.rawQuery("""SELECT kind, COUNT(*) FROM items GROUP BY kind""", arrayOf<String>())
            .use { c ->
                buildMap {
                    while (c.moveToNext()) {
                        put(Kind.entries[c.getInt(0)], c.getInt(1))
                    }
                }
            }

    fun search(query: String, kind: Kind?): List<Item> = db.rawQuery(
        """
        SELECT id, kind, title, tags FROM items WHERE (?1 = '' OR instr(lower(title || ' ' || tags), lower(?1)) > 0) AND (?2 = '' OR kind = CAST(?2 AS INTEGER)) ORDER BY updated DESC LIMIT 100
    """.trimIndent(), arrayOf(query, kind?.ordinal?.toString() ?: "")
    ).use { c ->
        buildList {
            while (c.moveToNext()) add(
                Item(
                    c.getLong(0), Kind.entries[c.getInt(1)], c.getString(2), c.getString(3)
                )
            )
        }
    }

    fun add(kind: Kind, title: String, tags: String): Unit {
        db.insert("items", null, ContentValues().apply {
            put("kind", kind.ordinal)
            put("title", title)
            put("tags", tags)
            put("updated", System.currentTimeMillis())
        })
    }

    override fun close() {
        db.close()
        key.fill(0)
    }

    private fun rawKey(vmk: ByteArray): ByteArray {
        val mac = Mac.getInstance("HmacSHA256").apply {
            init(SecretKeySpec(vmk, "HmacSHA256"))
        }
        val k = mac.doFinal("krypton/index/v1".toByteArray())
        val hex = "0123456789abcdef"
        val out = ByteArray(67)

        out[0] = 'x'.code.toByte(); out[1] = '\''.code.toByte(); out[66] = '\''.code.toByte()
        k.forEachIndexed { i, b ->
            out[2 + i * 2] = hex[(b.toInt() shr 4) and 15].code.toByte()
            out[3 + i * 2] = hex[b.toInt() and 15].code.toByte()
        }
        k.fill(0)

        return out
    }
}
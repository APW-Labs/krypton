package org.apwlabs.krypton.data

import android.content.ContentValues
import android.content.Context
import net.zetetic.database.sqlcipher.SQLiteDatabase
import org.apwlabs.krypton.autofill.HostMatch
import org.apwlabs.krypton.crypto.SecureKey
import java.io.File

enum class Kind(val label: String) {
    Link("Links"), Password("Passwords"), Card("Cards"), Document("Documents"), Identity("IDs")
}

data class Item(
    val id: Long,
    val kind: Kind,
    val title: String,
    val tags: String,
    val created: Long = 0L,
    val updated: Long = 0L,
    val fav: Boolean = false
)

class VaultIndex(context: Context, master: SecureKey) : AutoCloseable {
    private val key = rawKey(master)
    internal val db: SQLiteDatabase
    val audit: AuditLog

    init {
        System.loadLibrary("sqlcipher")
        db = SQLiteDatabase.openOrCreateDatabase(
            File(context.noBackupFilesDir, "index.db"), key, null, null, null
        )
        audit = AuditLog(db, master.derive("krypton/audit/v1"), context)
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS items(id INTEGER PRIMARY KEY, kind INTEGER NOT NULL, " + "title TEXT NOT NULL, tags TEXT NOT NULL DEFAULT '', updated INTEGER NOT NULL)"
        )
        db.execSQL("CREATE TABLE IF NOT EXISTS secrets(item_id INTEGER PRIMARY KEY, blob BLOB NOT NULL)")
        try {
            db.execSQL("ALTER TABLE items ADD COLUMN created INTEGER NOT NULL DEFAULT 0")
        } catch (e: Exception) {
        }
        try {
            db.execSQL("ALTER TABLE items ADD COLUMN fav INTEGER NOT NULL DEFAULT 0")
        } catch (e: Exception) {
        }
        try {
            db.execSQL("ALTER TABLE items ADD COLUMN host TEXT")
        } catch (e: Exception) {
        }
    }

    fun counts(): Map<Kind, Int> =
        db.rawQuery("SELECT kind, COUNT(*) FROM items GROUP BY kind", arrayOf<String>()).use { c ->
            buildMap { while (c.moveToNext()) put(Kind.entries[c.getInt(0)], c.getInt(1)) }
        }

    fun search(query: String, kind: Kind?, onlyFavourites: Boolean = false): List<Item> {
        return db.rawQuery(
            "SELECT id, kind, title, tags, created, updated, fav FROM items " + "WHERE (?1 = '' OR instr(lower(title || ' ' || tags), lower(?1)) > 0) " + "AND (?2 = '' OR kind = CAST(?2 AS INTEGER)) AND (?3 = '0' OR fav = 1) ORDER BY updated DESC LIMIT 100",
            arrayOf(query, kind?.ordinal?.toString() ?: "", if (onlyFavourites) "1" else "0")
        ).use { c ->
            buildList {
                while (c.moveToNext()) add(
                    Item(
                        c.getLong(0),
                        Kind.entries[c.getInt(1)],
                        c.getString(2),
                        c.getString(3),
                        c.getLong(4),
                        c.getLong(5),
                        c.getInt(6) == 1
                    )
                )
            }
        }
    }

    fun add(kind: Kind, title: String, tags: String, host: String? = null): Long {
        val now = System.currentTimeMillis()
        return db.insertOrThrow("items", null, ContentValues().apply {
            put("kind", kind.ordinal)
            put("title", title)
            put("tags", tags)
            put("created", now)
            put("updated", now)
            if (host != null) {
                put("host", host)
            }
        })
    }

    fun addWithSecret(
        kind: Kind, title: String, tags: String, host: String? = null, seal: (Long) -> ByteArray
    ): Long {
        var id = 0L
        db.beginTransaction()
        try {
            id = add(kind, title, tags, host)
            db.insertOrThrow("secrets", null, ContentValues().apply {
                put("item_id", id)
                put("blob", seal(id))
            })
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        runCatching { audit.append(AuditEvent.ItemAdded, kind.ordinal, id) }
        return id
    }

    fun idsOf(kind: Kind): List<Long> =
        db.rawQuery("SELECT id FROM items WHERE kind = ?", arrayOf(kind.ordinal.toString()))
            .use { c ->
                buildList { while (c.moveToNext()) add(c.getLong(0)) }
            }


    fun rewriteSecrets(kind: Kind, transform: (id: Long, blob: ByteArray) -> ByteArray): Int {
        var changed = 0
        db.beginTransaction()
        try {
            for (id in idsOf(kind)) {
                val old = secret(id) ?: continue
                db.update(
                    "secrets",
                    ContentValues().apply { put("blob", transform(id, old)) },
                    "item_id = ?",
                    arrayOf(id.toString())
                )
                changed++
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        if (changed > 0) db.execSQL("VACUUM")
        return changed
    }

    fun secret(id: Long): ByteArray? =
        db.rawQuery("SELECT blob FROM secrets WHERE item_id = ?", arrayOf(id.toString())).use { c ->
            if (c.moveToFirst()) c.getBlob(0) else null
        }

    override fun close() {
        audit.close()
        db.close()
        key.fill(0)
    }

    private fun rawKey(master: SecureKey): ByteArray {
        val k = master.derive("krypton/index/v1")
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

    fun delete(id: Long) {
        val kind = db.rawQuery("SELECT kind FROM items WHERE id = ?", arrayOf(id.toString())).use {
            if (it.moveToFirst()) it.getInt(0) else -1
        }
        db.beginTransaction()
        try {
            db.delete("secrets", "item_id = ?", arrayOf(id.toString()))
            db.delete("items", "id = ?", arrayOf(id.toString()))
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        if (kind >= 0) runCatching { audit.append(AuditEvent.ItemDeleted, kind, id) }
    }

    fun secretIds(): Set<Long> =
        db.rawQuery("SELECT item_id FROM secrets", arrayOf<String>()).use { c ->
            buildSet { while (c.moveToNext()) add(c.getLong(0)) }
        }

    fun titleOf(id: Long): String? =
        db.rawQuery("SELECT title FROM items WHERE id = ?", arrayOf(id.toString()))
            .use { if (it.moveToFirst()) it.getString(0) else null }

    fun setFavourite(id: Long, on: Boolean) {
        db.execSQL("UPDATE items SET fav = ? WHERE id = ?", arrayOf<Any>(if (on) 1 else 0, id))
    }

    fun matching(requestHost: String): List<Item> = db.rawQuery(
        "SELECT id, kind, title, tags, created, updated, fav, host FROM items WHERE kind = ? AND host IS NOT NULL ORDER BY updated DESC",
        arrayOf(Kind.Password.ordinal.toString())
    ).use { c ->
        buildList {
            while (c.moveToNext()) if (HostMatch.matches(requestHost, c.getString(7))) {
                add(
                    Item(
                        id = c.getLong(0),
                        kind = Kind.entries[c.getInt(1)],
                        title = c.getString(2),
                        tags = c.getString(3),
                        created = c.getLong(4),
                        updated = c.getLong(5),
                        fav = c.getInt(6) == 1
                    )
                )
            }
        }
    }

    fun setHost(id: Long, host: String) {
        db.execSQL("UPDATE items SET host = ? WHERE id = ?", arrayOf<Any>(host, id))
    }
}
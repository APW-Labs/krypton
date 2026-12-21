package org.apwlabs.krypton.data

import android.content.ContentValues
import android.content.Context
import net.zetetic.database.sqlcipher.SQLiteDatabase
import org.apwlabs.krypton.crypto.AuditChain
import java.security.MessageDigest

class AuditLog(
    private val db: SQLiteDatabase, private val key: ByteArray, private val context: Context
) : AutoCloseable {
    sealed interface Verdict {
        data object Intact : Verdict
        data class Altered(val seq: Long) : Verdict
        data object RolledBack : Verdict
    }

    init {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS audit(seq INTEGER PRIMARY KEY, time INTEGER NOT NULL, event INTEGER NOT NULL, " + "kind INTEGER NOT NULL, item_id INTEGER NOT NULL, mac BLOB NOT NULL)"
        )
        db.execSQL("CREATE TABLE IF NOT EXISTS audit_base(id INTEGER PRIMARY KEY, seq INTEGER NOT NULL, mac BLOB NOT NULL)")
    }

    class Row(
        val seq: Long, val time: Long, val event: AuditEvent?, val kind: Int, val itemId: Long
    )

    @Synchronized
    fun recent(group: AuditGroup?, limit: Int = 300): List<Row> {
        val codes = AuditEvent.entries.filter { group == null || it.group == group }.map { it.code }
        val marks = codes.joinToString(",") { "?" }
        return db.rawQuery(
            "SELECT seq, time, event, kind, item_id FROM audit WHERE event IN ($marks) ORDER BY seq DESC LIMIT ?",
            (codes.map { it.toString() } + limit.toString()).toTypedArray()).use { c ->
            buildList {
                while (c.moveToNext()) add(
                    Row(
                        c.getLong(0),
                        c.getLong(1),
                        AuditEvent.fromCode(c.getInt(2)),
                        c.getInt(3),
                        c.getLong(4)
                    )
                )
            }
        }
    }

    private fun base(): Pair<Long, ByteArray> =
        db.rawQuery("SELECT seq, mac FROM audit_base WHERE id = 1", arrayOf<String>()).use { c ->
            if (c.moveToFirst()) c.getLong(0) to c.getBlob(1) else 0L to AuditChain.genesis()
        }

    private fun tail(): Pair<Long, ByteArray> =
        db.rawQuery("SELECT seq, mac FROM audit ORDER BY seq DESC LIMIT 1", arrayOf<String>())
            .use { c ->
                if (c.moveToFirst()) c.getLong(0) to c.getBlob(1) else base()
            }

    private fun insert(
        event: AuditEvent, kind: Int, itemId: Long, time: Long
    ): Pair<Long, ByteArray> {
        val (seq, prev) = tail()
        val next = seq + 1
        val mac = AuditChain.mac(key, prev, next, time, event.code, kind, itemId)
        db.insertOrThrow("audit", null, ContentValues().apply {
            put("seq", next); put("time", time); put("event", event.code); put(
            "kind", kind
        ); put("item_id", itemId); put("mac", mac)
        })
        return next to mac
    }

    @Synchronized
    fun append(
        event: AuditEvent, kind: Int = -1, itemId: Long = 0, time: Long = System.currentTimeMillis()
    ) {
        val (seq, mac) = insert(event, kind, itemId, time)
        AuditAnchor.save(context, seq, mac)
    }

    @Synchronized
    fun appendAll(events: List<Pair<Long, AuditEvent>>) {
        if (events.isEmpty()) return
        var last: Pair<Long, ByteArray>? = null
        db.beginTransaction()
        try {
            events.forEach { (time, event) -> last = insert(event, -1, 0, time) }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        last?.let { AuditAnchor.save(context, it.first, it.second) }
    }

    @Synchronized
    fun count(): Int = db.rawQuery("SELECT COUNT(*) FROM audit", arrayOf<String>())
        .use { if (it.moveToFirst()) it.getInt(0) else 0 }

    @Synchronized
    fun verify(): Verdict {
        val (baseSeq, baseMac) = base()
        val entries = ArrayList<AuditChain.Entry>()
        db.rawQuery(
            "SELECT seq, time, event, kind, item_id, mac FROM audit ORDER BY seq", arrayOf<String>()
        ).use { c ->
            while (c.moveToNext()) entries += AuditChain.Entry(
                c.getLong(0), c.getLong(1), c.getInt(2), c.getInt(3), c.getLong(4), c.getBlob(5)
            )
        }
        val bad = AuditChain.firstBroken(key, baseMac, baseSeq + 1, entries)
        if (bad >= 0) return Verdict.Altered(entries[bad].seq)

        val (tailSeq, tailMac) = entries.lastOrNull()?.let { it.seq to it.mac }
            ?: (baseSeq to baseMac)
        val (anchorSeq, anchorMac) = AuditAnchor.load(context) ?: return Verdict.Intact
        if (anchorSeq > tailSeq) return Verdict.RolledBack
        if (anchorSeq == tailSeq && !MessageDigest.isEqual(
                anchorMac, tailMac
            )
        ) return Verdict.RolledBack
        return Verdict.Intact
    }

    @Synchronized
    fun prune(cutoff: Long): Int {
        var removed = 0
        db.beginTransaction()
        try {
            val firstKept = db.rawQuery(
                "SELECT MIN(seq) FROM audit WHERE time >= ?", arrayOf(cutoff.toString())
            ).use {
                if (it.moveToFirst() && !it.isNull(0)) it.getLong(0) else null
            }
            val (tailSeq, tailMac) = tail()
            val upTo = (firstKept ?: (tailSeq + 1)) - 1
            if (upTo > base().first) {
                val mac = if (upTo == tailSeq) tailMac else db.rawQuery(
                    "SELECT mac FROM audit WHERE seq = ?", arrayOf(upTo.toString())
                ).use { c -> c.moveToFirst(); c.getBlob(0) }
                removed = db.delete("audit", "seq <= ?", arrayOf(upTo.toString()))
                db.execSQL(
                    "INSERT OR REPLACE INTO audit_base(id, seq, mac) VALUES (1, ?, ?)",
                    arrayOf<Any>(upTo, mac)
                )
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        return removed
    }

    fun clearAll(): Int = prune(Long.MAX_VALUE)

    override fun close() {
        key.fill(0)
    }
}
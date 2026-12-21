package org.apwlabs.krypton

import org.apwlabs.krypton.crypto.AuditChain
import org.apwlabs.krypton.crypto.AuditChain.Entry
import org.junit.Assert.assertEquals
import org.junit.Test

class AuditChainTest {
    private val key = AuditChain.logKey(ByteArray(32) { (it * 3).toByte() })

    private fun chain(
        n: Int, firstSeq: Long = 1, start: ByteArray = AuditChain.genesis()
    ): MutableList<Entry> {
        var prev = start
        return MutableList(n) { i ->
            val seq = firstSeq + i
            val mac = AuditChain.mac(key, prev, seq, 1000L + seq, (seq % 3).toInt(), 1, 7L)
            prev = mac
            Entry(seq, 1000L + seq, (seq % 3).toInt(), 1, 7L, mac)
        }
    }

    private fun broken(
        entries: List<Entry>, start: ByteArray = AuditChain.genesis(), seq: Long = 1
    ) = AuditChain.firstBroken(key, start, seq, entries)

    @Test
    fun intactChain() = assertEquals(-1, broken(chain(5)))

    @Test
    fun editedEntryIsFound() {
        val c = chain(5)
        val e = c[2]
        c[2] = Entry(e.seq, e.time + 60, e.event, e.kind, e.itemId, e.mac)
        assertEquals(2, broken(c))
    }

    @Test
    fun differentItemIsFound() {
        val c = chain(5)
        val e = c[3]
        c[3] = Entry(e.seq, e.time, e.event, e.kind, 99L, e.mac)
        assertEquals(3, broken(c))
    }

    @Test
    fun removedMiddleEntryIsFound() {
        val c = chain(5)
        c.removeAt(2)
        assertEquals(2, broken(c))
    }

    @Test
    fun reorderedEntriesAreFound() {
        val c = chain(5)
        val t = c[1]; c[1] = c[2]; c[2] = t
        assertEquals(1, broken(c))
    }

    @Test
    fun wrongKeyFindsEverything() {
        val other = AuditChain.logKey(ByteArray(32) { 1 })
        assertEquals(0, AuditChain.firstBroken(other, AuditChain.genesis(), 1, chain(5)))
    }

    @Test
    fun cuttingOffTheEndIsNotFoundHere() {
        assertEquals(-1, broken(chain(5).dropLast(2)))
    }

    @Test
    fun continuesAfterOldEntriesWereRemoved() {
        val all = chain(6)
        assertEquals(-1, broken(all.drop(3), start = all[2].mac, seq = 4))
    }
}
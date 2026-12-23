package org.apwlabs.krypton

import java.io.File
import java.io.IOException
import java.io.RandomAccessFile

object MemoryProbe {
    private const val MASK = 0x5A

    fun scramble(raw: ByteArray) = ByteArray(raw.size) { (raw[it].toInt() xor MASK).toByte() }

    fun count(scrambled: ByteArray): Int {
        val p = scrambled.size
        val buffer = ByteArray(1 shl 20)
        var total = 0
        RandomAccessFile("/proc/self/mem", "r").use { mem ->
            File("/proc/self/maps").readLines().forEach region@{ line ->
                val f = line.trim().split(Regex("\\s+"), 6)
                if (f.size < 2 || f[1].length < 2 || f[1][0] != 'r' || f[1][1] != 'w') return@region
                val path = f.getOrElse(5) { "" }
                val native =
                    path.isEmpty() || path == "[heap]" || (path.startsWith("[anon:") && !path.contains(
                        "dalvik"
                    ))
                if (!native) return@region

                val (from, to) = f[0].split('-')
                var pos = from.toLong(16)
                val end = to.toLong(16)
                while (pos < end) {
                    val want = minOf(buffer.size.toLong(), end - pos).toInt()
                    val got = try {
                        mem.seek(pos); mem.read(buffer, 0, want)
                    } catch (e: IOException) {
                        -1
                    }
                    if (got < p) break
                    val last = pos + got >= end
                    val limit = if (last) got - p + 1 else got - (p - 1)
                    for (i in 0 until limit) {
                        var j = 0
                        while (j < p && (buffer[i + j].toInt() xor MASK).toByte() == scrambled[j]) j++
                        if (j == p) total++
                    }
                    buffer.fill(0, 0, got)
                    if (last) break
                    pos += got - (p - 1)
                }
            }
        }
        return total
    }
}
package org.apwlabs.krypton.scan

import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

data class Pt(val x: Double, val y: Double) {
    fun dist(o: Pt) = hypot(x - o.x, y - o.y)
}

class Quad(val tl: Pt, val tr: Pt, val br: Pt, val bl: Pt) {
    val points get() = listOf(tl, tr, br, bl)

    fun area(): Double {
        var sum = 0.0
        val p = points
        for (i in 0 until 4) {
            val a = p[i];
            val b = p[(i + 1) % 4]; sum += a.x * b.y - b.x * a.y
        }
        return abs(sum) / 2
    }

    fun isConvex(): Boolean {
        val p = points
        var sign = 0
        for (i in 0 until 4) {
            val a = p[i];
            val b = p[(i + 1) % 4];
            val c = p[(i + 2) % 4]
            val cross = (b.x - a.x) * (c.y - b.y) - (b.y - a.y) * (c.x - b.x)
            val s = if (cross > 0) 1 else if (cross < 0) -1 else return false
            if (sign == 0) sign = s else if (s != sign) return false
        }
        return true
    }

    private fun angles(): List<Double> {
        val p = points
        return (0 until 4).map { i ->
            val a = p[(i + 3) % 4];
            val b = p[i];
            val c = p[(i + 1) % 4]
            val dot = (a.x - b.x) * (c.x - b.x) + (a.y - b.y) * (c.y - b.y)
            Math.toDegrees(acos((dot / (a.dist(b) * c.dist(b))).coerceIn(-1.0, 1.0)))
        }
    }

    fun plausible(frameW: Int, frameH: Int): Boolean {
        if (!isConvex()) return false
        val share = area() / (frameW.toDouble() * frameH)
        if (share !in 0.15..0.99) return false
        val shortest = min(frameW, frameH) * 0.15
        return !listOf(
            tl.dist(tr), tr.dist(br), br.dist(bl), bl.dist(tl)
        ).any { it < shortest } && angles().all { it in 50.0..130.0 }
    }

    fun outputSize(): Pair<Int, Int> =
        max(tl.dist(tr), bl.dist(br)).roundToInt() to max(tl.dist(bl), tr.dist(br)).roundToInt()

    fun maxMove(o: Quad): Double = points.zip(o.points).maxOf { (a, b) -> a.dist(b) }

    fun blend(o: Quad, weight: Double): Quad {
        fun mix(a: Pt, b: Pt) =
            Pt(a.x * (1 - weight) + b.x * weight, a.y * (1 - weight) + b.y * weight)
        return Quad(mix(tl, o.tl), mix(tr, o.tr), mix(br, o.br), mix(bl, o.bl))
    }

    fun scaled(sx: Double, sy: Double) = Quad(
        Pt(tl.x * sx, tl.y * sy),
        Pt(tr.x * sx, tr.y * sy),
        Pt(br.x * sx, br.y * sy),
        Pt(bl.x * sx, bl.y * sy)
    )

    fun moved(index: Int, p: Pt) = when (index) {
        0 -> Quad(p, tr, br, bl); 1 -> Quad(tl, p, br, bl); 2 -> Quad(tl, tr, p, bl); else -> Quad(tl, tr, br, p)
    }

    companion object {
        fun ordered(points: List<Pt>): Quad? {
            if (points.size != 4) return null
            val tl = points.minBy { it.x + it.y }
            val br = points.maxBy { it.x + it.y }
            val tr = points.minBy { it.y - it.x }
            val bl = points.maxBy { it.y - it.x }
            return if (setOf(tl, tr, br, bl).size == 4) Quad(tl, tr, br, bl) else null
        }
    }
}

class QuadTracker(private val needed: Int = 8, private val tolerance: Double = 0.015) {
    var smoothed: Quad? = null
        private set
    private var streak = 0

    val ready get() = streak >= needed

    fun update(found: Quad?, diagonal: Double): Float {
        if (found == null) {
            reset(); return 0f
        }
        val previous = smoothed
        val move = previous?.maxMove(found) ?: 0.0
        when {
            previous == null || move > tolerance * 3 * diagonal -> {
                smoothed = found; streak = 1
            }

            else -> {
                smoothed = previous.blend(found, 0.5)
                streak = if (move <= tolerance * diagonal) streak + 1 else 1
            }
        }
        return (streak.toFloat() / needed).coerceAtMost(1f)
    }

    fun reset() {
        smoothed = null
        streak = 0
    }
}
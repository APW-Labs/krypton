package org.apwlabs.krypton.scan

object Frame {
    fun rotate(p: Pt, w: Int, h: Int, degrees: Int): Pt = when (degrees) {
        90 -> Pt(h - p.y, p.x)
        180 -> Pt(w - p.x, h - p.y)
        270 -> Pt(p.y, w - p.x)
        else -> p
    }

    fun rotate(q: Quad, w: Int, h: Int, degrees: Int): Quad? =
        Quad.ordered(q.points.map { rotate(it, w, h, degrees) })
}
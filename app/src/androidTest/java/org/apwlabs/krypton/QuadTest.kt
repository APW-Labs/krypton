package org.apwlabs.krypton

import org.apwlabs.krypton.scan.Pt
import org.apwlabs.krypton.scan.Quad
import org.apwlabs.krypton.scan.QuadTracker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.hypot

class QuadTest {
    private fun rect(l: Double, t: Double, r: Double, b: Double) =
        Quad(Pt(l, t), Pt(r, t), Pt(r, b), Pt(l, b))

    @Test
    fun ordersShuffledCorners() {
        val q =
            Quad.ordered(listOf(Pt(90.0, 80.0), Pt(10.0, 10.0), Pt(10.0, 80.0), Pt(90.0, 10.0)))!!
        assertEquals(Pt(10.0, 10.0), q.tl); assertEquals(Pt(90.0, 10.0), q.tr)
        assertEquals(Pt(90.0, 80.0), q.br); assertEquals(Pt(10.0, 80.0), q.bl)
        assertNull(Quad.ordered(listOf(Pt(0.0, 0.0), Pt(0.0, 0.0), Pt(5.0, 5.0), Pt(9.0, 1.0))))
        assertNull(Quad.ordered(listOf(Pt(0.0, 0.0))))
    }

    @Test
    fun areaAndOutputSize() {
        val q = rect(10.0, 10.0, 110.0, 70.0)
        assertEquals(6000.0, q.area(), 0.001)
        assertEquals(100 to 60, q.outputSize())
        val tilted = Quad(Pt(0.0, 0.0), Pt(100.0, 10.0), Pt(100.0, 70.0), Pt(0.0, 80.0))
        assertEquals(100 to 80, tilted.outputSize())
    }

    @Test
    fun rejectsBowTie() {
        val bow = Quad(Pt(0.0, 0.0), Pt(100.0, 100.0), Pt(100.0, 0.0), Pt(0.0, 100.0))
        assertFalse(bow.isConvex())
        assertTrue(rect(0.0, 0.0, 10.0, 10.0).isConvex())
    }

    @Test
    fun plausibleShapes() {
        assertTrue(rect(100.0, 100.0, 900.0, 600.0).plausible(1000, 800))
        assertFalse(rect(100.0, 100.0, 200.0, 150.0).plausible(1000, 800))
        assertFalse(rect(0.0, 0.0, 1000.0, 40.0).plausible(1000, 800))
        assertFalse(
            Quad(Pt(100.0, 100.0), Pt(900.0, 100.0), Pt(900.0, 600.0), Pt(850.0, 110.0)).plausible(
                1000, 800
            )
        )
    }

    @Test
    fun trackerWaitsForSteadyCorners() {
        val tracker = QuadTracker(needed = 8)
        val diagonal = Math.hypot(1000.0, 800.0)
        val q = rect(100.0, 100.0, 900.0, 600.0)
        repeat(7) { assertFalse(tracker.ready); tracker.update(q, diagonal) }
        assertEquals(1f, tracker.update(q, diagonal), 0.001f)
        assertTrue(tracker.ready)
    }

    @Test
    fun trackerResetsWhenCornersJumpOrVanish() {
        val tracker = QuadTracker(needed = 4)
        val diagonal = hypot(1000.0, 800.0)
        repeat(4) { tracker.update(rect(100.0, 100.0, 900.0, 600.0), diagonal) }
        assertTrue(tracker.ready)
        tracker.update(rect(300.0, 300.0, 700.0, 500.0), diagonal)
        assertFalse(tracker.ready)
        repeat(3) { tracker.update(rect(300.0, 300.0, 700.0, 500.0), diagonal) }
        assertTrue(tracker.ready)
        assertEquals(0f, tracker.update(null, diagonal), 0f)
        assertFalse(tracker.ready)
        assertNull(tracker.smoothed)
    }
}
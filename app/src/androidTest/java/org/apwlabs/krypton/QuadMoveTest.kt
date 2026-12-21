package org.apwlabs.krypton

import org.apwlabs.krypton.scan.Pt
import org.apwlabs.krypton.scan.Quad
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class QuadMoveTest {
    @Test
    fun movesOnlyTheChosenCorner() {
        val q = Quad(Pt(0.0, 0.0), Pt(1.0, 0.0), Pt(1.0, 1.0), Pt(0.0, 1.0))
        val m = q.moved(2, Pt(0.9, 0.8))
        assertEquals(Pt(0.9, 0.8), m.br)
        assertEquals(q.tl, m.tl); assertEquals(q.tr, m.tr); assertEquals(q.bl, m.bl)
        assertTrue(m.isConvex())
        assertFalse(q.moved(0, Pt(1.0, 1.0)).isConvex())
    }
}
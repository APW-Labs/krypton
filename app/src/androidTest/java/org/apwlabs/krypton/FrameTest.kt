package org.apwlabs.krypton

import org.apwlabs.krypton.scan.Frame
import org.apwlabs.krypton.scan.Pt
import org.apwlabs.krypton.scan.Quad
import org.junit.Assert.assertEquals
import org.junit.Test

class FrameTest {
    private val rect = Quad(Pt(100.0, 50.0), Pt(300.0, 50.0), Pt(300.0, 250.0), Pt(100.0, 250.0))

    @Test
    fun noTurn() {
        assertEquals(Pt(100.0, 50.0), Frame.rotate(rect, 400, 300, 0)!!.tl)
    }

    @Test
    fun quarterTurn() {
        val q = Frame.rotate(rect, 400, 300, 90)!!
        assertEquals(Pt(50.0, 100.0), q.tl); assertEquals(Pt(250.0, 100.0), q.tr)
        assertEquals(Pt(250.0, 300.0), q.br); assertEquals(Pt(50.0, 300.0), q.bl)
    }

    @Test
    fun halfAndThreeQuarterTurns() {
        val small = Quad(Pt(50.0, 50.0), Pt(150.0, 50.0), Pt(150.0, 100.0), Pt(50.0, 100.0))
        val half = Frame.rotate(small, 400, 300, 180)!!
        assertEquals(Pt(250.0, 200.0), half.tl); assertEquals(Pt(350.0, 250.0), half.br)
        val three = Frame.rotate(small, 400, 300, 270)!!
        assertEquals(Pt(50.0, 250.0), three.tl); assertEquals(Pt(100.0, 350.0), three.br)
    }
}
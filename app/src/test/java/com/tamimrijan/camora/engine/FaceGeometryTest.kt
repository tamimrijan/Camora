package com.tamimrijan.camora.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FaceGeometryTest {
    // How Android's Bitmap rotation moves a point of a w x h image turned clockwise by rot.
    private fun forward(x: Float, y: Float, rot: Int, w: Int, h: Int): Pt = when (rot) {
        90 -> Pt(h - y, x)
        180 -> Pt(w - x, h - y)
        270 -> Pt(y, w - x)
        else -> Pt(x, y)
    }

    @Test fun turnedFacesMapBackToTheOriginalPhoto() {
        val w = 400; val h = 300
        // a face in the original photo, with its left eye
        val eye = Pt(150f, 110f)
        val l = 120f; val t = 80f; val r = 200f; val b = 180f
        for (rot in intArrayOf(0, 90, 180, 270)) {
            // where the detector would see it in the turned copy
            val c1 = forward(l, t, rot, w, h)
            val c2 = forward(r, b, rot, w, h)
            val seen = FaceInfo(
                minOf(c1.x, c2.x), minOf(c1.y, c2.y), maxOf(c1.x, c2.x), maxOf(c1.y, c2.y),
                leftEye = forward(eye.x, eye.y, rot, w, h),
            )
            val back = FaceGeometry.unrotate(seen, rot, w, h)
            assertEquals("left $rot", l, back.left, 0.01f)
            assertEquals("top $rot", t, back.top, 0.01f)
            assertEquals("right $rot", r, back.right, 0.01f)
            assertEquals("bottom $rot", b, back.bottom, 0.01f)
            assertEquals("eye x $rot", eye.x, back.leftEye!!.x, 0.01f)
            assertEquals("eye y $rot", eye.y, back.leftEye!!.y, 0.01f)
        }
    }

    @Test fun scaledMultipliesEverything() {
        val f = FaceGeometry.scaled(FaceInfo(10f, 20f, 30f, 40f, leftEye = Pt(15f, 25f)), 4f)
        assertEquals(40f, f.left, 0f); assertEquals(160f, f.bottom, 0f); assertEquals(100f, f.leftEye!!.y, 0f)
    }

    @Test fun boostBrightensDarkPicturesAndKeepsOrder() {
        // a dark, backlit like picture: mostly very dark with a few brighter pixels
        val px = IntArray(1000) { i -> val v = if (i < 950) 20 + i % 30 else 90; (0xFF shl 24) or (v shl 16) or (v shl 8) or v }
        val before = px.map { it and 0xFF }
        FaceGeometry.boostForDetection(px)
        val after = px.map { it and 0xFF }
        assertTrue("brighter: ${before.average()} -> ${after.average()}", after.average() > before.average() * 2)
        // darker stays darker: the order of tones is kept
        for (i in 1 until 30) assertTrue(after[i] >= after[i - 1])
        assertTrue(after.all { it in 0..255 })
    }
}

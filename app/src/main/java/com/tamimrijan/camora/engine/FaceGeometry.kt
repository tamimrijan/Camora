package com.tamimrijan.camora.engine

import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/**
 * Helpers that make photo face detection work in hard conditions. Pure Kotlin so they are
 * unit tested on the desktop.
 */
object FaceGeometry {
    /**
     * A face found in a copy of the image turned clockwise by [rot] degrees (0, 90, 180, 270),
     * mapped back into the original [w] x [h] image.
     */
    fun unrotate(f: FaceInfo, rot: Int, w: Int, h: Int): FaceInfo {
        val r = (rot % 360 + 360) % 360
        if (r == 0) return f
        fun p(x: Float, y: Float): Pt = when (r) {
            90 -> Pt(y, h - x)
            180 -> Pt(w - x, h - y)
            else -> Pt(w - y, x) // 270
        }
        val a = p(f.left, f.top)
        val b = p(f.right, f.bottom)
        return FaceInfo(
            min(a.x, b.x), min(a.y, b.y), max(a.x, b.x), max(a.y, b.y),
            f.leftEye?.let { p(it.x, it.y) }, f.rightEye?.let { p(it.x, it.y) },
            f.mouthLeft?.let { p(it.x, it.y) }, f.mouthRight?.let { p(it.x, it.y) },
            f.mouthBottom?.let { p(it.x, it.y) }, f.noseBase?.let { p(it.x, it.y) },
        )
    }

    /** All coordinates multiplied by [s] (analysis image to full photo). */
    fun scaled(f: FaceInfo, s: Float): FaceInfo {
        if (s == 1f) return f
        fun q(p: Pt?) = p?.let { Pt(it.x * s, it.y * s) }
        return FaceInfo(
            f.left * s, f.top * s, f.right * s, f.bottom * s,
            q(f.leftEye), q(f.rightEye), q(f.mouthLeft), q(f.mouthRight), q(f.mouthBottom), q(f.noseBase),
        )
    }

    /**
     * Brightens a dark or backlit picture so the face detector can see faces: stretches the
     * bright end to near white and lifts shadows with a gamma curve. Only used on a throwaway
     * copy for detection, never on the photo itself. [px] is ARGB, changed in place.
     */
    fun boostForDetection(px: IntArray) {
        if (px.isEmpty()) return
        val hist = IntArray(256)
        for (p in px) hist[((p shr 16 and 0xFF) * 77 + (p shr 8 and 0xFF) * 150 + (p and 0xFF) * 29) shr 8]++
        var acc = 0
        var p95 = 255
        val target = (px.size * 0.95).toInt()
        for (i in 0 until 256) { acc += hist[i]; if (acc >= target) { p95 = i; break } }
        val gain = (235f / max(p95, 1)).coerceIn(1f, 4f)
        val lut = IntArray(256) { v -> (255f * (v * gain / 255f).coerceAtMost(1f).pow(0.65f)).toInt().coerceIn(0, 255) }
        for (i in px.indices) {
            val p = px[i]
            px[i] = (p and 0xFF000000.toInt()) or (lut[p shr 16 and 0xFF] shl 16) or (lut[p shr 8 and 0xFF] shl 8) or lut[p and 0xFF]
        }
    }
}

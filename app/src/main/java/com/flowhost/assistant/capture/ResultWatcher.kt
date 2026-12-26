package com.flowhost.assistant.capture

import android.media.Image

/** Recognises the PUBG team result list and says when a new, settled scroll position is visible. */
class ResultWatcher {
    private var previous: BooleanArray? = null
    private val saved = mutableListOf<BooleanArray>()
    private var missing = 0
    var count = 0
        private set

    /** Returns a signature to pass to markSaved() if this frame should be stored. */
    fun check(image: Image): BooleanArray? {
        val plane = image.planes[0]
        val buffer = plane.buffer
        val w = image.width
        val h = image.height
        fun rgb(fx: Float, fy: Float): Triple<Int, Int, Int> {
            val i = (fy * h).toInt() * plane.rowStride + (fx * w).toInt() * plane.pixelStride
            return Triple(buffer.get(i).toInt() and 255, buffer.get(i + 1).toInt() and 255, buffer.get(i + 2).toInt() and 255)
        }
        fun yellow(fx: Float, fy: Float) = rgb(fx, fy).let { (r, g, b) -> r > 130 && g > 100 && b < 90 && r - b > 80 }
        fun dark(fx: Float, fy: Float) = rgb(fx, fy).let { (r, g, b) -> r < 40 && g < 40 && b < 40 }

        // Gold stripe left of the right-hand list, on a black background, under the yellow logo.
        val stripe = (0..8).any { c ->
            val x = 0.515f + c * 0.0025f
            (0 until 20).count { yellow(x, 0.22f + it * 0.032f) } >= 14
        }
        val logo = (0 until 400).count { yellow(0.46f + (it % 20) * 0.004f, 0.03f + (it / 20) * 0.006f) }
        if (!stripe || logo < 40 || !dark(0.05f, 0.5f) || !dark(0.3f, 0.08f) || !dark(0.7f, 0.08f)) {
            previous = null
            if (++missing >= 8) { saved.clear(); count = 0 }
            return null
        }
        missing = 0

        // Bright text pixels of the scrolling list.
        val now = BooleanArray(100 * 200) {
            val (r, g, b) = rgb(0.55f + (it % 100) * 0.0031f, 0.19f + (it / 100) * 0.0034f)
            r + g + b > 450
        }
        val before = previous
        previous = now
        if (before == null || differs(before, now, 0.08f)) return null   // still scrolling
        if (count >= 20 || saved.any { !differs(it, now, 0.3f) }) return null
        return now
    }

    fun markSaved(signature: BooleanArray) {
        saved.add(signature)
        count++
    }

    private fun differs(a: BooleanArray, b: BooleanArray, limit: Float): Boolean {
        var changed = 0
        var lit = 0
        for (i in a.indices) {
            if (a[i] != b[i]) changed++
            if (a[i] || b[i]) lit++
        }
        return changed > lit * limit
    }
}

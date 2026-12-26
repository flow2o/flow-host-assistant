package com.flowhost.assistant.capture

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.view.accessibility.AccessibilityEvent

/** Scrolls the result list. Called only after ResultWatcher has recognised that screen. */
class ScrollService : AccessibilityService() {
    override fun onServiceConnected() { instance = this }
    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit
    override fun onInterrupt() = Unit
    override fun onDestroy() {
        instance = null
        super.onDestroy()
    }

    /** Slow, short drag: a fast/long one gives the list fling momentum and it overshoots rows. */
    fun scroll(x: Float, fromY: Float, toY: Float) {
        val mid = fromY - (fromY - toY) * 0.35f
        val path = Path().apply { moveTo(x, fromY); lineTo(x, mid); lineTo(x, toY) }
        dispatchGesture(GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0, 900, false)).build(), null, null)
    }

    companion object {
        @Volatile var instance: ScrollService? = null
            private set
    }
}

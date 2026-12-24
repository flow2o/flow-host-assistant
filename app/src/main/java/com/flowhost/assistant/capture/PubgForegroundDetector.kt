package com.flowhost.assistant.capture

import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context

/** Checks whether the most recently resumed app is PUBG GL or KR (needs Usage Access). */
class PubgForegroundDetector(context: Context) {
    private val usage = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager

    fun isPubgForeground(): Boolean {
        val end = System.currentTimeMillis()
        // Long window: a match produces no new events for many minutes.
        val events = usage.queryEvents(end - 12 * 60 * 60 * 1000L, end)
        val event = UsageEvents.Event()
        var last: String? = null
        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            if (event.eventType == UsageEvents.Event.ACTIVITY_RESUMED) last = event.packageName
        }
        return last == "com.tencent.ig" || last == "com.pubg.krmobile"
    }
}

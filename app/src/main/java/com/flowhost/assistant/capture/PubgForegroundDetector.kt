package com.flowhost.assistant.capture

import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context

/**
 * PUBG counts as in front while one of its activities is resumed and not yet paused.
 * Events from other apps (game panels, popups) do not cancel that. Needs Usage Access.
 */
class PubgForegroundDetector(context: Context) {
    private val usage = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager

    /** Last resumed app, shown in the error message to diagnose failures. */
    var lastApp: String = "noma'lum"
        private set

    fun isPubgForeground(): Boolean {
        val end = System.currentTimeMillis()
        val events = usage.queryEvents(end - 12 * 60 * 60 * 1000L, end)
        val event = UsageEvents.Event()
        val resumed = mutableSetOf<String>()
        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            val pubg = event.packageName == "com.tencent.ig" || event.packageName == "com.pubg.krmobile"
            val key = "${event.packageName}/${event.className}"
            when (event.eventType) {
                UsageEvents.Event.ACTIVITY_RESUMED -> {
                    lastApp = event.packageName
                    if (pubg) resumed.add(key)
                }
                UsageEvents.Event.ACTIVITY_PAUSED,
                UsageEvents.Event.ACTIVITY_STOPPED -> resumed.remove(key)
            }
        }
        return resumed.isNotEmpty()
    }
}

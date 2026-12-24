package com.flowhost.assistant.capture

import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context

/** Detects whether a supported PUBG app is the most recently foregrounded app.
 * Requires the user to enable Usage Access in Android settings.
 */
class PubgForegroundDetector(context: Context) {
    private val appContext = context.applicationContext
    private val usageStats = appContext.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager

    fun isPubgForeground(): Boolean {
        val end = System.currentTimeMillis()
        val events = usageStats.queryEvents(end - WINDOW_MS, end)
        val event = UsageEvents.Event()
        var foregroundPackage: String? = null
        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            when (event.eventType) {
                UsageEvents.Event.MOVE_TO_FOREGROUND,
                UsageEvents.Event.ACTIVITY_RESUMED -> foregroundPackage = event.packageName
                UsageEvents.Event.MOVE_TO_BACKGROUND,
                UsageEvents.Event.ACTIVITY_PAUSED -> if (foregroundPackage == event.packageName) foregroundPackage = null
            }
        }
        return foregroundPackage in SUPPORTED_PACKAGES
    }

    companion object {
        const val GLOBAL_PACKAGE = "com.tencent.ig"
        const val KOREA_PACKAGE = "com.pubg.krmobile"
        val SUPPORTED_PACKAGES = setOf(GLOBAL_PACKAGE, KOREA_PACKAGE)
        private const val WINDOW_MS = 60_000L
    }
}

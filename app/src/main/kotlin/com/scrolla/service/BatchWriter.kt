package com.scrolla.service

import androidx.room.withTransaction
import com.scrolla.room.DailyTotal
import com.scrolla.room.ScrollEvent
import com.scrolla.room.ScrollaDatabase
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex

internal val accountWrites = Mutex()

internal fun acceptedCentimetres(px: Int, dpi: Float): Float {
    if (!dpi.isFinite() || dpi <= 0f || px == Int.MIN_VALUE) return 0f
    return com.scrolla.model.DistanceFormatter.pxToCm(px, dpi).takeIf { it.isFinite() } ?: 0f
}

internal suspend inline fun retryWrite(write: () -> Unit) {
    repeat(3) { attempt ->
        try {
            write()
            return
        } catch (e: android.database.sqlite.SQLiteException) {
            if (attempt == 2) throw e
            delay(100L shl attempt)
        }
    }
}

internal suspend fun ScrollaDatabase.persistBatch(rows: Map<String, Float>, eventTs: Long) {
    withTransaction {
        val now = System.currentTimeMillis()
        val additions = mutableMapOf<String, Float>()
        for ((key, cm) in rows) {
            val (day, pkg, hour) = key.split(":")
            require(cm.isFinite() && cm > 0 && hour.toInt() in 0..23)
            scrollEventDao().insert(ScrollEvent(day = day, appPackage = pkg, scrollCm = cm,
                hourBucket = hour.toInt(), timestamp = eventTs))
            additions[day] = (additions[day] ?: 0f) + cm
        }
        for ((day, added) in additions) {
            val cm = checkNotNull(scrollEventDao().getTotalCmForDay(day))
            val old = dailyTotalDao().getForDay(day)
            val total = maxOf((old?.totalCm ?: 0f) + added, cm)
            dailyTotalDao().upsert(DailyTotal(day, total, total / 100_000f, maxOf(eventTs, old?.lastUpdated ?: 0L)))
        }
        serviceHealthDao().ensureRowExists(com.scrolla.room.ServiceHealthState(
            isServiceRunning = false, lastEventTimestamp = 0L, lastRoomFlushTimestamp = 0L,
            lastFirestoreSyncTimestamp = 0L, degradedReason = null
        ))
        serviceHealthDao().markFlushSuccess(now, eventTs)
    }
}

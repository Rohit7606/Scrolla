package com.scrolla.service

import android.accessibilityservice.AccessibilityService
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import androidx.core.app.NotificationCompat
import com.scrolla.diagnostics.CrashReporter
import com.scrolla.widget.ScrollaWidgetProvider
import com.scrolla.model.DistanceFormatter
import com.scrolla.model.ScrollaConstants
import com.scrolla.room.DailyTotal
import com.scrolla.room.ScrollEvent
import com.scrolla.room.ScrollaDatabase
import com.scrolla.room.ServiceHealthState
import java.util.HashMap
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import com.scrolla.auth.AccountScope
import kotlinx.coroutines.sync.withLock

class ScrollAccessibilityService : AccessibilityService() {

    // S0.4: Per-view baselines for delta tracking. Key = "packageName:className:viewId"
    //
    // A9 (AUDIT_A_TRACK.md): this was a plain HashMap that was added to on every
    // event and never pruned, so it grew for the entire life of the process —
    // and this process is meant to live for weeks. An LRU bounds it.
    //
    // Eviction is cheap by construction: a key that comes back after being
    // evicted is simply treated as a view seen for the first time, which
    // establishes a baseline and contributes zero distance for that one event.
    // So the worst case is losing a single delta on a view the user has not
    // touched in a long time, which is well under the noise floor.
    private val lastKnownScrollY = object : LinkedHashMap<String, Int>(
        /* initialCapacity = */ 128,
        /* loadFactor = */ 0.75f,
        /* accessOrder = */ true
    ) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Int>?): Boolean =
            size > MAX_TRACKED_VIEWS
    }

    // S1.A3: In-memory batch buffer for accumulating scroll distance
    private val batchBuffer = HashMap<String, Float>() // key: "day:appPackage:hourBucket", value: accumulated scrollCm
    private var batchOwner: String? = null
    private val timer = android.os.Handler(android.os.Looper.getMainLooper())
    private val idleFlush = Runnable { triggerFlushIfNeeded() }
    private var eventCountSinceFlush = 0
    private var lastFlushTimestamp = 0L
    /**
     * Keeps a failed background write from killing tracking.
     *
     * The scope used to be `Dispatchers.IO + Job()` with no handler. In Android
     * an uncaught exception in a `launch` block reaches the thread's default
     * uncaught-exception handler, which kills the **process** — and killing this
     * process kills the accessibility binding, so the framework marks the
     * service "malfunctioning", switches the accessibility master switch off,
     * and tracking stops while the toggle in Settings still reads on. That is
     * the 2026-08-25 outage and the 2026-09-04 one: nine and a half hours, then
     * eighteen hours, of silence from a background write nobody could see fail.
     *
     * A plain `Job()` made it worse: one child failing cancels every sibling, so
     * even surviving the crash would have left the scope dead and every later
     * flush a no-op. `SupervisorJob` isolates failures to the coroutine that
     * had them.
     *
     * A dropped Room write costs one batch of scroll distance. Losing the
     * service costs every batch until a human notices, so this trade is not
     * close.
     */
    private val crashGuard = CoroutineExceptionHandler { _, throwable ->
        Log.e(TAG, "Uncaught exception in a service coroutine — tracking kept alive", throwable)
        // Best-effort, and must never itself throw: this is the last line before
        // the default handler that would kill the process.
        try {
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    ScrollaDatabase.getDatabase(applicationContext)
                        .serviceHealthDao()
                        .markFlushFailed(
                            reason = "coroutine: ${throwable::class.simpleName}: ${throwable.message?.take(100)}",
                            eventTs = lastEventAt
                        )
                } catch (_: Throwable) {
                }
            }
        } catch (_: Throwable) {
        }
    }

    private val serviceScope = CoroutineScope(Dispatchers.IO + SupervisorJob() + crashGuard)

    // Fix 3: In-memory timestamp of the most recent scroll event. Stamped on
    // every call to onAccessibilityEvent(), persisted during flush. This is the
    // primary staleness signal — "last event was N hours ago" is the cheapest
    // liveness check and the one that would have caught the 2026-08-25 outage.
    @Volatile
    private var lastEventAt: Long = 0L

    @Volatile private var connected = false

    override fun onServiceConnected() {
        connected = true
        super.onServiceConnected()
        Log.i(TAG, "ScrollAccessibilityService connected")

        // S1.A5: StartForeground as per AGENTS.md Section 4.1
        // 3-arg overload (API 29+) takes an integer type; matches manifest
        // android:foregroundServiceType="specialUse".
        // Guarded because this runs on the service's entry point: anything
        // thrown here propagates out of onServiceConnected and the framework
        // marks the service malfunctioning. startForeground can throw for
        // reasons outside our control — a foreground-start restriction, an
        // OEM notification policy, or a type the platform does not accept
        // (FOREGROUND_SERVICE_TYPE_SPECIAL_USE is an API 34 constant and this
        // device is API 33). Tracking without the foreground notification is
        // degraded; no tracking at all is the failure we are fixing.
        //
        // A7 (AUDIT_A_TRACK.md): this whole block used to be inside
        // `if (SDK_INT >= R)`, so on API 24–29 — which minSdk = 24 admits —
        // startForeground was never called at all. No persistent notification,
        // no foreground priority, and an ordinary background process for the OS
        // to reclaim early, on exactly the older low-memory devices where that
        // happens soonest. Scrolla would install, look fine, and track almost
        // nothing, with no notification to hint otherwise. Given that MIUI
        // killing a *foreground* service is already the project's main outage
        // cause, shipping no foreground service at all was strictly worse.
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                // 3-arg overload takes the type integer, matching the manifest's
                // android:foregroundServiceType="specialUse".
                startForeground(
                    ScrollaConstants.FOREGROUND_NOTIFICATION_ID,
                    buildNotification(),
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
                )
            } else {
                // API 24–29: the 2-arg overload. There is no service-type
                // argument on these platforms and none is required — the
                // manifest attribute is simply ignored below API 29.
                // buildNotification() already guards channel creation on O, so
                // this is correct on 24–25 (no channels) too.
                startForeground(
                    ScrollaConstants.FOREGROUND_NOTIFICATION_ID,
                    buildNotification()
                )
            }
        } catch (e: Exception) {
            Log.e(TAG, "startForeground failed — continuing without it", e)
        }

        // Fix 2: Mark isServiceRunning = true at the point the service actually
        // knows it has connected, not at first flush. ensureRowExists is a no-op
        // if the row already exists (IGNORE strategy).
        serviceScope.launch {
            try {
                val db = ScrollaDatabase.getDatabase(applicationContext)
                db.serviceHealthDao().ensureRowExists(
                    ServiceHealthState(
                        id = 1,
                        isServiceRunning = false,
                        isAccessibilityServiceEnabled = true,
                        lastEventTimestamp = 0L,
                        lastRoomFlushTimestamp = 0L,
                        lastFirestoreSyncTimestamp = 0L,
                        degradedReason = null
                    )
                )
                accountWrites.withLock { db.serviceHealthDao().updateServiceRunning(connected) }
            } catch (e: Exception) {
                Log.e(TAG, "Failed to mark service running on connect", e)
            }
        }
    }

    private fun buildNotification(): Notification {
        // Create notification channel if required
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val notificationManager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
            val channel = NotificationChannel(
                ScrollaConstants.NOTIFICATION_CHANNEL_ID,
                ScrollaConstants.NOTIFICATION_CHANNEL_NAME,
                NotificationManager.IMPORTANCE_LOW
            )
            notificationManager.createNotificationChannel(channel)
        }

        // Build notification
        return NotificationCompat.Builder(this, ScrollaConstants.NOTIFICATION_CHANNEL_ID)
            .setContentText(ScrollaConstants.NOTIFICATION_TEXT)
            .setSmallIcon(android.R.drawable.ic_menu_compass) // Placeholder icon
            .setOngoing(true) // Non-dismissible
            .build()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        try {
            // S0.4: Per-view delta tracking with HashMap. No global lastScrollY.
            if (event == null) return
            if (event.eventType != AccessibilityEvent.TYPE_VIEW_SCROLLED) return

            // Fix 3: Stamp every event in memory. Persisted to Room during flush
            // so lastEventTimestamp and lastRoomFlushTimestamp come from different
            // sources and diverge when events arrive but flushes fail.
            val owner = AccountScope.active(applicationContext)
            if (batchOwner != owner) {
                timer.removeCallbacks(idleFlush)
                batchBuffer.clear()
                eventCountSinceFlush = 0
                lastKnownScrollY.clear()
                batchOwner = owner
            }
            if (owner == null) return
            lastEventAt = System.currentTimeMillis()

            val pkg = event.packageName?.toString() ?: "unknown"
            val scrollY = event.scrollY
            val className = event.className?.toString() ?: "unknown"

            // No window retrieval. Same-class views may share a baseline.
            val compositeKey = "$pkg:$className"

            // ----- S0.4 delta computation -----
            // The arithmetic lives in ScrollDelta so it is unit-testable; see
            // that file for why (A1 shipped broken because the only evidence
            // ever checked was a log line, which a pure function makes
            // unnecessary). Instagram and friends report scrollDeltaY while
            // scrollY stays 0, which is the fallback path in there.
            val result = ScrollDelta.compute(
                scrollY = scrollY,
                lastKnownY = lastKnownScrollY[compositeKey],
                scrollDeltaY = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    event.scrollDeltaY
                } else {
                    null
                }
            )

            if (result.newBaseline == null) lastKnownScrollY.remove(compositeKey)
            else lastKnownScrollY[compositeKey] = result.newBaseline
            val deltaCm = acceptedCentimetres(result.delta, resources.displayMetrics.ydpi)
            if (deltaCm <= 0f) return
            val now = java.time.LocalDateTime.now()
            val day = now.toLocalDate().toString()
            val hourBucket = now.hour
            if (batchBuffer.isEmpty()) timer.postDelayed(idleFlush, ScrollaConstants.BATCH_FLUSH_INTERVAL_MS)
            val batchKey = "$day:$pkg:$hourBucket"
            batchBuffer[batchKey] = (batchBuffer[batchKey] ?: 0f) + deltaCm

            eventCountSinceFlush++

            // Check flush condition: event count OR elapsed time
            val currentTime = System.currentTimeMillis()
            val timeSinceLastFlush = currentTime - lastFlushTimestamp
            val shouldFlushByCount = eventCountSinceFlush >= ScrollaConstants.BATCH_FLUSH_EVENT_COUNT
            val shouldFlushByTime = timeSinceLastFlush >= ScrollaConstants.BATCH_FLUSH_INTERVAL_MS

            if (shouldFlushByCount || shouldFlushByTime) {
                triggerFlushIfNeeded()
            }
        } catch (e: Exception) {
            // Fail loud internally per AGENTS.md §4.8: log and mark degraded without crashing the service
            Log.e(TAG, "Error processing accessibility event", e)
            serviceScope.launch {
                try {
                    val db = ScrollaDatabase.getDatabase(applicationContext)
                    db.serviceHealthDao().markFlushFailed(
                        reason = "onAccessibilityEvent: ${e::class.simpleName}: ${e.message?.take(100)}",
                        eventTs = lastEventAt
                    )
                } catch (_: Exception) {}
            }
        }
    }

    private fun triggerFlushIfNeeded() {
        timer.removeCallbacks(idleFlush)
        if (batchBuffer.isEmpty()) return
        val owner = batchOwner ?: return
        val snapshot = HashMap(batchBuffer)
        val eventTs = lastEventAt
        batchBuffer.clear()
        eventCountSinceFlush = 0
        lastFlushTimestamp = System.currentTimeMillis()
        serviceScope.launch {
            try {
                val db = ScrollaDatabase.getDatabase(applicationContext, owner)
                retryWrite {
                    accountWrites.withLock {
                        if (AccountScope.active(applicationContext) != owner) return@launch
                        db.persistBatch(snapshot, eventTs)
                        runCatching { db.serviceHealthDao().updateServiceRunning(connected) }
                            .onFailure { CrashReporter.nonFatal(CrashReporter.Where.BATCH_FLUSH, it) }
                    }
                }
            } catch (e: Exception) {
                CrashReporter.nonFatal(CrashReporter.Where.BATCH_FLUSH, e)
                ScrollaDatabase.getDatabase(applicationContext, owner).serviceHealthDao()
                    .markFlushFailed("Local write interrupted", eventTs)
                return@launch
            }
            // A failed widget refresh must never replay a committed transaction.
            ScrollaWidgetProvider.refreshAll(applicationContext)
        }
    }

    override fun onInterrupt() {
        // Best-effort flush; may not complete before process death
        triggerFlushIfNeeded()
    }

    override fun onUnbind(intent: Intent?): Boolean {
        connected = false
        // Fix 2: Clean-shutdown signal. Android unbinds before destroy, and on
        // a crash the destroy callback may never fire. This is belt-and-suspenders
        // for clean shutdown — NOT a crash detector (Fix 1 and Fix 3 are).
        // Note: onUnbind may fire on ordinary rebinds on some OEMs, which writes
        // a transient isServiceRunning = false before onServiceConnected writes true back.
        triggerFlushIfNeeded()
        serviceScope.launch {
            try {
                val db = ScrollaDatabase.getDatabase(applicationContext)
                accountWrites.withLock { db.serviceHealthDao().updateServiceRunning(connected) }
            } catch (e: Exception) {
                Log.e(TAG, "Failed to mark service stopped on unbind", e)
                CrashReporter.nonFatal(CrashReporter.Where.SERVICE_MARK_STOPPED, e)
            }
        }
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        connected = false
        // Best-effort flush first, then mark stopped.
        triggerFlushIfNeeded()
        // Fix 2: Write isServiceRunning = false AFTER the final flush, so the
        // flush's markFlushSuccess cannot overwrite it (targeted updates touch
        // different columns, so this is safe even with the race).
        serviceScope.launch {
            try {
                val db = ScrollaDatabase.getDatabase(applicationContext)
                accountWrites.withLock { db.serviceHealthDao().updateServiceRunning(connected) }
            } catch (e: Exception) {
                Log.e(TAG, "Failed to mark service stopped on destroy", e)
                CrashReporter.nonFatal(CrashReporter.Where.SERVICE_MARK_STOPPED, e)
            }
        }
        super.onDestroy()
    }

    companion object {
        private const val TAG = "ScrollAccessibilityService"

        /**
         * Upper bound on tracked per-view baselines (A9).
         *
         * Sized to be far above what a real session reaches — a heavy day on
         * the test device produced a few hundred distinct composite keys — so
         * eviction is a backstop against an unbounded process rather than
         * something that happens in normal use.
         */
        private const val MAX_TRACKED_VIEWS = 500
    }
}

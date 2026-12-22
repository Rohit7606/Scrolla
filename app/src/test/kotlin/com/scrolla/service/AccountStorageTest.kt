package com.scrolla.service

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.room.Room
import com.scrolla.auth.AccountScope
import com.scrolla.room.ScrollaDatabase
import com.scrolla.ui.ScreenTestApplication
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = ScreenTestApplication::class)
class AccountStorageTest {
    private val context get() = ApplicationProvider.getApplicationContext<Context>()
    private fun database() = Room.inMemoryDatabaseBuilder(context, ScrollaDatabase::class.java).build()

    @Test fun distinctAccountStores() {
        val names = listOf(null, "test/a", "test_a", "A", "a").map(AccountScope::databaseName)
        assertEquals(5, names.distinct().size)
        assertFalse("scrolla_database" in names)
        assertTrue(names.none { "/" in it })
    }
    @Test fun consentBelongsToOneUser() {
        AccountScope.consent(context, "a")
        assertFalse(AccountScope.consented(context, "b"))
        AccountScope.forget(context, "a")
        assertFalse(AccountScope.consented(context, "a"))
    }
    @Test fun atomicRollback() = runBlocking {
        val db = database()
        try {
            val result = runCatching { db.persistBatch(linkedMapOf("2026-01-01:one:10" to 2f,
                "2026-01-01:two:24" to 3f), 5L) }
            assertTrue(result.isFailure)
            assertNull(db.scrollEventDao().getTotalCmForDay("2026-01-01"))
        } finally { db.close() }
    }
    @Test fun midnightAndDelayedDrain() = runBlocking {
        val db = database()
        try {
            db.persistBatch(mapOf("2026-01-01:one:23" to 2f, "2026-01-02:one:0" to 3f), 20L)
            db.persistBatch(mapOf("2026-01-01:two:22" to 4f), 10L)
            val day = checkNotNull(db.dailyTotalDao().getForDay("2026-01-01"))
            assertEquals(6f, day.totalCm, 0f)
            assertEquals(20L, day.lastUpdated)
            assertEquals(3f, db.dailyTotalDao().getForDay("2026-01-02")!!.totalCm, 0f)
        } finally { db.close() }
    }
    @Test fun restoredDayAccumulatesNewEvents() = runBlocking {
        val db = database()
        try {
            val day = "2026-01-01"
            db.dailyTotalDao().upsert(com.scrolla.room.DailyTotal(day, 100f, 0.001f, 1L))
            db.persistBatch(mapOf("$day:one:10" to 2f), 5L)
            assertEquals(102f, db.dailyTotalDao().getForDay(day)!!.totalCm, 0f)
        } finally { db.close() }
    }
    @Test fun retriesTransientWrite() = runBlocking {
        var attempts = 0
        retryWrite { if (++attempts == 1) throw android.database.sqlite.SQLiteException() }
        assertEquals(2, attempts)
    }
}

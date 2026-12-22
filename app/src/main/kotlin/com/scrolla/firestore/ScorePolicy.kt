package com.scrolla.firestore

object ScorePolicy {
    // A board is a provisional snapshot. Do not reward absent or stale reports.
    fun rankable(km: Float, submitted: Long, now: Long): Boolean =
        km.isFinite() && km > 0f && submitted > 0 && now - submitted in 0..7_200_000L

    fun ranks(sorted: List<Float>): List<Int> {
        var rank = 0
        return sorted.mapIndexed { i, km ->
            if (i == 0 || km != sorted[i - 1]) rank = i + 1
            rank
        }
    }
}

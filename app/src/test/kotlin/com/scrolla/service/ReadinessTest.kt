package com.scrolla.service

import com.scrolla.firestore.ScorePolicy
import org.junit.Assert.*
import org.junit.Test

class ReadinessTest {
    @Test fun tiedScoresShareRank() = assertEquals(listOf(1, 1, 3, 4, 4),
        ScorePolicy.ranks(listOf(1f, 1f, 2f, 3f, 3f)))
    @Test fun emptyBoard() = assertTrue(ScorePolicy.ranks(emptyList()).isEmpty())
    @Test fun missingOrInvalidDoesNotWin() {
        for (km in listOf(0f, -1f, Float.NaN, Float.POSITIVE_INFINITY))
            assertFalse(ScorePolicy.rankable(km, 1L, 2L))
    }
    @Test fun rejectsStaleAndFutureScores() {
        assertFalse(ScorePolicy.rankable(1f, 1, 7_200_002))
        assertFalse(ScorePolicy.rankable(1f, 3, 2))
        assertFalse(ScorePolicy.rankable(1f, 0, 2))
    }
    @Test fun acceptsFreshScoreAtBoundary() = assertTrue(ScorePolicy.rankable(1f, 1, 7_200_001))
    @Test fun rejectsInvalidDpi() {
        listOf(0f, -1f, Float.NaN, Float.POSITIVE_INFINITY).forEach {
            assertEquals(0f, acceptedCentimetres(42, it), 0f)
        }
    }
    @Test fun rejectsUnrepresentableDelta() = assertEquals(0f, acceptedCentimetres(Int.MIN_VALUE, 400f), 0f)
    @Test fun movementInBothDirections() {
        assertEquals(2.54f, acceptedCentimetres(-400, 400f), 0.0001f)
        assertEquals(2.54f, acceptedCentimetres(400, 400f), 0.0001f)
    }
}

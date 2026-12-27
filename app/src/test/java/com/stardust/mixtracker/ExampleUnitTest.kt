package com.stardust.mixtracker

import com.stardust.mixtracker.update.AppUpdateManager
import com.stardust.mixtracker.util.DateUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class ExampleUnitTest {

    @Test
    fun versionComparison_worksCorrectly() {
        assertTrue(AppUpdateManager.isNewerVersion("2.0.1", "2.0.0"))
        assertTrue(AppUpdateManager.isNewerVersion("2.1.0", "2.0.9"))
        assertTrue(AppUpdateManager.isNewerVersion("3.0.0", "2.9.9"))
        assertFalse(AppUpdateManager.isNewerVersion("2.0.0", "2.0.0"))
        assertFalse(AppUpdateManager.isNewerVersion("1.9.9", "2.0.0"))
    }

    @Test
    fun crushingStageDates_calculate7_28_56Days() {
        val pour = LocalDate.of(2026, 12, 1)
        assertEquals(LocalDate.of(2026, 12, 8), pour.plusDays(7))
        assertEquals(LocalDate.of(2026, 12, 29), pour.plusDays(28))
        assertEquals(LocalDate.of(2027, 1, 26), pour.plusDays(56))

        val diff = DateUtils.calculateDifference(pour, pour.plusDays(28))
        assertEquals(28L, diff.totalDays)
        assertEquals(4L, diff.weeks)
        assertTrue(diff.isFuture)
    }
}

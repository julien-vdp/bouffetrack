package app.bouffetrack

import app.bouffetrack.domain.util.StreakCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class StreakCalculatorTest {

    @Test
    fun `counts consecutive days ending today`() {
        val today = LocalDate.of(2026, 12, 30)
        val dates = listOf("2026-12-30", "2026-12-29", "2026-12-28", "2026-12-26")
        val stats = StreakCalculator.compute(dates, today)

        assertEquals(3, stats.currentStreakDays)
        assertTrue(stats.loggedToday)
        assertEquals(4, stats.totalLoggedDays)
        assertEquals("BG discipliné", stats.rankLabel)
    }

    @Test
    fun `preserves streak if logged yesterday even before first meal today`() {
        val today = LocalDate.of(2026, 12, 30)
        val dates = listOf("2026-12-29", "2026-12-28", "2026-12-27", "2026-12-26", "2026-12-25", "2026-12-24", "2026-12-23")
        val stats = StreakCalculator.compute(dates, today)

        assertEquals(7, stats.currentStreakDays)
        assertFalse(stats.loggedToday)
        assertEquals("Solide sur les appuis", stats.rankLabel)
    }

    @Test
    fun `returns zero streak when gap exceeds one day`() {
        val today = LocalDate.of(2026, 12, 30)
        val dates = listOf("2026-12-27", "2026-12-26")
        val stats = StreakCalculator.compute(dates, today)

        assertEquals(0, stats.currentStreakDays)
        assertFalse(stats.loggedToday)
    }
}

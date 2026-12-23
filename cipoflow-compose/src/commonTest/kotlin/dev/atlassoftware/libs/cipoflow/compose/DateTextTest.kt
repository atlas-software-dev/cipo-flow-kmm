package dev.atlassoftware.libs.cipoflow.compose

import dev.atlassoftware.libs.cipoflow.compose.state.DateText
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class DateTextTest {

    private val dec23 = 1_797_984_000_000L   // 2026-12-23T00:00Z
    private val leapDay = 1_709_164_800_000L // 2024-02-29T00:00Z
    private val day = 86_400_000L

    @Test
    fun formatsWithDifferentPatterns() {
        assertEquals("1970-01-01", DateText.format(0, "yyyy-MM-dd"))
        assertEquals("23/12/2026", DateText.format(dec23, "dd/MM/yyyy"))
        assertEquals("12.23.2026", DateText.format(dec23, "MM.dd.yyyy"))
        assertEquals("2024-02-29", DateText.format(leapDay, "yyyy-MM-dd"))
    }

    @Test
    fun formatIgnoresTimeOfDay() {
        assertEquals("23/12/2026", DateText.format(dec23 + day - 1, "dd/MM/yyyy"))
    }

    @Test
    fun formatsDatesBeforeEpoch() {
        assertEquals("1969-12-31", DateText.format(-day, "yyyy-MM-dd"))
        assertEquals("1900-03-01", DateText.format(-2_203_891_200_000L, "yyyy-MM-dd"))
    }

    @Test
    fun parsesToUtcMidnight() {
        assertEquals(dec23, DateText.parse("23/12/2026", "dd/MM/yyyy"))
        assertEquals(leapDay, DateText.parse("2024-02-29", "yyyy-MM-dd"))
        assertEquals(-day, DateText.parse("1969-12-31", "yyyy-MM-dd"))
    }

    @Test
    fun parseAndFormatRoundTrip() {
        listOf(0L, dec23, leapDay, -day, 4_102_444_800_000L /* 2100-01-01 */).forEach { millis ->
            val text = DateText.format(millis, "dd/MM/yyyy")
            assertEquals(millis, DateText.parse(text, "dd/MM/yyyy"), text)
        }
    }

    @Test
    fun rejectsInvalidDates() {
        assertNull(DateText.parse("", "dd/MM/yyyy"))
        assertNull(DateText.parse("29/02/2026", "dd/MM/yyyy")) // not a leap year
        assertNull(DateText.parse("29/02/2100", "dd/MM/yyyy")) // century, not leap
        assertNull(DateText.parse("31/04/2026", "dd/MM/yyyy"))
        assertNull(DateText.parse("01/13/2026", "dd/MM/yyyy"))
        assertNull(DateText.parse("00/12/2026", "dd/MM/yyyy"))
    }

    @Test
    fun rejectsTextNotMatchingThePattern() {
        assertNull(DateText.parse("2026-12-23", "dd/MM/yyyy"))
        assertNull(DateText.parse("23-12-2026", "dd/MM/yyyy"))
        assertNull(DateText.parse("2/12/2026", "dd/MM/yyyy"))
        assertNull(DateText.parse("23/12/2026 ", "dd/MM/yyyy"))
        assertNull(DateText.parse("ab/12/2026", "dd/MM/yyyy"))
    }

    @Test
    fun leapCenturyIsAccepted() {
        assertEquals("29/02/2000", DateText.parse("29/02/2000", "dd/MM/yyyy")?.let { DateText.format(it, "dd/MM/yyyy") })
    }
}

package dev.atlassoftware.libs.cipoflow.compose.state

/**
 * Converts between UTC epoch milliseconds (what Material's DatePicker uses) and date text in a
 * simple pattern with the `yyyy`, `MM` and `dd` tokens. Dependency-free on purpose: the core
 * and compose modules don't depend on kotlinx-datetime.
 */
internal object DateText {
    private const val MILLIS_PER_DAY = 86_400_000L
    private val TOKENS = listOf("yyyy", "MM", "dd")

    /** Formats the UTC date of [epochMillis] using [pattern]. */
    fun format(epochMillis: Long, pattern: String): String {
        val (year, month, day) = civilFromDays(epochMillis.floorDiv(MILLIS_PER_DAY))
        return render(pattern, year, month, day)
    }

    /** Parses [text] in [pattern] to UTC midnight epoch millis, or null if it isn't a valid date. */
    fun parse(text: String, pattern: String): Long? {
        var year: Int? = null
        var month: Int? = null
        var day: Int? = null
        var textIndex = 0
        var patternIndex = 0
        while (patternIndex < pattern.length) {
            val token = TOKENS.firstOrNull { pattern.startsWith(it, patternIndex) }
            if (token != null) {
                val digits = text.substring(textIndex, minOf(textIndex + token.length, text.length))
                if (digits.length != token.length || !digits.all { it.isDigit() }) return null
                when (token) {
                    "yyyy" -> year = digits.toInt()
                    "MM" -> month = digits.toInt()
                    "dd" -> day = digits.toInt()
                }
                textIndex += token.length
                patternIndex += token.length
            } else {
                if (textIndex >= text.length || text[textIndex] != pattern[patternIndex]) return null
                textIndex++
                patternIndex++
            }
        }
        if (textIndex != text.length || year == null || month == null || day == null) return null
        if (month !in 1..12 || day !in 1..daysInMonth(year, month)) return null
        return daysFromCivil(year, month, day) * MILLIS_PER_DAY
    }

    private fun render(pattern: String, year: Int, month: Int, day: Int): String = buildString {
        var i = 0
        while (i < pattern.length) {
            when {
                pattern.startsWith("yyyy", i) -> { append(year.toString().padStart(4, '0')); i += 4 }
                pattern.startsWith("MM", i) -> { append(month.toString().padStart(2, '0')); i += 2 }
                pattern.startsWith("dd", i) -> { append(day.toString().padStart(2, '0')); i += 2 }
                else -> { append(pattern[i]); i++ }
            }
        }
    }

    private fun isLeapYear(year: Int) = (year % 4 == 0 && year % 100 != 0) || year % 400 == 0

    private fun daysInMonth(year: Int, month: Int) = when (month) {
        2 -> if (isLeapYear(year)) 29 else 28
        4, 6, 9, 11 -> 30
        else -> 31
    }

    // Howard Hinnant's civil-from-days / days-from-civil algorithms (proleptic Gregorian calendar)
    private fun civilFromDays(epochDays: Long): Triple<Int, Int, Int> {
        val z = epochDays + 719_468
        val era = z.floorDiv(146_097L)
        val doe = z - era * 146_097
        val yoe = (doe - doe / 1_460 + doe / 36_524 - doe / 146_096) / 365
        val doy = doe - (365 * yoe + yoe / 4 - yoe / 100)
        val mp = (5 * doy + 2) / 153
        val day = (doy - (153 * mp + 2) / 5 + 1).toInt()
        val month = (if (mp < 10) mp + 3 else mp - 9).toInt()
        val year = (yoe + era * 400 + if (month <= 2) 1 else 0).toInt()
        return Triple(year, month, day)
    }

    private fun daysFromCivil(year: Int, month: Int, day: Int): Long {
        val y = (if (month <= 2) year - 1 else year).toLong()
        val era = y.floorDiv(400L)
        val yoe = y - era * 400
        val doy = (153 * (month + if (month > 2) -3 else 9) + 2) / 5 + day - 1
        val doe = yoe * 365 + yoe / 4 - yoe / 100 + doy
        return era * 146_097 + doe - 719_468
    }
}

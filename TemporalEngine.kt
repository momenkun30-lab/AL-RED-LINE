package com.example.engine

import com.example.model.BiText
import com.example.model.TemporalLevel

/**
 * MinSDK-24-safe calendar date supporting historical (BCE/CE), current, and future dates.
 */
data class EngineDate(
    val year: Int,
    val month: Int = 1,
    val day: Int = 1
) : Comparable<EngineDate> {
    init {
        require(month in 1..12) { "Month must be 1..12, got $month" }
        require(day in 1..31) { "Day must be 1..31, got $day" }
    }

    override fun compareTo(other: EngineDate): Int {
        if (year != other.year) return year.compareTo(other.year)
        if (month != other.month) return month.compareTo(other.month)
        return day.compareTo(other.day)
    }

    fun formatIso(): String {
        val y = if (year < 0) "${-year} BCE" else year.toString().padStart(4, '0')
        return "$y-${month.toString().padStart(2, '0')}-${day.toString().padStart(2, '0')}"
    }
}

data class DateInterval(
    val start: EngineDate,
    val end: EngineDate
) {
    init {
        require(start <= end) { "Interval start ($start) must be <= end ($end)" }
    }

    fun contains(date: EngineDate): Boolean = date >= start && date <= end

    fun overlaps(other: DateInterval): Boolean = start <= other.end && other.start <= end
}

enum class AchievementTemporalStatus(val badgeLabel: BiText) {
    ACHIEVED(BiText("إنجاز متحقق", "Achieved")),
    PROJECTED(BiText("إنجاز متوقع", "Projected"))
}

/**
 * Complete 11-tier temporal taxonomy + custom start/end date interval.
 */
sealed interface TemporalScope {
    data class Year(val year: Int) : TemporalScope
    data class FirstHalfDecade(val decadeStartYear: Int) : TemporalScope
    data class SecondHalfDecade(val decadeStartYear: Int) : TemporalScope
    data class FullDecade(val decadeStartYear: Int) : TemporalScope
    data class FirstHalfCentury(val centuryNumber: Int) : TemporalScope
    data class SecondHalfCentury(val centuryNumber: Int) : TemporalScope
    data class FullCentury(val centuryNumber: Int) : TemporalScope
    data class FirstHalfMillennium(val millenniumNumber: Int) : TemporalScope
    data class SecondHalfMillennium(val millenniumNumber: Int) : TemporalScope
    data class FullMillennium(val millenniumNumber: Int) : TemporalScope
    data object FullHistory : TemporalScope
    data class CustomRange(val startDate: EngineDate, val endDate: EngineDate) : TemporalScope
}

class TemporalEngine {

    fun toInterval(scope: TemporalScope): DateInterval = when (scope) {
        is TemporalScope.Year -> DateInterval(
            EngineDate(scope.year, 1, 1),
            EngineDate(scope.year, 12, 31)
        )
        is TemporalScope.FirstHalfDecade -> {
            val base = normalizeDecadeStart(scope.decadeStartYear)
            DateInterval(EngineDate(base, 1, 1), EngineDate(base + 4, 12, 31))
        }
        is TemporalScope.SecondHalfDecade -> {
            val base = normalizeDecadeStart(scope.decadeStartYear)
            DateInterval(EngineDate(base + 5, 1, 1), EngineDate(base + 9, 12, 31))
        }
        is TemporalScope.FullDecade -> {
            val base = normalizeDecadeStart(scope.decadeStartYear)
            DateInterval(EngineDate(base, 1, 1), EngineDate(base + 9, 12, 31))
        }
        is TemporalScope.FirstHalfCentury -> {
            require(scope.centuryNumber >= 1) { "Century number must be >= 1" }
            val startYear = (scope.centuryNumber - 1) * 100 + 1
            DateInterval(EngineDate(startYear, 1, 1), EngineDate(startYear + 49, 12, 31))
        }
        is TemporalScope.SecondHalfCentury -> {
            require(scope.centuryNumber >= 1) { "Century number must be >= 1" }
            val startYear = (scope.centuryNumber - 1) * 100 + 51
            DateInterval(EngineDate(startYear, 1, 1), EngineDate(startYear + 49, 12, 31))
        }
        is TemporalScope.FullCentury -> {
            require(scope.centuryNumber >= 1) { "Century number must be >= 1" }
            val startYear = (scope.centuryNumber - 1) * 100 + 1
            DateInterval(EngineDate(startYear, 1, 1), EngineDate(startYear + 99, 12, 31))
        }
        is TemporalScope.FirstHalfMillennium -> {
            require(scope.millenniumNumber >= 1) { "Millennium number must be >= 1" }
            val startYear = (scope.millenniumNumber - 1) * 1000 + 1
            DateInterval(EngineDate(startYear, 1, 1), EngineDate(startYear + 499, 12, 31))
        }
        is TemporalScope.SecondHalfMillennium -> {
            require(scope.millenniumNumber >= 1) { "Millennium number must be >= 1" }
            val startYear = (scope.millenniumNumber - 1) * 1000 + 501
            DateInterval(EngineDate(startYear, 1, 1), EngineDate(startYear + 499, 12, 31))
        }
        is TemporalScope.FullMillennium -> {
            require(scope.millenniumNumber >= 1) { "Millennium number must be >= 1" }
            val startYear = (scope.millenniumNumber - 1) * 1000 + 1
            DateInterval(EngineDate(startYear, 1, 1), EngineDate(startYear + 999, 12, 31))
        }
        TemporalScope.FullHistory -> DateInterval(
            EngineDate(-5000, 1, 1),
            EngineDate(3000, 12, 31)
        )
        is TemporalScope.CustomRange -> {
            val s = minOf(scope.startDate, scope.endDate)
            val e = maxOf(scope.startDate, scope.endDate)
            DateInterval(s, e)
        }
    }

    fun isDateInScope(date: EngineDate, scope: TemporalScope): Boolean {
        return toInterval(scope).contains(date)
    }

    /**
     * Distinguishes real achieved accomplishments from future/projected forecasts.
     */
    fun classifyStatus(
        eventDate: EngineDate,
        explicitProjected: Boolean = false,
        referenceDate: EngineDate = DEFAULT_REFERENCE_DATE
    ): AchievementTemporalStatus {
        return if (explicitProjected || eventDate > referenceDate) {
            AchievementTemporalStatus.PROJECTED
        } else {
            AchievementTemporalStatus.ACHIEVED
        }
    }

    fun describeScope(scope: TemporalScope): BiText = when (scope) {
        is TemporalScope.Year -> BiText("عام ${scope.year}", "Year ${scope.year}")
        is TemporalScope.FirstHalfDecade -> {
            val b = normalizeDecadeStart(scope.decadeStartYear)
            BiText("النصف الأول من العقد ($b–${b + 4})", "1st Half of Decade ($b–${b + 4})")
        }
        is TemporalScope.SecondHalfDecade -> {
            val b = normalizeDecadeStart(scope.decadeStartYear)
            BiText("النصف الثاني من العقد (${b + 5}–${b + 9})", "2nd Half of Decade (${b + 5}–${b + 9})")
        }
        is TemporalScope.FullDecade -> {
            val b = normalizeDecadeStart(scope.decadeStartYear)
            BiText("العقد الكامل ($b–${b + 9})", "Full Decade ($b–${b + 9})")
        }
        is TemporalScope.FirstHalfCentury -> BiText(
            "النصف الأول من القرن ${scope.centuryNumber}",
            "1st Half of Century ${scope.centuryNumber}"
        )
        is TemporalScope.SecondHalfCentury -> BiText(
            "النصف الثاني من القرن ${scope.centuryNumber}",
            "2nd Half of Century ${scope.centuryNumber}"
        )
        is TemporalScope.FullCentury -> BiText(
            "القرن ${scope.centuryNumber} الكامل",
            "Full Century ${scope.centuryNumber}"
        )
        is TemporalScope.FirstHalfMillennium -> BiText(
            "النصف الأول من الألفية ${scope.millenniumNumber}",
            "1st Half of Millennium ${scope.millenniumNumber}"
        )
        is TemporalScope.SecondHalfMillennium -> BiText(
            "النصف الثاني من الألفية ${scope.millenniumNumber}",
            "2nd Half of Millennium ${scope.millenniumNumber}"
        )
        is TemporalScope.FullMillennium -> BiText(
            "الألفية ${scope.millenniumNumber} الكاملة",
            "Full Millennium ${scope.millenniumNumber}"
        )
        TemporalScope.FullHistory -> BiText("التاريخ الكامل", "All History")
        is TemporalScope.CustomRange -> {
            val s = minOf(scope.startDate, scope.endDate).formatIso()
            val e = maxOf(scope.startDate, scope.endDate).formatIso()
            BiText("من $s إلى $e", "$s to $e")
        }
    }

    /**
     * Bridges existing UI temporal state into a strongly typed [TemporalScope].
     */
    fun fromUiState(
        level: TemporalLevel,
        customYear: String,
        useCustomRange: Boolean,
        customStart: EngineDate,
        customEnd: EngineDate
    ): TemporalScope {
        if (useCustomRange) {
            return TemporalScope.CustomRange(customStart, customEnd)
        }
        val parsedYear = customYear.toIntOrNull()
        if (parsedYear != null) {
            return TemporalScope.Year(parsedYear)
        }
        return when (level) {
            TemporalLevel.H1_DECADE -> TemporalScope.FirstHalfDecade(2020)
            TemporalLevel.H2_DECADE -> TemporalScope.SecondHalfDecade(2020)
            TemporalLevel.FULL_DECADE -> TemporalScope.FullDecade(2020)
            TemporalLevel.H1_CENTURY -> TemporalScope.FirstHalfCentury(21)
            TemporalLevel.H2_CENTURY -> TemporalScope.SecondHalfCentury(21)
            TemporalLevel.FULL_CENTURY -> TemporalScope.FullCentury(21)
            TemporalLevel.H1_MILLENNIUM -> TemporalScope.FirstHalfMillennium(3)
            TemporalLevel.H2_MILLENNIUM -> TemporalScope.SecondHalfMillennium(3)
            TemporalLevel.FULL_MILLENNIUM -> TemporalScope.FullMillennium(3)
            TemporalLevel.FULL_HISTORY -> TemporalScope.FullHistory
        }
    }

    private fun normalizeDecadeStart(year: Int): Int = (year / 10) * 10

    companion object {
        val DEFAULT_REFERENCE_DATE = EngineDate(2026, 11, 25)
    }
}

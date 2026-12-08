package com.snoozecontrol.util

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

object TaskRecurrenceExpander {

    private val basicDateFormatter = DateTimeFormatter.ofPattern("yyyyMMdd", Locale.US)

    fun occursOnDate(
        startDate: LocalDate,
        endDate: LocalDate,
        rrule: String?,
        exdates: Set<LocalDate>,
        targetDate: LocalDate
    ): Boolean {
        if (targetDate.isBefore(startDate)) return false
        if (targetDate in exdates) return false

        val spanDays = ChronoUnit.DAYS.between(startDate, endDate).coerceAtLeast(0L)

        if (rrule.isNullOrBlank()) {
            return !targetDate.isAfter(endDate)
        }

        val rule = parseRRule(rrule) ?: return !targetDate.isAfter(endDate)

        return when (rule.freq) {
            "DAILY" -> matchesDaily(startDate, spanDays, rule, exdates, targetDate)
            "WEEKLY" -> matchesWeekly(startDate, spanDays, rule, exdates, targetDate)
            "MONTHLY" -> matchesMonthly(startDate, spanDays, rule, exdates, targetDate)
            "YEARLY" -> matchesYearly(startDate, spanDays, rule, exdates, targetDate)
            else -> !targetDate.isAfter(endDate)
        }
    }

    private data class ParsedRRule(
        val freq: String,
        val interval: Int,
        val count: Int?,
        val until: LocalDate?,
        val byDays: List<ByDaySpec>,
        val byMonthDays: List<Int>
    )

    private data class ByDaySpec(
        val ordinal: Int?,
        val dayOfWeek: DayOfWeek
    )

    private fun parseRRule(raw: String): ParsedRRule? {
        val map = mutableMapOf<String, String>()
        for (part in raw.split(';')) {
            val idx = part.indexOf('=')
            if (idx > 0) {
                map[part.substring(0, idx).trim().uppercase(Locale.US)] =
                    part.substring(idx + 1).trim()
            }
        }
        val freq = map["FREQ"]?.uppercase(Locale.US) ?: return null
        val interval = map["INTERVAL"]?.toIntOrNull()?.coerceAtLeast(1) ?: 1
        val count = map["COUNT"]?.toIntOrNull()?.coerceAtLeast(1)
        val until = map["UNTIL"]?.let { untilRaw ->
            val digits = untilRaw.take(8)
            runCatching { LocalDate.parse(digits, basicDateFormatter) }.getOrNull()
        }
        val byDays = map["BYDAY"]?.split(',')?.mapNotNull { parseByDay(it.trim()) }.orEmpty()
        val byMonthDays =
            map["BYMONTHDAY"]?.split(',')?.mapNotNull { it.trim().toIntOrNull() }.orEmpty()
        return ParsedRRule(freq, interval, count, until, byDays, byMonthDays)
    }

    private fun parseByDay(token: String): ByDaySpec? {
        if (token.length < 2) return null
        val code = token.takeLast(2).uppercase(Locale.US)
        val dow = when (code) {
            "MO" -> DayOfWeek.MONDAY
            "TU" -> DayOfWeek.TUESDAY
            "WE" -> DayOfWeek.WEDNESDAY
            "TH" -> DayOfWeek.THURSDAY
            "FR" -> DayOfWeek.FRIDAY
            "SA" -> DayOfWeek.SATURDAY
            "SU" -> DayOfWeek.SUNDAY
            else -> return null
        }
        val ordStr = token.dropLast(2)
        val ord = if (ordStr.isEmpty()) null else ordStr.toIntOrNull()
        return ByDaySpec(ord, dow)
    }

    private fun matchesDaily(
        startDate: LocalDate,
        spanDays: Long,
        rule: ParsedRRule,
        exdates: Set<LocalDate>,
        targetDate: LocalDate
    ): Boolean {
        // Check candidate start dates d where targetDate in d..d+spanDays
        val minStart = targetDate.minusDays(spanDays).let {
            if (it.isBefore(startDate)) startDate else it
        }
        var d = minStart
        while (!d.isAfter(targetDate)) {
            if (d !in exdates && (rule.until == null || !d.isAfter(rule.until))) {
                val daysBetween = ChronoUnit.DAYS.between(startDate, d)
                if (daysBetween >= 0 && daysBetween % rule.interval == 0L) {
                    val occurrenceIndex = (daysBetween / rule.interval) + 1
                    if (rule.count == null || occurrenceIndex <= rule.count) {
                        if (rule.byDays.isEmpty() || rule.byDays.any { it.dayOfWeek == d.dayOfWeek }) {
                            return true
                        }
                    }
                }
            }
            d = d.plusDays(1)
        }
        return false
    }

    private fun matchesWeekly(
        startDate: LocalDate,
        spanDays: Long,
        rule: ParsedRRule,
        exdates: Set<LocalDate>,
        targetDate: LocalDate
    ): Boolean {
        val allowedDays = if (rule.byDays.isNotEmpty()) {
            rule.byDays.map { it.dayOfWeek }.toSet()
        } else {
            setOf(startDate.dayOfWeek)
        }

        val minCandidate = targetDate.minusDays(spanDays).let {
            if (it.isBefore(startDate)) startDate else it
        }

        // Fast path when no COUNT limit
        if (rule.count == null) {
            val startWeekMonday = startDate.with(DayOfWeek.MONDAY)
            var d = minCandidate
            while (!d.isAfter(targetDate)) {
                if (d !in exdates && (rule.until == null || !d.isAfter(rule.until))) {
                    if (d.dayOfWeek in allowedDays) {
                        val dWeekMonday = d.with(DayOfWeek.MONDAY)
                        val weeksBetween = ChronoUnit.WEEKS.between(startWeekMonday, dWeekMonday)
                        if (weeksBetween >= 0 && weeksBetween % rule.interval == 0L) {
                            return true
                        }
                    }
                }
                d = d.plusDays(1)
            }
            return false
        }

        // Count-bounded enumeration from startDate
        val maxIterations = 5000
        var generated = 0
        var weekStart = startDate.with(DayOfWeek.MONDAY)
        var guard = 0
        while (guard < maxIterations) {
            guard++
            for (offset in 0..6) {
                val candidate = weekStart.plusDays(offset.toLong())
                if (candidate.isBefore(startDate)) continue
                if (rule.until != null && candidate.isAfter(rule.until)) return false
                if (candidate.isAfter(targetDate)) return false
                if (candidate.dayOfWeek in allowedDays) {
                    generated++
                    if (generated > rule.count) return false
                    if (candidate !in exdates &&
                        !targetDate.isBefore(candidate) &&
                        !targetDate.isAfter(candidate.plusDays(spanDays))
                    ) {
                        return true
                    }
                }
            }
            weekStart = weekStart.plusWeeks(rule.interval.toLong())
        }
        return false
    }

    private fun matchesMonthly(
        startDate: LocalDate,
        spanDays: Long,
        rule: ParsedRRule,
        exdates: Set<LocalDate>,
        targetDate: LocalDate
    ): Boolean {
        var cursorMonth = startDate.withDayOfMonth(1)
        var generated = 0
        var guard = 0
        while (guard < 1200) {
            guard++
            val monthCandidates = monthlyOccurrencesInMonth(cursorMonth, rule, startDate)
            for (candidate in monthCandidates) {
                if (candidate.isBefore(startDate)) continue
                if (rule.until != null && candidate.isAfter(rule.until)) return false
                if (candidate.isAfter(targetDate)) return false
                generated++
                if (rule.count != null && generated > rule.count) return false
                if (candidate !in exdates &&
                    !targetDate.isBefore(candidate) &&
                    !targetDate.isAfter(candidate.plusDays(spanDays))
                ) {
                    return true
                }
            }
            cursorMonth = cursorMonth.plusMonths(rule.interval.toLong())
            if (cursorMonth.isAfter(targetDate.plusDays(1))) return false
        }
        return false
    }

    private fun monthlyOccurrencesInMonth(
        firstOfMonth: LocalDate,
        rule: ParsedRRule,
        startDate: LocalDate
    ): List<LocalDate> {
        val length = firstOfMonth.lengthOfMonth()
        if (rule.byMonthDays.isNotEmpty()) {
            return rule.byMonthDays.mapNotNull { md ->
                val day = if (md > 0) md else length + 1 + md
                if (day in 1..length) firstOfMonth.withDayOfMonth(day) else null
            }.distinct().sorted()
        }
        if (rule.byDays.isNotEmpty()) {
            val dates = mutableListOf<LocalDate>()
            for (spec in rule.byDays) {
                val matching = (1..length).map { firstOfMonth.withDayOfMonth(it) }
                    .filter { it.dayOfWeek == spec.dayOfWeek }
                when {
                    spec.ordinal == null -> dates.addAll(matching)
                    spec.ordinal > 0 && spec.ordinal <= matching.size -> dates.add(matching[spec.ordinal - 1])
                    spec.ordinal < 0 && (-spec.ordinal) <= matching.size ->
                        dates.add(matching[matching.size + spec.ordinal])
                }
            }
            return dates.distinct().sorted()
        }
        val day = startDate.dayOfMonth
        return if (day <= length) listOf(firstOfMonth.withDayOfMonth(day)) else emptyList()
    }

    private fun matchesYearly(
        startDate: LocalDate,
        spanDays: Long,
        rule: ParsedRRule,
        exdates: Set<LocalDate>,
        targetDate: LocalDate
    ): Boolean {
        var year = startDate.year
        var generated = 0
        var guard = 0
        while (guard < 200) {
            guard++
            val candidate = runCatching {
                LocalDate.of(year, startDate.month, startDate.dayOfMonth)
            }.getOrNull()
            if (candidate != null && !candidate.isBefore(startDate)) {
                if (rule.until != null && candidate.isAfter(rule.until)) return false
                if (candidate.isAfter(targetDate)) return false
                generated++
                if (rule.count != null && generated > rule.count) return false
                if (candidate !in exdates &&
                    !targetDate.isBefore(candidate) &&
                    !targetDate.isAfter(candidate.plusDays(spanDays))
                ) {
                    return true
                }
            }
            year += rule.interval
            if (year > targetDate.year + 1) return false
        }
        return false
    }
}

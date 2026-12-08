package com.snoozecontrol.util

import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

data class ParsedIcsCalendar(
    val name: String?,
    val timeZoneId: String?,
    val events: List<ParsedIcsEvent>
)

data class ParsedIcsEvent(
    val uid: String,
    val title: String,
    val description: String,
    val location: String?,
    val startDate: LocalDate,
    val endDate: LocalDate,
    val startTimeMinutes: Int?,
    val endTimeMinutes: Int?,
    val isAllDay: Boolean,
    val rrule: String?,
    val exdates: List<LocalDate>
)

object IcsParser {

    private val basicDateFormatter = DateTimeFormatter.ofPattern("yyyyMMdd", Locale.US)
    private val basicDateTimeFormatter = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss", Locale.US)

    private val commonTzAliases = mapOf(
        "IST" to "Asia/Kolkata",
        "India Standard Time" to "Asia/Kolkata",
        "UTC" to "UTC",
        "GMT" to "UTC",
        "PST" to "America/Los_Angeles",
        "Pacific Standard Time" to "America/Los_Angeles",
        "EST" to "America/New_York",
        "Eastern Standard Time" to "America/New_York",
        "CST" to "America/Chicago",
        "Central Standard Time" to "America/Chicago",
        "MST" to "America/Denver",
        "Mountain Standard Time" to "America/Denver"
    )

    fun parse(
        icsContent: String,
        targetZone: ZoneId = ZoneId.systemDefault()
    ): ParsedIcsCalendar {
        val unfoldedLines = unfoldLines(icsContent)
        val componentStack = ArrayDeque<String>()

        var calendarName: String? = null
        var calendarTz: String? = null
        val events = mutableListOf<ParsedIcsEvent>()

        var currentProps: MutableMap<String, MutableList<PropertyLine>>? = null

        for (rawLine in unfoldedLines) {
            val line = rawLine.trimEnd()
            if (line.isBlank()) continue

            val parsed = parsePropertyLine(line) ?: continue
            val name = parsed.name
            val value = parsed.value

            if (name == "BEGIN") {
                val component = value.trim().uppercase(Locale.US)
                componentStack.addLast(component)
                if (component == "VEVENT" && componentStack.size == 2) {
                    currentProps = linkedMapOf()
                }
                continue
            }

            if (name == "END") {
                val component = value.trim().uppercase(Locale.US)
                if (component == "VEVENT" && componentStack.lastOrNull() == "VEVENT") {
                    currentProps?.let { props ->
                        buildEvent(props, calendarTz, targetZone)?.let { events.add(it) }
                    }
                    currentProps = null
                }
                if (componentStack.lastOrNull() == component) {
                    componentStack.removeLast()
                }
                continue
            }

            when (componentStack.lastOrNull()) {
                "VCALENDAR" -> {
                    when (name) {
                        "X-WR-CALNAME" -> calendarName = unescapeText(value).trim().ifBlank { null }
                        "X-WR-TIMEZONE" -> calendarTz = value.trim().ifBlank { null }
                    }
                }

                "VEVENT" -> {
                    currentProps?.getOrPut(name) { mutableListOf() }?.add(parsed)
                }
            }
        }

        return ParsedIcsCalendar(
            name = calendarName,
            timeZoneId = calendarTz,
            events = events
        )
    }

    internal fun unfoldLines(content: String): List<String> {
        val normalized = content
            .replace("\r\n", "\n")
            .replace("\r", "\n")
        val rawLines = normalized.split("\n")
        val result = ArrayList<String>(rawLines.size)
        for (line in rawLines) {
            if ((line.startsWith(" ") || line.startsWith("\t")) && result.isNotEmpty()) {
                result[result.lastIndex] = result.last() + line.substring(1)
            } else {
                result.add(line)
            }
        }
        return result
    }

    private data class PropertyLine(
        val name: String,
        val params: Map<String, String>,
        val value: String
    )

    private fun parsePropertyLine(line: String): PropertyLine? {
        var inQuotes = false
        var colonIndex = -1
        for (i in line.indices) {
            val ch = line[i]
            if (ch == '"') {
                inQuotes = !inQuotes
            } else if (ch == ':' && !inQuotes) {
                colonIndex = i
                break
            }
        }
        if (colonIndex <= 0) return null

        val header = line.substring(0, colonIndex)
        val value = line.substring(colonIndex + 1)

        val headerParts = splitOutsideQuotes(header, ';')
        if (headerParts.isEmpty()) return null
        val propName = headerParts[0].trim().uppercase(Locale.US)
        val params = linkedMapOf<String, String>()
        for (i in 1 until headerParts.size) {
            val param = headerParts[i]
            val eqIdx = param.indexOf('=')
            if (eqIdx > 0) {
                val pKey = param.substring(0, eqIdx).trim().uppercase(Locale.US)
                val pVal = param.substring(eqIdx + 1).trim().removeSurrounding("\"")
                params[pKey] = pVal
            }
        }
        return PropertyLine(propName, params, value)
    }

    private fun splitOutsideQuotes(input: String, delimiter: Char): List<String> {
        val parts = mutableListOf<String>()
        val current = StringBuilder()
        var inQuotes = false
        for (ch in input) {
            if (ch == '"') {
                inQuotes = !inQuotes
                current.append(ch)
            } else if (ch == delimiter && !inQuotes) {
                parts.add(current.toString())
                current.clear()
            } else {
                current.append(ch)
            }
        }
        parts.add(current.toString())
        return parts
    }

    internal fun unescapeText(raw: String): String {
        val sb = StringBuilder(raw.length)
        var i = 0
        while (i < raw.length) {
            val ch = raw[i]
            if (ch == '\\' && i + 1 < raw.length) {
                when (val next = raw[i + 1]) {
                    'n', 'N' -> sb.append('\n')
                    ',' -> sb.append(',')
                    ';' -> sb.append(';')
                    '\\' -> sb.append('\\')
                    else -> {
                        sb.append(ch)
                        sb.append(next)
                    }
                }
                i += 2
            } else {
                sb.append(ch)
                i++
            }
        }
        return sb.toString()
    }

    private fun buildEvent(
        props: Map<String, List<PropertyLine>>,
        calendarTz: String?,
        targetZone: ZoneId
    ): ParsedIcsEvent? {
        val status = props["STATUS"]?.firstOrNull()?.value?.trim()?.uppercase(Locale.US)
        if (status == "CANCELLED") return null

        val dtStartProp = props["DTSTART"]?.firstOrNull() ?: return null
        val startParsed = parseDateTimeValue(dtStartProp, calendarTz, targetZone) ?: return null

        val dtEndProp = props["DTEND"]?.firstOrNull()
        val durationProp = props["DURATION"]?.firstOrNull()

        val (endDate, endTimeMinutes) = when {
            dtEndProp != null -> {
                val endParsed = parseDateTimeValue(dtEndProp, calendarTz, targetZone)
                if (endParsed != null) {
                    if (startParsed.isAllDay) {
                        // RFC 5545 all-day DTEND is exclusive
                        val inclusiveEnd = endParsed.date.minusDays(1)
                        val clampedEnd =
                            if (inclusiveEnd.isBefore(startParsed.date)) startParsed.date else inclusiveEnd
                        clampedEnd to null
                    } else {
                        val endDateTime = endParsed.zonedDateTime
                        val startDateTime = startParsed.zonedDateTime
                        if (endDateTime != null && startDateTime != null &&
                            endDateTime.toLocalTime().hour == 0 &&
                            endDateTime.toLocalTime().minute == 0 &&
                            endDateTime.toLocalDate() == startDateTime.toLocalDate().plusDays(1)
                        ) {
                            startParsed.date to (24 * 60 - 1)
                        } else {
                            val clampedDate =
                                if (endParsed.date.isBefore(startParsed.date)) startParsed.date else endParsed.date
                            clampedDate to endParsed.timeMinutes
                        }
                    }
                } else {
                    startParsed.date to startParsed.timeMinutes
                }
            }

            durationProp != null -> {
                val dur = parseDuration(durationProp.value.trim())
                if (dur != null && !startParsed.isAllDay && startParsed.zonedDateTime != null) {
                    val endZdt = startParsed.zonedDateTime.plus(dur)
                    endZdt.toLocalDate() to (endZdt.hour * 60 + endZdt.minute)
                } else if (dur != null && startParsed.isAllDay) {
                    val days = dur.toDays().coerceAtLeast(1)
                    startParsed.date.plusDays(days - 1) to null
                } else {
                    startParsed.date to startParsed.timeMinutes
                }
            }

            else -> startParsed.date to startParsed.timeMinutes
        }

        val summary = props["SUMMARY"]?.firstOrNull()?.value
            ?.let { unescapeText(it).trim() }
            ?.ifBlank { null }
            ?: "Untitled Task"

        val description = props["DESCRIPTION"]?.firstOrNull()?.value
            ?.let { unescapeText(it).trim() }
            .orEmpty()

        val location = props["LOCATION"]?.firstOrNull()?.value
            ?.let { unescapeText(it).trim() }
            ?.ifBlank { null }

        val uid = props["UID"]?.firstOrNull()?.value?.trim()
            ?.ifBlank { null }
            ?: "${startParsed.date}-${summary.hashCode()}"

        val rrule = props["RRULE"]?.firstOrNull()?.value?.trim()?.ifBlank { null }

        val exdates = mutableListOf<LocalDate>()
        props["EXDATE"]?.forEach { exProp ->
            val rawValues = exProp.value.split(',')
            for (rawVal in rawValues) {
                val trimmed = rawVal.trim()
                if (trimmed.isNotEmpty()) {
                    parseDateTimeValue(
                        PropertyLine("EXDATE", exProp.params, trimmed),
                        calendarTz,
                        targetZone
                    )?.let { exdates.add(it.date) }
                }
            }
        }

        return ParsedIcsEvent(
            uid = uid,
            title = summary,
            description = description,
            location = location,
            startDate = startParsed.date,
            endDate = endDate,
            startTimeMinutes = if (startParsed.isAllDay) null else startParsed.timeMinutes,
            endTimeMinutes = if (startParsed.isAllDay) null else endTimeMinutes,
            isAllDay = startParsed.isAllDay,
            rrule = rrule,
            exdates = exdates
        )
    }

    private data class ParsedDateTime(
        val date: LocalDate,
        val timeMinutes: Int?,
        val isAllDay: Boolean,
        val zonedDateTime: ZonedDateTime?
    )

    private fun parseDateTimeValue(
        prop: PropertyLine,
        calendarTz: String?,
        targetZone: ZoneId
    ): ParsedDateTime? {
        val raw = prop.value.trim()
        val valueType = prop.params["VALUE"]?.uppercase(Locale.US)

        if (valueType == "DATE" || (raw.length == 8 && raw.all { it.isDigit() })) {
            val date = runCatching { LocalDate.parse(raw.take(8), basicDateFormatter) }.getOrNull()
                ?: return null
            return ParsedDateTime(
                date = date,
                timeMinutes = null,
                isAllDay = true,
                zonedDateTime = null
            )
        }

        val isUtc = raw.endsWith("Z", ignoreCase = true)
        val clean = raw.removeSuffix("Z").removeSuffix("z")
        val localDateTime = runCatching {
            LocalDateTime.parse(clean, basicDateTimeFormatter)
        }.getOrNull() ?: return null

        val sourceZone: ZoneId = when {
            isUtc -> ZoneOffset.UTC
            prop.params["TZID"] != null -> resolveZoneId(prop.params["TZID"]!!, targetZone)
            calendarTz != null -> resolveZoneId(calendarTz, targetZone)
            else -> targetZone
        }

        val targetZdt = localDateTime.atZone(sourceZone).withZoneSameInstant(targetZone)
        return ParsedDateTime(
            date = targetZdt.toLocalDate(),
            timeMinutes = targetZdt.hour * 60 + targetZdt.minute,
            isAllDay = false,
            zonedDateTime = targetZdt
        )
    }

    private fun resolveZoneId(rawTz: String, fallback: ZoneId): ZoneId {
        val trimmed = rawTz.trim()
        val mapped = commonTzAliases[trimmed] ?: trimmed
        return runCatching { ZoneId.of(mapped) }.getOrDefault(fallback)
    }

    private fun parseDuration(raw: String): Duration? {
        // Basic ISO-8601 duration e.g. PT1H15M, P1D
        return runCatching { Duration.parse(raw) }.getOrNull()
    }
}

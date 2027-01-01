package com.example.data

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

object HomeDisplayHelpers {

    private val HIJRI_MONTH_NUMBERS = mapOf(
        "muharram" to 1,
        "safar" to 2,
        "rabi' al-awwal" to 3,
        "rabi' al-thani" to 4,
        "jumada al-ula" to 5,
        "jumada al-akhirah" to 6,
        "rajab" to 7,
        "sha'ban" to 8,
        "ramadan" to 9,
        "shawwal" to 10,
        "dhu al-qi'dah" to 11,
        "dhu al-hijjah" to 12
    )

    private val TIME_12_FORMATTER = DateTimeFormatter.ofPattern("h:mm a", Locale.US)
    private val TIME_24_FORMATTER = DateTimeFormatter.ofPattern("HH:mm", Locale.US)
    private val SHORT_DATE_FORMATTER = DateTimeFormatter.ofPattern("MMM d", Locale.US)

    /**
     * Returns a concise, respectful greeting aligned with the user's local hour.
     */
    fun greetingForHour(
        hourOfDay: Int,
        userName: String,
        arabicEnabled: Boolean = false
    ): String {
        val safeHour = ((hourOfDay % 24) + 24) % 24
        val name = userName.trim().ifBlank { "Traveler" }
        return if (arabicEnabled) {
            val prefix = when (safeHour) {
                in 4..11 -> "صَبَاحُ الْخَيْرِ"
                in 12..16 -> "السَّلَامُ عَلَيْكُمْ"
                in 17..20 -> "مَسَاءُ الْخَيْرِ"
                else -> "لَيْلَةٌ طَيِّبَةٌ"
            }
            "$prefix · $name"
        } else {
            val prefix = when (safeHour) {
                in 4..11 -> "Good morning"
                in 12..16 -> "Good afternoon"
                in 17..20 -> "Good evening"
                else -> "Good night"
            }
            "$prefix, $name"
        }
    }

    /**
     * Parses a Hijri event date string such as "10 Muharram" or "9 Dhu al-Hijjah"
     * into a (monthNumber, dayOfMonth) pair.
     */
    fun parseEventMonthDay(hijriDateLabel: String): Pair<Int, Int>? {
        val trimmed = hijriDateLabel.trim()
        val firstSpace = trimmed.indexOf(' ')
        if (firstSpace <= 0) return null
        val day = trimmed.substring(0, firstSpace).toIntOrNull()?.takeIf { it in 1..30 } ?: return null
        val monthName = trimmed.substring(firstSpace + 1).trim().lowercase(Locale.US)
        val month = HIJRI_MONTH_NUMBERS[monthName] ?: return null
        return month to day
    }

    /**
     * Returns the Islamic event falling exactly on [hijri], if one exists in [events].
     */
    fun findMatchingIslamicEvent(
        hijri: HijriDateInfo,
        events: List<IslamicEvent> = IslamicData.islamicEvents
    ): IslamicEvent? {
        return events.firstOrNull { event ->
            val parsed = parseEventMonthDay(event.hijriDate) ?: return@firstOrNull false
            parsed.first == hijri.month && parsed.second == hijri.day
        }
    }

    /**
     * Returns the next upcoming Islamic event relative to [hijri] (strictly after today).
     */
    fun findUpcomingIslamicEvent(
        hijri: HijriDateInfo,
        events: List<IslamicEvent> = IslamicData.islamicEvents
    ): IslamicEvent? {
        if (events.isEmpty()) return null
        val todayOrdinal = ((hijri.month - 1).coerceIn(0, 11)) * 30 + hijri.day.coerceIn(1, 30)
        return events.mapNotNull { event ->
            val parsed = parseEventMonthDay(event.hijriDate) ?: return@mapNotNull null
            val eventOrdinal = (parsed.first - 1) * 30 + parsed.second
            var delta = eventOrdinal - todayOrdinal
            if (delta <= 0) delta += 360
            delta to event
        }.minByOrNull { it.first }?.second
    }

    /**
     * Formats a persisted update timestamp relative to [nowMillis] in [timezoneId].
     */
    fun formatLastUpdated(
        timestampMillis: Long,
        nowMillis: Long,
        timezoneId: String,
        use24Hour: Boolean
    ): String {
        val zoneId = runCatching {
            if (timezoneId.isNotBlank()) ZoneId.of(timezoneId) else ZoneId.systemDefault()
        }.getOrElse { ZoneId.systemDefault() }
        val updatedZoned = Instant.ofEpochMilli(timestampMillis).atZone(zoneId)
        val today: LocalDate = Instant.ofEpochMilli(nowMillis).atZone(zoneId).toLocalDate()
        val updatedDate = updatedZoned.toLocalDate()
        val timeText = updatedZoned.format(if (use24Hour) TIME_24_FORMATTER else TIME_12_FORMATTER)
        return when (updatedDate) {
            today -> "Updated $timeText"
            today.minusDays(1) -> "Updated yesterday, $timeText"
            else -> "Updated ${updatedZoned.format(SHORT_DATE_FORMATTER)}, $timeText"
        }
    }
}

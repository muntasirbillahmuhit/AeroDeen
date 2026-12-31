package com.example.data

import java.util.Date
import java.util.TimeZone

object PrayerTimeResolver {
    fun resolve(
        prayerTimesRepo: PrayerTimesRepository,
        settings: UserSettings,
        date: Date,
        altitudeMeters: Double
    ): Pair<PrayerTimeData, HijriDateInfo> {
        val tzId = settings.timezone.ifBlank { TimeZone.getDefault().id }
        if (settings.hasCoordinates) {
            val cached = prayerTimesRepo.getCachedDay(settings, date)
            if (cached != null) {
                val mapped = AladhanMapper.toPrayerTimeData(
                    cached = cached,
                    settings = settings,
                    date = date,
                    displayTimezoneOverride = tzId
                )
                if (mapped != null) return mapped
            }
        }
        val tz = TimeZone.getTimeZone(tzId)
        return PrayerCalculator.getPrayerTimes(settings, date, altitudeMeters) to
            PrayerCalculator.gregorianToHijri(date, timeZone = tz)
    }
}

package com.example

import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import com.example.alerts.PrayerAlarmReceiver
import com.example.alerts.PrayerAlarmScheduler
import com.example.data.AladhanMapper
import com.example.data.CachedPrayerDay
import com.example.data.PrayerTimesRepository
import com.example.data.PreferencesRepository
import com.example.data.UserSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate
import java.util.Calendar
import java.util.Date
import java.util.TimeZone

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AeroDeenFixesTest {

    private lateinit var context: Context
    private lateinit var prefsRepo: PreferencesRepository
    private lateinit var prayerTimesRepo: PrayerTimesRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("aerodeen_prefs", Context.MODE_PRIVATE).edit().clear().commit()
        prefsRepo = PreferencesRepository(context)
        prayerTimesRepo = PrayerTimesRepository(context)
        prayerTimesRepo.clearCache()
    }

    @Test
    fun `alarm scheduler uses cached api prayer times when repository provided`() {
        val tz = TimeZone.getTimeZone("UTC")
        val settings = UserSettings(
            location = "Dhaka",
            latitude = 23.8103,
            longitude = 90.4125,
            hasCoordinates = true,
            timezone = "UTC",
            calculationMethod = "Muslim World League",
            madhab = "Shafi",
            prayerAlertsEnabled = true,
            enabledPrayerAlerts = setOf("Fajr"),
            reminderLeadMinutes = 0,
            use24HourFormat = true
        )
        val nowMillis = Calendar.getInstance(tz).apply {
            set(2026, Calendar.MAY, 10, 1, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val today = Date(nowMillis)
        val params = AladhanMapper.buildQueryParams(settings, today)

        val cached = CachedPrayerDay(
            dateKey = params.dateDdMmYyyy,
            fajr24 = "04:42",
            sunrise24 = "05:55",
            dhuhr24 = "12:15",
            asr24 = "15:40",
            maghrib24 = "18:35",
            isha24 = "19:50",
            timezone = "UTC",
            methodName = "Muslim World League",
            fetchedAtMillis = nowMillis,
            isFromLiveSession = true
        )
        prayerTimesRepo.putCachedDayForTestOrSync(params.cacheKey, cached)

        val fallbackAlarms = PrayerAlarmScheduler.computeUpcomingAlarms(
            settings = settings,
            nowMillis = nowMillis,
            altitudeMeters = 0.0
        )
        val resolvedAlarms = PrayerAlarmScheduler.computeUpcomingAlarms(
            settings = settings,
            nowMillis = nowMillis,
            altitudeMeters = 0.0,
            prayerTimesRepo = prayerTimesRepo
        )

        val fallbackFajr = fallbackAlarms.first { it.prayerName == "Fajr" }
        val resolvedFajr = resolvedAlarms.first { it.prayerName == "Fajr" }

        assertEquals("04:42", resolvedFajr.prayerTimeText)
        assertNotEquals(fallbackFajr.prayerTimeText, resolvedFajr.prayerTimeText)
    }

    @Test
    fun `altitude persists across PreferencesRepository instances`() {
        prefsRepo.saveAltitudeMeters(142.75)
        val reloadedRepo = PreferencesRepository(context)
        assertEquals(142.75, reloadedRepo.loadAltitudeMeters(), 0.001)
    }

    @Test
    fun `streak starts at 0, continues past 30 days, and resets after missed day`() {
        val today = LocalDate.of(2026, 6, 15)
        assertEquals(0, prefsRepo.loadStreak(today))

        // Completing all 5 prayers on day 1 starts streak at 1
        listOf("Fajr", "Dhuhr", "Asr", "Maghrib", "Isha").forEach { prayer ->
            prefsRepo.setPrayerChecked(prayer, true, today)
        }
        assertEquals(1, prefsRepo.loadStreak(today))

        // Toggling one prayer off and back on same day keeps streak at 1
        prefsRepo.setPrayerChecked("Fajr", false, today)
        prefsRepo.setPrayerChecked("Fajr", true, today)
        assertEquals(1, prefsRepo.loadStreak(today))

        // Continuing a streak > 30 days (not capped at 30-day history window)
        val yesterday = today.minusDays(1)
        val prefs = context.getSharedPreferences("aerodeen_prefs", Context.MODE_PRIVATE)
        prefs.edit()
            .putInt("tracker_streak", 45)
            .putString("tracker_streak_date", yesterday.toString())
            .putString("tracker_date", today.toString())
            .putBoolean("tracker_Fajr", true)
            .putBoolean("tracker_Dhuhr", true)
            .putBoolean("tracker_Asr", true)
            .putBoolean("tracker_Maghrib", true)
            .putBoolean("tracker_Isha", false)
            .commit()

        assertEquals(45, prefsRepo.loadStreak(today))
        val continued = prefsRepo.setPrayerChecked("Isha", true, today)
        assertEquals(46, continued.streakDays)

        // Missed day resets effective streak to 0, and next full day starts at 1
        val afterGap = today.plusDays(2)
        assertEquals(0, prefsRepo.loadStreak(afterGap))
        listOf("Fajr", "Dhuhr", "Asr", "Maghrib", "Isha").forEach { prayer ->
            prefsRepo.setPrayerChecked(prayer, true, afterGap)
        }
        assertEquals(1, prefsRepo.loadStreak(afterGap))
    }

    @Test
    fun `mark prayed broadcast updates streak when completing fifth prayer`() {
        val today = LocalDate.now(TimeZone.getDefault().toZoneId())
        listOf("Fajr", "Dhuhr", "Asr", "Maghrib").forEach { prayer ->
            prefsRepo.setPrayerChecked(prayer, true, today)
        }
        assertEquals(0, prefsRepo.loadStreak(today))

        val intent = Intent(context, PrayerAlarmReceiver::class.java).apply {
            action = PrayerAlarmReceiver.ACTION_MARK_PRAYED
            putExtra(PrayerAlarmScheduler.EXTRA_PRAYER_NAME, "Isha")
        }
        PrayerAlarmReceiver().onReceive(context, intent)

        assertEquals(1, prefsRepo.loadStreak(today))
        assertEquals(true, prefsRepo.loadPrayerTrackerForToday()["Isha"])
    }
}

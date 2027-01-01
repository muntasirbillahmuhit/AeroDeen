package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.AeroDeenUiState
import com.example.data.ClockTickState
import com.example.data.DateFormatOption
import com.example.data.HomeDisplayHelpers
import com.example.data.IslamicData
import com.example.data.PrayerScheduleDayState
import com.example.data.PrayerTimeSource
import com.example.ui.designsystem.*
import com.example.ui.theme.AeroDeenThemeTokens
import com.example.ui.theme.AeroDeenTypography
import kotlinx.coroutines.flow.StateFlow
import java.util.Calendar
import java.util.TimeZone

private val PRAYER_ARABIC_NAMES = mapOf(
    "Fajr" to "الفجر",
    "Dhuhr" to "الظهر",
    "Asr" to "العصر",
    "Maghrib" to "المغرب",
    "Isha" to "العشاء"
)

private val OBLIGATORY_PRAYER_NAMES = listOf("Fajr", "Dhuhr", "Asr", "Maghrib", "Isha")

private fun prayerIconFor(name: String): ImageVector = when (name) {
    "Fajr" -> AeroDeenIcons.Fajr
    "Dhuhr" -> AeroDeenIcons.Dhuhr
    "Asr" -> AeroDeenIcons.Asr
    "Maghrib" -> AeroDeenIcons.Maghrib
    else -> AeroDeenIcons.Isha
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    uiState: AeroDeenUiState,
    onNavigateTab: (String) -> Unit,
    onTogglePrayer: (String) -> Unit,
    onToggleTheme: () -> Unit,
    clockStateFlow: StateFlow<ClockTickState>? = null,
    onOpenPrayerSettings: () -> Unit = { onNavigateTab("settings") },
    onRefreshPrayerTimes: () -> Unit = {},
    onResumeLastPlayed: () -> Unit = {},
    resumeSurahName: String? = null,
    resumeSurahTotalAyahs: Int? = null,
    scheduleDayState: PrayerScheduleDayState? = null,
    onSelectScheduleDayOffset: (Int) -> Unit = {},
    onRefreshScheduleDay: (Int) -> Unit = {},
    surahCount: Int = IslamicData.sampleSurahs.size
) {
    val tokens = AeroDeenThemeTokens.colors
    var showFullScheduleDialog by remember { mutableStateOf(false) }

    val defaultSelectedPrayer = remember(uiState.currentPrayerName, uiState.nextPrayer.name) {
        OBLIGATORY_PRAYER_NAMES.firstOrNull { it.equals(uiState.currentPrayerName, ignoreCase = true) }
            ?: OBLIGATORY_PRAYER_NAMES.firstOrNull { it.equals(uiState.nextPrayer.name, ignoreCase = true) }
            ?: "Fajr"
    }
    var selectedPrayerName by remember(defaultSelectedPrayer) { mutableStateOf(defaultSelectedPrayer) }

    val dayOfYear = remember(uiState.gregorianDateText, uiState.prayerTimes.timezone) {
        val tz = if (uiState.prayerTimes.timezone.isNotBlank()) {
            TimeZone.getTimeZone(uiState.prayerTimes.timezone)
        } else {
            TimeZone.getDefault()
        }
        Calendar.getInstance(tz).get(Calendar.DAY_OF_YEAR)
    }
    val featuredAyah = remember(dayOfYear) {
        val fatihah = IslamicData.sampleSurahs.first()
        val ayahs = fatihah.ayahs
        ayahs[dayOfYear % ayahs.size] to fatihah
    }
    val featuredHadith = remember(dayOfYear) {
        IslamicData.sampleHadiths[dayOfYear % IslamicData.sampleHadiths.size]
    }
    val todayEvent = remember(uiState.hijriDate.month, uiState.hijriDate.day) {
        HomeDisplayHelpers.findMatchingIslamicEvent(uiState.hijriDate)
    }
    val upcomingEvent = remember(uiState.hijriDate.month, uiState.hijriDate.day, todayEvent) {
        if (todayEvent != null) null else HomeDisplayHelpers.findUpcomingIslamicEvent(uiState.hijriDate)
    }
    val arabicGreetingEnabled = uiState.settings.arabicLabelsEnabled ||
        uiState.settings.appLanguage.contains("Bilingual")

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("home_screen"),
        contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Header
        item(key = "home_header") {
            HomeHeader(
                userName = uiState.settings.userName,
                arabicGreetingEnabled = arabicGreetingEnabled,
                clockStateFlow = clockStateFlow,
                timezoneId = uiState.prayerTimes.timezone,
                onToggleTheme = onToggleTheme
            )
        }

        // 2. Unified Hero Card (Next prayer name, dot-matrix countdown, prayer time, Gregorian & Hijri dates)
        item(key = "home_hero_card") {
            AeroDeenCard(
                highlighted = true,
                onClick = { showFullScheduleDialog = true },
                cornerRadius = 20.dp,
                contentPadding = PaddingValues(18.dp),
                modifier = Modifier.testTag("home_next_prayer_card")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(tokens.signalRed)
                        )
                        val nextLabel = buildString {
                            append("Next: ${uiState.nextPrayer.name}")
                            if (uiState.currentPrayerName.isNotBlank() &&
                                !uiState.currentPrayerName.equals(uiState.nextPrayer.name, ignoreCase = true)
                            ) {
                                append(" · Now ${uiState.currentPrayerName}")
                            }
                        }
                        AnimatedContent(
                            targetState = nextLabel,
                            transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(140)) },
                            label = "nextPrayerLabel"
                        ) { label ->
                            Text(
                                text = label,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    AnimatedContent(
                        targetState = uiState.nextPrayer.time,
                        transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(140)) },
                        label = "nextPrayerTime"
                    ) { time ->
                        Text(
                            text = time,
                            style = AeroDeenTypography.monoTabular.copy(
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = tokens.signalRed,
                            maxLines = 1
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                NextPrayerCountdownReadout(
                    clockStateFlow = clockStateFlow,
                    fallbackCountdown = uiState.nextPrayer.countdown,
                    fallbackProgress = uiState.nextPrayer.progressFraction
                )

                Spacer(modifier = Modifier.height(12.dp))
                DotMatrixDivider()
                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val primaryDate = when (uiState.settings.dateFormat) {
                        DateFormatOption.GREGORIAN_FIRST -> uiState.gregorianDateText
                        DateFormatOption.HIJRI_FIRST, DateFormatOption.DUAL -> uiState.hijriDate.formatted
                    }
                    val secondaryDate = when (uiState.settings.dateFormat) {
                        DateFormatOption.GREGORIAN_FIRST -> uiState.hijriDate.formatted
                        DateFormatOption.HIJRI_FIRST -> "${uiState.hijriDate.monthNameArabic} · ${uiState.gregorianDateText}"
                        DateFormatOption.DUAL -> uiState.gregorianDateText
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = primaryDate,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = if (uiState.settings.arabicLabelsEnabled && uiState.settings.dateFormat == DateFormatOption.DUAL) {
                                "${uiState.hijriDate.monthNameArabic} · $secondaryDate"
                            } else {
                                secondaryDate
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.textMuted,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (uiState.hijriDate.isSacred || uiState.hijriDate.isBlessed) {
                        Spacer(modifier = Modifier.width(8.dp))
                        DotMatrixBadge(
                            text = if (uiState.hijriDate.isBlessed) "Ramadan" else "Sacred month",
                            accentRed = true
                        )
                    }
                }

                val displayEvent = todayEvent ?: upcomingEvent
                if (displayEvent != null) {
                    val isTodayEvent = todayEvent != null
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                if (isTodayEvent) tokens.signalRedContainer
                                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                            )
                            .border(
                                1.dp,
                                if (isTodayEvent) tokens.signalRed.copy(alpha = 0.4f) else tokens.borderSubtle,
                                RoundedCornerShape(10.dp)
                            )
                            .padding(horizontal = 10.dp, vertical = 7.dp)
                            .testTag("home_islamic_event_row"),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val eventPrefix = stringResource(
                            if (isTodayEvent) R.string.home_today_event_prefix
                            else R.string.home_upcoming_prefix
                        )
                        Text(
                            text = "$eventPrefix: ${displayEvent.title}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                            color = if (isTodayEvent) tokens.signalRed else MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = displayEvent.hijriDate,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isTodayEvent) tokens.signalRed else tokens.textMuted,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // 3. Five-prayer strip with icons, checkmarks, explicit Mark prayed / Undo action, and sync metadata
        item(key = "home_prayer_strip") {
            val prayers = listOf(
                "Fajr" to uiState.prayerTimes.fajr,
                "Dhuhr" to uiState.prayerTimes.dhuhr,
                "Asr" to uiState.prayerTimes.asr,
                "Maghrib" to uiState.prayerTimes.maghrib,
                "Isha" to uiState.prayerTimes.isha
            )
            val selectedCompleted = uiState.prayerChecked[selectedPrayerName] == true
            val selectedTime = prayers.firstOrNull { it.first == selectedPrayerName }?.second.orEmpty()

            AeroDeenCard(
                cornerRadius = 18.dp,
                contentPadding = PaddingValues(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Today's prayers",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Sunrise ${uiState.prayerTimes.sunrise}",
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.textMuted,
                        maxLines = 1
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    prayers.forEach { (name, time) ->
                        val isNext = uiState.nextPrayer.name.equals(name, ignoreCase = true)
                        val isCurrent = !isNext && uiState.currentPrayerName.equals(name, ignoreCase = true)
                        val isCompleted = uiState.prayerChecked[name] == true
                        val isSelected = selectedPrayerName.equals(name, ignoreCase = true)
                        PrayerStripCell(
                            name = name,
                            arabicLabel = if (uiState.settings.arabicLabelsEnabled) PRAYER_ARABIC_NAMES[name] else null,
                            time = time,
                            icon = prayerIconFor(name),
                            isNext = isNext,
                            isCurrent = isCurrent,
                            isCompleted = isCompleted,
                            isSelected = isSelected,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            onClick = { selectedPrayerName = name }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Explicit Mark prayed / Undo action bar for selected prayer
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
                        .border(1.dp, tokens.borderSubtle, RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "$selectedPrayerName · $selectedTime",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val statusColor by animateColorAsState(
                            targetValue = if (selectedCompleted) tokens.signalRed else tokens.textMuted,
                            animationSpec = tween(180),
                            label = "prayerStatusColor"
                        )
                        AnimatedContent(
                            targetState = selectedCompleted,
                            transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) },
                            label = "prayerStatusLabel"
                        ) { completed ->
                            Text(
                                text = stringResource(
                                    if (completed) R.string.home_prayer_completed_status
                                    else R.string.home_prayer_not_completed_status
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = statusColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    AeroDeenButton(
                        text = if (selectedCompleted) {
                            stringResource(R.string.home_prayer_undo)
                        } else {
                            stringResource(R.string.home_prayer_mark_prayed)
                        },
                        onClick = { onTogglePrayer(selectedPrayerName) },
                        style = if (selectedCompleted) AeroDeenButtonStyle.OUTLINED else AeroDeenButtonStyle.ACCENT_RED,
                        leadingIcon = if (selectedCompleted) null else AeroDeenIcons.Check,
                        testTag = "home_prayer_toggle_button"
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                DotMatrixDivider()
                Spacer(modifier = Modifier.height(8.dp))

                val methodLabel = uiState.prayerTimes.calculationMethod.ifBlank {
                    uiState.settings.calculationMethod
                }
                val sourceText = if (uiState.isSyncingPrayerTimes) {
                    stringResource(R.string.prayer_source_syncing)
                } else {
                    prayerSourceLabel(uiState.prayerTimes.source)
                }
                val lastUpdatedText = remember(
                    uiState.lastPrayerSyncMillis,
                    uiState.gregorianDateText,
                    uiState.prayerTimes.timezone,
                    uiState.settings.use24HourFormat,
                    uiState.prayerTimes.source
                ) {
                    val ts = uiState.lastPrayerSyncMillis
                    if (ts != null && uiState.prayerTimes.source != PrayerTimeSource.API_LIVE) {
                        HomeDisplayHelpers.formatLastUpdated(
                            timestampMillis = ts,
                            nowMillis = System.currentTimeMillis(),
                            timezoneId = uiState.prayerTimes.timezone,
                            use24Hour = uiState.settings.use24HourFormat
                        )
                    } else {
                        null
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "$methodLabel · ${uiState.settings.madhab}",
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.textMuted,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = sourceText,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = if (uiState.prayerTimes.source == PrayerTimeSource.API_LIVE && !uiState.isSyncingPrayerTimes) {
                                    tokens.signalRed
                                } else {
                                    tokens.textMuted
                                },
                                maxLines = 1,
                                modifier = Modifier.testTag("home_prayer_source_label")
                            )
                            if (lastUpdatedText != null && !uiState.isSyncingPrayerTimes) {
                                Text(
                                    text = "· $lastUpdatedText",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tokens.textMuted,
                                    maxLines = 1,
                                    modifier = Modifier.testTag("home_prayer_last_updated")
                                )
                            }
                            if (uiState.prayerTimes.isHighLatitudeAdjusted) {
                                Text(
                                    text = "· ${stringResource(R.string.home_high_latitude)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tokens.signalRed,
                                    maxLines = 1
                                )
                            }
                        }
                        if (!uiState.prayerSyncStatusNote.isNullOrBlank()) {
                            Text(
                                text = uiState.prayerSyncStatusNote,
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.textMuted,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        } else if (!uiState.locationError.isNullOrBlank()) {
                            Text(
                                text = uiState.locationError,
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.signalRed,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable(onClick = onRefreshPrayerTimes)
                                    .testTag("home_prayer_location_hint")
                            )
                        } else if (!uiState.settings.hasCoordinates) {
                            Text(
                                text = if (uiState.isLocating) {
                                    stringResource(R.string.location_finding_status)
                                } else {
                                    stringResource(R.string.prayer_location_needed)
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (uiState.isLocating) tokens.textMuted else tokens.signalRed,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable(enabled = !uiState.isLocating, onClick = onRefreshPrayerTimes)
                                    .testTag("home_prayer_location_hint")
                            )
                        }
                    }
                    val isBusy = uiState.isSyncingPrayerTimes || uiState.isLocating
                    IconButton(
                        onClick = onRefreshPrayerTimes,
                        enabled = !isBusy,
                        modifier = Modifier.testTag("home_refresh_prayers_button")
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = tokens.signalRed
                            )
                        } else {
                            Icon(
                                imageVector = AeroDeenIcons.Refresh,
                                contentDescription = stringResource(R.string.prayer_refresh_desc),
                                tint = if (uiState.settings.hasCoordinates) tokens.textMuted else tokens.signalRed,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }

        // 4. Continue listening card (shown ONLY when uiState.lastPlayedBookmark exists)
        val bookmark = uiState.lastPlayedBookmark
        if (bookmark != null) {
            item(key = "home_continue_listening") {
                val surahTitle = resumeSurahName
                    ?: IslamicData.sampleSurahs.firstOrNull { it.number == bookmark.surahNumber }?.englishName
                    ?: "Surah ${bookmark.surahNumber}"
                val ayahLabel = if (resumeSurahTotalAyahs != null && resumeSurahTotalAyahs > 0) {
                    "Ayah ${bookmark.ayahInSurah} of $resumeSurahTotalAyahs"
                } else {
                    "Ayah ${bookmark.ayahInSurah}"
                }
                AeroDeenCard(
                    accentBorder = true,
                    onClick = onResumeLastPlayed,
                    cornerRadius = 18.dp,
                    contentPadding = PaddingValues(16.dp),
                    modifier = Modifier.testTag("home_continue_listening_card")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(tokens.signalRedContainer)
                                    .border(1.dp, tokens.signalRed.copy(alpha = 0.4f), RoundedCornerShape(12.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = AeroDeenIcons.Headphones,
                                    contentDescription = null,
                                    tint = tokens.signalRed,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.home_continue_listening),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tokens.signalRed,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = surahTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = ayahLabel,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tokens.textMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable(onClick = onResumeLastPlayed),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(tokens.signalRed),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = AeroDeenIcons.Play,
                                    contentDescription = "Resume $surahTitle",
                                    tint = MaterialTheme.colorScheme.onSecondary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // 5. Four tools (Tasbeeh, Duas, Hadith, Tracker) plus "See all"
        item(key = "home_tools_section") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.home_tools_title),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Row(
                        modifier = Modifier
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onNavigateTab("tools") }
                            .padding(horizontal = 8.dp)
                            .testTag("home_tools_see_all"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.home_tools_see_all),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = tokens.signalRed
                        )
                        Icon(
                            imageVector = AeroDeenIcons.ChevronRight,
                            contentDescription = null,
                            tint = tokens.signalRed,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AeroDeenToolCard(
                        title = "Tasbeeh",
                        subtitle = "${uiState.tasbeehCount}/${uiState.tasbeehTarget}",
                        icon = AeroDeenIcons.Tasbeeh,
                        accentIcon = true,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        testTag = "tile_tasbeeh",
                        onClick = { onNavigateTab("tasbeeh") }
                    )
                    AeroDeenToolCard(
                        title = "Duas",
                        subtitle = "${IslamicData.sampleDuas.size} supplications",
                        icon = AeroDeenIcons.Dua,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        testTag = "tile_duas",
                        onClick = { onNavigateTab("duas") }
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AeroDeenToolCard(
                        title = "Hadith",
                        subtitle = "${IslamicData.sampleHadiths.size} narrations",
                        icon = AeroDeenIcons.Hadith,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        testTag = "tile_hadith",
                        onClick = { onNavigateTab("hadith") }
                    )
                    AeroDeenToolCard(
                        title = "Tracker",
                        subtitle = "${uiState.completedPrayersCount}/5 · ${uiState.streakDays}d streak",
                        icon = AeroDeenIcons.Tracker,
                        accentIcon = uiState.completedPrayersCount == 5,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        testTag = "tile_tracker",
                        onClick = { onNavigateTab("tracker") }
                    )
                }
            }
        }

        // 6a. Ayah of the day
        item(key = "home_ayah_of_day") {
            val (ayah, surah) = featuredAyah
            AeroDeenCard(
                onClick = { onNavigateTab("quran") },
                cornerRadius = 18.dp
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.home_ayah_of_day),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    DotMatrixBadge(text = "${surah.englishName} ${surah.number}:${ayah.numberInSurah}")
                }
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = ayah.text,
                    style = AeroDeenTypography.arabicAyahStyle(24),
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.End,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "\"${ayah.translation}\"",
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.textMuted
                )
            }
        }

        // 6b. Daily hadith
        item(key = "home_daily_hadith") {
            AeroDeenCard(
                onClick = { onNavigateTab("hadith") },
                cornerRadius = 18.dp
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.home_daily_hadith),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    DotMatrixBadge(text = featuredHadith.collection)
                }
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = featuredHadith.arabic,
                    style = MaterialTheme.typography.titleMedium.copy(lineHeight = 28.sp),
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.End,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "\"${featuredHadith.english}\"",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Narrated by ${featuredHadith.narrator} · ${featuredHadith.grade}",
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.textMuted
                )
            }
        }
    }

    LaunchedEffect(showFullScheduleDialog) {
        if (showFullScheduleDialog) {
            onSelectScheduleDayOffset(0)
        }
    }

    if (showFullScheduleDialog) {
        val activeSchedule = scheduleDayState ?: PrayerScheduleDayState(
            dayOffset = 0,
            prayerTimes = uiState.prayerTimes,
            hijriDate = uiState.hijriDate
        )
        DailyPrayerScheduleDialog(
            scheduleDay = activeSchedule,
            settings = uiState.settings,
            nextPrayerName = uiState.nextPrayer.name,
            currentPrayerName = uiState.currentPrayerName,
            onSelectDayOffset = onSelectScheduleDayOffset,
            onRefresh = { onRefreshScheduleDay(activeSchedule.dayOffset) },
            onOpenPrayerSettings = {
                showFullScheduleDialog = false
                onOpenPrayerSettings()
            },
            onOpenTracker = {
                showFullScheduleDialog = false
                onNavigateTab("tracker")
            },
            onDismiss = { showFullScheduleDialog = false }
        )
    }
}

@Composable
private fun HomeHeader(
    userName: String,
    arabicGreetingEnabled: Boolean,
    clockStateFlow: StateFlow<ClockTickState>?,
    timezoneId: String,
    onToggleTheme: () -> Unit
) {
    val tokens = AeroDeenThemeTokens.colors
    val clockState = clockStateFlow?.collectAsStateWithLifecycle()?.value
    val fallbackHour = remember(timezoneId) {
        val tz = if (timezoneId.isNotBlank()) TimeZone.getTimeZone(timezoneId) else TimeZone.getDefault()
        Calendar.getInstance(tz).get(Calendar.HOUR_OF_DAY)
    }
    val hourOfDay = clockState?.hourOfDay ?: fallbackHour
    val greetingText = remember(hourOfDay, userName, arabicGreetingEnabled) {
        HomeDisplayHelpers.greetingForHour(
            hourOfDay = hourOfDay,
            userName = userName,
            arabicEnabled = arabicGreetingEnabled
        )
    }

    val toggleInteraction = remember { MutableInteractionSource() }
    val togglePressed by toggleInteraction.collectIsPressedAsState()
    val toggleScale by animateFloatAsState(
        targetValue = if (togglePressed) 0.92f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "themeToggleScale"
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AeroDeenLogoMark(modifier = Modifier.size(32.dp), strokeWidthDp = 1.9f)
            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                AnimatedContent(
                    targetState = greetingText,
                    transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(150)) },
                    label = "homeGreetingTransition"
                ) { greeting ->
                    Text(
                        text = greeting,
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("home_greeting_text")
                    )
                }
            }
        }

        Spacer(modifier = Modifier.width(8.dp))
        Box(
            modifier = Modifier
                .size(48.dp)
                .scale(toggleScale)
                .clip(RoundedCornerShape(12.dp))
                .border(1.dp, tokens.borderSubtle, RoundedCornerShape(12.dp))
                .clickable(
                    interactionSource = toggleInteraction,
                    indication = androidx.compose.foundation.LocalIndication.current,
                    role = Role.Button,
                    onClick = onToggleTheme
                )
                .testTag("home_theme_toggle"),
            contentAlignment = Alignment.Center
        ) {
            AnimatedContent(
                targetState = tokens.isDark,
                transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) },
                label = "themeIconTransition"
            ) { isDark ->
                Icon(
                    imageVector = if (isDark) AeroDeenIcons.Light else AeroDeenIcons.Dark,
                    contentDescription = "Toggle theme",
                    tint = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun PrayerStripCell(
    name: String,
    arabicLabel: String?,
    time: String,
    icon: ImageVector,
    isNext: Boolean,
    isCurrent: Boolean,
    isCompleted: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = AeroDeenThemeTokens.colors
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.96f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "prayerCellScale"
    )
    val bgColor by animateColorAsState(
        targetValue = when {
            isNext -> tokens.signalRedContainer
            isSelected -> MaterialTheme.colorScheme.surfaceVariant
            else -> MaterialTheme.colorScheme.background
        },
        animationSpec = tween(180),
        label = "prayerCellBg"
    )
    val borderColor by animateColorAsState(
        targetValue = when {
            isSelected -> tokens.signalRed
            isNext -> tokens.signalRed.copy(alpha = 0.65f)
            isCurrent -> tokens.borderStrong
            else -> tokens.borderSubtle
        },
        animationSpec = tween(180),
        label = "prayerCellBorder"
    )
    val iconTint by animateColorAsState(
        targetValue = when {
            isCompleted || isNext -> tokens.signalRed
            isCurrent -> MaterialTheme.colorScheme.onBackground
            else -> tokens.textMuted
        },
        animationSpec = tween(180),
        label = "prayerCellTint"
    )
    val labelColor by animateColorAsState(
        targetValue = if (isNext || isSelected || isCurrent) MaterialTheme.colorScheme.onBackground else tokens.textMuted,
        animationSpec = tween(180),
        label = "prayerCellLabel"
    )

    val compactTime = time.replace(" AM", "a").replace(" PM", "p")
    val shortName = when (name) {
        "Maghrib" -> "Magh"
        else -> name
    }
    Column(
        modifier = modifier
            .scale(scale)
            .defaultMinSize(minWidth = 48.dp, minHeight = 80.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(bgColor)
            .border(
                width = if (isSelected) 1.5.dp else 1.dp,
                color = borderColor,
                shape = RoundedCornerShape(12.dp)
            )
            .semantics { selected = isSelected }
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.foundation.LocalIndication.current,
                role = Role.Button,
                onClick = onClick
            )
            .padding(vertical = 8.dp, horizontal = 2.dp)
            .testTag("home_prayer_cell_${name.lowercase()}"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically)
    ) {
        Box(
            modifier = Modifier.size(20.dp),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (isCompleted) AeroDeenIcons.Check else icon,
                contentDescription = if (isCompleted) "$name prayed" else name,
                tint = iconTint,
                modifier = Modifier.size(18.dp)
            )
        }
        Text(
            text = arabicLabel ?: shortName,
            style = MaterialTheme.typography.labelSmall,
            color = labelColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
        Text(
            text = compactTime,
            style = AeroDeenTypography.monoTabular.copy(fontSize = 12.sp),
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Clip,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun NextPrayerCountdownReadout(
    clockStateFlow: StateFlow<ClockTickState>?,
    fallbackCountdown: String,
    fallbackProgress: Float
) {
    val tokens = AeroDeenThemeTokens.colors
    val clockState = clockStateFlow?.collectAsStateWithLifecycle()?.value
    val rawCountdown = clockState?.nextPrayerCountdown ?: fallbackCountdown
    val countdown = rawCountdown.removePrefix("-").trim().ifBlank { "00:00:00" }
    val rawProgress = clockState?.nextPrayerProgressFraction ?: fallbackProgress
    val animatedProgress by animateFloatAsState(
        targetValue = rawProgress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 320),
        label = "nextPrayerProgress"
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom
    ) {
        Text(
            text = countdown,
            style = AeroDeenTypography.prayerCountdown,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier
                .weight(1f)
                .testTag("home_countdown_text"),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = "${stringResource(R.string.home_all_times)} →",
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = tokens.signalRed,
            maxLines = 1
        )
    }

    Spacer(modifier = Modifier.height(12.dp))
    DotMatrixProgressBar(progress = animatedProgress, segments = 22)
}

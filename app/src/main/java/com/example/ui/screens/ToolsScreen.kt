package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AeroDeenUiState
import com.example.data.IslamicData
import com.example.ui.designsystem.*
import com.example.ui.theme.AeroDeenThemeTokens

private data class ToolHubEntry(
    val id: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val accentIcon: Boolean = false
)

@Composable
private fun rememberReadToolEntries(): List<ToolHubEntry> = remember {
    listOf(
        ToolHubEntry("hadith", "Hadith", "${IslamicData.sampleHadiths.size} narrations", AeroDeenIcons.Hadith),
        ToolHubEntry("duas", "Duas", "${IslamicData.sampleDuas.size} supplications", AeroDeenIcons.Dua),
        ToolHubEntry("names", "99 Names", "${IslamicData.sampleAsma.size} attributes", AeroDeenIcons.Names)
    )
}

private fun practiceToolEntries(uiState: AeroDeenUiState): List<ToolHubEntry> = listOf(
    ToolHubEntry(
        id = "tasbeeh",
        title = "Tasbeeh",
        subtitle = "${uiState.tasbeehCount}/${uiState.tasbeehTarget} count",
        icon = AeroDeenIcons.Tasbeeh,
        accentIcon = true
    ),
    ToolHubEntry(
        id = "tracker",
        title = "Tracker",
        subtitle = "${uiState.completedPrayersCount}/5 · ${uiState.streakDays}d streak",
        icon = AeroDeenIcons.Tracker,
        accentIcon = uiState.completedPrayersCount == 5
    ),
    ToolHubEntry(
        id = "calculator",
        title = "Zakat",
        subtitle = "2.5% calculator",
        icon = AeroDeenIcons.Zakat
    )
)

@Composable
fun ToolsScreen(
    uiState: AeroDeenUiState,
    initialTool: String = "hub",
    onTogglePrayer: (String) -> Unit,
    onIncrementTasbeeh: () -> Unit,
    onResetTasbeeh: () -> Unit,
    onSelectTasbeehTarget: (Int) -> Unit,
    onSelectTasbeehPhrase: (Int) -> Unit,
    onExitToHome: (() -> Unit)? = null
) {
    var activeTool by remember(initialTool) { mutableStateOf(initialTool) }
    var showEventsDialog by remember { mutableStateOf(false) }
    val tokens = AeroDeenThemeTokens.colors

    if (activeTool != "hub") {
        BackHandler {
            if (initialTool != "hub" && onExitToHome != null) {
                onExitToHome()
            } else {
                activeTool = "hub"
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("tools_screen")
    ) {
        if (activeTool != "hub") {
            val title = when (activeTool) {
                "hadith" -> "Hadith Collections"
                "duas" -> "Daily Duas"
                "names" -> "99 Names of Allah"
                "tasbeeh" -> "Digital Tasbeeh"
                "tracker" -> "Prayer Tracker"
                "calculator" -> "Zakat Calculator"
                else -> "Tools"
            }
            val sub = when (activeTool) {
                "hadith" -> "Sunnah · Authentic books"
                "duas" -> "Supplications · Hisn al-Muslim"
                "names" -> "Asma ul Husna · 99 attributes"
                "tasbeeh" -> "Dhikr · Haptic counter"
                "tracker" -> "Worship · Daily checklist"
                "calculator" -> "Charity · Nisab 2.5%"
                else -> "Utilities"
            }
            AeroDeenTopBar(
                title = title,
                subtitle = sub,
                onBackClick = {
                    if (initialTool != "hub" && onExitToHome != null) {
                        onExitToHome()
                    } else {
                        activeTool = "hub"
                    }
                }
            )
        } else {
            AeroDeenTopBar(
                title = "Spiritual Tools",
                subtitle = "Read and practice",
                trailingAction = {
                    AeroDeenButton(
                        text = "Hijri Events",
                        onClick = { showEventsDialog = true },
                        style = AeroDeenButtonStyle.OUTLINED
                    )
                }
            )
        }

        when (activeTool) {
            "hadith" -> HadithCollectionView()
            "duas" -> DailyDuasView()
            "names" -> AsmaUlHusnaView()
            "tasbeeh" -> DigitalTasbeehView(
                uiState = uiState,
                onIncrement = onIncrementTasbeeh,
                onReset = onResetTasbeeh,
                onSelectTarget = onSelectTasbeehTarget,
                onSelectPhrase = onSelectTasbeehPhrase
            )
            "tracker" -> PrayerTrackerView(
                uiState = uiState,
                onTogglePrayer = onTogglePrayer
            )
            "calculator" -> ZakatCalculatorView()
            else -> {
                val readTitle = stringResource(R.string.tools_group_read)
                val practiceTitle = stringResource(R.string.tools_group_practice)
                val readEntries = rememberReadToolEntries()
                val practiceEntries = remember(
                    uiState.tasbeehCount,
                    uiState.tasbeehTarget,
                    uiState.completedPrayersCount,
                    uiState.streakDays
                ) {
                    practiceToolEntries(uiState)
                }
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("tools_hub_list"),
                    contentPadding = PaddingValues(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item(key = "group_read", span = { GridItemSpan(2) }) {
                        Text(
                            text = readTitle,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.padding(top = 4.dp, bottom = 2.dp)
                        )
                    }
                    items(readEntries, key = { it.id }) { entry ->
                        AeroDeenToolCard(
                            title = entry.title,
                            subtitle = entry.subtitle,
                            icon = entry.icon,
                            accentIcon = entry.accentIcon,
                            testTag = "hub_tool_${entry.id}",
                            onClick = { activeTool = entry.id }
                        )
                    }
                    item(key = "group_practice", span = { GridItemSpan(2) }) {
                        Text(
                            text = practiceTitle,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.padding(top = 12.dp, bottom = 2.dp)
                        )
                    }
                    items(practiceEntries, key = { it.id }) { entry ->
                        AeroDeenToolCard(
                            title = entry.title,
                            subtitle = entry.subtitle,
                            icon = entry.icon,
                            accentIcon = entry.accentIcon,
                            testTag = "hub_tool_${entry.id}",
                            onClick = { activeTool = entry.id }
                        )
                    }
                }
            }
        }
    }

    if (showEventsDialog) {
        AeroDeenDialog(
            title = "Islamic Calendar",
            subtitle = "Sacred dates · ${uiState.hijriDate.year} AH",
            onDismissRequest = { showEventsDialog = false }
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 300.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(
                    IslamicData.islamicEvents,
                    key = { "${it.hijriDate}_${it.title}" }
                ) { event ->
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = event.title,
                                style = MaterialTheme.typography.titleSmall,
                                modifier = Modifier.weight(1f),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            DotMatrixBadge(text = event.hijriDate, accentRed = event.isHoliday)
                        }
                        Text(
                            text = event.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.textMuted
                        )
                    }
                }
            }
        }
    }
}

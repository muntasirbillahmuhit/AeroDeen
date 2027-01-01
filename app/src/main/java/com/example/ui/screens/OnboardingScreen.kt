package com.example.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.designsystem.DotMatrixDivider
import com.example.ui.designsystem.AeroDeenButton
import com.example.ui.designsystem.AeroDeenButtonStyle
import com.example.ui.theme.AeroDeenColors
import com.example.ui.theme.AeroDeenTypography
import kotlinx.coroutines.launch

private data class OnboardingPage(
    val indexLabel: String,
    val tag: String,
    val title: String,
    val description: String,
    val drawableRes: Int,
    val isCircularImage: Boolean = false
)

private val ONBOARDING_PAGES = listOf(
    OnboardingPage(
        indexLabel = "1 of 3",
        tag = "Spiritual rhythm",
        title = "Find Peace.\nLive Islam.",
        description = "A calm, monochrome sanctuary with accurate prayer times, Hijri dates, and zero visual clutter.",
        drawableRes = R.drawable.img_onboarding_zen
    ),
    OnboardingPage(
        indexLabel = "2 of 3",
        tag = "Sacred knowledge",
        title = "Quran, Hadith\n& Daily Dhikr.",
        description = "Read the Noble Quran with precision typography, explore authentic Hadiths, 99 Names, Duas, and Digital Tasbeeh.",
        drawableRes = R.drawable.img_onboarding_quran
    ),
    OnboardingPage(
        indexLabel = "3 of 3",
        tag = "True alignment",
        title = "Qibla Compass &\nDaily Tracker.",
        description = "Align seamlessly toward the Kaaba with a live compass and maintain your daily prayer consistency.",
        drawableRes = R.drawable.img_onboarding_compass,
        isCircularImage = true
    )
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun OnboardingScreen(
    onComplete: () -> Unit
) {
    val pages = ONBOARDING_PAGES
    val pagerState = rememberPagerState(pageCount = { pages.size })
    val scope = rememberCoroutineScope()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AeroDeenColors.PureBlack)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(24.dp)
            .testTag("onboarding_screen"),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(AeroDeenColors.SignalRed)
                )
                Text(
                    text = "AeroDeen",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = AeroDeenColors.OffWhite
                )
            }
            Box(
                modifier = Modifier
                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onComplete() }
                    .padding(horizontal = 12.dp, vertical = 10.dp)
                    .testTag("onboarding_skip_button"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Skip",
                    style = MaterialTheme.typography.labelLarge,
                    color = AeroDeenColors.ConcreteGray
                )
            }
        }

        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) { pageIdx ->
            val page = pages[pageIdx]
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(vertical = 16.dp),
                verticalArrangement = Arrangement.SpaceEvenly
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(260.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(AeroDeenColors.PureBlack)
                        .border(1.dp, AeroDeenColors.SubtleDarkBorder, RoundedCornerShape(20.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    if (page.isCircularImage) {
                        Image(
                            painter = painterResource(id = page.drawableRes),
                            contentDescription = page.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(220.dp)
                                .clip(CircleShape)
                        )
                    } else {
                        Image(
                            painter = painterResource(id = page.drawableRes),
                            contentDescription = page.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = page.indexLabel,
                            style = AeroDeenTypography.monoTabular,
                            color = AeroDeenColors.SignalRed
                        )
                        Text(
                            text = page.tag,
                            style = MaterialTheme.typography.labelMedium,
                            color = AeroDeenColors.ConcreteGray
                        )
                    }
                    Text(
                        text = page.title,
                        style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.Bold),
                        color = AeroDeenColors.OffWhite
                    )
                    Text(
                        text = page.description,
                        style = MaterialTheme.typography.bodyLarge,
                        color = AeroDeenColors.ConcreteGray
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            DotMatrixDivider()
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    repeat(pages.size) { index ->
                        val active = pagerState.currentPage == index
                        Box(
                            modifier = Modifier
                                .width(if (active) 24.dp else 8.dp)
                                .height(8.dp)
                                .clip(CircleShape)
                                .background(
                                    if (active) AeroDeenColors.SignalRed
                                    else AeroDeenColors.StrongDarkBorder
                                )
                        )
                    }
                }

                val isLast = pagerState.currentPage == pages.lastIndex
                AeroDeenButton(
                    text = if (isLast) "Enter AeroDeen" else "Continue",
                    onClick = {
                        if (isLast) {
                            onComplete()
                        } else {
                            scope.launch {
                                pagerState.animateScrollToPage(pagerState.currentPage + 1)
                            }
                        }
                    },
                    style = if (isLast) AeroDeenButtonStyle.ACCENT_RED else AeroDeenButtonStyle.PRIMARY,
                    testTag = "onboarding_next_button"
                )
            }
        }
    }
}

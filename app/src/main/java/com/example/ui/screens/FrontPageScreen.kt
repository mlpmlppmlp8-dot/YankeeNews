package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.outlined.Newspaper
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.NewsArticle
import com.example.data.model.NewsCategory
import com.example.ui.components.BreakingWireTicker
import com.example.ui.components.BroadsheetWireRow
import com.example.ui.components.CategoryChipStrip
import com.example.ui.components.HeroLeadStoryCard
import com.example.ui.components.ShimmerEditorialPlaceholder
import com.example.ui.components.weatherIconForCode
import com.example.ui.viewmodel.EditorialTimeFormatter
import com.example.ui.viewmodel.FrontPageUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FrontPageScreen(
    uiState: FrontPageUiState,
    darkTheme: Boolean,
    onToggleTheme: () -> Unit,
    onOpenCityPicker: () -> Unit,
    onCategorySelected: (NewsCategory) -> Unit,
    onClearSourceFilter: () -> Unit,
    onRefresh: () -> Unit,
    onArticleClick: (NewsArticle) -> Unit,
    onToggleBookmark: (NewsArticle) -> Unit,
    onListenArticle: (NewsArticle) -> Unit,
    onPlayBriefing: () -> Unit,
    modifier: Modifier = Modifier
) {
    val mastheadDate = remember(uiState.metro.timeZoneId) {
        EditorialTimeFormatter.mastheadDate(uiState.metro.timeZoneId)
    }

    PullToRefreshBox(
        isRefreshing = uiState.isRefreshing,
        onRefresh = onRefresh,
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .testTag("front_page_screen")
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp),
                contentPadding = PaddingValues(bottom = 110.dp)
            ) {
                item(key = "masthead_header", contentType = "masthead") {
                    BroadsheetMasthead(
                        metroDisplay = uiState.metro.displayName,
                        primaryZip = uiState.metro.primaryZip,
                        dateLabel = mastheadDate,
                        weatherTempF = uiState.weather?.currentTempF,
                        weatherCondition = uiState.weather?.conditionLabel,
                        weatherCode = uiState.weather?.weatherCode,
                        isDaytime = uiState.weather?.isDaytime ?: true,
                        darkTheme = darkTheme,
                        onOpenCityPicker = onOpenCityPicker,
                        onToggleTheme = onToggleTheme,
                        onPlayBriefing = onPlayBriefing
                    )
                }

                if (uiState.breakingHeadlines.isNotEmpty()) {
                    item(key = "breaking_ticker", contentType = "ticker") {
                        BreakingWireTicker(
                            headlines = uiState.breakingHeadlines,
                            onHeadlineClick = onArticleClick,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                        )
                    }
                }

                item(key = "category_strip", contentType = "categories") {
                    CategoryChipStrip(
                        selectedCategory = uiState.selectedCategory,
                        selectedSourceFilter = uiState.selectedSourceFilter,
                        onCategorySelected = onCategorySelected,
                        onClearSourceFilter = onClearSourceFilter,
                        modifier = Modifier.padding(vertical = 6.dp)
                    )
                }

                if (uiState.statusNotice != null) {
                    item(key = "status_notice", contentType = "notice") {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 6.dp),
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Text(
                                text = uiState.statusNotice,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }

                when {
                    uiState.isInitialLoading -> {
                        item(key = "loading_shimmer", contentType = "shimmer") {
                            ShimmerEditorialPlaceholder(
                                modifier = Modifier.padding(top = 12.dp)
                            )
                        }
                    }
                    uiState.articles.isEmpty() -> {
                        item(key = "empty_feed", contentType = "empty") {
                            EmptyWireState(
                                metroName = uiState.metro.displayName,
                                onRefresh = onRefresh
                            )
                        }
                    }
                    else -> {
                        val leadStory = uiState.articles.first()
                        val remainingStories = uiState.articles.drop(1)

                        item(key = "lead_${leadStory.id}", contentType = "hero") {
                            HeroLeadStoryCard(
                                article = leadStory,
                                onClick = { onArticleClick(leadStory) },
                                onBookmarkClick = { onToggleBookmark(leadStory) },
                                onListenClick = { onListenArticle(leadStory) },
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                            )
                        }

                        if (remainingStories.isNotEmpty()) {
                            item(key = "section_divider", contentType = "divider") {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "LATEST DISPATCHES • ${uiState.metro.city.uppercase()}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    HorizontalDivider(
                                        modifier = Modifier.weight(1f),
                                        color = MaterialTheme.colorScheme.outlineVariant
                                    )
                                }
                            }
                        }

                        items(
                            items = remainingStories,
                            key = { it.id },
                            contentType = { "wire_row" }
                        ) { article ->
                            BroadsheetWireRow(
                                article = article,
                                onClick = { onArticleClick(article) },
                                onBookmarkClick = { onToggleBookmark(article) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BroadsheetMasthead(
    metroDisplay: String,
    primaryZip: String,
    dateLabel: String,
    weatherTempF: Int?,
    weatherCondition: String?,
    weatherCode: Int?,
    isDaytime: Boolean,
    darkTheme: Boolean,
    onOpenCityPicker: () -> Unit,
    onToggleTheme: () -> Unit,
    onPlayBriefing: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp, start = 16.dp, end = 16.dp, bottom = 6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = dateLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "LocalWire",
                    style = MaterialTheme.typography.displaySmall,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
            IconButton(
                onClick = onPlayBriefing,
                modifier = Modifier.testTag("masthead_briefing_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Headphones,
                    contentDescription = stringResource(R.string.audio_briefing_play),
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
            }
            IconButton(
                onClick = onToggleTheme,
                modifier = Modifier.testTag("theme_toggle_button")
            ) {
                Icon(
                    imageVector = if (darkTheme) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                    contentDescription = stringResource(R.string.theme_toggle_cd),
                    tint = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .testTag("city_selector_pill")
                    .clickable(onClick = onOpenCityPicker),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.LocationOn,
                        contentDescription = stringResource(R.string.city_picker_cd),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = metroDisplay,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = primaryZip,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    Icon(
                        imageVector = Icons.Filled.KeyboardArrowDown,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            if (weatherTempF != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.testTag("masthead_weather_chip")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = weatherIconForCode(weatherCode ?: 0, isDaytime),
                            contentDescription = weatherCondition ?: "Local weather",
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "${weatherTempF}°F",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        HorizontalDivider(
            thickness = 1.5.dp,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.16f)
        )
    }
}

@Composable
private fun EmptyWireState(
    metroName: String,
    onRefresh: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp, vertical = 64.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = Icons.Outlined.Newspaper,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(48.dp)
        )
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = "No dispatches in $metroName for this filter",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.empty_feed_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(20.dp))
        Button(
            onClick = onRefresh,
            modifier = Modifier.testTag("empty_retry_button")
        ) {
            Icon(
                imageVector = Icons.Filled.Refresh,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(stringResource(R.string.retry_action))
        }
    }
}

package com.dreamingspanish.tv.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.Text
import com.dreamingspanish.tv.domain.model.Series
import com.dreamingspanish.tv.domain.model.Video
import com.dreamingspanish.tv.domain.model.VideoLevel
import com.dreamingspanish.tv.ui.cards.ContinueWatchingCard
import com.dreamingspanish.tv.ui.cards.SeriesCard
import com.dreamingspanish.tv.ui.cards.VideoCard
import com.dreamingspanish.tv.ui.components.DailyGoalHeaderBar
import com.dreamingspanish.tv.ui.theme.DreamingColors
import com.dreamingspanish.tv.ui.theme.badgeColor
import com.dreamingspanish.tv.viewmodel.HomeViewModel
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun TvHomeScreen(
    onVideoClick: (String) -> Unit,
    onSeriesClick: (Series) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenProgress: () -> Unit,
    viewModel: HomeViewModel = koinViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    if (uiState.isLoading && uiState.totalCatalogCount == 0) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                CircularProgressIndicator(color = DreamingColors.OrangePrimary)
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "Loading Dreaming Spanish catalog...",
                    color = DreamingColors.TextSecondary,
                    fontSize = 16.sp
                )
            }
        }
        return
    }

    if (uiState.errorMessage != null && uiState.totalCatalogCount == 0) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = uiState.errorMessage ?: "Failed to load Dreaming Spanish videos.",
                    color = DreamingColors.TextPrimary,
                    fontSize = 18.sp
                )
                Button(
                    onClick = { viewModel.loadInitialData(force = true) },
                    colors = ButtonDefaults.colors(
                        containerColor = DreamingColors.OrangePrimary,
                        contentColor = Color.White
                    )
                ) {
                    Text("Retry")
                }
            }
        }
        return
    }

    val firstContinueWatchingFocusRequester = remember { FocusRequester() }
    val firstNewVideoFocusRequester = remember { FocusRequester() }
    val columnState = rememberLazyListState()
    val continueWatchingRowState = rememberLazyListState()
    val newVideosRowState = rememberLazyListState()
    var userHasInteracted by rememberSaveable { mutableStateOf(false) }

    val firstContinueWatchingId = uiState.continueWatching.firstOrNull()?.videoId
    val firstNewVideoId = uiState.latestVideos.firstOrNull()?.id
    val initialFocusTarget = firstContinueWatchingId ?: firstNewVideoId
    LaunchedEffect(initialFocusTarget, firstContinueWatchingId != null) {
        if (initialFocusTarget != null && !userHasInteracted) {
            columnState.scrollToItem(0)
            if (firstContinueWatchingId != null) {
                continueWatchingRowState.scrollToItem(0)
                withFrameNanos { }
                withFrameNanos { }
                runCatching { firstContinueWatchingFocusRequester.requestFocus() }
            } else {
                newVideosRowState.scrollToItem(0)
                withFrameNanos { }
                withFrameNanos { }
                runCatching { firstNewVideoFocusRequester.requestFocus() }
            }
        }
    }

    LazyColumn(
        state = columnState,
        modifier = Modifier
            .fillMaxSize()
            .onPreviewKeyEvent {
                userHasInteracted = true
                false
            },
        contentPadding = PaddingValues(top = 24.dp, bottom = 48.dp),
        verticalArrangement = Arrangement.spacedBy(28.dp)
    ) {
        item(key = "header") {
            DailyGoalHeaderBar(
                todaySummary = uiState.todaySummary,
                isSignedIn = uiState.session.isSignedIn,
                userName = uiState.session.user?.name ?: uiState.session.user?.email,
                onOpenSettings = onOpenSettings,
                onOpenProgress = onOpenProgress,
                modifier = Modifier.padding(horizontal = 36.dp)
            )
        }

        if (uiState.continueWatching.isNotEmpty()) {
            item(key = "continue-watching") {
                Column {
                    SectionHeading(title = "Continue Watching")
                    LazyRow(
                        state = continueWatchingRowState,
                        contentPadding = PaddingValues(horizontal = 36.dp),
                        horizontalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        itemsIndexed(
                            items = uiState.continueWatching,
                            key = { _, it -> it.videoId }
                        ) { index, progress ->
                            ContinueWatchingCard(
                                progress = progress,
                                onClick = { onVideoClick(progress.videoId) },
                                modifier = if (index == 0) {
                                    Modifier.focusRequester(firstContinueWatchingFocusRequester)
                                } else {
                                    Modifier
                                }
                            )
                        }
                    }
                }
            }
        }

        if (uiState.latestVideos.isNotEmpty()) {
            item(key = "latest") {
                VideoShelf(
                    title = "New Videos",
                    subtitle = "${uiState.unwatchedCatalogCount} unwatched of ${uiState.totalCatalogCount} videos",
                    videos = uiState.latestVideos,
                    watchedIds = uiState.watchedVideoIds,
                    onVideoClick = { onVideoClick(it.id) },
                    rowState = newVideosRowState,
                    firstItemFocusRequester = firstNewVideoFocusRequester
                )
            }
        }

        if (uiState.superbeginnerVideos.isNotEmpty()) {
            item(key = "superbeginner") {
                VideoShelf(
                    title = "Superbeginner",
                    accentColor = VideoLevel.SUPERBEGINNER.badgeColor(),
                    videos = uiState.superbeginnerVideos,
                    watchedIds = uiState.watchedVideoIds,
                    onVideoClick = { onVideoClick(it.id) }
                )
            }
        }

        if (uiState.beginnerVideos.isNotEmpty()) {
            item(key = "beginner") {
                VideoShelf(
                    title = "Beginner",
                    accentColor = VideoLevel.BEGINNER.badgeColor(),
                    videos = uiState.beginnerVideos,
                    watchedIds = uiState.watchedVideoIds,
                    onVideoClick = { onVideoClick(it.id) }
                )
            }
        }

        if (uiState.intermediateVideos.isNotEmpty()) {
            item(key = "intermediate") {
                VideoShelf(
                    title = "Intermediate",
                    accentColor = VideoLevel.INTERMEDIATE.badgeColor(),
                    videos = uiState.intermediateVideos,
                    watchedIds = uiState.watchedVideoIds,
                    onVideoClick = { onVideoClick(it.id) }
                )
            }
        }

        if (uiState.advancedVideos.isNotEmpty()) {
            item(key = "advanced") {
                VideoShelf(
                    title = "Advanced",
                    accentColor = VideoLevel.ADVANCED.badgeColor(),
                    videos = uiState.advancedVideos,
                    watchedIds = uiState.watchedVideoIds,
                    onVideoClick = { onVideoClick(it.id) }
                )
            }
        }

        if (uiState.featuredSeries.isNotEmpty()) {
            item(key = "featured-series") {
                Column {
                    SectionHeading(title = "Featured Series")
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 36.dp),
                        horizontalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        items(uiState.featuredSeries, key = { it.id }) { series ->
                            SeriesCard(
                                series = series,
                                onClick = { onSeriesClick(series) }
                            )
                        }
                    }
                }
            }
        }

        if (
            uiState.totalCatalogCount > 0 &&
            uiState.continueWatching.isEmpty() &&
            uiState.latestVideos.isEmpty() &&
            uiState.featuredSeries.isEmpty()
        ) {
            item(key = "all-caught-up") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 36.dp, vertical = 32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = "You're all caught up!",
                        color = DreamingColors.TextPrimary,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Every video in this catalog has been completed.",
                        color = DreamingColors.TextSecondary,
                        fontSize = 15.sp
                    )
                    Button(
                        onClick = { viewModel.loadInitialData(force = true) },
                        colors = ButtonDefaults.colors(
                            containerColor = DreamingColors.OrangePrimary,
                            contentColor = Color.White,
                            focusedContainerColor = DreamingColors.OrangeBright,
                            focusedContentColor = Color.White
                        )
                    ) {
                        Text("Refresh Catalog")
                    }
                }
            }
        }
    }
}

@Composable
private fun VideoShelf(
    title: String,
    videos: List<Video>,
    watchedIds: Set<String>,
    onVideoClick: (Video) -> Unit,
    subtitle: String? = null,
    accentColor: Color = DreamingColors.TextPrimary,
    rowState: LazyListState = rememberLazyListState(),
    firstItemFocusRequester: FocusRequester? = null
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        SectionHeading(title = title, subtitle = subtitle, titleColor = accentColor)
        LazyRow(
            state = rowState,
            contentPadding = PaddingValues(horizontal = 36.dp),
            horizontalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            itemsIndexed(videos, key = { _, it -> it.id }) { index, video ->
                VideoCard(
                    video = video,
                    isWatched = video.id in watchedIds,
                    onClick = { onVideoClick(video) },
                    modifier = if (index == 0 && firstItemFocusRequester != null) {
                        Modifier.focusRequester(firstItemFocusRequester)
                    } else {
                        Modifier
                    }
                )
            }
        }
    }
}

@Composable
private fun SectionHeading(
    title: String,
    subtitle: String? = null,
    titleColor: Color = DreamingColors.TextPrimary
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 36.dp, vertical = 10.dp)
    ) {
        Text(
            text = title,
            color = titleColor,
            fontSize = 21.sp,
            fontWeight = FontWeight.Bold
        )
        if (!subtitle.isNullOrBlank()) {
            Text(
                text = subtitle,
                color = DreamingColors.TextMuted,
                fontSize = 13.sp
            )
        }
    }
}

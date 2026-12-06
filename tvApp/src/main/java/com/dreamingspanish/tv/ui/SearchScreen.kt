package com.dreamingspanish.tv.ui

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.Text
import com.dreamingspanish.tv.domain.model.VideoLevel
import com.dreamingspanish.tv.domain.model.VideoSort
import com.dreamingspanish.tv.ui.cards.VideoCard
import com.dreamingspanish.tv.ui.theme.DreamingColors
import com.dreamingspanish.tv.viewmodel.SearchViewModel
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun SearchScreen(
    onVideoClick: (String) -> Unit,
    viewModel: SearchViewModel = koinViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val filter = uiState.filter

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 36.dp, vertical = 24.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Browse & Search",
                color = DreamingColors.TextPrimary,
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "${uiState.totalMatches} videos",
                color = DreamingColors.TextSecondary,
                fontSize = 15.sp
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = filter.query,
                onValueChange = viewModel::onQueryChanged,
                placeholder = {
                    Text(
                        "Search titles, guides, or topics...",
                        color = DreamingColors.TextMuted
                    )
                },
                singleLine = true,
                shape = RoundedCornerShape(10.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedBorderColor = DreamingColors.OrangePrimary,
                    unfocusedBorderColor = DreamingColors.SurfaceFocused,
                    focusedContainerColor = DreamingColors.SurfaceElevated,
                    unfocusedContainerColor = DreamingColors.SurfaceElevated
                ),
                modifier = Modifier.weight(1f)
            )

            Button(
                onClick = viewModel::clearFilters,
                colors = ButtonDefaults.colors(
                    containerColor = DreamingColors.SurfaceElevated,
                    contentColor = DreamingColors.TextPrimary,
                    focusedContainerColor = DreamingColors.OrangePrimary,
                    focusedContentColor = Color.White
                )
            ) {
                Text("Reset")
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Row 1: Level & Toggle Chips
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(VideoLevel.entries) { level ->
                TvFilterChip(
                    label = level.displayName,
                    selected = filter.level == level,
                    onClick = { viewModel.toggleLevel(level) }
                )
            }
            item {
                TvFilterChip(
                    label = "Hide Watched",
                    selected = filter.hideWatched,
                    onClick = viewModel::toggleHideWatched
                )
            }
            item {
                TvFilterChip(
                    label = "Free Only",
                    selected = filter.freeOnly,
                    onClick = viewModel::toggleFreeOnly
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Row 2: Sort & Guides
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(VideoSort.entries) { sort ->
                TvFilterChip(
                    label = "Sort: ${sort.displayName}",
                    selected = filter.sort == sort,
                    onClick = { viewModel.selectSort(sort) }
                )
            }
            items(uiState.availableGuides.take(12)) { guide ->
                TvFilterChip(
                    label = guide,
                    selected = filter.guide == guide,
                    onClick = { viewModel.toggleGuide(guide) }
                )
            }
            items(uiState.availableCountries.take(8)) { country ->
                TvFilterChip(
                    label = country,
                    selected = filter.country == country,
                    onClick = { viewModel.toggleCountry(country) }
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (uiState.isLoading && uiState.results.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = DreamingColors.OrangePrimary)
            }
        } else if (uiState.results.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(DreamingColors.Surface, RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No videos match your current filters.",
                    color = DreamingColors.TextSecondary,
                    fontSize = 17.sp
                )
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 230.dp),
                contentPadding = PaddingValues(bottom = 36.dp),
                horizontalArrangement = Arrangement.spacedBy(18.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(uiState.results, key = { it.id }) { video ->
                    VideoCard(
                        video = video,
                        isWatched = video.id in uiState.watchedVideoIds,
                        onClick = { onVideoClick(video.id) },
                        cardWidth = 240.dp
                    )
                }
            }
        }
    }
}

@Composable
internal fun TvFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        colors = ButtonDefaults.colors(
            containerColor = if (selected) DreamingColors.OrangePrimary else DreamingColors.SurfaceElevated,
            contentColor = if (selected) Color.White else DreamingColors.TextSecondary,
            focusedContainerColor = if (selected) DreamingColors.OrangeBright else Color.White,
            focusedContentColor = Color.Black
        ),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Text(
            text = label,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
        )
    }
}

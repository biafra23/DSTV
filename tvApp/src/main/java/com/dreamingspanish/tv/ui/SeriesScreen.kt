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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.Text
import com.dreamingspanish.tv.domain.model.Series
import com.dreamingspanish.tv.domain.model.VideoLevel
import com.dreamingspanish.tv.ui.cards.SeriesCard
import com.dreamingspanish.tv.ui.theme.DreamingColors
import com.dreamingspanish.tv.viewmodel.SeriesViewModel
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun SeriesScreen(
    onSeriesClick: (Series) -> Unit,
    viewModel: SeriesViewModel = koinViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 36.dp, vertical = 24.dp)
    ) {
        Text(
            text = "Series",
            color = DreamingColors.TextPrimary,
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Curated multi-episode playlists organized by comprehension level",
            color = DreamingColors.TextSecondary,
            fontSize = 14.sp
        )

        Spacer(modifier = Modifier.height(16.dp))

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            item {
                TvFilterChip(
                    label = "All Levels",
                    selected = uiState.selectedLevel == null,
                    onClick = { viewModel.selectLevel(null) }
                )
            }
            items(VideoLevel.entries) { level ->
                TvFilterChip(
                    label = level.displayName,
                    selected = uiState.selectedLevel == level,
                    onClick = { viewModel.selectLevel(level) }
                )
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        when {
            uiState.isLoading && uiState.filteredSeries.isEmpty() -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = DreamingColors.OrangePrimary)
                }
            }
            uiState.errorMessage != null && uiState.filteredSeries.isEmpty() -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = uiState.errorMessage ?: "Could not load series.",
                            color = DreamingColors.TextSecondary,
                            fontSize = 16.sp
                        )
                        Button(
                            onClick = viewModel::refresh,
                            colors = ButtonDefaults.colors(containerColor = DreamingColors.OrangePrimary)
                        ) {
                            Text("Retry")
                        }
                    }
                }
            }
            uiState.filteredSeries.isEmpty() -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = "No series available for this level.",
                        color = DreamingColors.TextSecondary,
                        fontSize = 16.sp
                    )
                }
            }
            else -> {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 270.dp),
                    contentPadding = PaddingValues(bottom = 36.dp),
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                    verticalArrangement = Arrangement.spacedBy(20.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(uiState.filteredSeries, key = { it.id }) { series ->
                        SeriesCard(
                            series = series,
                            onClick = { onSeriesClick(series) },
                            cardWidth = 290.dp
                        )
                    }
                }
            }
        }
    }
}

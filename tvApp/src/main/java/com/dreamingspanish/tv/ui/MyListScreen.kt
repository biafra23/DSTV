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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import com.dreamingspanish.tv.domain.model.Series
import com.dreamingspanish.tv.ui.cards.SeriesCard
import com.dreamingspanish.tv.ui.cards.VideoCard
import com.dreamingspanish.tv.ui.theme.DreamingColors
import com.dreamingspanish.tv.viewmodel.MyListViewModel
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun MyListScreen(
    onVideoClick: (String) -> Unit,
    onSeriesClick: (Series) -> Unit,
    viewModel: MyListViewModel = koinViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(vertical = 24.dp)
    ) {
        Text(
            text = "My List",
            color = DreamingColors.TextPrimary,
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 36.dp)
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Saved videos and series synced with your Dreaming Spanish account",
            color = DreamingColors.TextSecondary,
            fontSize = 14.sp,
            modifier = Modifier.padding(horizontal = 36.dp)
        )

        Spacer(modifier = Modifier.height(22.dp))

        if (uiState.videos.isEmpty() && uiState.series.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = "Your list is empty. Add videos or series from their detail screens.",
                    color = DreamingColors.TextSecondary,
                    fontSize = 16.sp
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 40.dp),
                verticalArrangement = Arrangement.spacedBy(28.dp)
            ) {
                if (uiState.videos.isNotEmpty()) {
                    item(key = "saved-videos") {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "Saved Videos (${uiState.videos.size})",
                                color = DreamingColors.TextPrimary,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 36.dp, vertical = 10.dp)
                            )
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 36.dp),
                                horizontalArrangement = Arrangement.spacedBy(18.dp)
                            ) {
                                items(uiState.videos, key = { it.id }) { video ->
                                    VideoCard(
                                        video = video,
                                        onClick = { onVideoClick(video.id) }
                                    )
                                }
                            }
                        }
                    }
                }

                if (uiState.series.isNotEmpty()) {
                    item(key = "saved-series") {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "Saved Series (${uiState.series.size})",
                                color = DreamingColors.TextPrimary,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 36.dp, vertical = 10.dp)
                            )
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 36.dp),
                                horizontalArrangement = Arrangement.spacedBy(18.dp)
                            ) {
                                items(uiState.series, key = { it.id }) { series ->
                                    SeriesCard(
                                        series = series,
                                        onClick = { onSeriesClick(series) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

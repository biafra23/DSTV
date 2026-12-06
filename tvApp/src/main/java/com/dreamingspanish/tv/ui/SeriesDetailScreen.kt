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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import com.dreamingspanish.tv.ui.cards.VideoCard
import com.dreamingspanish.tv.ui.components.LevelBadge
import com.dreamingspanish.tv.ui.components.PremiumBadge
import com.dreamingspanish.tv.ui.theme.DreamingColors
import com.dreamingspanish.tv.viewmodel.SeriesDetailViewModel
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun SeriesDetailScreen(
    seriesId: String,
    onVideoClick: (String) -> Unit,
    onBackClick: () -> Unit
) {
    val viewModel: SeriesDetailViewModel = koinViewModel(
        key = "series-$seriesId",
        parameters = { parametersOf(seriesId) }
    )
    val uiState by viewModel.uiState.collectAsState()

    if (uiState.isLoading && uiState.series == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = DreamingColors.OrangePrimary)
        }
        return
    }

    val series = uiState.series

    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 230.dp),
        contentPadding = PaddingValues(horizontal = 36.dp, vertical = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(18.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(230.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(DreamingColors.SurfaceElevated)
                ) {
                    if (series != null) {
                        AsyncImage(
                            model = series.horizontalBannerUrl,
                            contentDescription = series.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        DreamingColors.Background.copy(alpha = 0.94f),
                                        DreamingColors.Background.copy(alpha = 0.72f),
                                        Color.Transparent
                                    )
                                )
                            )
                    )

                    Column(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .fillMaxWidth(0.7f)
                            .padding(28.dp)
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            series?.level?.let { LevelBadge(level = it) }
                            if (series?.isPremium == true) PremiumBadge()
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = series?.title ?: "Series",
                            color = Color.White,
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        series?.description?.takeIf { it.isNotBlank() }?.let { desc ->
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = desc,
                                color = DreamingColors.TextSecondary,
                                fontSize = 14.sp,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Button(
                                onClick = viewModel::toggleMyList,
                                colors = ButtonDefaults.colors(
                                    containerColor = if (uiState.isInMyList) DreamingColors.TealAccent else DreamingColors.OrangePrimary,
                                    contentColor = if (uiState.isInMyList) Color.Black else Color.White,
                                    focusedContainerColor = Color.White,
                                    focusedContentColor = Color.Black
                                )
                            ) {
                                Text(if (uiState.isInMyList) "✓ In My List" else "+ Add to My List")
                            }
                            Button(
                                onClick = onBackClick,
                                colors = ButtonDefaults.colors(
                                    containerColor = DreamingColors.SurfaceElevated,
                                    contentColor = Color.White,
                                    focusedContainerColor = Color.White,
                                    focusedContentColor = Color.Black
                                )
                            ) {
                                Text("Back")
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(22.dp))
                Text(
                    text = "Episodes (${uiState.episodes.size})",
                    color = DreamingColors.TextPrimary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(6.dp))
            }
        }

        items(uiState.episodes, key = { it.id }) { episode ->
            VideoCard(
                video = episode,
                isWatched = episode.id in uiState.watchedVideoIds,
                onClick = { onVideoClick(episode.id) },
                cardWidth = 240.dp
            )
        }
    }
}

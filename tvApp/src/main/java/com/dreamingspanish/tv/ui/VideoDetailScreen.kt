package com.dreamingspanish.tv.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import com.dreamingspanish.tv.ui.components.DifficultyBadge
import com.dreamingspanish.tv.ui.components.LevelBadge
import com.dreamingspanish.tv.ui.components.PremiumBadge
import com.dreamingspanish.tv.ui.components.WatchedBadge
import com.dreamingspanish.tv.ui.theme.DreamingColors
import com.dreamingspanish.tv.ui.theme.formatDuration
import com.dreamingspanish.tv.viewmodel.VideoDetailViewModel
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun VideoDetailScreen(
    videoId: String,
    onPlayClick: (
        videoId: String,
        videoUrl: String,
        title: String,
        guides: String,
        level: String,
        durationSeconds: Long,
        endCutoutSeconds: Int
    ) -> Unit,
    onOpenSettings: () -> Unit,
    onBackClick: () -> Unit
) {
    val viewModel: VideoDetailViewModel = koinViewModel(
        key = "detail-$videoId",
        parameters = { parametersOf(videoId) }
    )
    val uiState by viewModel.uiState.collectAsState()

    if (uiState.isLoading && uiState.video == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = DreamingColors.OrangePrimary)
        }
        return
    }

    val video = uiState.video
    val hlsUrl = uiState.playableHlsUrl
    val playButtonFocusRequester = remember { FocusRequester() }
    var hasAutoFocusedPlayButton by remember(videoId) { mutableStateOf(false) }
    var showMarkWatchedDialog by remember { mutableStateOf(false) }

    LaunchedEffect(hlsUrl, video?.id) {
        if (hlsUrl != null && video != null && !hasAutoFocusedPlayButton) {
            hasAutoFocusedPlayButton = true
            withFrameNanos { }
            runCatching { playButtonFocusRequester.requestFocus() }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 44.dp, vertical = 32.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(36.dp),
            verticalAlignment = Alignment.Top
        ) {
            // Left: Video Poster / Thumbnail
            Column(modifier = Modifier.width(420.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(DreamingColors.SurfaceElevated)
                ) {
                    if (video != null) {
                        AsyncImage(
                            model = video.thumbnailUrl,
                            contentDescription = video.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    if (uiState.isWatched) {
                        WatchedBadge(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(12.dp)
                        )
                    }

                    val progressFraction = uiState.progress?.progressFraction ?: 0f
                    if (progressFraction > 0f && !uiState.isWatched) {
                        LinearProgressIndicator(
                            progress = { progressFraction },
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .height(5.dp),
                            color = DreamingColors.OrangePrimary,
                            trackColor = Color.Black.copy(alpha = 0.6f)
                        )
                    }
                }
            }

            // Right: Video Metadata & Actions
            Column(modifier = Modifier.weight(1f)) {
                if (video != null) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LevelBadge(level = video.level)
                        video.difficultyScore?.let { DifficultyBadge(score = it) }
                        if (video.isPremium) PremiumBadge()
                        if (video.durationSeconds > 0L) {
                            Text(
                                text = formatDuration(video.durationSeconds),
                                color = DreamingColors.TextSecondary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = video.title,
                        color = Color.White,
                        fontSize = 30.sp,
                        fontWeight = FontWeight.Bold,
                        lineHeight = 36.sp
                    )

                    if (video.guides.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Guide: ${video.guides.joinToString(", ")}",
                            color = DreamingColors.OrangeBright,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    if (video.tags.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = video.tags.joinToString("  •  "),
                            color = DreamingColors.TextSecondary,
                            fontSize = 14.sp
                        )
                    }

                    video.description?.takeIf { it.isNotBlank() }?.let { desc ->
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = desc,
                            color = DreamingColors.TextPrimary.copy(alpha = 0.88f),
                            fontSize = 15.sp,
                            lineHeight = 22.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(22.dp))

                // Status / Premium prompt
                if (uiState.isResolvingStream) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(
                            color = DreamingColors.OrangePrimary,
                            strokeWidth = 2.5.dp,
                            modifier = Modifier.height(22.dp).width(22.dp)
                        )
                        Text(
                            text = "Resolving Dreaming Spanish stream...",
                            color = DreamingColors.TextSecondary,
                            fontSize = 14.sp
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                } else if (uiState.errorMessage != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(DreamingColors.OrangePrimary.copy(alpha = 0.16f))
                            .padding(14.dp)
                    ) {
                        Text(
                            text = uiState.errorMessage.orEmpty(),
                            color = DreamingColors.OrangeBright,
                            fontSize = 14.sp
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                }

                // Primary Actions Row
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (hlsUrl != null && video != null) {
                        val playLabel = if (uiState.savedPositionSeconds > 5L && !uiState.isWatched) {
                            "▶ Resume (${formatDuration(uiState.savedPositionSeconds)})"
                        } else {
                            "▶ Play Video"
                        }
                        Button(
                            onClick = {
                                onPlayClick(
                                    video.id,
                                    hlsUrl,
                                    video.title,
                                    video.guides.joinToString(", "),
                                    video.level.displayName,
                                    video.durationSeconds,
                                    video.endCutoutSeconds
                                )
                            },
                            modifier = Modifier.focusRequester(playButtonFocusRequester),
                            colors = ButtonDefaults.colors(
                                containerColor = DreamingColors.OrangePrimary,
                                contentColor = Color.White,
                                focusedContainerColor = DreamingColors.OrangeBright,
                                focusedContentColor = Color.Black
                            )
                        ) {
                            Text(playLabel, fontWeight = FontWeight.Bold)
                        }
                    } else if (uiState.requiresPremiumSignIn) {
                        Button(
                            onClick = onOpenSettings,
                            colors = ButtonDefaults.colors(
                                containerColor = DreamingColors.GoldPremium,
                                contentColor = Color.Black,
                                focusedContainerColor = Color.White,
                                focusedContentColor = Color.Black
                            )
                        ) {
                            Text("Sign In for Premium", fontWeight = FontWeight.Bold)
                        }
                    } else if (!uiState.isResolvingStream) {
                        Button(
                            onClick = viewModel::loadVideoDetail,
                            colors = ButtonDefaults.colors(
                                containerColor = DreamingColors.OrangePrimary,
                                contentColor = Color.White
                            )
                        ) {
                            Text("Retry Stream")
                        }
                    }

                    Button(
                        onClick = viewModel::toggleMyList,
                        colors = ButtonDefaults.colors(
                            containerColor = if (uiState.isInMyList) DreamingColors.TealAccent else DreamingColors.SurfaceElevated,
                            contentColor = if (uiState.isInMyList) Color.Black else Color.White,
                            focusedContainerColor = Color.White,
                            focusedContentColor = Color.Black
                        )
                    ) {
                        Text(if (uiState.isInMyList) "✓ In My List" else "+ My List")
                    }

                    Button(
                        onClick = {
                            if (uiState.isWatched) {
                                viewModel.unmarkWatched()
                            } else {
                                showMarkWatchedDialog = true
                            }
                        },
                        colors = ButtonDefaults.colors(
                            containerColor = if (uiState.isWatched) DreamingColors.Superbeginner.copy(alpha = 0.28f) else DreamingColors.SurfaceElevated,
                            contentColor = Color.White,
                            focusedContainerColor = Color.White,
                            focusedContentColor = Color.Black
                        )
                    ) {
                        Text(if (uiState.isWatched) "✓ Watched" else "Mark Watched")
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Secondary Actions Row: Queue & Back
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (uiState.isInQueue) {
                        Button(
                            onClick = viewModel::removeFromQueue,
                            colors = ButtonDefaults.colors(
                                containerColor = DreamingColors.Danger.copy(alpha = 0.35f),
                                contentColor = Color.White,
                                focusedContainerColor = DreamingColors.Danger,
                                focusedContentColor = Color.White
                            )
                        ) {
                            Text("Remove from Queue")
                        }
                    } else {
                        Button(
                            onClick = viewModel::addToQueueBeginning,
                            colors = ButtonDefaults.colors(
                                containerColor = DreamingColors.SurfaceElevated,
                                contentColor = Color.White,
                                focusedContainerColor = Color.White,
                                focusedContentColor = Color.Black
                            )
                        ) {
                            Text("Play Next (Queue)")
                        }
                        Button(
                            onClick = viewModel::addToQueueEnd,
                            colors = ButtonDefaults.colors(
                                containerColor = DreamingColors.SurfaceElevated,
                                contentColor = Color.White,
                                focusedContainerColor = Color.White,
                                focusedContentColor = Color.Black
                            )
                        ) {
                            Text("+ Add to Queue")
                        }
                    }

                    Button(
                        onClick = onBackClick,
                        colors = ButtonDefaults.colors(
                            containerColor = DreamingColors.Surface,
                            contentColor = DreamingColors.TextSecondary,
                            focusedContainerColor = Color.White,
                            focusedContentColor = Color.Black
                        )
                    ) {
                        Text("Back")
                    }
                }
            }
        }
    }

    if (showMarkWatchedDialog && video != null) {
        val countableSeconds = (video.durationSeconds - video.endCutoutSeconds).coerceAtLeast(0L)
        MarkWatchedConfirmationDialog(
            videoTitle = video.title,
            countableSeconds = countableSeconds,
            onConfirm = { countWatchTime ->
                showMarkWatchedDialog = false
                viewModel.markWatched(countWatchTime = countWatchTime)
            },
            onDismiss = { showMarkWatchedDialog = false }
        )
    }
}

@Composable
private fun MarkWatchedConfirmationDialog(
    videoTitle: String,
    countableSeconds: Long,
    onConfirm: (countWatchTime: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val countTimeFocusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        withFrameNanos { }
        runCatching { countTimeFocusRequester.requestFocus() }
    }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .widthIn(min = 480.dp, max = 560.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(DreamingColors.Surface)
                .border(
                    border = BorderStroke(1.5.dp, DreamingColors.SurfaceFocused),
                    shape = RoundedCornerShape(16.dp)
                )
                .padding(28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Mark as Watched",
                color = Color.White,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold
            )

            val durationText = if (countableSeconds > 0L) {
                " (${formatDuration(countableSeconds)})"
            } else {
                ""
            }
            Text(
                text = "Do you want to count the watch time$durationText for \"$videoTitle\" toward your progress?",
                color = DreamingColors.TextSecondary,
                fontSize = 15.sp,
                lineHeight = 22.sp
            )

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = { onConfirm(true) },
                    modifier = Modifier.focusRequester(countTimeFocusRequester),
                    colors = ButtonDefaults.colors(
                        containerColor = DreamingColors.OrangePrimary,
                        contentColor = Color.White,
                        focusedContainerColor = DreamingColors.OrangeBright,
                        focusedContentColor = Color.Black
                    )
                ) {
                    Text("Count Watch Time", fontWeight = FontWeight.Bold)
                }

                Button(
                    onClick = { onConfirm(false) },
                    colors = ButtonDefaults.colors(
                        containerColor = DreamingColors.SurfaceElevated,
                        contentColor = Color.White,
                        focusedContainerColor = Color.White,
                        focusedContentColor = Color.Black
                    )
                ) {
                    Text("Don't Count")
                }

                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.colors(
                        containerColor = DreamingColors.Background,
                        contentColor = DreamingColors.TextSecondary,
                        focusedContainerColor = Color.White,
                        focusedContentColor = Color.Black
                    )
                ) {
                    Text("Cancel")
                }
            }
        }
    }
}

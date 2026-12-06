package com.dreamingspanish.tv

import android.util.Log
import android.view.KeyEvent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.ClosedCaptionOff
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import chaintech.videoplayer.host.MediaPlayerEvent
import chaintech.videoplayer.host.MediaPlayerHost
import chaintech.videoplayer.model.VideoPlayerConfig
import chaintech.videoplayer.ui.video.VideoPlayerComposable
import chaintech.videoplayer.util.SubtitleTrack
import com.dreamingspanish.tv.ui.theme.DreamingColors
import com.dreamingspanish.tv.ui.theme.formatDuration
import com.dreamingspanish.tv.viewmodel.VideoDetailViewModel
import kotlinx.coroutines.delay
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun AndroidTVPlayer(
    videoId: String,
    videoUrl: String,
    subtitleUrl: String? = null,
    title: String = "",
    guides: String = "",
    level: String = "",
    durationSeconds: Long = 0L,
    endCutoutSeconds: Int = 0
) {
    val viewModel: VideoDetailViewModel = koinViewModel(
        key = "player-$videoId",
        parameters = { parametersOf(videoId) }
    )
    val uiState by viewModel.uiState.collectAsState()

    val playerHost = remember(videoUrl) { MediaPlayerHost(videoUrl) }

    // Subtitles are OFF by default; users can toggle Spanish subtitles directly from the CC control.
    var subtitlesEnabled by remember(videoUrl) { mutableStateOf(false) }
    var parsedHlsSubtitles by remember(videoUrl) { mutableStateOf<List<SubtitleTrack>>(emptyList()) }

    LaunchedEffect(videoUrl) {
        parsedHlsSubtitles = HlsSubtitleParser.fetchSubtitleTracks(videoUrl)
    }

    val spanishSubtitleTrack = remember(
        parsedHlsSubtitles,
        playerHost.subTitlesOptions,
        subtitleUrl
    ) {
        val merged = HlsSubtitleParser.mergeTracks(
            parsedTracks = parsedHlsSubtitles,
            hostTracks = playerHost.subTitlesOptions,
            fallbackSubtitleUrl = subtitleUrl,
            fallbackLanguage = "es"
        )
        merged.firstOrNull {
            it.language.equals("es", ignoreCase = true) ||
                it.language.startsWith("es-", ignoreCase = true)
        } ?: merged.firstOrNull() ?: SubtitleTrack(
            language = "es",
            name = "Spanish",
            groupId = "subs",
            url = subtitleUrl.orEmpty(),
            isDefault = false
        )
    }

    val activeSubtitleTrack = if (subtitlesEnabled) spanishSubtitleTrack else null

    // Keep playerHost's active subtitle strictly aligned with the user's toggle.
    // MediaPlayerHost asynchronously parses HLS manifests and auto-selects DEFAULT=YES tracks;
    // this effect immediately reverts that so subtitles stay off until explicitly enabled.
    LaunchedEffect(playerHost.selectedsubTitle, activeSubtitleTrack) {
        if (playerHost.selectedsubTitle != activeSubtitleTrack) {
            playerHost.setSubTitle(activeSubtitleTrack)
        }
    }

    val focusRequester = remember { FocusRequester() }

    var currentTime by remember { mutableFloatStateOf(0f) }
    var duration by remember { mutableFloatStateOf(durationSeconds.toFloat()) }
    var isPaused by remember { mutableStateOf(false) }
    var controlsVisible by remember { mutableStateOf(true) }
    var selectedControlIndex by remember { mutableIntStateOf(1) } // 0=rewind, 1=play/pause, 2=forward, 3=subtitles
    var seekBarFocused by remember { mutableStateOf(false) }
    var interactionTrigger by remember { mutableIntStateOf(0) }
    var hasAttemptedRestore by remember { mutableStateOf(false) }
    var hasMarkedCompleted by remember { mutableStateOf(false) }
    var accumulatedWatchSeconds by remember { mutableLongStateOf(0L) }

    fun toggleSubtitles() {
        subtitlesEnabled = !subtitlesEnabled
        controlsVisible = true
        interactionTrigger++
    }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    // Track real active watch time every second and sync every 10 seconds to Dreaming Spanish
    LaunchedEffect(videoId) {
        var tick = 0
        while (true) {
            delay(1000)
            if (!isPaused) {
                accumulatedWatchSeconds += 1L
                tick += 1
            }
            val effectiveEnd = (duration - endCutoutSeconds.coerceAtLeast(0)).coerceAtLeast(duration * 0.9f)
            val reachedEnd = duration > 15f && currentTime >= effectiveEnd && !hasMarkedCompleted
            if (reachedEnd) {
                hasMarkedCompleted = true
                val delta = accumulatedWatchSeconds
                accumulatedWatchSeconds = 0L
                viewModel.recordPlaybackProgress(
                    positionSeconds = currentTime.toLong(),
                    durationSeconds = duration.toLong(),
                    watchedDeltaSeconds = delta,
                    markCompleted = true
                )
            } else if (tick >= 10 && accumulatedWatchSeconds > 0L) {
                tick = 0
                val delta = accumulatedWatchSeconds
                accumulatedWatchSeconds = 0L
                viewModel.recordPlaybackProgress(
                    positionSeconds = currentTime.toLong(),
                    durationSeconds = duration.toLong(),
                    watchedDeltaSeconds = delta,
                    markCompleted = false
                )
            }
        }
    }

    // Flush any remaining watched seconds when leaving the player
    DisposableEffect(videoId) {
        onDispose {
            if (currentTime > 3f || accumulatedWatchSeconds > 0L) {
                viewModel.recordPlaybackProgress(
                    positionSeconds = currentTime.toLong(),
                    durationSeconds = duration.toLong().coerceAtLeast(durationSeconds),
                    watchedDeltaSeconds = accumulatedWatchSeconds,
                    markCompleted = hasMarkedCompleted
                )
            }
        }
    }

    // Resume from saved position once player initializes
    LaunchedEffect(duration, uiState.savedPositionSeconds) {
        val saved = uiState.savedPositionSeconds
        if (!hasAttemptedRestore && saved > 5L && !uiState.isWatched && (duration <= 0f || saved < duration - 10f)) {
            hasAttemptedRestore = true
            delay(800)
            Log.i("DreamingTVPlayer", "Resuming $videoId at ${saved}s")
            playerHost.seekTo(saved.toFloat())
        }
    }

    // Auto-hide controls after 5 seconds unless paused or scrubbing
    LaunchedEffect(controlsVisible, seekBarFocused, isPaused, interactionTrigger) {
        if (controlsVisible && !seekBarFocused && !isPaused) {
            delay(5000)
            controlsVisible = false
        }
    }

    fun handleKeyEvent(keyEvent: androidx.compose.ui.input.key.KeyEvent): Boolean {
        if (keyEvent.type == KeyEventType.KeyDown) {
            when (keyEvent.nativeKeyEvent.keyCode) {
                KeyEvent.KEYCODE_DPAD_UP -> {
                    if (controlsVisible && seekBarFocused) {
                        seekBarFocused = false
                        controlsVisible = false
                    } else if (controlsVisible) {
                        seekBarFocused = true
                    } else {
                        controlsVisible = true
                    }
                    interactionTrigger++
                    return true
                }

                KeyEvent.KEYCODE_DPAD_DOWN -> {
                    if (controlsVisible && seekBarFocused) {
                        seekBarFocused = false
                    } else if (!controlsVisible) {
                        controlsVisible = true
                    }
                    interactionTrigger++
                    return true
                }

                KeyEvent.KEYCODE_DPAD_LEFT -> {
                    if (controlsVisible) {
                        if (seekBarFocused) {
                            playerHost.seekTo((currentTime - 10f).coerceAtLeast(0f))
                        } else {
                            selectedControlIndex = (selectedControlIndex - 1).coerceAtLeast(0)
                        }
                    } else {
                        playerHost.seekTo((currentTime - 10f).coerceAtLeast(0f))
                        controlsVisible = true
                    }
                    interactionTrigger++
                    return true
                }

                KeyEvent.KEYCODE_DPAD_RIGHT -> {
                    if (controlsVisible) {
                        if (seekBarFocused) {
                            playerHost.seekTo(currentTime + 10f)
                        } else {
                            selectedControlIndex = (selectedControlIndex + 1).coerceAtMost(3)
                        }
                    } else {
                        playerHost.seekTo(currentTime + 10f)
                        controlsVisible = true
                    }
                    interactionTrigger++
                    return true
                }

                KeyEvent.KEYCODE_DPAD_CENTER,
                KeyEvent.KEYCODE_ENTER -> {
                    if (controlsVisible) {
                        if (seekBarFocused) {
                            playerHost.togglePlayPause()
                        } else {
                            when (selectedControlIndex) {
                                0 -> playerHost.seekTo((currentTime - 10f).coerceAtLeast(0f))
                                1 -> playerHost.togglePlayPause()
                                2 -> playerHost.seekTo(currentTime + 10f)
                                3 -> toggleSubtitles()
                            }
                        }
                    } else {
                        controlsVisible = true
                        playerHost.togglePlayPause()
                    }
                    interactionTrigger++
                    return true
                }

                KeyEvent.KEYCODE_CAPTIONS -> {
                    toggleSubtitles()
                    return true
                }

                KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE -> {
                    playerHost.togglePlayPause()
                    controlsVisible = true
                    interactionTrigger++
                    return true
                }

                KeyEvent.KEYCODE_MEDIA_PLAY -> {
                    playerHost.play()
                    controlsVisible = true
                    interactionTrigger++
                    return true
                }

                KeyEvent.KEYCODE_MEDIA_PAUSE -> {
                    playerHost.pause()
                    controlsVisible = true
                    interactionTrigger++
                    return true
                }

                KeyEvent.KEYCODE_BACK -> {
                    if (controlsVisible) {
                        controlsVisible = false
                        return true
                    }
                    return false
                }
            }
        }
        return false
    }

    playerHost.onEvent = { event ->
        when (event) {
            is MediaPlayerEvent.CurrentTimeChange -> {
                currentTime = event.currentTime
                if (event.currentTime > duration) {
                    duration = event.currentTime
                }
            }
            is MediaPlayerEvent.PauseChange -> {
                isPaused = event.isPaused
            }
            else -> Unit
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .focusRequester(focusRequester)
            .focusable()
            .onKeyEvent(::handleKeyEvent)
    ) {
        VideoPlayerComposable(
            modifier = Modifier.fillMaxSize(),
            playerHost = playerHost,
            playerConfig = VideoPlayerConfig(
                showControls = false,
                isPauseResumeEnabled = false,
                isSeekBarVisible = false,
                isDurationVisible = false,
                isAutoHideControlEnabled = false,
                isFastForwardBackwardEnabled = false
            )
        )

        AnimatedVisibility(
            visible = controlsVisible,
            enter = fadeIn() + slideInVertically { it / 4 },
            exit = fadeOut() + slideOutVertically { it / 4 }
        ) {
            DreamingPlayerOverlay(
                title = title,
                guides = guides,
                level = level,
                currentTime = currentTime,
                duration = duration,
                isPaused = isPaused,
                selectedIndex = selectedControlIndex,
                seekBarFocused = seekBarFocused,
                subtitlesEnabled = subtitlesEnabled,
                onSeek = {
                    playerHost.seekTo(it)
                    interactionTrigger++
                },
                onRewindClick = {
                    playerHost.seekTo((currentTime - 10f).coerceAtLeast(0f))
                    interactionTrigger++
                },
                onPlayPauseClick = {
                    playerHost.togglePlayPause()
                    interactionTrigger++
                },
                onForwardClick = {
                    playerHost.seekTo(currentTime + 10f)
                    interactionTrigger++
                },
                onSubtitlesToggle = {
                    toggleSubtitles()
                }
            )
        }
    }
}

@Composable
private fun DreamingPlayerOverlay(
    title: String,
    guides: String,
    level: String,
    currentTime: Float,
    duration: Float,
    isPaused: Boolean,
    selectedIndex: Int,
    seekBarFocused: Boolean,
    subtitlesEnabled: Boolean,
    onSeek: (Float) -> Unit,
    onRewindClick: () -> Unit,
    onPlayPauseClick: () -> Unit,
    onForwardClick: () -> Unit,
    onSubtitlesToggle: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color.Black.copy(alpha = 0.78f),
                        Color.Transparent,
                        Color.Transparent,
                        Color.Black.copy(alpha = 0.82f)
                    )
                )
            )
    ) {
        // Top metadata bar
        Column(
            modifier = Modifier
                .align(Alignment.TopStart)
                .fillMaxWidth()
                .padding(horizontal = 48.dp, vertical = 32.dp)
        ) {
            if (level.isNotBlank()) {
                Text(
                    text = level.uppercase(),
                    color = DreamingColors.OrangeBright,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))
            }
            if (title.isNotBlank()) {
                Text(
                    text = title,
                    color = Color.White,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (guides.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "with $guides",
                    color = Color.White.copy(alpha = 0.8f),
                    fontSize = 17.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Bottom seekbar & transport controls
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 48.dp, vertical = 32.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = formatDuration(currentTime.toLong()),
                    color = Color.White,
                    fontSize = 14.sp
                )
                Spacer(modifier = Modifier.width(16.dp))
                Slider(
                    value = if (duration > 0f) currentTime.coerceIn(0f, duration) else 0f,
                    onValueChange = onSeek,
                    valueRange = 0f..duration.coerceAtLeast(1f),
                    modifier = Modifier
                        .weight(1f)
                        .drawBehind {
                            val trackHeight = 6.dp.toPx()
                            val y = size.height / 2
                            drawRoundRect(
                                color = Color.Black.copy(alpha = 0.55f),
                                topLeft = Offset(0f, y - trackHeight / 2 - 1.dp.toPx()),
                                size = Size(size.width, trackHeight + 2.dp.toPx()),
                                cornerRadius = CornerRadius(trackHeight)
                            )
                        },
                    colors = SliderDefaults.colors(
                        thumbColor = if (seekBarFocused) DreamingColors.OrangePrimary else Color.White,
                        activeTrackColor = DreamingColors.OrangePrimary,
                        inactiveTrackColor = Color.White.copy(alpha = 0.3f)
                    )
                )
                Spacer(modifier = Modifier.width(16.dp))
                Text(
                    text = "-${formatDuration((duration - currentTime).coerceAtLeast(0f).toLong())}",
                    color = Color.White,
                    fontSize = 14.sp
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                PlayerControlButton(
                    icon = Icons.Default.FastRewind,
                    label = "-10s",
                    isSelected = !seekBarFocused && selectedIndex == 0,
                    onClick = onRewindClick
                )
                Spacer(modifier = Modifier.width(40.dp))
                PlayerControlButton(
                    icon = if (isPaused) Icons.Default.PlayArrow else Icons.Default.Pause,
                    label = if (isPaused) "Play" else "Pause",
                    isSelected = !seekBarFocused && selectedIndex == 1,
                    isLarge = true,
                    onClick = onPlayPauseClick
                )
                Spacer(modifier = Modifier.width(40.dp))
                PlayerControlButton(
                    icon = Icons.Default.FastForward,
                    label = "+10s",
                    isSelected = !seekBarFocused && selectedIndex == 2,
                    onClick = onForwardClick
                )
                Spacer(modifier = Modifier.width(40.dp))
                PlayerControlButton(
                    icon = if (subtitlesEnabled) {
                        Icons.Default.ClosedCaption
                    } else {
                        Icons.Default.ClosedCaptionOff
                    },
                    label = if (subtitlesEnabled) "CC: On" else "CC: Off",
                    isSelected = !seekBarFocused && selectedIndex == 3,
                    isActive = subtitlesEnabled,
                    onClick = onSubtitlesToggle
                )
            }
        }
    }
}

@Composable
private fun PlayerControlButton(
    icon: ImageVector,
    label: String,
    isSelected: Boolean,
    isLarge: Boolean = false,
    isActive: Boolean = false,
    onClick: () -> Unit = {}
) {
    val size = if (isLarge) 72.dp else 56.dp
    val iconSize = if (isLarge) 40.dp else 28.dp

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .widthIn(min = 64.dp, max = 110.dp)
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .background(
                    when {
                        isSelected -> DreamingColors.OrangePrimary
                        isActive -> DreamingColors.OrangePrimary.copy(alpha = 0.35f)
                        else -> Color.White.copy(alpha = 0.2f)
                    }
                )
                .then(
                    if (isActive && !isSelected) {
                        Modifier.border(1.5.dp, DreamingColors.OrangeBright, CircleShape)
                    } else {
                        Modifier
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = Color.White,
                modifier = Modifier.size(iconSize)
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = label,
            color = if (isSelected || isActive) Color.White else Color.White.copy(alpha = 0.7f),
            fontSize = 12.sp,
            fontWeight = if (isSelected || isActive) FontWeight.Bold else FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

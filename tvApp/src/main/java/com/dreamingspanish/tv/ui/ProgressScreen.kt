package com.dreamingspanish.tv.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.Text
import com.dreamingspanish.tv.domain.model.RoadmapLevel
import com.dreamingspanish.tv.ui.theme.DreamingColors
import com.dreamingspanish.tv.ui.theme.formatMinutesLabel
import com.dreamingspanish.tv.viewmodel.ProgressViewModel
import org.koin.compose.viewmodel.koinViewModel
import java.util.Locale

@Composable
fun ProgressScreen(
    onOpenSettings: () -> Unit,
    viewModel: ProgressViewModel = koinViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val goalPresetsMinutes = listOf(15, 30, 45, 60, 90, 120)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 36.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(22.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Comprehensible Input Progress",
                    color = DreamingColors.TextPrimary,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Dreaming Spanish 7-Level Roadmap & Daily Goal",
                    color = DreamingColors.TextSecondary,
                    fontSize = 14.sp
                )
            }
            if (!uiState.session.isSignedIn) {
                Button(
                    onClick = onOpenSettings,
                    colors = ButtonDefaults.colors(
                        containerColor = DreamingColors.OrangePrimary,
                        contentColor = Color.White,
                        focusedContainerColor = DreamingColors.OrangeBright,
                        focusedContentColor = Color.Black
                    )
                ) {
                    Text("Sign In to Sync Hours")
                }
            }
        }

        // Top Metric Cards
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            MetricCard(
                label = "Total Input",
                value = String.format(Locale.US, "%.1f hrs", uiState.totalInputHours),
                detail = uiState.currentLevel.title,
                modifier = Modifier.weight(1f)
            )
            MetricCard(
                label = "Platform Videos",
                value = String.format(Locale.US, "%.1f hrs", uiState.platformHours),
                detail = "${uiState.watchedVideoCount} videos watched",
                modifier = Modifier.weight(1f)
            )
            MetricCard(
                label = "Outside Hours",
                value = String.format(Locale.US, "%.1f hrs", uiState.externalHours),
                detail = uiState.hoursToNextLevel?.let {
                    String.format(Locale.US, "%.1f hrs to next level", it)
                } ?: "Top roadmap level reached!",
                modifier = Modifier.weight(1f)
            )
        }

        // Daily Goal Panel
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(DreamingColors.SurfaceElevated)
                .padding(20.dp)
        ) {
            val today = uiState.todaySummary
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Today's Daily Goal",
                    color = Color.White,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${formatMinutesLabel(today.watchedSeconds)} / ${formatMinutesLabel(today.dailyGoalSeconds)}",
                    color = DreamingColors.OrangeBright,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            LinearProgressIndicator(
                progress = { today.progressFraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(6.dp)),
                color = DreamingColors.OrangePrimary,
                trackColor = Color.White.copy(alpha = 0.14f)
            )
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "Set Daily Target:",
                color = DreamingColors.TextSecondary,
                fontSize = 13.sp
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                val activeMinutes = (today.dailyGoalSeconds / 60L).toInt()
                goalPresetsMinutes.forEach { mins ->
                    TvFilterChip(
                        label = "${mins}m / day",
                        selected = activeMinutes == mins,
                        onClick = { viewModel.setDailyGoalMinutes(mins) }
                    )
                }
            }
        }

        // 7-Level Roadmap
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(DreamingColors.SurfaceElevated)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Dreaming Spanish Roadmap",
                color = Color.White,
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold
            )

            RoadmapLevel.levels.forEach { level ->
                val isCurrent = level.levelNumber == uiState.currentLevel.levelNumber
                val isCompleted = uiState.totalInputHours >= (level.nextLevelHours ?: Int.MAX_VALUE)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            if (isCurrent) DreamingColors.OrangePrimary.copy(alpha = 0.18f)
                            else DreamingColors.Surface
                        )
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = level.title,
                            color = if (isCurrent) DreamingColors.OrangeBright else Color.White,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = level.description,
                            color = DreamingColors.TextSecondary,
                            fontSize = 13.sp
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                when {
                                    isCompleted -> DreamingColors.Superbeginner.copy(alpha = 0.25f)
                                    isCurrent -> DreamingColors.OrangePrimary
                                    else -> DreamingColors.SurfaceElevated
                                }
                            )
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = if (level.nextLevelHours != null) {
                                "${level.minHours}–${level.nextLevelHours}h"
                            } else {
                                "${level.minHours}h+"
                            },
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricCard(
    label: String,
    value: String,
    detail: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(DreamingColors.SurfaceElevated)
            .padding(18.dp)
    ) {
        Text(
            text = label,
            color = DreamingColors.TextSecondary,
            fontSize = 13.sp
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = value,
            color = Color.White,
            fontSize = 28.sp,
            fontWeight = FontWeight.ExtraBold
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = detail,
            color = DreamingColors.OrangeBright,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

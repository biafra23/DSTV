package com.dreamingspanish.tv.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.Icon
import androidx.tv.material3.Text
import com.dreamingspanish.tv.domain.model.DayWatchSummary
import com.dreamingspanish.tv.domain.model.VideoLevel
import com.dreamingspanish.tv.ui.theme.DreamingColors
import com.dreamingspanish.tv.ui.theme.badgeColor
import com.dreamingspanish.tv.ui.theme.formatMinutesLabel

@Composable
fun LevelBadge(
    level: VideoLevel,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(level.badgeColor().copy(alpha = 0.92f))
            .padding(horizontal = 7.dp, vertical = 3.dp)
    ) {
        Text(
            text = level.displayName,
            color = Color.Black,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun PremiumBadge(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(DreamingColors.GoldPremium.copy(alpha = 0.92f))
            .padding(horizontal = 6.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Icon(
            imageVector = Icons.Default.Star,
            contentDescription = "Premium",
            tint = Color.Black,
            modifier = Modifier.size(12.dp)
        )
        Text(
            text = "PRO",
            color = Color.Black,
            fontSize = 10.sp,
            fontWeight = FontWeight.ExtraBold
        )
    }
}

@Composable
fun WatchedBadge(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(Color.Black.copy(alpha = 0.78f))
            .padding(horizontal = 6.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Icon(
            imageVector = Icons.Default.CheckCircle,
            contentDescription = "Watched",
            tint = DreamingColors.Superbeginner,
            modifier = Modifier.size(13.dp)
        )
        Text(
            text = "Watched",
            color = Color.White,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
fun DifficultyBadge(score: Int, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(Color.Black.copy(alpha = 0.72f))
            .padding(horizontal = 6.dp, vertical = 3.dp)
    ) {
        Text(
            text = "Lvl $score",
            color = DreamingColors.TextPrimary,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
fun DailyGoalHeaderBar(
    todaySummary: DayWatchSummary?,
    isSignedIn: Boolean,
    userName: String?,
    onOpenSettings: () -> Unit,
    onOpenProgress: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(DreamingColors.SurfaceElevated)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = if (isSignedIn && !userName.isNullOrBlank()) {
                        "Hola, $userName"
                    } else {
                        "Dreaming Spanish TV"
                    },
                    color = DreamingColors.TextPrimary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
                if (!isSignedIn) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(DreamingColors.OrangePrimary.copy(alpha = 0.2f))
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = null,
                            tint = DreamingColors.OrangeBright,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = "Guest Mode",
                            color = DreamingColors.OrangeBright,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            val watched = todaySummary?.watchedSeconds ?: 0L
            val goal = todaySummary?.dailyGoalSeconds ?: 900L
            val fraction = todaySummary?.progressFraction ?: 0f

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Today's input: ${formatMinutesLabel(watched)} / ${formatMinutesLabel(goal)}",
                    color = DreamingColors.TextSecondary,
                    fontSize = 13.sp
                )
                LinearProgressIndicator(
                    progress = { fraction },
                    modifier = Modifier
                        .width(180.dp)
                        .height(7.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = DreamingColors.OrangePrimary,
                    trackColor = Color.White.copy(alpha = 0.15f)
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(
                onClick = onOpenProgress,
                colors = ButtonDefaults.colors(
                    containerColor = DreamingColors.Surface,
                    contentColor = DreamingColors.TextPrimary,
                    focusedContainerColor = DreamingColors.OrangePrimary,
                    focusedContentColor = Color.White
                )
            ) {
                Text("Roadmap & Goal")
            }

            if (!isSignedIn) {
                Button(
                    onClick = onOpenSettings,
                    colors = ButtonDefaults.colors(
                        containerColor = DreamingColors.OrangePrimary,
                        contentColor = Color.White,
                        focusedContainerColor = DreamingColors.OrangeBright,
                        focusedContentColor = Color.Black
                    )
                ) {
                    Text("Sign In")
                }
            }
        }
    }
}

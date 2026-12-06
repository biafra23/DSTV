package com.dreamingspanish.tv.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.dreamingspanish.tv.ui.components.LevelBadge
import com.dreamingspanish.tv.ui.components.PremiumBadge
import com.dreamingspanish.tv.ui.theme.DreamingColors
import com.dreamingspanish.tv.ui.theme.formatDuration
import com.dreamingspanish.tv.viewmodel.QueueViewModel
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun QueueScreen(
    onVideoClick: (String) -> Unit,
    viewModel: QueueViewModel = koinViewModel()
) {
    val queue by viewModel.queue.collectAsState()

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
            Column {
                Text(
                    text = "Up Next Queue",
                    color = DreamingColors.TextPrimary,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${queue.size} queued videos for your TV session",
                    color = DreamingColors.TextSecondary,
                    fontSize = 14.sp
                )
            }

            if (queue.isNotEmpty()) {
                Button(
                    onClick = viewModel::clear,
                    colors = ButtonDefaults.colors(
                        containerColor = DreamingColors.SurfaceElevated,
                        contentColor = Color.White,
                        focusedContainerColor = DreamingColors.Danger,
                        focusedContentColor = Color.White
                    )
                ) {
                    Text("Clear Queue")
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        if (queue.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = "Your TV watch queue is empty. Open any video to add it to Queue.",
                    color = DreamingColors.TextSecondary,
                    fontSize = 16.sp
                )
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(bottom = 36.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                itemsIndexed(queue, key = { _, item -> item.videoId }) { index, item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(DreamingColors.SurfaceElevated)
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        Text(
                            text = "${index + 1}",
                            color = DreamingColors.OrangeBright,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.width(28.dp)
                        )

                        AsyncImage(
                            model = item.thumbnailUrl,
                            contentDescription = item.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .width(156.dp)
                                .aspectRatio(16f / 9f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(DreamingColors.Surface)
                        )

                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                LevelBadge(level = item.level)
                                if (item.isPremium) PremiumBadge()
                                if (item.durationSeconds > 0L) {
                                    Text(
                                        text = formatDuration(item.durationSeconds),
                                        color = DreamingColors.TextSecondary,
                                        fontSize = 12.sp
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = item.title,
                                color = Color.White,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (item.guides.isNotBlank()) {
                                Text(
                                    text = item.guides,
                                    color = DreamingColors.TextSecondary,
                                    fontSize = 13.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = { onVideoClick(item.videoId) },
                                colors = ButtonDefaults.colors(
                                    containerColor = DreamingColors.OrangePrimary,
                                    contentColor = Color.White,
                                    focusedContainerColor = DreamingColors.OrangeBright,
                                    focusedContentColor = Color.Black
                                )
                            ) {
                                Text("Open")
                            }
                            Button(
                                onClick = { viewModel.remove(item.videoId) },
                                colors = ButtonDefaults.colors(
                                    containerColor = DreamingColors.Surface,
                                    contentColor = DreamingColors.TextSecondary,
                                    focusedContainerColor = DreamingColors.Danger,
                                    focusedContentColor = Color.White
                                )
                            ) {
                                Text("Remove")
                            }
                        }
                    }
                }
            }
        }
    }
}

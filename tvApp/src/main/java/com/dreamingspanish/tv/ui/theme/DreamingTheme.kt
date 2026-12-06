package com.dreamingspanish.tv.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.tv.material3.darkColorScheme
import com.dreamingspanish.tv.domain.model.VideoLevel
import java.util.Locale

object DreamingColors {
    val Background = Color(0xFF0B1120)
    val Surface = Color(0xFF131C31)
    val SurfaceElevated = Color(0xFF1E293B)
    val SurfaceFocused = Color(0xFF283548)

    val OrangePrimary = Color(0xFFF97316)
    val OrangeBright = Color(0xFFFB923C)
    val GoldPremium = Color(0xFFFBBF24)
    val TealAccent = Color(0xFF14B8A6)

    val Superbeginner = Color(0xFF22C55E)
    val Beginner = Color(0xFF3B82F6)
    val Intermediate = Color(0xFFF59E0B)
    val Advanced = Color(0xFFA855F7)

    val TextPrimary = Color(0xFFF8FAFC)
    val TextSecondary = Color(0xFF94A3B8)
    val TextMuted = Color(0xFF64748B)
    val Danger = Color(0xFFEF4444)
}

fun dreamingTvColorScheme() = darkColorScheme(
    primary = DreamingColors.OrangePrimary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF7C2D12),
    onPrimaryContainer = Color(0xFFFFEDD5),
    secondary = DreamingColors.TealAccent,
    onSecondary = Color.Black,
    background = DreamingColors.Background,
    onBackground = DreamingColors.TextPrimary,
    surface = DreamingColors.Surface,
    onSurface = DreamingColors.TextPrimary,
    surfaceVariant = DreamingColors.SurfaceElevated,
    onSurfaceVariant = DreamingColors.TextSecondary,
    inverseSurface = Color.White,
    inverseOnSurface = DreamingColors.Background
)

fun VideoLevel.badgeColor(): Color = when (this) {
    VideoLevel.SUPERBEGINNER -> DreamingColors.Superbeginner
    VideoLevel.BEGINNER -> DreamingColors.Beginner
    VideoLevel.INTERMEDIATE -> DreamingColors.Intermediate
    VideoLevel.ADVANCED -> DreamingColors.Advanced
}

fun formatDuration(seconds: Long): String {
    val clamped = seconds.coerceAtLeast(0L)
    val hours = clamped / 3600
    val minutes = (clamped % 3600) / 60
    val secs = clamped % 60
    return if (hours > 0) {
        String.format(Locale.US, "%d:%02d:%02d", hours, minutes, secs)
    } else {
        String.format(Locale.US, "%d:%02d", minutes, secs)
    }
}

fun formatMinutesLabel(seconds: Long): String {
    val mins = (seconds.coerceAtLeast(0L) / 60L)
    return if (mins >= 60) {
        val h = mins / 60
        val m = mins % 60
        if (m == 0L) "${h}h" else "${h}h ${m}m"
    } else {
        "${mins}m"
    }
}

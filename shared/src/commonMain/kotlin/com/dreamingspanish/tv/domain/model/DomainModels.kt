package com.dreamingspanish.tv.domain.model

enum class VideoLevel(val apiValue: String, val displayName: String, val sortOrder: Int) {
    SUPERBEGINNER("superbeginner", "Superbeginner", 0),
    BEGINNER("beginner", "Beginner", 1),
    INTERMEDIATE("intermediate", "Intermediate", 2),
    ADVANCED("advanced", "Advanced", 3);

    companion object {
        fun fromApi(value: String?): VideoLevel =
            entries.firstOrNull { it.apiValue.equals(value, ignoreCase = true) } ?: BEGINNER
    }
}

enum class VideoSort(val displayName: String) {
    NEW("Newest"),
    OLD("Oldest"),
    EASY("Easiest"),
    HARD("Hardest"),
    SHORT("Shortest"),
    LONG("Longest"),
    RANDOM("Random")
}

data class Video(
    val id: String,
    val title: String,
    val description: String? = null,
    val level: VideoLevel,
    val durationSeconds: Long,
    val publishedAt: String? = null,
    val guides: List<String> = emptyList(),
    val tags: List<String> = emptyList(),
    val isPremium: Boolean = false,
    val endCutoutSeconds: Int = 0,
    val difficultyScore: Int? = null,
    val soundQuality: String? = null,
    val seriesId: String? = null,
    val language: String = "es",
    val thumbnailUrl: String
)

data class VideoDetail(
    val video: Video,
    val hlsUrl: String?,
    val subtitlesUrl: String?,
    val youtubeId: String? = null
)

data class Guide(
    val name: String,
    val country: String?,
    val isMainTeacher: Boolean,
    val language: String = "es"
)

data class Series(
    val id: String,
    val title: String,
    val description: String? = null,
    val level: VideoLevel?,
    val language: String = "es",
    val episodeIds: List<String> = emptyList(),
    val episodeCount: Int = episodeIds.size,
    val totalDurationSeconds: Long = 0L,
    val isPremium: Boolean = false,
    val horizontalBannerUrl: String,
    val verticalPosterUrl: String
)

data class LanguageOption(
    val code: String,
    val name: String,
    val enableSeries: Boolean = true
)

data class UserAccount(
    val id: String,
    val email: String?,
    val name: String?,
    val username: String?,
    val pictureUrl: String?,
    val isPremium: Boolean,
    val watchTimeSeconds: Long,
    val externalTimeSeconds: Long,
    val dailyGoalSeconds: Long,
    val activeLanguage: String = "es"
) {
    val totalInputSeconds: Long get() = watchTimeSeconds + externalTimeSeconds
    val totalInputHours: Double get() = totalInputSeconds / 3600.0
}

data class AuthSession(
    val isSignedIn: Boolean = false,
    val isEphemeral: Boolean = false,
    val user: UserAccount? = null
)

data class WatchedProgress(
    val videoId: String,
    val positionSeconds: Long,
    val durationSeconds: Long,
    val isWatched: Boolean,
    val lastWatchedMillis: Long,
    val title: String = "",
    val thumbnailUrl: String = "",
    val guides: String = "",
    val level: VideoLevel = VideoLevel.BEGINNER
) {
    val progressFraction: Float
        get() = if (durationSeconds > 0L) {
            (positionSeconds.toFloat() / durationSeconds.toFloat()).coerceIn(0f, 1f)
        } else 0f
}

data class QueueEntry(
    val videoId: String,
    val title: String,
    val thumbnailUrl: String,
    val guides: String,
    val level: VideoLevel,
    val durationSeconds: Long,
    val isPremium: Boolean,
    val position: Int
)

data class DayWatchSummary(
    val dateIso: String,
    val watchedSeconds: Long,
    val dailyGoalSeconds: Long
) {
    val progressFraction: Float
        get() = if (dailyGoalSeconds > 0L) {
            (watchedSeconds.toFloat() / dailyGoalSeconds.toFloat()).coerceIn(0f, 1f)
        } else 0f
}

data class RoadmapLevel(
    val levelNumber: Int,
    val title: String,
    val minHours: Int,
    val nextLevelHours: Int?,
    val description: String
) {
    companion object {
        val levels: List<RoadmapLevel> = listOf(
            RoadmapLevel(1, "Level 1 — Superbeginner", 0, 50, "Starting from zero with clear visual context and slow speech."),
            RoadmapLevel(2, "Level 2 — Early Beginner", 50, 150, "Understanding everyday topics with simple vocabulary."),
            RoadmapLevel(3, "Level 3 — Beginner", 150, 300, "Following stories and explanations designed for learners."),
            RoadmapLevel(4, "Level 4 — Intermediate", 300, 600, "Comfortable with clear native speech on familiar subjects."),
            RoadmapLevel(5, "Level 5 — Upper Intermediate", 600, 1000, "Understanding fast conversations and native media."),
            RoadmapLevel(6, "Level 6 — Advanced", 1000, 1500, "Following almost all native content effortlessly."),
            RoadmapLevel(7, "Level 7 — Fluent Mastery", 1500, null, "Native-like comprehension across accents and topics.")
        )

        fun forHours(hours: Double): RoadmapLevel =
            levels.lastOrNull { hours >= it.minHours } ?: levels.first()
    }
}

data class VideoFilter(
    val query: String = "",
    val level: VideoLevel? = null,
    val guide: String? = null,
    val country: String? = null,
    val tag: String? = null,
    val sort: VideoSort = VideoSort.NEW,
    val hideWatched: Boolean = false,
    val freeOnly: Boolean = false
)

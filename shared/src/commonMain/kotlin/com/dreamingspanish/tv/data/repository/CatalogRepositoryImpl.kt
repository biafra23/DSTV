package com.dreamingspanish.tv.data.repository

import com.dreamingspanish.tv.api.DreamingSpanishCatalogApi
import com.dreamingspanish.tv.data.mapper.toDomain
import com.dreamingspanish.tv.domain.model.Guide
import com.dreamingspanish.tv.domain.model.LanguageOption
import com.dreamingspanish.tv.domain.model.Series
import com.dreamingspanish.tv.domain.model.Video
import com.dreamingspanish.tv.domain.model.VideoDetail
import com.dreamingspanish.tv.domain.model.VideoFilter
import com.dreamingspanish.tv.domain.model.VideoSort
import com.dreamingspanish.tv.domain.repository.AuthRepository
import com.dreamingspanish.tv.domain.repository.CatalogRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class CatalogRepositoryImpl(
    private val catalogApi: DreamingSpanishCatalogApi,
    private val authRepository: AuthRepository
) : CatalogRepository {

    private val mutex = Mutex()
    private var lastModifiedByLang: MutableMap<String, String> = mutableMapOf()
    private var loadedLanguage: String? = null

    private val _videos = MutableStateFlow<List<Video>>(emptyList())
    override val videos: StateFlow<List<Video>> = _videos.asStateFlow()

    private val _guides = MutableStateFlow<List<Guide>>(emptyList())
    override val guides: StateFlow<List<Guide>> = _guides.asStateFlow()

    private val _series = MutableStateFlow<List<Series>>(emptyList())
    override val series: StateFlow<List<Series>> = _series.asStateFlow()

    private val _languages = MutableStateFlow<List<LanguageOption>>(
        listOf(LanguageOption(code = "es", name = "Spanish", enableSeries = true))
    )
    override val languages: StateFlow<List<LanguageOption>> = _languages.asStateFlow()

    override suspend fun refreshCatalog(force: Boolean): Result<List<Video>> = mutex.withLock {
        runCatching {
            val lang = authRepository.activeLanguage.value
            if (!force && loadedLanguage == lang && _videos.value.isNotEmpty()) {
                return@runCatching _videos.value
            }
            val ifModifiedSince = if (force || loadedLanguage != lang) null else lastModifiedByLang[lang]
            val result = catalogApi.getStaticCatalog(
                language = lang,
                ifModifiedSince = ifModifiedSince
            )
            if (result.notModified && _videos.value.isNotEmpty()) {
                return@runCatching _videos.value
            }
            val catalog = result.catalog
            if (catalog != null) {
                val mappedVideos = catalog.videos
                    .map { it.toDomain() }
                    .sortedByDescending { it.publishedAt ?: "" }
                val mappedGuides = catalog.guides.map { it.toDomain() }
                _videos.value = mappedVideos
                _guides.value = mappedGuides
                loadedLanguage = lang
                result.lastModified?.let { lastModifiedByLang[lang] = it }
                mappedVideos
            } else {
                // Authenticated fallback to /api/videos
                authRepository.ensureSessionInitialized()
                val fallback = catalogApi.getVideos().videos
                    .map { it.toDomain() }
                    .sortedByDescending { it.publishedAt ?: "" }
                _videos.value = fallback
                loadedLanguage = lang
                fallback
            }
        }
    }

    override suspend fun refreshSeries(): Result<List<Series>> = runCatching {
        authRepository.ensureSessionInitialized()
        val lang = authRepository.activeLanguage.value
        val mapped = catalogApi.getSeries().series
            .map { it.toDomain() }
            .filter { it.language.equals(lang, ignoreCase = true) || it.language.isBlank() }
        _series.value = mapped
        mapped
    }

    override suspend fun refreshLanguages(): Result<List<LanguageOption>> = runCatching {
        val mapped = catalogApi.getLanguages().languages.map { it.toDomain() }
        if (mapped.isNotEmpty()) {
            _languages.value = mapped
        }
        _languages.value
    }

    override suspend fun getVideoById(videoId: String): Video? {
        if (_videos.value.isEmpty()) {
            refreshCatalog()
        }
        return _videos.value.firstOrNull { it.id == videoId }
    }

    override suspend fun getVideoDetail(videoId: String): Result<VideoDetail> = runCatching {
        authRepository.ensureSessionInitialized()
        catalogApi.getVideoDetail(videoId).video.toDomain()
    }

    override suspend fun getSeriesById(seriesId: String): Series? {
        if (_series.value.isEmpty()) {
            refreshSeries()
        }
        return _series.value.firstOrNull { it.id == seriesId }
    }

    override fun filterVideos(
        videos: List<Video>,
        guides: List<Guide>,
        filter: VideoFilter,
        watchedIds: Set<String>
    ): List<Video> {
        val countryGuideNames: Set<String>? = filter.country?.let { targetCountry ->
            guides.filter { it.country.equals(targetCountry, ignoreCase = true) }
                .map { it.name.lowercase() }
                .toSet()
        }
        val q = filter.query.trim().lowercase()

        val filtered = videos.filter { video ->
            if (filter.level != null && video.level != filter.level) return@filter false
            if (filter.freeOnly && video.isPremium) return@filter false
            if (filter.hideWatched && video.id in watchedIds) return@filter false
            if (filter.guide != null && video.guides.none { it.equals(filter.guide, ignoreCase = true) }) {
                return@filter false
            }
            if (countryGuideNames != null && video.guides.none { it.lowercase() in countryGuideNames }) {
                return@filter false
            }
            if (filter.tag != null && video.tags.none { it.equals(filter.tag, ignoreCase = true) }) {
                return@filter false
            }
            if (q.isNotEmpty()) {
                val matchesTitle = video.title.lowercase().contains(q)
                val matchesGuide = video.guides.any { it.lowercase().contains(q) }
                val matchesTag = video.tags.any { it.lowercase().contains(q) }
                if (!matchesTitle && !matchesGuide && !matchesTag) return@filter false
            }
            true
        }

        return when (filter.sort) {
            VideoSort.NEW -> filtered.sortedByDescending { it.publishedAt ?: "" }
            VideoSort.OLD -> filtered.sortedBy { it.publishedAt ?: "" }
            VideoSort.EASY -> filtered.sortedWith(
                compareBy<Video> { it.difficultyScore ?: Int.MAX_VALUE }
                    .thenBy { it.level.sortOrder }
            )
            VideoSort.HARD -> filtered.sortedWith(
                compareByDescending<Video> { it.difficultyScore ?: Int.MIN_VALUE }
                    .thenByDescending { it.level.sortOrder }
            )
            VideoSort.SHORT -> filtered.sortedBy { it.durationSeconds }
            VideoSort.LONG -> filtered.sortedByDescending { it.durationSeconds }
            VideoSort.RANDOM -> filtered.shuffled()
        }
    }
}

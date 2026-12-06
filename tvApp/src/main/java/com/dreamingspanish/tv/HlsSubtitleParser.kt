package com.dreamingspanish.tv

import chaintech.videoplayer.util.SubtitleTrack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

internal object HlsSubtitleParser {

    private val languageRegex = Regex("""LANGUAGE="([^"]+)"""")
    private val nameRegex = Regex("""NAME="([^"]+)"""")
    private val groupIdRegex = Regex("""GROUP-ID="([^"]+)"""")
    private val uriRegex = Regex("""URI="([^"]+)"""")

    suspend fun fetchSubtitleTracks(videoUrl: String): List<SubtitleTrack> {
        if (!videoUrl.contains(".m3u8", ignoreCase = true)) return emptyList()
        return withContext(Dispatchers.IO) {
            runCatching {
                val connection = (URL(videoUrl).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 10_000
                    readTimeout = 10_000
                    instanceFollowRedirects = true
                }
                try {
                    if (connection.responseCode in 200..299) {
                        val content = connection.inputStream.bufferedReader().use { it.readText() }
                        parseSubtitleTracks(content, videoUrl)
                    } else {
                        emptyList()
                    }
                } finally {
                    connection.disconnect()
                }
            }.getOrDefault(emptyList())
        }
    }

    fun parseSubtitleTracks(m3u8Content: String, baseUrl: String): List<SubtitleTrack> {
        val baseUri = baseUrl.substringBefore("?").substringBeforeLast("/")
        val tracks = mutableListOf<SubtitleTrack>()

        for (rawLine in m3u8Content.lineSequence()) {
            val line = rawLine.trim()
            if (!line.startsWith("#EXT-X-MEDIA") || !line.contains("TYPE=SUBTITLES")) continue

            val language = languageRegex.find(line)?.groupValues?.get(1)?.trim()
                ?.takeIf { it.isNotEmpty() } ?: continue
            val uri = uriRegex.find(line)?.groupValues?.get(1)?.trim()
                ?.takeIf { it.isNotEmpty() } ?: ""
            val name = nameRegex.find(line)?.groupValues?.get(1)?.trim()
                ?.takeIf { it.isNotEmpty() }
                ?: displayNameForLanguage(language)
            val groupId = groupIdRegex.find(line)?.groupValues?.get(1)?.trim()
                ?.takeIf { it.isNotEmpty() } ?: "subs"

            val fullUrl = when {
                uri.isEmpty() -> ""
                uri.startsWith("http://", ignoreCase = true) ||
                    uri.startsWith("https://", ignoreCase = true) -> uri
                else -> "$baseUri/${uri.trimStart('/')}"
            }

            tracks.add(
                SubtitleTrack(
                    language = language,
                    name = name,
                    groupId = groupId,
                    url = fullUrl,
                    isDefault = false
                )
            )
        }

        return deduplicate(tracks)
    }

    fun mergeTracks(
        parsedTracks: List<SubtitleTrack>,
        hostTracks: List<SubtitleTrack>,
        fallbackSubtitleUrl: String? = null,
        fallbackLanguage: String = "es"
    ): List<SubtitleTrack> {
        val combined = deduplicate(
            (parsedTracks + hostTracks).map { it.copy(isDefault = false) }
        )
        if (combined.isNotEmpty()) return combined

        if (!fallbackSubtitleUrl.isNullOrBlank()) {
            val lang = fallbackLanguage.ifBlank { "es" }
            return listOf(
                SubtitleTrack(
                    language = lang,
                    name = displayNameForLanguage(lang),
                    groupId = "subs",
                    url = fallbackSubtitleUrl,
                    isDefault = false
                )
            )
        }
        return emptyList()
    }

    private fun deduplicate(tracks: List<SubtitleTrack>): List<SubtitleTrack> {
        val seen = LinkedHashSet<String>()
        val result = mutableListOf<SubtitleTrack>()
        for (track in tracks) {
            val key = "${track.language.lowercase(Locale.ROOT)}|${track.name.lowercase(Locale.ROOT)}"
            if (seen.add(key)) {
                result.add(track)
            }
        }
        return result
    }

    private fun displayNameForLanguage(languageCode: String): String {
        val normalized = languageCode.substringBefore("-").lowercase(Locale.ROOT)
        val display = Locale.forLanguageTag(normalized).getDisplayLanguage(Locale.ENGLISH)
        return if (display.isNotBlank() && !display.equals(normalized, ignoreCase = true)) {
            display.replaceFirstChar { it.titlecase(Locale.ENGLISH) }
        } else {
            languageCode.uppercase(Locale.ROOT)
        }
    }
}

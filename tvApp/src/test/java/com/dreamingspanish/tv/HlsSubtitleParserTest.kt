package com.dreamingspanish.tv

import chaintech.videoplayer.util.SubtitleTrack
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HlsSubtitleParserTest {

    @Test
    fun parseSubtitleTracks_parsesStandardAndHyphenatedLanguagesWithDefaultOff() {
        val manifest = """
            #EXTM3U
            #EXT-X-VERSION:3
            #EXT-X-MEDIA:TYPE=SUBTITLES,GROUP-ID="subs",NAME="Spanish",DEFAULT=YES,AUTOSELECT=YES,FORCED=NO,LANGUAGE="es",URI="captions/es.m3u8"
            #EXT-X-MEDIA:TYPE=SUBTITLES,GROUP-ID="subs",NAME="Spanish (auto)",DEFAULT=NO,AUTOSELECT=YES,FORCED=NO,LANGUAGE="es-auto",URI="captions/es-auto.m3u8"
            #EXT-X-MEDIA:TYPE=SUBTITLES,GROUP-ID="subs",NAME="English",DEFAULT=NO,AUTOSELECT=NO,FORCED=NO,LANGUAGE="en-US",URI="https://cdn.example.com/en.m3u8"
            #EXT-X-MEDIA:TYPE=AUDIO,GROUP-ID="audio",NAME="Spanish",DEFAULT=YES,LANGUAGE="es",URI="audio/es.m3u8"
        """.trimIndent()

        val tracks = HlsSubtitleParser.parseSubtitleTracks(
            m3u8Content = manifest,
            baseUrl = "https://vz-test.b-cdn.net/abc123/playlist.m3u8?token=xyz"
        )

        assertEquals(3, tracks.size)

        assertEquals("es", tracks[0].language)
        assertEquals("Spanish", tracks[0].name)
        assertEquals("https://vz-test.b-cdn.net/abc123/captions/es.m3u8", tracks[0].url)
        assertFalse(tracks[0].isDefault)

        assertEquals("es-auto", tracks[1].language)
        assertEquals("Spanish (auto)", tracks[1].name)
        assertEquals("https://vz-test.b-cdn.net/abc123/captions/es-auto.m3u8", tracks[1].url)
        assertFalse(tracks[1].isDefault)

        assertEquals("en-US", tracks[2].language)
        assertEquals("English", tracks[2].name)
        assertEquals("https://cdn.example.com/en.m3u8", tracks[2].url)
        assertFalse(tracks[2].isDefault)
    }

    @Test
    fun mergeTracks_deduplicatesAndNormalizesHostTracks() {
        val parsed = listOf(
            SubtitleTrack(
                language = "es",
                name = "Spanish",
                groupId = "subs",
                url = "https://cdn.example.com/es.m3u8",
                isDefault = false
            )
        )
        val host = listOf(
            SubtitleTrack(
                language = "ES",
                name = "spanish",
                groupId = "subs",
                url = "https://cdn.example.com/es.m3u8",
                isDefault = true
            ),
            SubtitleTrack(
                language = "en",
                name = "English",
                groupId = "subs",
                url = "https://cdn.example.com/en.m3u8",
                isDefault = true
            )
        )

        val merged = HlsSubtitleParser.mergeTracks(parsedTracks = parsed, hostTracks = host)

        assertEquals(2, merged.size)
        assertEquals("es", merged[0].language)
        assertEquals("en", merged[1].language)
        assertTrue(merged.none { it.isDefault })
    }

    @Test
    fun mergeTracks_usesFallbackUrlOnlyWhenNoHlsTracksExist() {
        val fallbackOnly = HlsSubtitleParser.mergeTracks(
            parsedTracks = emptyList(),
            hostTracks = emptyList(),
            fallbackSubtitleUrl = "https://vz-test.b-cdn.net/abc123/subtitles.webvtt",
            fallbackLanguage = "es"
        )

        assertEquals(1, fallbackOnly.size)
        assertEquals("es", fallbackOnly[0].language)
        assertEquals("Spanish", fallbackOnly[0].name)
        assertFalse(fallbackOnly[0].isDefault)
    }
}

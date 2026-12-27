package com.woodamp.player.audio

import android.net.Uri
import com.woodamp.player.model.Track

/**
 * Curated freely available, verified direct MP3/AAC streams of popular rock radio stations
 * compatible with any generic player (ExoPlayer, VLC, HTML5 audio).
 */
object FreeRadioStreams {

    fun getStreams(): List<Track> = listOf(
        Track(
            id = "stream_181_eagle",
            uri = Uri.parse("https://listen.181fm.com/181-eagle_128k.mp3"),
            title = "The Eagle — Classic Rock",
            artist = "181.FM",
            album = "Live Rock Radio",
            durationMs = 0L,
            bitrateKbps = 128,
            sampleRateKhz = 44,
            isLiveStream = true
        ),
        Track(
            id = "stream_181_hairband",
            uri = Uri.parse("https://listen.181fm.com/181-hairband_128k.mp3"),
            title = "80s Hairband — Classic Hard Rock",
            artist = "181.FM",
            album = "Live Rock Radio",
            durationMs = 0L,
            bitrateKbps = 128,
            sampleRateKhz = 44,
            isLiveStream = true
        ),
        Track(
            id = "stream_rp_rock",
            uri = Uri.parse("https://stream.radioparadise.com/rock-128"),
            title = "Rock Mix (Ad-Free Hi-Fi)",
            artist = "Radio Paradise",
            album = "Live Rock Radio",
            durationMs = 0L,
            bitrateKbps = 128,
            sampleRateKhz = 44,
            isLiveStream = true
        ),
        Track(
            id = "stream_radiobob_classic",
            uri = Uri.parse("https://streams.radiobob.de/bob-classicrock/mp3-192/mediaplayer"),
            title = "Classic Rock (192k Stereo)",
            artist = "RADIO BOB!",
            album = "Live Rock Radio",
            durationMs = 0L,
            bitrateKbps = 192,
            sampleRateKhz = 44,
            isLiveStream = true
        ),
        Track(
            id = "stream_rockantenne_classic",
            uri = Uri.parse("https://s3-webradio.rockantenne.de/classic-perlen/stream/mp3"),
            title = "Classic Perlen — Classic Rock",
            artist = "ROCK ANTENNE",
            album = "Live Rock Radio",
            durationMs = 0L,
            bitrateKbps = 128,
            sampleRateKhz = 44,
            isLiveStream = true
        ),
        Track(
            id = "stream_181_rock40",
            uri = Uri.parse("https://listen.181fm.com/181-rock40_128k.mp3"),
            title = "Rock 40 — Rock & Roll Hits",
            artist = "181.FM",
            album = "Live Rock Radio",
            durationMs = 0L,
            bitrateKbps = 128,
            sampleRateKhz = 44,
            isLiveStream = true
        ),
        Track(
            id = "stream_181_buzz",
            uri = Uri.parse("https://listen.181fm.com/181-buzz_128k.mp3"),
            title = "The Buzz — 90s Alternative Rock",
            artist = "181.FM",
            album = "Live Rock Radio",
            durationMs = 0L,
            bitrateKbps = 128,
            sampleRateKhz = 44,
            isLiveStream = true
        ),
        Track(
            id = "stream_rockantenne_live",
            uri = Uri.parse("https://s1-webradio.rockantenne.de/rockantenne/stream/mp3"),
            title = "Live Rock Radio",
            artist = "ROCK ANTENNE",
            album = "Live Rock Radio",
            durationMs = 0L,
            bitrateKbps = 128,
            sampleRateKhz = 44,
            isLiveStream = true
        ),
        Track(
            id = "stream_somafm_70s",
            uri = Uri.parse("https://ice1.somafm.com/seventies-128-mp3"),
            title = "Left Coast 70s (70s Album Rock)",
            artist = "SomaFM",
            album = "Live Rock Radio",
            durationMs = 0L,
            bitrateKbps = 128,
            sampleRateKhz = 44,
            isLiveStream = true
        ),
        Track(
            id = "stream_rp_main",
            uri = Uri.parse("https://stream.radioparadise.com/mp3-128"),
            title = "Main Mix — Eclectic Rock",
            artist = "Radio Paradise",
            album = "Live Rock Radio",
            durationMs = 0L,
            bitrateKbps = 128,
            sampleRateKhz = 44,
            isLiveStream = true
        )
    )
}

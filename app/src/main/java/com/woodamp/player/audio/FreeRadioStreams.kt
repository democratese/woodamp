package com.woodamp.player.audio

import android.net.Uri
import com.woodamp.player.model.Track

/**
 * Curated freely available, ad-free, listener-supported internet radio MP3 streams
 * verified for direct ExoPlayer playback.
 */
object FreeRadioStreams {

    fun getStreams(): List<Track> = listOf(
        Track(
            id = "stream_somafm_70s",
            uri = Uri.parse("https://ice1.somafm.com/seventies-128-mp3"),
            title = "Left Coast 70s (Classic 70s Rock)",
            artist = "SomaFM",
            album = "Live Internet Radio",
            durationMs = 0L,
            bitrateKbps = 128,
            sampleRateKhz = 44,
            isLiveStream = true
        ),
        Track(
            id = "stream_somafm_vapor",
            uri = Uri.parse("https://ice1.somafm.com/vaporwaves-128-mp3"),
            title = "Vaporwaves (80s Retro Synth)",
            artist = "SomaFM",
            album = "Live Internet Radio",
            durationMs = 0L,
            bitrateKbps = 128,
            sampleRateKhz = 44,
            isLiveStream = true
        ),
        Track(
            id = "stream_somafm_groove",
            uri = Uri.parse("https://ice1.somafm.com/groovesalad-128-mp3"),
            title = "Groove Salad (Chill & Ambient)",
            artist = "SomaFM",
            album = "Live Internet Radio",
            durationMs = 0L,
            bitrateKbps = 128,
            sampleRateKhz = 44,
            isLiveStream = true
        ),
        Track(
            id = "stream_radioparadise",
            uri = Uri.parse("https://stream.radioparadise.com/mp3-128"),
            title = "Main Mix (Eclectic Hi-Fi Rock)",
            artist = "Radio Paradise",
            album = "Live Internet Radio",
            durationMs = 0L,
            bitrateKbps = 128,
            sampleRateKhz = 44,
            isLiveStream = true
        ),
        Track(
            id = "stream_somafm_secret",
            uri = Uri.parse("https://ice1.somafm.com/secretagent-128-mp3"),
            title = "Secret Agent (Vintage Spy Lounge)",
            artist = "SomaFM",
            album = "Live Internet Radio",
            durationMs = 0L,
            bitrateKbps = 128,
            sampleRateKhz = 44,
            isLiveStream = true
        ),
        Track(
            id = "stream_somafm_defcon",
            uri = Uri.parse("https://ice1.somafm.com/defcon-128-mp3"),
            title = "DEF CON Radio (Electronic)",
            artist = "SomaFM",
            album = "Live Internet Radio",
            durationMs = 0L,
            bitrateKbps = 128,
            sampleRateKhz = 44,
            isLiveStream = true
        ),
        Track(
            id = "stream_somafm_drone",
            uri = Uri.parse("https://ice1.somafm.com/dronezone-128-mp3"),
            title = "Drone Zone (Deep Atmospheric)",
            artist = "SomaFM",
            album = "Live Internet Radio",
            durationMs = 0L,
            bitrateKbps = 128,
            sampleRateKhz = 44,
            isLiveStream = true
        )
    )
}

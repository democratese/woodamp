package com.woodamp.player.audio

import android.content.ContentUris
import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.MediaStore
import android.provider.OpenableColumns
import com.woodamp.player.model.Track

object MusicLibraryScanner {

    private val SUPPORTED_EXTENSIONS = setOf("mp3", "wav", "flac", "m4a", "ogg", "aac", "opus", "wma")

    /**
     * Scans ALL user audio files on the device (including MP3 and WAV in Music/, Downloads/, etc.)
     * without requiring MediaStore's IS_MUSIC flag, while excluding system ringtones/notifications/alarms.
     */
    fun scanDeviceAudio(context: Context): List<Track> {
        val tracks = mutableListOf<Track>()
        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.DISPLAY_NAME,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.MIME_TYPE,
            MediaStore.Audio.Media.IS_RINGTONE,
            MediaStore.Audio.Media.IS_NOTIFICATION,
            MediaStore.Audio.Media.IS_ALARM
        )
        val selection = "${MediaStore.Audio.Media.IS_RINGTONE} = 0 AND " +
            "${MediaStore.Audio.Media.IS_NOTIFICATION} = 0 AND " +
            "${MediaStore.Audio.Media.IS_ALARM} = 0"
        val sortOrder = "${MediaStore.Audio.Media.TITLE} ASC"

        try {
            context.contentResolver.query(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                projection,
                selection,
                null,
                sortOrder
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DISPLAY_NAME)
                val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.MIME_TYPE)

                while (cursor.moveToNext()) {
                    val displayName = cursor.getString(nameCol) ?: ""
                    val mime = (cursor.getString(mimeCol) ?: "").lowercase()
                    val ext = displayName.substringAfterLast('.', "").lowercase()

                    val isSupportedAudio = mime.startsWith("audio/") || ext in SUPPORTED_EXTENSIONS
                    if (!isSupportedAudio) continue

                    val duration = cursor.getLong(durationCol).coerceAtLeast(0L)
                    // Skip ultra-short UI click/beep sounds under 1s unless duration metadata is missing (0)
                    if (duration in 1L..999L) continue

                    val id = cursor.getLong(idCol)
                    val uri = ContentUris.withAppendedId(
                        MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                        id
                    )
                    val fallbackTitle = displayName.substringBeforeLast('.').ifBlank { "Track $id" }
                    val title = cursor.getString(titleCol)?.takeIf { it.isNotBlank() } ?: fallbackTitle
                    val artist = cursor.getString(artistCol)
                        ?.takeIf { it != "<unknown>" && it.isNotBlank() }
                        ?: "Local Audio"
                    val album = cursor.getString(albumCol)?.takeIf { it.isNotBlank() } ?: "Device Storage"
                    val isWav = ext == "wav" || mime.contains("wav")

                    tracks.add(
                        Track(
                            id = "media_$id",
                            uri = uri,
                            title = title,
                            artist = artist,
                            album = album,
                            durationMs = duration,
                            bitrateKbps = if (isWav) 1411 else 320,
                            sampleRateKhz = 44
                        )
                    )
                }
            }
        } catch (_: SecurityException) {
            // Permission not granted yet
        } catch (_: Exception) {
            // Ignore malformed MediaStore rows
        }
        return tracks
    }

    fun inspectUri(context: Context, uri: Uri): Track {
        var title: String? = null
        var artist: String? = null
        var album: String? = null
        var durationMs = 0L
        var bitrateKbps = 192
        var sampleRateKhz = 44

        val displayName = queryDisplayName(context, uri)
        val isWav = displayName?.lowercase()?.endsWith(".wav") == true

        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, uri)
            title = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)
            artist = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)
            album = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM)
            durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
            val bitrateBps = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITRATE)?.toIntOrNull()
            if (bitrateBps != null && bitrateBps > 0) {
                bitrateKbps = (bitrateBps / 1000).coerceIn(32, 3000)
            } else if (isWav) {
                bitrateKbps = 1411
            }
            val sr = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_SAMPLERATE)?.toIntOrNull()
            if (sr != null && sr > 0) {
                sampleRateKhz = (sr / 1000).coerceIn(8, 192)
            }
        } catch (_: Exception) {
            if (isWav) bitrateKbps = 1411
        } finally {
            try {
                retriever.release()
            } catch (_: Exception) {}
        }

        if (title.isNullOrBlank()) {
            title = displayName
                ?.substringBeforeLast('.')
                ?.takeIf { it.isNotBlank() }
                ?: "Audio File"
        }

        return Track(
            id = "uri_${uri.toString().hashCode()}_${System.nanoTime()}",
            uri = uri,
            title = title,
            artist = artist?.takeIf { it.isNotBlank() } ?: "Local Audio",
            album = album?.takeIf { it.isNotBlank() } ?: "Imported Audio",
            durationMs = durationMs,
            bitrateKbps = bitrateKbps,
            sampleRateKhz = sampleRateKhz
        )
    }

    private fun queryDisplayName(context: Context, uri: Uri): String? {
        return try {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            }
        } catch (_: Exception) {
            uri.lastPathSegment
        }
    }
}

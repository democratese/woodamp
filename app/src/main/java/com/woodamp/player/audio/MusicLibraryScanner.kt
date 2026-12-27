package com.woodamp.player.audio

import android.content.ContentUris
import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.provider.OpenableColumns
import com.woodamp.player.model.Track

object MusicLibraryScanner {

    private val SUPPORTED_EXTENSIONS = setOf("mp3", "wav", "flac", "m4a", "ogg", "aac", "opus", "wma")

    /**
     * Scans ALL user audio files on the device (MP3, WAV, FLAC, M4A, OGG, AAC),
     * deduplicates multiples of the same song (normalized title + artist + ~duration),
     * and attaches clear format & folder labels so users understand what they are picking.
     */
    fun scanDeviceAudio(context: Context): List<Track> {
        val tracks = mutableListOf<Track>()
        val seenKeys = mutableSetOf<String>()

        val projection = buildList {
            add(MediaStore.Audio.Media._ID)
            add(MediaStore.Audio.Media.TITLE)
            add(MediaStore.Audio.Media.DISPLAY_NAME)
            add(MediaStore.Audio.Media.ARTIST)
            add(MediaStore.Audio.Media.ALBUM)
            add(MediaStore.Audio.Media.DURATION)
            add(MediaStore.Audio.Media.MIME_TYPE)
            add(MediaStore.Audio.Media.IS_RINGTONE)
            add(MediaStore.Audio.Media.IS_NOTIFICATION)
            add(MediaStore.Audio.Media.IS_ALARM)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                add(MediaStore.Audio.Media.BUCKET_DISPLAY_NAME)
            }
        }.toTypedArray()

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
                val bucketCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    cursor.getColumnIndex(MediaStore.Audio.Media.BUCKET_DISPLAY_NAME)
                } else -1

                while (cursor.moveToNext()) {
                    val displayName = cursor.getString(nameCol) ?: ""
                    val mime = (cursor.getString(mimeCol) ?: "").lowercase()
                    val ext = displayName.substringAfterLast('.', "").lowercase()

                    val isSupportedAudio = mime.startsWith("audio/") || ext in SUPPORTED_EXTENSIONS
                    if (!isSupportedAudio) continue

                    val duration = cursor.getLong(durationCol).coerceAtLeast(0L)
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
                    val folder = if (bucketCol >= 0) {
                        cursor.getString(bucketCol)?.takeIf { it.isNotBlank() } ?: "Audio"
                    } else "Audio"

                    // Deduplicate multiples of the same song (normalized title + artist + 2-sec bucket)
                    val dedupKey = normalizeKey(title, artist, duration)
                    if (!seenKeys.add(dedupKey)) continue

                    val format = when {
                        ext == "wav" || mime.contains("wav") -> "WAV"
                        ext == "flac" || mime.contains("flac") -> "FLAC"
                        ext == "m4a" || mime.contains("mp4") -> "M4A"
                        ext == "ogg" || mime.contains("ogg") -> "OGG"
                        ext == "aac" || mime.contains("aac") -> "AAC"
                        else -> "MP3"
                    }

                    tracks.add(
                        Track(
                            id = "media_$id",
                            uri = uri,
                            title = title,
                            artist = artist,
                            album = album,
                            durationMs = duration,
                            bitrateKbps = if (format == "WAV") 1411 else 320,
                            sampleRateKhz = 44,
                            formatLabel = format,
                            folderName = folder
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

    fun normalizeKey(title: String, artist: String, durationMs: Long): String {
        val cleanTitle = title.lowercase().replace(Regex("[^a-z0-9]"), "")
        val cleanArtist = artist.lowercase().replace(Regex("[^a-z0-9]"), "")
        val durBucket = durationMs / 2500L
        return "$cleanTitle|$cleanArtist|$durBucket"
    }

    fun inspectUri(context: Context, uri: Uri): Track {
        var title: String? = null
        var artist: String? = null
        var album: String? = null
        var durationMs = 0L
        var bitrateKbps = 192
        var sampleRateKhz = 44

        val displayName = queryDisplayName(context, uri)
        val ext = displayName?.substringAfterLast('.', "")?.lowercase().orEmpty()
        val format = when (ext) {
            "wav" -> "WAV"
            "flac" -> "FLAC"
            "m4a" -> "M4A"
            "ogg" -> "OGG"
            "aac" -> "AAC"
            else -> "MP3"
        }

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
            } else if (format == "WAV") {
                bitrateKbps = 1411
            }
            val sr = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_SAMPLERATE)?.toIntOrNull()
            if (sr != null && sr > 0) {
                sampleRateKhz = (sr / 1000).coerceIn(8, 192)
            }
        } catch (_: Exception) {
            if (format == "WAV") bitrateKbps = 1411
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
            sampleRateKhz = sampleRateKhz,
            formatLabel = format,
            folderName = "Imported"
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

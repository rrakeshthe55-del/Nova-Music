package com.dhun.music.data.source

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import com.dhun.music.data.model.Track
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Device audio files via MediaStore. Needs the audio permission
 * (READ_MEDIA_AUDIO on Android 13+, READ_EXTERNAL_STORAGE below that).
 */
class LocalMusicSource(private val context: Context) : MusicSource {

    override val info = SourceInfo(
        id = "local",
        name = "Device",
        description = "Audio files on this phone",
        canSearch = true,
        canStream = true,
        canDownload = false,
        requiresKey = false,
        requiresNetwork = false,
        enabledByDefault = true
    )

    /** Full device scan; the library browser and search both use this. */
    suspend fun allTracks(): List<Track> = withContext(Dispatchers.IO) { scan() }

    private fun scan(): List<Track> {
        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        }

        val columns = mutableListOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.ALBUM_ID,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.DATE_ADDED
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            columns += MediaStore.Audio.Media.RELATIVE_PATH
        } else {
            @Suppress("DEPRECATION")
            columns += MediaStore.Audio.Media.DATA
        }
        val projection = columns.toTypedArray()

        val tracks = mutableListOf<Track>()
        val cursor = runCatching {
            context.contentResolver.query(
                collection,
                projection,
                "${MediaStore.Audio.Media.IS_MUSIC} != 0",
                null,
                "${MediaStore.Audio.Media.TITLE} ASC"
            )
        }.getOrNull() ?: return emptyList()

        cursor.use {
            val idColumn = it.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val titleColumn = it.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
            val artistColumn = it.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
            val albumColumn = it.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
            val albumIdColumn = it.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
            val durationColumn = it.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
            val addedColumn = it.getColumnIndex(MediaStore.Audio.Media.DATE_ADDED)
            val folderColumn = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                it.getColumnIndex(MediaStore.Audio.Media.RELATIVE_PATH)
            } else {
                @Suppress("DEPRECATION")
                it.getColumnIndex(MediaStore.Audio.Media.DATA)
            }

            while (it.moveToNext()) {
                val id = it.getLong(idColumn)
                val albumId = it.getLong(albumIdColumn)
                val rawFolder = if (folderColumn >= 0) it.getString(folderColumn) else null
                val folder = when {
                    rawFolder.isNullOrBlank() -> null
                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q -> rawFolder.trimEnd('/')
                    else -> rawFolder.substringBeforeLast('/', "")
                }
                tracks += Track(
                    id = "local-$id",
                    title = it.getString(titleColumn) ?: "Unknown track",
                    artist = it.getString(artistColumn) ?: "Unknown artist",
                    album = it.getString(albumColumn).orEmpty(),
                    durationSec = (it.getLong(durationColumn) / 1000L).toInt(),
                    imageUrl = albumArtUri(albumId),
                    streamUrl = ContentUris.withAppendedId(collection, id).toString(),
                    provider = info.name,
                    albumId = albumId.toString(),
                    folder = folder,
                    addedAt = if (addedColumn >= 0) it.getLong(addedColumn) * 1000L else null
                )
            }
        }
        return tracks
    }

    /** Genre names with their MediaStore id (Genres table). */
    suspend fun genres(): List<Pair<String, Long>> = withContext(Dispatchers.IO) {
        val result = mutableListOf<Pair<String, Long>>()
        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Audio.Genres.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
            MediaStore.Audio.Genres.EXTERNAL_CONTENT_URI
        }
        val cursor = runCatching {
            context.contentResolver.query(
                collection,
                arrayOf(MediaStore.Audio.Genres._ID, MediaStore.Audio.Genres.NAME),
                null,
                null,
                "${MediaStore.Audio.Genres.NAME} ASC"
            )
        }.getOrNull() ?: return@withContext emptyList()

        cursor.use {
            val idColumn = it.getColumnIndexOrThrow(MediaStore.Audio.Genres._ID)
            val nameColumn = it.getColumnIndexOrThrow(MediaStore.Audio.Genres.NAME)
            while (it.moveToNext()) {
                val name = it.getString(nameColumn)?.takeIf { value -> value.isNotBlank() }
                if (name != null) result += name to it.getLong(idColumn)
            }
        }
        result
    }

    /** Tracks belonging to one genre id. */
    suspend fun tracksForGenre(genreId: Long): List<Track> = withContext(Dispatchers.IO) {
        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Audio.Genres.Members.getContentUri(MediaStore.VOLUME_EXTERNAL, genreId)
        } else {
            MediaStore.Audio.Genres.Members.getContentUri("external", genreId)
        }
        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.ALBUM_ID,
            MediaStore.Audio.Media.DURATION
        )
        val tracks = mutableListOf<Track>()
        val cursor = runCatching {
            context.contentResolver.query(collection, projection, null, null, null)
        }.getOrNull() ?: return@withContext emptyList()

        cursor.use {
            val idColumn = it.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val titleColumn = it.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
            val artistColumn = it.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
            val albumColumn = it.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
            val albumIdColumn = it.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
            val durationColumn = it.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
            while (it.moveToNext()) {
                val id = it.getLong(idColumn)
                val albumId = it.getLong(albumIdColumn)
                tracks += Track(
                    id = "local-$id",
                    title = it.getString(titleColumn) ?: "Unknown track",
                    artist = it.getString(artistColumn) ?: "Unknown artist",
                    album = it.getString(albumColumn).orEmpty(),
                    durationSec = (it.getLong(durationColumn) / 1000L).toInt(),
                    imageUrl = albumArtUri(albumId),
                    streamUrl = ContentUris.withAppendedId(
                        MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL),
                        id
                    ).toString(),
                    provider = info.name,
                    albumId = albumId.toString()
                )
            }
        }
        tracks
    }

    private fun albumArtUri(albumId: Long): String =
        ContentUris.withAppendedId(
            Uri.parse("content://media/external/audio/albumart"),
            albumId
        ).toString()

    override suspend fun searchTracks(query: String, limit: Int): List<Track> {
        val cleaned = query.trim()
        if (cleaned.isEmpty()) return emptyList()
        return allTracks().filter {
            it.title.contains(cleaned, ignoreCase = true) ||
                it.artist.contains(cleaned, ignoreCase = true) ||
                it.album.contains(cleaned, ignoreCase = true)
        }.take(limit)
    }

    override suspend fun trending(limit: Int): List<Track> = allTracks().take(limit)
}

package com.dhun.music.data.local

import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import coil.imageLoader
import com.dhun.music.data.remote.Network
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

data class StorageUsage(
    val downloadsBytes: Long = 0,
    val imageCacheBytes: Long = 0,
    val httpCacheBytes: Long = 0,
    val appCacheBytes: Long = 0,
    val databaseBytes: Long = 0
) {
    val totalBytes: Long
        get() = downloadsBytes + imageCacheBytes + httpCacheBytes + appCacheBytes + databaseBytes
}

/** Sizes of everything Nova writes to disk, plus the clear actions. */
class StorageManager(
    private val context: Context,
    private val downloads: DownloadRepository
) {

    suspend fun usage(): StorageUsage = withContext(Dispatchers.IO) {
        val downloadBytes = downloads.entries.value.sumOf { entry ->
            runCatching { File(entry.path).length() }.getOrDefault(0L)
        }
        val imageCache = runCatching { context.imageLoader.diskCache?.size }.getOrNull() ?: 0L
        val http = Network.cacheSizeBytes()
        val appCache = dirSize(context.cacheDir) - imageCache - http
        val db = runCatching {
            context.getDatabasePath("nova.db").length() +
                File(context.getDatabasePath("nova.db").path + "-wal").length()
        }.getOrDefault(0L)

        StorageUsage(
            downloadsBytes = downloadBytes,
            imageCacheBytes = imageCache,
            httpCacheBytes = http,
            appCacheBytes = appCache.coerceAtLeast(0L),
            databaseBytes = db
        )
    }

    /**
     * Copies every downloaded file into the folder the user picked (SAF tree).
     * Downloads themselves stay app-private, so playback never depends on the
     * folder permission staying valid.
     */
    suspend fun copyDownloadsTo(treeUri: Uri): Int = withContext(Dispatchers.IO) {
        val tree = DocumentFile.fromTreeUri(context, treeUri) ?: return@withContext 0
        val folder = tree.findFile("Nova") ?: tree.createDirectory("Nova") ?: return@withContext 0
        var copied = 0
        downloads.entries.value.forEach { entry ->
            val file = File(entry.path)
            if (!file.exists()) return@forEach
            runCatching {
                folder.findFile(file.name)?.delete()
                val doc = folder.createFile("audio/mpeg", file.name) ?: return@forEach
                context.contentResolver.openOutputStream(doc.uri)?.use { output ->
                    file.inputStream().use { input -> input.copyTo(output) }
                }
                copied++
            }
        }
        copied
    }

    /** Cache only: downloaded audio is removed from the Downloads screen. */
    suspend fun clearCache() = withContext(Dispatchers.IO) {
        runCatching { context.imageLoader.memoryCache?.clear() }
        runCatching { context.imageLoader.diskCache?.clear() }
        Network.clearCache()
        context.cacheDir.listFiles()?.forEach { file ->
            runCatching { file.deleteRecursively() }
        }
    }

    private fun dirSize(dir: File): Long {
        if (!dir.exists()) return 0L
        return dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
    }
}

fun formatBytes(bytes: Long): String = when {
    bytes <= 0L -> "0 B"
    bytes < 1024 -> "$bytes B"
    bytes < 1024 * 1024 -> "%.0f KB".format(bytes / 1024f)
    bytes < 1024L * 1024L * 1024L -> "%.1f MB".format(bytes / (1024f * 1024f))
    else -> "%.2f GB".format(bytes / (1024f * 1024f * 1024f))
}

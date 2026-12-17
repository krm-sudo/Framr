package com.app.framr.data

import android.net.Uri
import androidx.compose.runtime.Immutable

@Immutable
data class MediaItem(
    val id: Long,
    val uri: Uri,
    val path: String,
    val displayName: String,
    val bucketName: String,
    val mimeType: String,
    val isVideo: Boolean,
    val durationMs: Long,
    val sizeBytes: Long,
    val width: Int,
    val height: Int,
    val dateModifiedSec: Long
)

@Immutable
data class AlbumFolder(
    val name: String,
    val coverItem: MediaItem,
    val count: Int,
    val items: List<MediaItem>
)

@Immutable
data class TrashedItem(
    val trashPath: String,
    val originalPath: String,
    val displayName: String,
    val isVideo: Boolean,
    val deletedAtMillis: Long
) {
    fun daysLeft(retentionDays: Int = 15): Int {
        val elapsedDays = ((System.currentTimeMillis() - deletedAtMillis) / 86_400_000L).toInt()
        return (retentionDays - elapsedDays).coerceAtLeast(0)
    }
}

@Immutable
data class VaultItem(
    val vaultPath: String,
    val originalPath: String,
    val displayName: String,
    val isVideo: Boolean,
    val hiddenAtMillis: Long
)

@Immutable
data class SmartCategory(
    val id: String,
    val name: String,
    val items: List<MediaItem>
) {
    val cover: MediaItem? get() = items.firstOrNull()
    val count: Int get() = items.size
}

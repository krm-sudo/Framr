package com.fathan.framr.data

import android.content.ContentUris
import android.content.Context
import android.media.MediaScannerConnection
import android.os.Build
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

object MediaRepository {

    suspend fun loadAllMedia(context: Context): List<MediaItem> = withContext(Dispatchers.IO) {
        val items = mutableListOf<MediaItem>()
        items.addAll(queryCollection(context, isVideo = false))
        items.addAll(queryCollection(context, isVideo = true))
        items
            .filter { item ->
                val lower = item.path.lowercase()
                !lower.contains("/framr_trash/") &&
                    !lower.contains("/.framr_trash/") &&
                    !lower.contains("/framr_vault/") &&
                    File(item.path).exists()
            }
            .sortedByDescending { it.dateModifiedSec }
    }

    fun groupByFolder(items: List<MediaItem>): List<AlbumFolder> {
        return items
            .groupBy { it.bucketName.ifBlank { "Lainnya" } }
            .map { (name, list) ->
                AlbumFolder(
                    name = name,
                    coverItem = list.first(),
                    count = list.size,
                    items = list
                )
            }
            .sortedByDescending { it.coverItem.dateModifiedSec }
    }

    fun rescanPaths(context: Context, paths: Array<String>) {
        MediaScannerConnection.scanFile(context, paths, null, null)
    }

    private fun queryCollection(context: Context, isVideo: Boolean): List<MediaItem> {
        val collection = if (isVideo) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
            } else {
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI
            }
        } else {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
            } else {
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI
            }
        }

        val idCol = MediaStore.MediaColumns._ID
        val dataCol = MediaStore.MediaColumns.DATA
        val nameCol = MediaStore.MediaColumns.DISPLAY_NAME
        val bucketCol = MediaStore.MediaColumns.BUCKET_DISPLAY_NAME
        val mimeCol = MediaStore.MediaColumns.MIME_TYPE
        val sizeCol = MediaStore.MediaColumns.SIZE
        val widthCol = MediaStore.MediaColumns.WIDTH
        val heightCol = MediaStore.MediaColumns.HEIGHT
        val dateCol = MediaStore.MediaColumns.DATE_MODIFIED

        val projection = mutableListOf(
            idCol, dataCol, nameCol, bucketCol, mimeCol, sizeCol, widthCol, heightCol, dateCol
        ).apply {
            if (isVideo) add(MediaStore.Video.VideoColumns.DURATION)
        }.toTypedArray()

        val result = mutableListOf<MediaItem>()
        context.contentResolver.query(
            collection,
            projection,
            null,
            null,
            "$dateCol DESC"
        )?.use { cursor ->
            val idxId = cursor.getColumnIndexOrThrow(idCol)
            val idxData = cursor.getColumnIndexOrThrow(dataCol)
            val idxName = cursor.getColumnIndexOrThrow(nameCol)
            val idxBucket = cursor.getColumnIndexOrThrow(bucketCol)
            val idxMime = cursor.getColumnIndexOrThrow(mimeCol)
            val idxSize = cursor.getColumnIndexOrThrow(sizeCol)
            val idxW = cursor.getColumnIndexOrThrow(widthCol)
            val idxH = cursor.getColumnIndexOrThrow(heightCol)
            val idxDate = cursor.getColumnIndexOrThrow(dateCol)
            val idxDur = if (isVideo) cursor.getColumnIndex(MediaStore.Video.VideoColumns.DURATION) else -1

            while (cursor.moveToNext()) {
                val id = cursor.getLong(idxId)
                val path = cursor.getString(idxData) ?: continue
                val uri = ContentUris.withAppendedId(collection, id)
                val bucket = cursor.getString(idxBucket) ?: File(path).parentFile?.name.orEmpty()
                result.add(
                    MediaItem(
                        id = id,
                        uri = uri,
                        path = path,
                        displayName = cursor.getString(idxName) ?: File(path).name,
                        bucketName = bucket,
                        mimeType = cursor.getString(idxMime) ?: if (isVideo) "video/*" else "image/*",
                        isVideo = isVideo,
                        durationMs = if (idxDur >= 0) cursor.getLong(idxDur) else 0L,
                        sizeBytes = cursor.getLong(idxSize),
                        width = cursor.getInt(idxW),
                        height = cursor.getInt(idxH),
                        dateModifiedSec = cursor.getLong(idxDate)
                    )
                )
            }
        }
        return result
    }
}

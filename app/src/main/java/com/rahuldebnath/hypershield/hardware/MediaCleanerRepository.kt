package com.rahuldebnath.hypershield.hardware

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

enum class CleanableCategory(val label: String) {
    LARGE_FILE("LARGE"),
    APK_PACKAGE("APK"),
    TEMP_FILE("TEMP"),
}

data class CleanableFileItem(
    val id: Long,
    val contentUri: Uri,
    val displayName: String,
    val sizeBytes: Long,
    val relativePath: String,
    val dateModifiedSec: Long,
    val category: CleanableCategory,
)

object MediaCleanerRepository {
    private const val LARGE_FILE_THRESHOLD_BYTES = 20L * 1024L * 1024L // 20 MB

    suspend fun scanCleanableFiles(context: Context): List<CleanableFileItem> = withContext(Dispatchers.IO) {
        val results = LinkedHashMap<Long, CleanableFileItem>()
        val urisToQuery = buildList {
            add(MediaStore.Files.getContentUri("external"))
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                add(MediaStore.Downloads.EXTERNAL_CONTENT_URI)
            }
        }

        val projection = buildList {
            add(MediaStore.MediaColumns._ID)
            add(MediaStore.MediaColumns.DISPLAY_NAME)
            add(MediaStore.MediaColumns.SIZE)
            add(MediaStore.MediaColumns.DATE_MODIFIED)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                add(MediaStore.MediaColumns.RELATIVE_PATH)
            }
        }.toTypedArray()

        val selection = buildString {
            append("${MediaStore.MediaColumns.SIZE} >= ?")
            append(" OR LOWER(${MediaStore.MediaColumns.DISPLAY_NAME}) LIKE ?")
            append(" OR LOWER(${MediaStore.MediaColumns.DISPLAY_NAME}) LIKE ?")
            append(" OR LOWER(${MediaStore.MediaColumns.DISPLAY_NAME}) LIKE ?")
            append(" OR LOWER(${MediaStore.MediaColumns.DISPLAY_NAME}) LIKE ?")
            append(" OR LOWER(${MediaStore.MediaColumns.DISPLAY_NAME}) LIKE ?")
        }
        val selectionArgs = arrayOf(
            LARGE_FILE_THRESHOLD_BYTES.toString(),
            "%.apk",
            "%.tmp",
            "%.temp",
            "%.log",
            "%.bak",
        )
        val sortOrder = "${MediaStore.MediaColumns.SIZE} DESC"

        for (collectionUri in urisToQuery) {
            try {
                context.contentResolver.query(
                    collectionUri,
                    projection,
                    selection,
                    selectionArgs,
                    sortOrder,
                )?.use { cursor ->
                    val idCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns._ID)
                    val nameCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DISPLAY_NAME)
                    val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.SIZE)
                    val dateCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DATE_MODIFIED)
                    val relPathCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        cursor.getColumnIndex(MediaStore.MediaColumns.RELATIVE_PATH)
                    } else {
                        -1
                    }

                    while (cursor.moveToNext()) {
                        val id = cursor.getLong(idCol)
                        if (results.containsKey(id)) continue
                        val name = cursor.getString(nameCol)?.takeIf { it.isNotBlank() } ?: continue
                        val size = cursor.getLong(sizeCol)
                        if (size <= 0L) continue
                        val lowerName = name.lowercase()
                        val isApk = lowerName.endsWith(".apk")
                        val isTemp = lowerName.endsWith(".tmp") ||
                            lowerName.endsWith(".temp") ||
                            lowerName.endsWith(".log") ||
                            lowerName.endsWith(".bak")
                        if (!isApk && !isTemp && size < LARGE_FILE_THRESHOLD_BYTES) continue

                        val itemUri = ContentUris.withAppendedId(collectionUri, id)
                        val relPath = if (relPathCol >= 0) {
                            cursor.getString(relPathCol).orEmpty().trimEnd('/')
                        } else {
                            "Internal Storage"
                        }
                        val category = when {
                            isApk -> CleanableCategory.APK_PACKAGE
                            isTemp -> CleanableCategory.TEMP_FILE
                            else -> CleanableCategory.LARGE_FILE
                        }
                        results[id] = CleanableFileItem(
                            id = id,
                            contentUri = itemUri,
                            displayName = name,
                            sizeBytes = size,
                            relativePath = relPath.ifBlank { "Internal Storage" },
                            dateModifiedSec = cursor.getLong(dateCol),
                            category = category,
                        )
                    }
                }
            } catch (_: SecurityException) {
                // Scoped storage safely limits access to readable MediaStore entries.
            } catch (_: Exception) {
                // Ignore unsupported OEM MediaStore projection quirks.
            }
        }

        results.values.sortedByDescending { it.sizeBytes }
    }

    suspend fun deleteLegacyFiles(context: Context, uris: List<Uri>): Int = withContext(Dispatchers.IO) {
        var deleted = 0
        for (uri in uris) {
            try {
                val rows = context.contentResolver.delete(uri, null, null)
                if (rows > 0) deleted++
            } catch (_: Exception) {
                // Skip protected or already removed item
            }
        }
        deleted
    }
}

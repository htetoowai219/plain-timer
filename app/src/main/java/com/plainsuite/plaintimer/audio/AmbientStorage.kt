package com.plainsuite.plaintimer.audio

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.webkit.MimeTypeMap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

class AmbientStorage(private val context: Context) {

    private val ambientDir: File
        get() = File(context.filesDir, "ambient").also { dir ->
            if (!dir.exists()) {
                dir.mkdirs()
            }
        }

    suspend fun importAudio(uri: Uri): Result<AmbientTrack> = withContext(Dispatchers.IO) {
        runCatching {
            val displayName = queryDisplayName(uri)
                ?: uri.lastPathSegment?.substringAfterLast('/')
                ?: "Custom Sound"
            val extension = resolveExtension(uri, displayName)
            val id = UUID.randomUUID().toString()
            val fileName = if (extension.isNotBlank()) "$id.$extension" else id
            val destination = File(ambientDir, fileName)

            val inputStream = context.contentResolver.openInputStream(uri)
                ?: error("Unable to open selected audio file")
            inputStream.use { input ->
                destination.outputStream().use { output ->
                    input.copyTo(output)
                }
            }

            if (!destination.exists() || destination.length() == 0L) {
                destination.delete()
                error("Imported audio file is empty")
            }

            AmbientTrack(
                id = id,
                title = deriveDefaultTitle(displayName),
                isBuiltIn = false,
                filePath = destination.absolutePath,
                enabled = true,
                volume = AmbientTrack.DEFAULT_VOLUME,
                isMissing = false,
            )
        }
    }

    suspend fun deleteFile(filePath: String?) = withContext(Dispatchers.IO) {
        if (filePath.isNullOrBlank()) return@withContext
        runCatching {
            val file = File(filePath)
            val baseDir = ambientDir.canonicalPath
            if (file.canonicalPath.startsWith(baseDir) && file.exists()) {
                file.delete()
            }
        }
    }

    fun fileExists(filePath: String?): Boolean {
        if (filePath.isNullOrBlank()) return false
        return runCatching { File(filePath).let { it.exists() && it.isFile } }.getOrDefault(false)
    }

    private fun queryDisplayName(uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME),
                null,
                null,
                null,
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) cursor.getString(idx) else null
                } else {
                    null
                }
            }
        }.getOrNull()
    }

    private fun resolveExtension(uri: Uri, displayName: String): String {
        val fromName = displayName.substringAfterLast('.', missingDelimiterValue = "")
            .lowercase()
            .filter { it.isLetterOrDigit() }
        if (fromName.isNotBlank() && fromName.length <= 5) {
            return fromName
        }
        val mime = runCatching { context.contentResolver.getType(uri) }.getOrNull()
        val fromMime = mime?.let { MimeTypeMap.getSingleton().getExtensionFromMimeType(it) }
        return fromMime?.lowercase()?.filter { it.isLetterOrDigit() }.orEmpty()
    }

    companion object {
        fun deriveDefaultTitle(fileName: String): String {
            val withoutExt = fileName
                .substringAfterLast('/')
                .substringBeforeLast('.', missingDelimiterValue = fileName.substringAfterLast('/'))
            val cleaned = withoutExt
                .replace(Regex("[_\\-]+"), " ")
                .replace(Regex("\\s+"), " ")
                .trim()
            return if (cleaned.isBlank()) "Custom Sound" else cleaned
        }
    }
}

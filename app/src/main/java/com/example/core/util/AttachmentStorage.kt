package com.example.core.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.core.content.FileProvider
import java.io.File
import java.util.UUID

data class SavedAttachment(
    val uriString: String,
    val displayName: String,
    val mimeType: String
)

object AttachmentStorage {

    fun copyUriToInternalStorage(context: Context, sourceUri: Uri): SavedAttachment? {
        return try {
            val resolver = context.contentResolver
            val mime = resolver.getType(sourceUri) ?: "application/octet-stream"
            val originalName = queryDisplayName(context, sourceUri)
                ?: if (mime.contains("pdf")) "document.pdf" else "attachment.jpg"
            val sanitized = originalName.replace(Regex("[^A-Za-z0-9._-]"), "_")
            val attachmentsDir = File(context.filesDir, "attachments").apply { mkdirs() }
            val destFile = File(attachmentsDir, "${UUID.randomUUID().toString().take(8)}_$sanitized")

            resolver.openInputStream(sourceUri)?.use { input ->
                destFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            } ?: return null

            val fileUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                destFile
            )

            SavedAttachment(
                uriString = fileUri.toString(),
                displayName = originalName,
                mimeType = mime
            )
        } catch (_: Exception) {
            null
        }
    }

    fun openAttachment(context: Context, uriString: String, mimeType: String): Boolean {
        if (uriString.isBlank()) return false
        return try {
            val uri = Uri.parse(uriString)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, mimeType.ifBlank { "*/*" })
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun queryDisplayName(context: Context, uri: Uri): String? {
        return try {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (idx >= 0) cursor.getString(idx) else null
                    } else {
                        null
                    }
                }
        } catch (_: Exception) {
            null
        }
    }
}

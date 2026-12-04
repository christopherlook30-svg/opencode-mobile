package com.christopherlook.opencodemobile.data

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class Attachment(
    val uri: String,
    val name: String,
    val mime: String,
    val size: Int,
) {
    val isImage: Boolean get() = mime.startsWith("image/")

    // OpenCode passes text, images and PDFs to the model; other types are attached but not read.
    val readable: Boolean
        get() = isImage || mime == "application/pdf" || mime.startsWith("text/")
}

suspend fun loadAttachment(
    context: Context,
    uri: Uri,
    maxBytes: Int = 8 * 1024 * 1024,
): Attachment? = withContext(Dispatchers.IO) {
    val resolver = context.contentResolver
    val mime = resolver.getType(uri) ?: "application/octet-stream"
    val name = resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
        ?.use { cursor -> if (cursor.moveToFirst()) cursor.getString(0) else null }
        ?: "fichier"
    val bytes = resolver.openInputStream(uri)?.use { it.readBytes() } ?: return@withContext null
    if (bytes.size > maxBytes) return@withContext null
    Attachment(
        uri = "data:$mime;base64," + Base64.encodeToString(bytes, Base64.NO_WRAP),
        name = name,
        mime = mime,
        size = bytes.size,
    )
}

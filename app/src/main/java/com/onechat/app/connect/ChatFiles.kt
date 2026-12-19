package com.onechat.app.connect

import android.content.ContentResolver
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import com.onechat.app.auth.AuthFailure
import com.onechat.app.auth.AuthSession
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody
import okio.BufferedSink
import org.json.JSONObject

internal data class ChatAttachment(
    val name: String,
    val canPreview: Boolean,
    val isMedia: Boolean,
    val audioMimeType: Boolean = false,
) {
    // Older Android cache entries have only the filename. MP4 sniffing can also label M4A as video.
    val canPlayAudio get() = audioMimeType || name.endsWith(".m4a", ignoreCase = true)
}

internal fun JSONObject.chatAttachment(): ChatAttachment? {
    if (isNull("fileUrl") || optString("fileUrl").isBlank()) return null
    val name = optString("fileName").takeUnless { isNull("fileName") || it.isBlank() } ?: "Attachment"
    val mimeType = optString("mimeType").substringBefore(';').lowercase()
    return ChatAttachment(
        name = name,
        canPreview = !isNull("filePreviewUrl") && optString("filePreviewUrl").isNotBlank() && (mimeType in previewTypes),
        isMedia = (mimeType.substringBefore('/') in setOf("image", "video", "audio")) || name.endsWith(".m4a", ignoreCase = true),
        audioMimeType = mimeType.startsWith("audio/"),
    )
}

private val previewTypes = setOf("image/jpeg", "image/png", "image/gif", "image/webp", "image/avif", "image/bmp")
private const val MAX_FILE_BYTES = 50L * 1024 * 1024

internal fun attachmentThumbnail(resolver: ContentResolver, uri: Uri): Bitmap? {
    if (resolver.getType(uri)?.startsWith("image/") != true) return null
    val maxEdge = 192
    if (Build.VERSION.SDK_INT >= 28) {
        return ImageDecoder.decodeBitmap(ImageDecoder.createSource(resolver, uri)) { decoder, info, _ ->
            val largest = maxOf(info.size.width, info.size.height)
            if (largest > maxEdge) {
                decoder.setTargetSize(
                    (info.size.width.toLong() * maxEdge / largest).toInt().coerceAtLeast(1),
                    (info.size.height.toLong() * maxEdge / largest).toInt().coerceAtLeast(1),
                )
            }
        }
    }
    val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    val source = resolver.openInputStream(uri) ?: return null
    source.use { BitmapFactory.decodeStream(it, null, options) }
    val largest = maxOf(options.outWidth, options.outHeight)
    if (largest <= 0) return null
    options.inJustDecodeBounds = false
    options.inSampleSize = 1
    while (largest / options.inSampleSize > maxEdge) options.inSampleSize *= 2
    return resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
}

internal class ChatFiles(private val context: Context, private val session: AuthSession) {
    private val resolver get() = context.contentResolver

    fun displayName(uri: Uri): String = fileInfo(uri).first

    private fun fileInfo(uri: Uri): Pair<String, Long> {
        var name = "Attachment"
        var size = -1L
        resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use {
            if (it.moveToFirst()) {
                if (!it.isNull(0)) name = it.getString(0).substringAfterLast('/').substringAfterLast('\\')
                if (!it.isNull(1)) size = it.getLong(1)
            }
        }
        return name.ifBlank { "Attachment" } to size
    }

    fun upload(
        conversation: Conversation, uri: Uri, caption: String, replyToId: String?, onProgress: (Int?) -> Unit,
    ): ChatMessage {
        val (name, size) = fileInfo(uri)
        if (size > MAX_FILE_BYTES) throw AuthFailure("Attachments must be 50 MB or smaller.")
        // SAF providers can report an unknown length. Stream with a hard limit in either case.
        val file = object : RequestBody() {
            override fun contentType() = "application/octet-stream".toMediaType()

            override fun writeTo(sink: BufferedSink) {
                val input = resolver.openInputStream(uri) ?: throw AuthFailure("Could not open this file.")
                input.use {
                    transfer(it, sink.outputStream()) { bytes ->
                        onProgress(if (size > 0) (bytes * 100 / size).coerceAtMost(100).toInt() else null)
                    }
                }
            }
        }
        val target = if (conversation.channel) "channelId" else "receiverId"
        val body = MultipartBody.Builder().setType(MultipartBody.FORM)
            .addFormDataPart("type", if (conversation.channel) "channel" else "dm")
            .addFormDataPart(target, conversation.id)
            .addFormDataPart("caption", caption)
            .addFormDataPart("file", name.ifBlank { "Attachment" }, file)
            .apply { replyToId?.let { addFormDataPart("replyToId", it) } }
            .build()
        return try {
            chatMessage(JSONObject(session.upload(body)).getJSONObject("message"))
        } catch (_: org.json.JSONException) {
            throw AuthFailure("The upload result could not be read. Refresh the conversation before retrying.")
        }
    }

    fun save(messageId: String, destination: Uri) {
        download(messageId) {
            resolver.openOutputStream(destination, "wt")
                ?: throw AuthFailure("Could not open the selected destination.")
        }
    }

    fun download(messageId: String, openOutput: () -> OutputStream) {
        session.attachment("/api/files/$messageId/download?stream=1") { response ->
            val data = response.body ?: throw AuthFailure("Attachment unavailable.")
            openOutput().use { output -> data.byteStream().use { transfer(it, output) } }
        }
    }

    fun preview(messageId: String): Bitmap {
        val temporary = File.createTempFile("attachment-", ".preview", context.cacheDir)
        try {
            session.attachment("/api/files/$messageId/preview") { response ->
                val data = response.body ?: throw AuthFailure("Preview unavailable.")
                temporary.outputStream().use { output -> data.byteStream().use { transfer(it, output) } }
            }
            val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(temporary.path, options)
            if (options.outWidth <= 0 || options.outHeight <= 0) throw AuthFailure("Preview unavailable for this image.")
            val largest = maxOf(options.outWidth, options.outHeight)
            options.inSampleSize = 1
            while (largest / options.inSampleSize > 2048) options.inSampleSize *= 2
            options.inJustDecodeBounds = false
            return BitmapFactory.decodeFile(temporary.path, options) ?: throw AuthFailure("Preview unavailable.")
        } finally {
            temporary.delete()
        }
    }

    private fun transfer(input: InputStream, output: OutputStream, progress: (Long) -> Unit = {}) {
        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
        var total = 0L
        while (true) {
            val count = input.read(buffer)
            if (count < 0) return
            total += count
            if (total > MAX_FILE_BYTES) throw AuthFailure("Attachments must be 50 MB or smaller.")
            output.write(buffer, 0, count)
            progress(total)
        }
    }
}

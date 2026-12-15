package com.example.data.system

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

data class ImportedMedia(
    val uriString: String,
    val fileName: String,
    val mimeType: String,
    val sizeBytes: Long
)

class MediaHelper(private val context: Context) {
    private val mediaDir: File
        get() = File(context.filesDir, "rasa_media").apply { if (!exists()) mkdirs() }

    private var recorder: MediaRecorder? = null
    private var recordingFile: File? = null
    private var recordingStartedAt: Long = 0L

    private var player: MediaPlayer? = null
    var currentlyPlayingId: String? = null
        private set

    suspend fun importUri(
        uri: Uri,
        compressImages: Boolean,
        qualityLabel: String
    ): ImportedMedia? = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.contentResolver
            val mime = resolver.getType(uri) ?: "application/octet-stream"
            val displayName = queryFileName(uri) ?: "file_${System.currentTimeMillis()}"

            if (mime.startsWith("image/") && compressImages) {
                val jpegQuality = when {
                    qualityLabel.contains("عالی") || qualityLabel.contains("بالا") -> 90
                    qualityLabel.contains("صرفه‌جویی") -> 52
                    else -> 74
                }
                val maxDim = when {
                    qualityLabel.contains("عالی") || qualityLabel.contains("بالا") -> 1920
                    qualityLabel.contains("صرفه‌جویی") -> 960
                    else -> 1440
                }
                val original = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
                if (original != null) {
                    val scaled = scaleBitmap(original, maxDim)
                    val outFile = File(mediaDir, "${UUID.randomUUID()}.jpg")
                    FileOutputStream(outFile).use { fos ->
                        scaled.compress(Bitmap.CompressFormat.JPEG, jpegQuality, fos)
                    }
                    if (scaled !== original) scaled.recycle()
                    original.recycle()
                    return@runCatching ImportedMedia(
                        uriString = Uri.fromFile(outFile).toString(),
                        fileName = displayName,
                        mimeType = "image/jpeg",
                        sizeBytes = outFile.length()
                    )
                }
            }

            val ext = displayName.substringAfterLast('.', "")
                .takeIf { it.isNotBlank() && it.length <= 6 } ?: "bin"
            val outFile = File(mediaDir, "${UUID.randomUUID()}.$ext")
            resolver.openInputStream(uri)?.use { input ->
                FileOutputStream(outFile).use { output ->
                    input.copyTo(output)
                }
            }
            ImportedMedia(
                uriString = Uri.fromFile(outFile).toString(),
                fileName = displayName,
                mimeType = mime,
                sizeBytes = outFile.length()
            )
        }.getOrNull()
    }

    private fun scaleBitmap(src: Bitmap, maxDim: Int): Bitmap {
        val w = src.width
        val h = src.height
        if (w <= maxDim && h <= maxDim) return src
        val ratio = minOf(maxDim.toFloat() / w, maxDim.toFloat() / h)
        val nw = (w * ratio).toInt().coerceAtLeast(1)
        val nh = (h * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(src, nw, nh, true)
    }

    private fun queryFileName(uri: Uri): String? {
        return context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (idx >= 0 && cursor.moveToFirst()) cursor.getString(idx) else null
        }
    }

    fun startVoiceRecording(): Boolean {
        return runCatching {
            stopVoiceRecording(save = false)
            val file = File(mediaDir, "voice_${UUID.randomUUID()}.m4a")
            val mr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            mr.setAudioSource(MediaRecorder.AudioSource.MIC)
            mr.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            mr.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            mr.setAudioEncodingBitRate(64000)
            mr.setAudioSamplingRate(22050)
            mr.setOutputFile(file.absolutePath)
            mr.prepare()
            mr.start()
            recorder = mr
            recordingFile = file
            recordingStartedAt = System.currentTimeMillis()
            true
        }.getOrElse {
            recorder = null
            recordingFile = null
            false
        }
    }

    fun stopVoiceRecording(save: Boolean): Pair<ImportedMedia, Int>? {
        val mr = recorder
        val file = recordingFile
        val elapsedSec = (((System.currentTimeMillis() - recordingStartedAt) / 1000L).toInt()).coerceAtLeast(1)
        recorder = null
        recordingFile = null

        runCatching { mr?.stop() }
        runCatching { mr?.release() }

        if (!save || file == null || !file.exists()) {
            file?.delete()
            return null
        }
        return ImportedMedia(
            uriString = Uri.fromFile(file).toString(),
            fileName = "پیام صوتی ($elapsedSec ثانیه)",
            mimeType = "audio/mp4",
            sizeBytes = file.length()
        ) to elapsedSec
    }

    fun toggleVoicePlayback(messageId: String, uriString: String, onFinished: () -> Unit): Boolean {
        if (currentlyPlayingId == messageId) {
            stopPlayback()
            return false
        }
        stopPlayback()
        return runCatching {
            val mp = MediaPlayer().apply {
                setDataSource(context, Uri.parse(uriString))
                prepare()
                setOnCompletionListener {
                    currentlyPlayingId = null
                    onFinished()
                }
                start()
            }
            player = mp
            currentlyPlayingId = messageId
            true
        }.getOrElse {
            currentlyPlayingId = null
            false
        }
    }

    fun stopPlayback() {
        runCatching { player?.stop() }
        runCatching { player?.release() }
        player = null
        currentlyPlayingId = null
    }

    fun getMediaStorageBytes(): Long {
        return mediaDir.listFiles()?.sumOf { it.length() } ?: 0L
    }

    fun clearCachedMedia(): Long {
        val freed = getMediaStorageBytes()
        mediaDir.listFiles()?.forEach { it.delete() }
        return freed
    }
}

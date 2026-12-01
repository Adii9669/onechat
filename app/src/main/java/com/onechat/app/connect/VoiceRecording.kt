package com.onechat.app.connect

import android.content.Context
import android.media.MediaRecorder
import android.os.Build
import java.io.File

internal class VoiceRecording private constructor(
    private val recorder: MediaRecorder,
    private val file: File,
) {
    fun peakAmplitude(): Int = recorder.maxAmplitude

    fun finish(keep: Boolean): File? {
        val stopped = runCatching { recorder.stop() }.isSuccess
        recorder.release()
        if (keep && stopped && file.length() > 0) return file
        file.delete()
        return null
    }

    companion object {
        @Suppress("DEPRECATION")
        fun start(context: Context): VoiceRecording {
            val directory = File(context.cacheDir, "chat-voice").apply { mkdirs() }
            val file = File.createTempFile("voice-", ".m4a", directory)
            var recorder: MediaRecorder? = null
            try {
                val recording = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) MediaRecorder(context)
                    else MediaRecorder()
                recorder = recording
                recording.setAudioSource(MediaRecorder.AudioSource.MIC)
                recording.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                recording.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                recording.setAudioEncodingBitRate(64_000)
                recording.setOutputFile(file.absolutePath)
                recording.prepare()
                recording.start()
                return VoiceRecording(recording, file)
            } catch (error: Exception) {
                recorder?.release()
                file.delete()
                throw error
            }
        }
    }
}

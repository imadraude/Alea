package com.alea.trng.hardware

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import androidx.core.content.ContextCompat
import com.alea.trng.core.EntropySource
import com.alea.trng.core.TrngEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class AudioEntropyCollector(
    private val context: Context,
    private val trngEngine: TrngEngine,
    private val onStateChanged: () -> Unit = {}
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var job: Job? = null

    @Volatile
    var runState: SourceRunState = SourceRunState.IDLE
        private set

    val isRunning: Boolean
        get() = runState == SourceRunState.ACTIVE

    @Volatile
    var lastError: String? = null
        private set

    fun hasPermission(): Boolean =
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED

    @SuppressLint("MissingPermission")
    fun start(): Boolean {
        if (runState == SourceRunState.ACTIVE || runState == SourceRunState.STARTING) return true
        if (!hasPermission()) {
            lastError = "Немає дозволу на мікрофон"
            runState = SourceRunState.ERROR
            onStateChanged()
            return false
        }
        val sampleRate = 44100
        val minBuf = AudioRecord.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        )
        if (minBuf <= 0) {
            lastError = "Не вдалося ініціалізувати буфер аудіо"
            runState = SourceRunState.ERROR
            onStateChanged()
            return false
        }

        val record = createAudioRecord(sampleRate, maxOf(minBuf, 2048))
        if (record == null) {
            lastError = "Мікрофон недоступний"
            runState = SourceRunState.ERROR
            onStateChanged()
            return false
        }

        lastError = null
        runState = SourceRunState.STARTING
        onStateChanged()
        job = scope.launch {
            val pcm = ShortArray(1024)
            val packed = ByteArray(256)
            val waveSlice = FloatArray(8)
            try {
                record.startRecording()
                runState = SourceRunState.ACTIVE
                onStateChanged()
                while (isActive && runState == SourceRunState.ACTIVE) {
                    val read = record.read(pcm, 0, pcm.size)
                    if (read > 3) {
                        var outIdx = 0
                        var i = 0
                        while (i + 3 < read && outIdx < packed.size) {
                            val b = ((pcm[i].toInt() and 0x03) shl 6) or
                                ((pcm[i + 1].toInt() and 0x03) shl 4) or
                                ((pcm[i + 2].toInt() and 0x03) shl 2) or
                                (pcm[i + 3].toInt() and 0x03)
                            packed[outIdx++] = b.toByte()
                            i += 4
                        }
                        if (outIdx > 0) {
                            val step = maxOf(1, read / waveSlice.size)
                            for (w in waveSlice.indices) {
                                val sIdx = minOf(read - 1, w * step)
                                waveSlice[w] = (pcm[sIdx].toFloat() / 32768f).coerceIn(-1f, 1f)
                            }
                            trngEngine.feedPhysicalEntropy(
                                source = EntropySource.MICROPHONE,
                                rawBytes = packed.copyOf(outIdx),
                                waveformSamples = waveSlice.copyOf()
                            )
                        }
                    }
                }
            } catch (t: Throwable) {
                lastError = t.localizedMessage ?: "Помилка запису аудіо"
                runState = SourceRunState.ERROR
            } finally {
                if (runState != SourceRunState.ERROR) {
                    runState = SourceRunState.IDLE
                }
                runCatching { record.stop() }
                runCatching { record.release() }
                onStateChanged()
            }
        }
        return true
    }

    fun stop() {
        val hadActive = runState != SourceRunState.IDLE
        if (runState != SourceRunState.ERROR) {
            runState = SourceRunState.IDLE
        }
        job?.cancel()
        job = null
        if (hadActive) {
            onStateChanged()
        }
    }

    @SuppressLint("MissingPermission")
    private fun createAudioRecord(sampleRate: Int, bufferBytes: Int): AudioRecord? {
        val sources = listOf(
            MediaRecorder.AudioSource.UNPROCESSED,
            MediaRecorder.AudioSource.VOICE_RECOGNITION,
            MediaRecorder.AudioSource.MIC
        )
        for (src in sources) {
            val candidate = runCatching {
                AudioRecord(
                    src,
                    sampleRate,
                    AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                    bufferBytes
                )
            }.getOrNull()
            if (candidate != null && candidate.state == AudioRecord.STATE_INITIALIZED) {
                return candidate
            }
            runCatching { candidate?.release() }
        }
        return null
    }
}

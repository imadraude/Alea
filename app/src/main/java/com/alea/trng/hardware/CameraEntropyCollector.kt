package com.alea.trng.hardware

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.ImageFormat
import android.hardware.camera2.CameraCaptureSession
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraDevice
import android.hardware.camera2.CameraManager
import android.hardware.camera2.CameraMetadata
import android.hardware.camera2.CaptureRequest
import android.media.ImageReader
import android.os.Handler
import android.os.HandlerThread
import androidx.core.content.ContextCompat
import com.alea.trng.core.EntropySource
import com.alea.trng.core.TrngEngine

class CameraEntropyCollector(
    private val context: Context,
    private val trngEngine: TrngEngine,
    private val onStateChanged: () -> Unit = {}
) {
    private val lock = Any()
    private val cameraManager =
        context.applicationContext.getSystemService(Context.CAMERA_SERVICE) as CameraManager

    private var handlerThread: HandlerThread? = null
    private var handler: Handler? = null
    private var imageReader: ImageReader? = null
    private var cameraDevice: CameraDevice? = null
    private var captureSession: CameraCaptureSession? = null
    private var lastFrameMs = 0L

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
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED

    @SuppressLint("MissingPermission")
    fun start(): Boolean {
        synchronized(lock) {
            if (runState == SourceRunState.ACTIVE || runState == SourceRunState.STARTING) return true
            if (!hasPermission()) {
                lastError = "Немає дозволу на камеру"
                runState = SourceRunState.ERROR
                onStateChanged()
                return false
            }

            val cameraId = chooseCameraId()
            if (cameraId == null) {
                lastError = "Камера не знайдена"
                runState = SourceRunState.ERROR
                onStateChanged()
                return false
            }

            val characteristics = runCatching {
                cameraManager.getCameraCharacteristics(cameraId)
            }.getOrNull()

            val thread = HandlerThread("AleaCameraEntropy").apply { start() }
            val h = Handler(thread.looper)
            val reader = ImageReader.newInstance(320, 240, ImageFormat.YUV_420_888, 2)

            handlerThread = thread
            handler = h
            imageReader = reader
            lastError = null
            runState = SourceRunState.STARTING
            onStateChanged()

            reader.setOnImageAvailableListener({ r ->
                val image = runCatching { r.acquireLatestImage() }.getOrNull() ?: return@setOnImageAvailableListener
                try {
                    val now = System.currentTimeMillis()
                    if (now - lastFrameMs >= 240L && runState == SourceRunState.ACTIVE) {
                        lastFrameMs = now
                        val plane = image.planes.firstOrNull()
                        if (plane != null) {
                            val buf = plane.buffer
                            val remaining = buf.remaining()
                            val sampleTarget = 256
                            val stride = maxOf(1, remaining / (sampleTarget * 4))
                            val out = ByteArray(sampleTarget)
                            var outIdx = 0
                            var pos = 0
                            while (pos + stride * 3 < remaining && outIdx < sampleTarget) {
                                val b0 = buf.get(pos).toInt() and 0x03
                                val b1 = buf.get(pos + stride).toInt() and 0x03
                                val b2 = buf.get(pos + stride * 2).toInt() and 0x03
                                val b3 = buf.get(pos + stride * 3).toInt() and 0x03
                                out[outIdx++] = ((b0 shl 6) or (b1 shl 4) or (b2 shl 2) or b3).toByte()
                                pos += stride * 4
                            }
                            if (outIdx > 0) {
                                val wave = FloatArray(4) { idx ->
                                    ((out[idx % outIdx].toInt() and 0xFF) / 127.5f) - 1f
                                }
                                trngEngine.feedPhysicalEntropy(
                                    source = EntropySource.CAMERA,
                                    rawBytes = out.copyOf(outIdx),
                                    waveformSamples = wave
                                )
                            }
                        }
                    }
                } finally {
                    image.close()
                }
            }, h)

            runCatching {
                cameraManager.openCamera(
                    cameraId,
                    object : CameraDevice.StateCallback() {
                        override fun onOpened(camera: CameraDevice) {
                            synchronized(lock) {
                                if (runState != SourceRunState.STARTING) {
                                    camera.close()
                                    return
                                }
                                cameraDevice = camera
                                createSession(camera, reader, h, characteristics)
                            }
                        }

                        override fun onDisconnected(camera: CameraDevice) {
                            stopInternal(keepError = false)
                        }

                        override fun onError(camera: CameraDevice, error: Int) {
                            lastError = "Помилка камери ($error)"
                            stopInternal(keepError = true)
                        }
                    },
                    h
                )
            }.onFailure {
                lastError = it.localizedMessage ?: "Не вдалося відкрити камеру"
                stopInternal(keepError = true)
                return false
            }

            return true
        }
    }

    fun stop() {
        stopInternal(keepError = false)
    }

    private fun stopInternal(keepError: Boolean) {
        synchronized(lock) {
            runState = if (keepError) SourceRunState.ERROR else SourceRunState.IDLE
            if (!keepError) {
                lastError = null
            }
            runCatching { captureSession?.stopRepeating() }
            runCatching { captureSession?.close() }
            captureSession = null
            runCatching { cameraDevice?.close() }
            cameraDevice = null
            runCatching { imageReader?.close() }
            imageReader = null
            runCatching { handlerThread?.quitSafely() }
            handlerThread = null
            handler = null
        }
        onStateChanged()
    }

    private fun createSession(
        camera: CameraDevice,
        reader: ImageReader,
        h: Handler,
        characteristics: CameraCharacteristics?
    ) {
        val surface = reader.surface
        runCatching {
            @Suppress("DEPRECATION")
            camera.createCaptureSession(
                listOf(surface),
                object : CameraCaptureSession.StateCallback() {
                    override fun onConfigured(session: CameraCaptureSession) {
                        synchronized(lock) {
                            if (runState != SourceRunState.STARTING) {
                                runCatching { session.close() }
                                return
                            }
                            captureSession = session
                            val builder = camera.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW).apply {
                                addTarget(surface)
                                set(CaptureRequest.CONTROL_MODE, CameraMetadata.CONTROL_MODE_AUTO)
                                val nrModes = characteristics?.get(
                                    CameraCharacteristics.NOISE_REDUCTION_AVAILABLE_NOISE_REDUCTION_MODES
                                )
                                if (nrModes != null && nrModes.contains(CameraMetadata.NOISE_REDUCTION_MODE_OFF)) {
                                    set(CaptureRequest.NOISE_REDUCTION_MODE, CameraMetadata.NOISE_REDUCTION_MODE_OFF)
                                }
                                val edgeModes = characteristics?.get(
                                    CameraCharacteristics.EDGE_AVAILABLE_EDGE_MODES
                                )
                                if (edgeModes != null && edgeModes.contains(CameraMetadata.EDGE_MODE_OFF)) {
                                    set(CaptureRequest.EDGE_MODE, CameraMetadata.EDGE_MODE_OFF)
                                }
                            }
                            runCatching {
                                session.setRepeatingRequest(builder.build(), null, h)
                                runState = SourceRunState.ACTIVE
                            }.onFailure {
                                lastError = it.localizedMessage ?: "Не вдалося запустити потік камери"
                                stopInternal(keepError = true)
                                return
                            }
                        }
                        onStateChanged()
                    }

                    override fun onConfigureFailed(session: CameraCaptureSession) {
                        lastError = "Не вдалося налаштувати потік камери"
                        stopInternal(keepError = true)
                    }
                },
                h
            )
        }.onFailure {
            lastError = it.localizedMessage ?: "Збій сесії камери"
            stopInternal(keepError = true)
        }
    }

    private fun chooseCameraId(): String? {
        val ids = runCatching { cameraManager.cameraIdList }.getOrNull() ?: return null
        return ids.firstOrNull { id ->
            val facing = runCatching {
                cameraManager.getCameraCharacteristics(id).get(CameraCharacteristics.LENS_FACING)
            }.getOrNull()
            facing == CameraCharacteristics.LENS_FACING_BACK
        } ?: ids.firstOrNull()
    }
}

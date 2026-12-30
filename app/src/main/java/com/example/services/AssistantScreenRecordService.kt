package com.example.services

import android.app.Activity
import android.app.Notification
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.util.DisplayMetrics
import android.util.Log
import android.view.Display
import androidx.core.app.NotificationCompat
import com.example.AssistantApp
import com.example.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream

class AssistantScreenRecordService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mainHandler = Handler(Looper.getMainLooper())
    private var mediaProjection: MediaProjection? = null
    private var virtualDisplay: VirtualDisplay? = null
    private var imageReader: ImageReader? = null
    @Volatile
    private var hasCapturedFrame = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            cleanupAndStop()
            return START_NOT_STICKY
        }

        val resultCode = intent?.getIntExtra(EXTRA_RESULT_CODE, Activity.RESULT_CANCELED)
            ?: Activity.RESULT_CANCELED
        val resultData: Intent? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent?.getParcelableExtra(EXTRA_RESULT_DATA, Intent::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent?.getParcelableExtra(EXTRA_RESULT_DATA)
        }

        if (resultCode != Activity.RESULT_OK || resultData == null) {
            Log.w(TAG, "Missing valid MediaProjection consent data")
            cleanupAndStop()
            return START_NOT_STICKY
        }

        try {
            val notification = buildNotification()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION
                )
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
            RuntimeStateBus.setScreenCaptureActive(true)
            captureSingleFrame(resultCode, resultData)
        } catch (e: Exception) {
            Log.e(TAG, "Failed starting screen capture service", e)
            cleanupAndStop()
        }

        return START_NOT_STICKY
    }

    private fun captureSingleFrame(resultCode: Int, data: Intent) {
        val mpm = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as? MediaProjectionManager
        if (mpm == null) {
            cleanupAndStop()
            return
        }

        try {
            val projection = mpm.getMediaProjection(resultCode, data)
            if (projection == null) {
                cleanupAndStop()
                return
            }
            mediaProjection = projection

            // Android 14+ requires registering a callback BEFORE createVirtualDisplay.
            projection.registerCallback(object : MediaProjection.Callback() {
                override fun onStop() {
                    cleanupAndStop()
                }
            }, mainHandler)

            val metrics = DisplayMetrics()
            val dm = getSystemService(DisplayManager::class.java)
            val display = dm?.getDisplay(Display.DEFAULT_DISPLAY)
            if (display != null) {
                @Suppress("DEPRECATION")
                display.getRealMetrics(metrics)
            } else {
                metrics.widthPixels = 720
                metrics.heightPixels = 1280
                metrics.densityDpi = 320
            }

            // Downscale for fast Gemini analysis and minimal memory usage
            val scale = (720f / metrics.widthPixels.coerceAtLeast(1)).coerceAtMost(1f)
            val captureWidth = (metrics.widthPixels * scale).toInt().coerceAtLeast(360)
            val captureHeight = (metrics.heightPixels * scale).toInt().coerceAtLeast(640)

            val reader = ImageReader.newInstance(
                captureWidth,
                captureHeight,
                PixelFormat.RGBA_8888,
                2
            )
            imageReader = reader

            reader.setOnImageAvailableListener({ ir ->
                if (hasCapturedFrame) return@setOnImageAvailableListener
                val image = try {
                    ir.acquireLatestImage()
                } catch (e: Exception) {
                    null
                } ?: return@setOnImageAvailableListener

                hasCapturedFrame = true
                scope.launch {
                    try {
                        val planes = image.planes
                        val buffer = planes[0].buffer
                        val pixelStride = planes[0].pixelStride
                        val rowStride = planes[0].rowStride
                        val rowPadding = rowStride - pixelStride * captureWidth
                        val rawBitmap = Bitmap.createBitmap(
                            captureWidth + rowPadding / pixelStride,
                            captureHeight,
                            Bitmap.Config.ARGB_8888
                        )
                        rawBitmap.copyPixelsFromBuffer(buffer)
                        val cropped = Bitmap.createBitmap(rawBitmap, 0, 0, captureWidth, captureHeight)
                        if (cropped != rawBitmap) {
                            rawBitmap.recycle()
                        }

                        val outFile = File(cacheDir, "screen_capture_${System.currentTimeMillis()}.jpg")
                        FileOutputStream(outFile).use { fos ->
                            cropped.compress(Bitmap.CompressFormat.JPEG, 82, fos)
                        }
                        cropped.recycle()

                        RuntimeStateBus.onScreenCaptured(outFile.absolutePath)
                        (application as? AssistantApp)?.repository?.logEvent(
                            category = "SCREEN",
                            title = "Screen Snapshot Captured",
                            detail = "Ready for Aman Chipher Gemini vision analysis (${captureWidth}×${captureHeight}).",
                            sourcePackage = packageName
                        )
                    } catch (e: Exception) {
                        Log.e(TAG, "Error saving screen frame", e)
                    } finally {
                        try {
                            image.close()
                        } catch (_: Exception) {
                        }
                        mainHandler.post { cleanupAndStop() }
                    }
                }
            }, mainHandler)

            virtualDisplay = projection.createVirtualDisplay(
                "AmanChipherCapture",
                captureWidth,
                captureHeight,
                metrics.densityDpi.coerceAtLeast(160),
                DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
                reader.surface,
                null,
                mainHandler
            )

            // Safety timeout so service never lingers if OS withholds frames
            mainHandler.postDelayed({
                if (!hasCapturedFrame) {
                    Log.w(TAG, "Screen capture timed out waiting for frame.")
                    cleanupAndStop()
                }
            }, 6000L)
        } catch (e: Exception) {
            Log.e(TAG, "MediaProjection setup failed", e)
            cleanupAndStop()
        }
    }

    private fun buildNotification(): Notification {
        return NotificationCompat.Builder(this, AssistantApp.CHANNEL_SCREEN_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Aman Chipher Vision")
            .setContentText("Capturing screen snapshot on Admin request...")
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    private fun cleanupAndStop() {
        try {
            virtualDisplay?.release()
        } catch (_: Exception) {
        } finally {
            virtualDisplay = null
        }

        try {
            imageReader?.close()
        } catch (_: Exception) {
        } finally {
            imageReader = null
        }

        try {
            mediaProjection?.stop()
        } catch (_: Exception) {
        } finally {
            mediaProjection = null
        }

        RuntimeStateBus.setScreenCaptureActive(false)
        try {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } catch (_: Exception) {
        }
        stopSelf()
    }

    override fun onDestroy() {
        mainHandler.removeCallbacksAndMessages(null)
        scope.cancel()
        RuntimeStateBus.setScreenCaptureActive(false)
        super.onDestroy()
    }

    companion object {
        private const val TAG = "ScreenRecordService"
        private const val NOTIFICATION_ID = 7002
        const val ACTION_STOP = "com.example.action.SCREEN_STOP"
        const val EXTRA_RESULT_CODE = "extra_result_code"
        const val EXTRA_RESULT_DATA = "extra_result_data"
    }
}

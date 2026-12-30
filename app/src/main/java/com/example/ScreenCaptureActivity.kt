package com.example

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import com.example.services.AssistantScreenRecordService

class ScreenCaptureActivity : ComponentActivity() {

    private val captureLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        try {
            val data = result.data
            if (result.resultCode == Activity.RESULT_OK && data != null) {
                val serviceIntent = Intent(this, AssistantScreenRecordService::class.java).apply {
                    putExtra(AssistantScreenRecordService.EXTRA_RESULT_CODE, result.resultCode)
                    putExtra(AssistantScreenRecordService.EXTRA_RESULT_DATA, data)
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    startForegroundService(serviceIntent)
                } else {
                    startService(serviceIntent)
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed starting screen record service from consent result", e)
        } finally {
            finish()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        try {
            val mpm = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as? MediaProjectionManager
            if (mpm == null) {
                finish()
                return
            }
            captureLauncher.launch(mpm.createScreenCaptureIntent())
        } catch (e: Exception) {
            Log.e(TAG, "MediaProjection consent launch failed", e)
            finish()
        }
    }

    companion object {
        private const val TAG = "ScreenCaptureActivity"

        fun launch(context: Context): Boolean {
            return try {
                val intent = Intent(context, ScreenCaptureActivity::class.java).apply {
                    if (context !is Activity) {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                }
                context.startActivity(intent)
                true
            } catch (e: Exception) {
                Log.e(TAG, "Cannot start ScreenCaptureActivity", e)
                false
            }
        }
    }
}

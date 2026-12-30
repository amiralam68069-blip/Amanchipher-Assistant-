package com.example.services

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.telephony.TelephonyManager
import android.util.Log
import com.example.AssistantApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class CallStateReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context?, intent: Intent?) {
        if (context == null || intent?.action != TelephonyManager.ACTION_PHONE_STATE_CHANGED) {
            return
        }

        val stateStr = try {
            intent.getStringExtra(TelephonyManager.EXTRA_STATE)
        } catch (e: Exception) {
            Log.w(TAG, "Could not read EXTRA_STATE", e)
            null
        } ?: return

        @Suppress("DEPRECATION")
        val number = try {
            intent.getStringExtra(TelephonyManager.EXTRA_INCOMING_NUMBER)
        } catch (_: SecurityException) {
            null
        } catch (_: Exception) {
            null
        }

        val label = when (stateStr) {
            TelephonyManager.EXTRA_STATE_RINGING -> "Incoming Call"
            TelephonyManager.EXTRA_STATE_OFFHOOK -> "Call Active"
            TelephonyManager.EXTRA_STATE_IDLE -> "Call Ended / Idle"
            else -> stateStr
        }

        RuntimeStateBus.setLastCallState(label)

        val detail = if (!number.isNullOrBlank()) {
            "Number: $number"
        } else {
            "State changed to $label (number hidden unless Call Log permission is granted)."
        }

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val app = context.applicationContext as? AssistantApp
                app?.repository?.logEvent(
                    category = "CALL",
                    title = label,
                    detail = detail,
                    sourcePackage = "android.telephony"
                )
            } catch (e: Exception) {
                Log.w(TAG, "Failed logging call state", e)
            } finally {
                try {
                    pendingResult.finish()
                } catch (_: Exception) {
                }
            }
        }
    }

    companion object {
        private const val TAG = "CallStateReceiver"
    }
}

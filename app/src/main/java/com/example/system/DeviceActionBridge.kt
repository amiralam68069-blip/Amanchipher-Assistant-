package com.example.system

import android.Manifest
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Build
import android.provider.ContactsContract
import android.provider.Settings
import android.util.Log
import java.io.File
import java.io.FileOutputStream

object DeviceActionBridge {

    private const val TAG = "DeviceActionBridge"
    const val PKG_YOUTUBE = "com.google.android.youtube"
    const val PKG_WHATSAPP = "com.whatsapp"
    const val PKG_WHATSAPP_BUSINESS = "com.whatsapp.w4b"

    fun isNetworkOnline(context: Context): Boolean {
        return try {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
            val network = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(network) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        } catch (_: Exception) {
            false
        }
    }

    fun isAppInstalled(context: Context, packageName: String): Boolean {
        return try {
            context.packageManager.getLaunchIntentForPackage(packageName) != null
        } catch (_: Exception) {
            false
        }
    }

    fun launchApp(context: Context, packageName: String, fallbackUrl: String? = null): Boolean {
        return try {
            val intent = context.packageManager.getLaunchIntentForPackage(packageName)
            if (intent != null) {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
                true
            } else if (!fallbackUrl.isNullOrBlank()) {
                val web = Intent(Intent.ACTION_VIEW, Uri.parse(fallbackUrl)).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(web)
                true
            } else {
                false
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed launching $packageName", e)
            false
        }
    }

    fun openWhatsAppChat(context: Context, message: String? = null, useBusiness: Boolean = false): Boolean {
        return try {
            val targetPkg = if (useBusiness) PKG_WHATSAPP_BUSINESS else PKG_WHATSAPP
            val intent = if (!message.isNullOrBlank()) {
                Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, message)
                    setPackage(targetPkg)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            } else {
                context.packageManager.getLaunchIntentForPackage(targetPkg)?.apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            }
            if (intent != null && intent.resolveActivity(context.packageManager) != null) {
                context.startActivity(intent)
                true
            } else {
                launchApp(context, targetPkg, "https://wa.me/")
            }
        } catch (e: Exception) {
            Log.e(TAG, "WhatsApp launch error", e)
            false
        }
    }

    fun openTtsSettings(context: Context): Boolean {
        return try {
            val intent = Intent("com.android.settings.TTS_SETTINGS").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            try {
                context.startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                true
            } catch (_: Exception) {
                false
            }
        }
    }

    fun openWifiPanel(context: Context): Boolean {
        return try {
            val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                Intent(Settings.Panel.ACTION_WIFI)
            } else {
                Intent(Settings.ACTION_WIFI_SETTINGS)
            }.apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (e: Exception) {
            Log.w(TAG, "Wi-Fi panel error", e)
            false
        }
    }

    fun findContactNumber(context: Context, nameQuery: String): Pair<String, String>? {
        if (!PermissionManager.isGranted(context, Manifest.permission.READ_CONTACTS)) {
            return null
        }
        val clean = nameQuery.trim()
        if (clean.isBlank()) return null
        return try {
            val cursor = context.contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                arrayOf(
                    ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                    ContactsContract.CommonDataKinds.Phone.NUMBER
                ),
                "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} LIKE ?",
                arrayOf("%$clean%"),
                null
            )
            cursor?.use { c ->
                if (c.moveToFirst()) {
                    val name = c.getString(0) ?: clean
                    val number = c.getString(1) ?: return null
                    name to number
                } else {
                    null
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Contact query failed", e)
            null
        }
    }

    fun placeCallOrDial(context: Context, number: String): Pair<Boolean, String> {
        val sanitized = number.replace(Regex("[^0-9+*#]"), "")
        if (sanitized.isBlank()) return false to "Invalid phone number."
        val uri = Uri.parse("tel:$sanitized")
        return try {
            val canDirectCall = PermissionManager.isGranted(context, Manifest.permission.CALL_PHONE)
            val intent = Intent(
                if (canDirectCall) Intent.ACTION_CALL else Intent.ACTION_DIAL,
                uri
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true to if (canDirectCall) "Calling $sanitized..." else "Opening dialer for $sanitized..."
        } catch (e: Exception) {
            Log.e(TAG, "Call intent failed", e)
            false to "Unable to open phone app on this device."
        }
    }

    fun loadSafeBitmapFromUri(context: Context, uri: Uri, maxDim: Int = 1024): Bitmap? {
        return try {
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOpts)
            }
            val sample = computeInSampleSize(boundsOpts.outWidth, boundsOpts.outHeight, maxDim)
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed decoding bitmap from URI", e)
            null
        }
    }

    fun loadSafeBitmapFromPath(path: String, maxDim: Int = 1024): Bitmap? {
        return try {
            val file = File(path)
            if (!file.exists()) return null
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(path, boundsOpts)
            val sample = computeInSampleSize(boundsOpts.outWidth, boundsOpts.outHeight, maxDim)
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
            BitmapFactory.decodeFile(path, decodeOpts)
        } catch (e: Exception) {
            Log.e(TAG, "Failed decoding bitmap from path", e)
            null
        }
    }

    fun cacheBitmap(context: Context, bitmap: Bitmap): String? {
        return try {
            val out = File(context.cacheDir, "attached_${System.currentTimeMillis()}.jpg")
            FileOutputStream(out).use { fos ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 82, fos)
            }
            out.absolutePath
        } catch (e: Exception) {
            Log.e(TAG, "Failed caching bitmap", e)
            null
        }
    }

    private fun computeInSampleSize(width: Int, height: Int, maxDim: Int): Int {
        var sample = 1
        var w = width
        var h = height
        while (w > maxDim || h > maxDim) {
            w /= 2
            h /= 2
            sample *= 2
        }
        return sample.coerceAtLeast(1)
    }
}

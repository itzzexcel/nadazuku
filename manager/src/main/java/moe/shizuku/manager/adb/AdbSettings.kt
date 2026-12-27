package moe.shizuku.manager.adb

import android.Manifest.permission.WRITE_SECURE_SETTINGS
import android.content.Context
import android.content.pm.PackageManager
import android.provider.Settings
import android.util.Log
import moe.shizuku.manager.AppConstants

object AdbSettings {

    /**
     * Turn on wireless debugging if the system lets us.
     *
     * Some Android 17 builds also need MANAGE_DEBUGGING for these settings, which only system apps can hold.
     * The user has to turn on wireless debugging by hand there. Nothing OS 5.0 (C5.0-261127) is not one of them.
     *
     * @return whether the settings were written
     */
    fun tryEnableWirelessAdb(context: Context): Boolean {
        if (context.checkSelfPermission(WRITE_SECURE_SETTINGS) != PackageManager.PERMISSION_GRANTED) {
            return false
        }
        val cr = context.contentResolver
        return try {
            Settings.Global.putInt(cr, "adb_wifi_enabled", 1)
            Settings.Global.putInt(cr, Settings.Global.ADB_ENABLED, 1)
            Settings.Global.putLong(cr, "adb_allowed_connection_time", 0L)
            true
        } catch (e: SecurityException) {
            Log.w(AppConstants.TAG, "Not allowed to turn on wireless debugging", e)
            false
        }
    }
}

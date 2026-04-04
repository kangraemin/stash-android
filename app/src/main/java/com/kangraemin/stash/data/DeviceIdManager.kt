package com.kangraemin.stash.data

import android.content.Context
import java.util.UUID

object DeviceIdManager {
    private const val PREFS_NAME = "stash_prefs"
    private const val KEY = "device_id"

    fun getDeviceId(context: Context): String {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getString(KEY, null) ?: run {
            val newId = UUID.randomUUID().toString()
            prefs.edit().putString(KEY, newId).apply()
            newId
        }
    }
}

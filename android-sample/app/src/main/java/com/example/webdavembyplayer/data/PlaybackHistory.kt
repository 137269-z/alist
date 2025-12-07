package com.example.webdavembyplayer.data

import android.content.Context
import android.content.SharedPreferences

class PlaybackHistory(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("playback_history", Context.MODE_PRIVATE)

    fun savePosition(key: String, positionMs: Long) {
        prefs.edit().putLong(key, positionMs).apply()
    }

    fun readPosition(key: String): Long = prefs.getLong(key, 0L)
}

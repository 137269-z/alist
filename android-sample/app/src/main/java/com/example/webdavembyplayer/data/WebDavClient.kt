package com.example.webdavembyplayer.data

import android.util.Base64
import androidx.media3.common.MediaItem

object WebDavClient {
    fun buildMediaItem(url: String, username: String?, password: String?): MediaItem {
        val headers = if (!username.isNullOrBlank() && !password.isNullOrBlank()) {
            val credentials = "$username:$password"
            val encoded = Base64.encodeToString(credentials.toByteArray(), Base64.NO_WRAP)
            mapOf("Authorization" to "Basic $encoded")
        } else emptyMap()

        return MediaItem.Builder()
            .setUri(url)
            .setRequestMetadata(
                MediaItem.RequestMetadata.Builder()
                    .setMediaUri(android.net.Uri.parse(url))
                    .build()
            )
            .setTag(headers)
            .build()
    }
}

package com.example.webdavembyplayer.data

import androidx.media3.common.MediaItem

object EmbyClient {
    fun buildMediaItem(baseUrl: String, itemId: String, apiKey: String): MediaItem {
        val normalizedBase = baseUrl.trimEnd('/')
        val playUrl = "$normalizedBase/Videos/$itemId/stream?Static=true&api_key=$apiKey"
        return MediaItem.fromUri(playUrl)
    }
}

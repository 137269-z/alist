package com.example.webdavembyplayer.player

import android.content.Context
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.RenderersFactory
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.HttpDataSource
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.LeastRecentlyUsedCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import okhttp3.OkHttpClient
import java.io.File

class VideoPlayerManager(private val context: Context) {
    private val okHttpClient = OkHttpClient.Builder().build()
    private val cache: SimpleCache by lazy {
        val cacheDir = File(context.cacheDir, "media_cache")
        SimpleCache(cacheDir, LeastRecentlyUsedCacheEvictor(300L * 1024L * 1024L))
    }
    private var cacheReleased = false

    private var player: ExoPlayer = buildPlayer(preferSoftwareDecoder = false)

    fun getPlayer(): ExoPlayer = player

    private fun buildPlayer(preferSoftwareDecoder: Boolean): ExoPlayer {
        val renderersFactory: RenderersFactory = DefaultRenderersFactory(context)
            .setEnableDecoderFallback(preferSoftwareDecoder)

        return ExoPlayer.Builder(context, renderersFactory)
            .setHandleAudioBecomingNoisy(true)
            .build()
    }

    private fun buildDataSourceFactory(
        headers: Map<String, String>,
        enableCache: Boolean
    ): DefaultMediaSourceFactory {
        val httpFactory: HttpDataSource.Factory = OkHttpDataSource.Factory(okHttpClient).apply {
            if (headers.isNotEmpty()) {
                setDefaultRequestProperties(headers)
            }
        }

        val upstreamFactory = DefaultDataSource.Factory(context, httpFactory)

        val finalFactory = if (enableCache) {
            val cacheDataSourceFactory = CacheDataSource.Factory()
                .setCache(cache)
                .setUpstreamDataSourceFactory(upstreamFactory)
                .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)
            DefaultMediaSourceFactory(cacheDataSourceFactory)
        } else {
            DefaultMediaSourceFactory(upstreamFactory)
        }

        return finalFactory
    }

    fun prepare(mediaItem: MediaItem, preferSoftwareDecoder: Boolean, enableCache: Boolean) {
        val headers = mediaItem.localConfiguration?.tag as? Map<String, String> ?: emptyMap()
        val mediaSourceFactory = buildDataSourceFactory(headers, enableCache)

        if (player.isPlaying) {
            player.stop()
        }
        player.release()
        player = buildPlayer(preferSoftwareDecoder)

        player.setMediaSource(mediaSourceFactory.createMediaSource(mediaItem))
        player.prepare()
        player.playWhenReady = true
    }

    fun seekBy(deltaMs: Long) {
        val newPosition = (player.currentPosition + deltaMs).coerceAtLeast(0L)
        player.seekTo(newPosition)
    }

    fun setPlaybackSpeed(speed: Float) {
        val params = player.playbackParameters
        player.playbackParameters = params.withSpeed(speed)
    }

    fun saveProgress(key: String, onSave: (Long) -> Unit) {
        val position = player.currentPosition
        if (position > 0) {
            onSave(position)
        }
    }

    fun restorePosition(positionMs: Long) {
        if (positionMs > 0) {
            player.seekTo(positionMs)
        }
    }

    fun release() {
        player.release()
        if (!cacheReleased) {
            cache.release()
            cacheReleased = true
        }
    }
}

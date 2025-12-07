package com.example.webdavembyplayer

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.example.webdavembyplayer.data.EmbyClient
import com.example.webdavembyplayer.data.PlaybackHistory
import com.example.webdavembyplayer.data.WebDavClient
import com.example.webdavembyplayer.databinding.ActivityMainBinding
import com.example.webdavembyplayer.player.VideoPlayerManager
import com.example.webdavembyplayer.ui.PlayerGestureController

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var playbackHistory: PlaybackHistory
    private lateinit var playerManager: VideoPlayerManager
    private var gestureController: PlayerGestureController? = null
    private var lastMediaKey: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        playbackHistory = PlaybackHistory(this)
        playerManager = VideoPlayerManager(this)
        binding.playerView.player = playerManager.getPlayer()

        binding.playWebDav.setOnClickListener { playWebDav() }
        binding.playEmby.setOnClickListener { playEmby() }
    }

    private fun playWebDav() {
        val url = binding.webDavUrl.text.toString()
        val user = binding.webDavUser.text.toString()
        val password = binding.webDavPassword.text.toString()

        val mediaItem = WebDavClient.buildMediaItem(url, user, password)
        lastMediaKey = url
        prepareAndStart(mediaItem)
    }

    private fun playEmby() {
        val base = binding.embyBase.text.toString()
        val itemId = binding.embyItemId.text.toString()
        val apiKey = binding.embyApiKey.text.toString()

        val mediaItem = EmbyClient.buildMediaItem(base, itemId, apiKey)
        lastMediaKey = mediaItem.mediaId
        prepareAndStart(mediaItem)
    }

    private fun prepareAndStart(mediaItem: androidx.media3.common.MediaItem) {
        val preferSoftwareDecoder = binding.softwareDecodeSwitch.isChecked
        val enableCache = binding.cacheSwitch.isChecked

        playerManager.prepare(mediaItem, preferSoftwareDecoder, enableCache)
        binding.playerView.player = playerManager.getPlayer()
        gestureController = PlayerGestureController(this, playerManager.getPlayer()).also {
            it.bindToView(binding.gestureOverlay)
        }

        val savedPosition = lastMediaKey?.let { playbackHistory.readPosition(it) } ?: 0L
        if (savedPosition > 0) {
            playerManager.restorePosition(savedPosition)
        }

        binding.statusText.text = "正在播放..."
    }

    override fun onPause() {
        super.onPause()
        saveProgress()
    }

    override fun onStop() {
        super.onStop()
        saveProgress()
    }

    override fun onDestroy() {
        super.onDestroy()
        playerManager.release()
    }

    private fun saveProgress() {
        val key = lastMediaKey ?: return
        playerManager.saveProgress(key) { position ->
            playbackHistory.savePosition(key, position)
        }
    }
}

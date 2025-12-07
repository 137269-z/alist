package com.example.webdavembyplayer.ui

import android.app.Activity
import android.content.Context
import android.media.AudioManager
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.View
import androidx.media3.exoplayer.ExoPlayer
import kotlin.math.abs

class PlayerGestureController(
    private val activity: Activity,
    private val player: ExoPlayer,
    private val seekBackwardMs: Long = 15_000,
    private val seekForwardMs: Long = 10_000
) {

    private val audioManager = activity.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val detector: GestureDetector
    private var baseBrightness: Float = activity.window.attributes.screenBrightness.takeIf { it >= 0 } ?: 0.5f
    private var baseVolume: Int = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)

    init {
        detector = GestureDetector(activity, object : GestureDetector.SimpleOnGestureListener() {
            override fun onDown(e: MotionEvent): Boolean {
                baseBrightness = activity.window.attributes.screenBrightness.takeIf { it >= 0 } ?: 0.5f
                baseVolume = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
                return true
            }

            override fun onScroll(
                e1: MotionEvent?,
                e2: MotionEvent?,
                distanceX: Float,
                distanceY: Float
            ): Boolean {
                if (e1 == null || e2 == null) return false
                val percent = (distanceY / 800f)
                val width = activity.window.decorView.width
                return if (e1.x < width / 2f) {
                    adjustBrightness(percent)
                    true
                } else {
                    adjustVolume(percent)
                    true
                }
            }

            override fun onDoubleTap(e: MotionEvent): Boolean {
                val width = activity.window.decorView.width
                return when {
                    e.x < width / 3f -> {
                        player.seekTo((player.currentPosition - seekBackwardMs).coerceAtLeast(0L))
                        true
                    }
                    e.x > width * 2 / 3f -> {
                        player.seekTo(player.currentPosition + seekForwardMs)
                        true
                    }
                    else -> {
                        player.playWhenReady = !player.playWhenReady
                        true
                    }
                }
            }

            override fun onLongPress(e: MotionEvent) {
                val currentSpeed = player.playbackParameters.speed
                val nextSpeed = when {
                    abs(currentSpeed - 1f) < 0.1f -> 2f
                    abs(currentSpeed - 2f) < 0.1f -> 3f
                    else -> 1f
                }
                player.setPlaybackSpeed(nextSpeed)
            }
        })
    }

    fun bindToView(view: View) {
        view.setOnTouchListener { _, event -> detector.onTouchEvent(event) }
    }

    private fun adjustBrightness(percent: Float) {
        val attributes = activity.window.attributes
        val newValue = (baseBrightness - percent).coerceIn(0.05f, 1f)
        attributes.screenBrightness = newValue
        activity.window.attributes = attributes
    }

    private fun adjustVolume(percent: Float) {
        val maxVolume = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
        val delta = (percent * maxVolume).toInt()
        val newVolume = (baseVolume - delta).coerceIn(0, maxVolume)
        audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, newVolume, AudioManager.FLAG_SHOW_UI)
    }
}

# Android 应用：WebDAV + EMBY 视频播放器小白指南

本指南面向初学者，帮助你在 Android Studio 中从零搭建一个支持 WebDAV 与 EMBY 视频播放的应用，并实现常用的手势控制、倍速、历史记录、缓存等体验。现在提供可直接落地的“从建项目到跑通播放”的步骤。

## 1. 环境准备
- 安装 **Android Studio (最新稳定版)**，并下载对应的 SDK 与 HAXM/AVD 组件。
- 确保网络可用以拉取依赖：`org.jetbrains.kotlin:kotlin-stdlib`、`androidx.lifecycle`、`androidx.core`、`com.google.android.exoplayer:exoplayer`。
- 目标 SDK 建议 `34`，最低 SDK 可设置为 `24` 以兼顾多数设备。

### 建立项目
1. 新建 *Empty Activity* 项目，语言选择 **Kotlin**。
2. 在 `settings.gradle` 中启用 `mavenCentral()`；在 `app/build.gradle` 中添加：
   ```groovy
dependencies {
    implementation "com.google.android.exoplayer:exoplayer:2.19.1"     // 播放器与缓存
    implementation "com.squareup.okhttp3:okhttp:4.12.0"                // 基础网络
    implementation "com.thegrizzlylabs.sardine-android:sardine-android:0.8" // 简易 WebDAV
    implementation "androidx.lifecycle:lifecycle-runtime-ktx:2.7.0"
}
   ```
3. 申请权限：`INTERNET`、`WAKE_LOCK`，如需写入缓存再加 `WRITE_EXTERNAL_STORAGE`（分区存储时代码需兼容 `MANAGE_EXTERNAL_STORAGE` 机制）。
4. 在 `AndroidManifest.xml` 中注册 `android.permission.INTERNET`，并设置 `android:usesCleartextTraffic="true"` 以便本地内网调试。

## 2. 功能架构速览
- **数据层**：
  - WebDAV：使用 Sardine/OkHttp 读取目录、获取文件直链或流式播放。
  - EMBY：调用服务器 API（如 `/emby/Items/{id}/PlaybackInfo`）获取媒体 URL 与多音轨、多字幕信息。
- **播放器层**：基于 ExoPlayer，统一处理 WebDAV/EMBY 的 `MediaItem`，并暴露解码、倍速、缓存、轨道切换接口。
- **UI 层**：使用 `PlayerView + GestureDetector` 承载播放界面，`ViewModel` 管理播放状态、历史记录与设置项。

## 3. 五步跑通播放（最小可运行方案）
1. **准备布局**：在 `app/src/main/res/layout/activity_player.xml` 创建全屏 `PlayerView`。可加顶部标题栏与底部进度条。 
2. **配置播放器单例**：在 `PlayerHolder.kt` 创建 `ExoPlayer` 工具类，支持缓存与倍速。 
3. **实现 WebDAV/EMBY 数据源**：
   - WebDAV：用 Sardine/OkHttp 拼出文件直链。
   - EMBY：登录后请求 `PlaybackInfo` 拿到播放 URL、字幕、音轨。
4. **绑定手势与控制**：在 `PlayerActivity` 里用 `GestureDetector` 处理亮度、音量、双击快进/快退、长按倍速。
5. **保存历史与生命周期**：通过 `onStop` 写入进度，下次进入时读取并 `seekTo`，同时在 `onStart/onStop` 上 `play()/pause()`。

## 4. 示例代码片段
以下片段按顺序复制即可跑通最小版本（需要把包名、布局名替换为自己的）。

### 4.1 布局：`activity_player.xml`
```xml
<?xml version="1.0" encoding="utf-8"?>
<FrameLayout xmlns:android="http://schemas.android.com/apk/res/android"
    android:layout_width="match_parent"
    android:layout_height="match_parent">

    <com.google.android.exoplayer2.ui.PlayerView
        android:id="@+id/playerView"
        android:layout_width="match_parent"
        android:layout_height="match_parent"
        android:keepScreenOn="true" />
</FrameLayout>
```

### 4.2 播放器封装：`PlayerHolder.kt`
```kotlin
object PlayerHolder {
    private var player: ExoPlayer? = null

    fun get(context: Context): ExoPlayer {
        player?.let { return it }
        val cacheDir = File(context.cacheDir, "media")
        val cache = SimpleCache(cacheDir, LeastRecentlyUsedCacheEvictor(256L * 1024 * 1024))
        val dataSourceFactory = DefaultDataSource.Factory(context, DefaultHttpDataSource.Factory())
        val cacheFactory = CacheDataSource.Factory()
            .setCache(cache)
            .setUpstreamDataSourceFactory(dataSourceFactory)

        player = ExoPlayer.Builder(context)
            .setMediaSourceFactory(DefaultMediaSourceFactory(cacheFactory))
            .build()
        return player!!
    }

    fun release() {
        player?.release()
        player = null
    }
}
```

### 4.3 WebDAV 与 EMBY 简单客户端
```kotlin
class WebDavClient(private val baseUrl: String, username: String, password: String) {
    private val sardine = OkHttpSardine().apply { setCredentials(username, password) }
    fun buildFileUrl(path: String): String = "$baseUrl/$path"
    fun list(path: String) = sardine.list(buildFileUrl(path))
}

class EmbyClient(private val baseUrl: String, private val apiKey: String) {
    private val client = OkHttpClient()
    fun playbackInfo(itemId: String): JSONObject {
        val req = Request.Builder()
            .url("$baseUrl/emby/Items/$itemId/PlaybackInfo")
            .addHeader("X-Emby-Token", apiKey)
            .build()
        client.newCall(req).execute().use { resp ->
            return JSONObject(resp.body!!.string())
        }
    }
}
```

### 4.4 播放页：`PlayerActivity.kt`
```kotlin
class PlayerActivity : AppCompatActivity() {
    private val player by lazy { PlayerHolder.get(this) }
    private lateinit var gestureDetector: GestureDetectorCompat

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_player)
        val playerView = findViewById<PlayerView>(R.id.playerView)
        playerView.player = player

        val url = intent.getStringExtra("url")!! // 传入 WebDAV/EMBY 获得的直链
        player.setMediaItem(MediaItem.fromUri(url))
        player.prepare()
        player.play()

        gestureDetector = GestureDetectorCompat(this, buildGesture())
        playerView.setOnTouchListener { _, ev -> gestureDetector.onTouchEvent(ev) }
    }

    private fun buildGesture() = object : GestureDetector.SimpleOnGestureListener() {
        override fun onDoubleTap(e: MotionEvent): Boolean {
            val third = resources.displayMetrics.widthPixels / 3f
            when {
                e.x < third -> player.seekTo(max(0, player.currentPosition - 15_000))
                e.x > third * 2 -> player.seekTo(player.currentPosition + 10_000)
                else -> if (player.isPlaying) player.pause() else player.play()
            }
            return true
        }
        override fun onLongPress(e: MotionEvent) { player.setPlaybackSpeed(2f) }
    }

    override fun onStop() { super.onStop(); player.pause(); saveProgress() }
    override fun onStart() { super.onStart(); player.playWhenReady = true }

    private fun saveProgress() {
        val sp = getSharedPreferences("history", MODE_PRIVATE)
        sp.edit().putLong("last_pos", player.currentPosition).apply()
    }
}
```

## 5. 进阶：更多体验细节
- **多轨音频/字幕**：从 EMBY `MediaStream` 创建 `TrackSelectionParameters`，用 `player.trackSelectionParameters = params` 切换。
- **亮度/音量滑动**：在 `onScroll` 中根据左右区域调用 `WindowManager.LayoutParams` 或 `AudioManager` 调整。
- **长按 2x/3x**：在 `ACTION_UP` 恢复 1x；可用额外按钮切换 3x。
- **离线缓存**：使用 ExoPlayer `DownloadService`，向 `DownloadManager` 提交 `MediaItem` 即可后台缓存。
- **投屏**：集成 Google Cast 或 DLNA，将当前 URL 与进度同步到接收端。

## 6. 调试与发布
- 调试网络：启用 `HttpLoggingInterceptor` 查看 WebDAV/EMBY 请求；注意隐藏 token。
- 崩溃与性能：打开 `StrictMode`，使用 `LeakCanary` 观察内存泄漏；弱网下验证缓存、续播与倍速稳定性。
- 发布前检查：
  - 确认所有必须权限在运行时已申请并给出中文文案。
  - 首次启动提供快速引导页，解释手势与解码选项。
  - 在真实 WebDAV/EMBY 服务器上完整回归：播放、跳转、轨道切换、缓存、投屏、锁屏恢复。

## 7. 常见问题
- **缓冲卡顿**：尝试启用 HTTP/2、增大 `LoadControl` 缓冲上限，或切换软解避免特定机型硬解兼容问题。
- **字幕错位**：检查 EMBY 返回的时间戳、帧率；外挂字幕记得指定正确的编码格式（`Subrip`, `WebVTT` 等）。
- **投屏失败**：确认与电视同一局域网、路由器开启组播；Cast SDK 需要在 Google 服务可用的设备上调试。

照着以上步骤实施，你可以快速完成一个满足 WebDAV + EMBY 视频播放、手势控制、倍速、缓存和多轨道等需求的 Android 应用。

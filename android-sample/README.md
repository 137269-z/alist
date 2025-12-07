# Android WebDAV + Emby 示例播放器

在 `android-sample` 目录下放置了一个可直接导入 Android Studio 的示例工程，默认启用了以下能力：

- 使用 ExoPlayer (Media3) 播放 WebDAV 和 Emby 视频流
- 基于手势的亮度 / 音量 / 快进快退 / 播放暂停 / 长按倍速控制
- 可选的离线缓存（SimpleCache）与硬件/软件解码偏好
- 断点续播（SharedPreferences 保存播放进度）

## 使用方式
1. 打开 Android Studio，选择 **Open** 并指向本仓库的 `android-sample` 目录。
2. 连接手机或启动模拟器，点击 **Run** 即可安装运行。
3. 在界面中输入 WebDAV 或 Emby 参数后点击播放，右侧开关可以控制缓存与软件解码偏好。
4. 播放时使用：
   - 左/右屏幕上下滑：亮度/音量
   - 左/中/右双击：快退 15 秒、播放/暂停、快进 10 秒
   - 长按：在 1x、2x、3x 倍速之间切换

## 生成 APK（面向小白）
如果你只是想把示例工程打成可安装的 APK，按照下面的顺序即可：

1. 打开 Android Studio，等待 Gradle 同步完成（右下角状态栏显示 **Gradle build finished**）。
2. 确保已经安装 Android SDK 34（Android Studio 会在首次同步时提示下载）。
3. 连接一台手机或启动模拟器，点击工具栏的 **Run ▶** 直接安装调试版；或者选择菜单 **Build > Build APK(s)**，等待右下角提示“APK(s) generated successfully”。
4. 生成的调试 APK 路径会在提示信息里，通常位于 `android-sample/app/build/outputs/apk/debug/app-debug.apk`，直接拷贝到手机安装即可。

## 注意
- WebDAV 基本认证会自动带上 Authorization 头；如需自定义更复杂鉴权，可在 `WebDavClient` 中调整。
- Emby 播放 URL 通过 `https://<host>/Videos/<itemId>/stream?Static=true&api_key=<key>` 构造，可按需修改参数。

# Video Downloader App (Android Studio Project)

Ye project aapke Python `yt_dlp` script ki tarah hi kaam karta hai (`720p`, `mp4`, `noplaylist`, `bv+ba` merge via FFmpeg).

## APK kaise banayein (Android Studio me)

1. `VideoDownloaderApp.zip` ko unzip karein.
2. **Android Studio** open karein → **Open** par click karein → `VideoDownloaderApp` folder select karein.
3. Internet on rakhein aur **Gradle Sync** complete hone ka intezaar karein (pehli baar `youtubedl-android` aur `ffmpeg` download honge).
4. Menu me jayein: **Build → Build Bundle(s) / APK(s) → Build APK(s)**.
5. Build complete hone par **locate** par click karein — aapka APK yahan milega:
   `app/build/outputs/apk/debug/app-debug.apk`
6. Is APK ko phone me copy karke install kar lein.

## Command line se APK banana ho to
Android Studio ke Terminal me (ya folder ke andar):
- Windows: `gradle assembleDebug` (ya Android Studio ka Gradle panel → `Tasks -> build -> assembleDebug`)
- Linux/Mac: `./gradlew assembleDebug` (agar wrapper banaya ho)

## Note
- App videos ko `Downloads/VideoDownloader/` folder me save karta hai.
- Agar Android 10/11 par public Downloads me permission issue aaye, to app automatically apne `Android/data/com.example.videodownloader/files/Download/VideoDownloader/` folder me save kar deta hai.

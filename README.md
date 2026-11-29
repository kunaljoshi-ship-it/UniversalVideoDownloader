# Universal Video Downloader — Android starter

This is a small Android starter project.

## What works in this first build
- Paste a URL or share a link to the app from another app.
- Detects Instagram, YouTube, Reddit, Facebook and X links.
- Validates basic URL shape and Instagram Reel/post path.
- Downloads direct video-file URLs ending in MP4, M4V, MOV or WEBM using Android DownloadManager.
- No account registration or social-media password is requested.

## What is deliberately not implemented
This starter does **not** extract arbitrary media from social platforms. Public visibility does not automatically grant download permission or provide a downloadable media URL. Instagram/YouTube/Reddit connectors must be implemented using official APIs or another authorised source, with platform-specific permissions and terms respected. It does not bypass private accounts, login walls, DRM, paywalls or access controls.

## Build
Open this folder in Android Studio, allow Gradle sync, then Build > Build Bundle(s) / APK(s) > Build APK(s).
- JDK 17 is recommended.
- Android SDK Platform 35 is used.
- Minimum Android version: Android 6.0 (API 23).

## Test
1. Launch the app.
2. Paste a direct MP4 URL that you own or are authorised to download.
3. Tap **Check link**.
4. The Android DownloadManager should start the download.
5. Paste `https://www.instagram.com/reel/example` to see URL validation reject the placeholder ID.

## Next development step
Add a server-side connector per platform. Keep API credentials on the server, never inside the APK. Each connector should return only authorised downloadable media variants (URL, format, resolution, expiry), then the app can show a quality picker and enqueue the selected file.

## Build APK online with GitHub Actions
The repository includes `.github/workflows/android.yml`. After uploading/pushing this project to a new GitHub repository:
1. Open the repository's **Actions** tab.
2. Select **Build Android APK**.
3. Click **Run workflow** (or push a commit to `main`).
4. When the run completes, open it and download the `UniversalVideoDownloader-debug` artifact.
5. Extract the ZIP to obtain `app-debug.apk`.

This workflow builds a debug APK for testing. A signed release APK requires a private signing key and should be configured separately; do not commit signing keys or passwords.

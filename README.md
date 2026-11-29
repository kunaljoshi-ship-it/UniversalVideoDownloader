# Universal Video Downloader — Android v1.1

## What's new in v1.1
- Refreshed home screen.
- Paste-from-clipboard button.
- Accepts shared links from other apps and supported web links.
- Basic platform detection for Instagram, YouTube, Reddit, Facebook and X.
- Direct video-file downloads for MP4, M4V, MOV and WEBM via Android DownloadManager.
- Recent download status list.
- No social-media password or app account required.

## Platform limitations
This app does not extract arbitrary media from social platforms. Public visibility does not automatically grant download permission or provide a downloadable media URL. Platform-specific connectors must use official APIs or other authorised sources and respect terms, copyright, privacy, DRM and access controls. No private-account, login-wall, paywall or DRM bypass is included.

## Build online
GitHub Actions builds a debug APK on every push to main and can also be started manually from the Actions tab. Download the `UniversalVideoDownloader-debug` artifact from a successful workflow run and extract `app-debug.apk`.

A signed release APK requires a private signing key. Never commit signing keys or passwords.

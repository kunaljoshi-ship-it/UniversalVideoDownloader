# Universal Video Downloader — Android v1.2

## What's new in v1.2
- Checks a direct URL's HTTP content type before attempting a download.
- Shows live download progress, downloaded size, and completion/failure status.
- Keeps clipboard paste, share-link intake, platform detection and recent download history.
- Uses Android DownloadManager for supported direct video files.

## Platform limitations
This build identifies Instagram, YouTube, Reddit, Facebook and X links but does not extract arbitrary social-media videos. Public visibility does not automatically grant download permission or provide a downloadable media URL. Platform-specific connectors must use official APIs or other authorised sources and respect platform terms, copyright, privacy, DRM and access controls. No private-account, login-wall, paywall or DRM bypass is included.

## Build online
GitHub Actions builds a debug APK on every push to main. Download the `UniversalVideoDownloader-debug` artifact from a successful workflow run and extract `app-debug.apk`.

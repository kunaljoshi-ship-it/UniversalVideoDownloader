package com.example.universaldownloader;

import android.app.Activity;
import android.app.DownloadManager;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.graphics.Color;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;

import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Locale;

public class MainActivity extends Activity {
    private EditText linkInput;
    private TextView status;
    private TextView history;
    private ProgressBar progressBar;

    private ClipboardManager clipboardManager;
    private ClipboardManager.OnPrimaryClipChangedListener clipboardListener;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private long activeDownloadId = -1;

    private final Runnable progressPoll = new Runnable() {
        @Override
        public void run() {
            if (activeDownloadId != -1) {
                updateDownloadProgress(activeDownloadId);
                if (activeDownloadId != -1) {
                    handler.postDelayed(this, 1000);
                }
            }
        }
    };

    private static final int NAVY = Color.rgb(22, 35, 58);
    private static final int BLUE = Color.rgb(35, 99, 210);
    private static final int MUTED = Color.rgb(100, 112, 130);

    @Override
    public void onCreate(Bundle state) {
        super.onCreate(state);
        buildScreen();
        handleIncomingIntent(getIntent());
        refreshHistory();
    }

    @Override
    protected void onResume() {
        super.onResume();

        clipboardManager = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
        if (clipboardManager != null) {
            if (clipboardListener == null) {
                clipboardListener = () ->
                        handler.postDelayed(this::captureClipboardAndStart, 250);
                clipboardManager.addPrimaryClipChangedListener(clipboardListener);
            }

            // Android may not expose the clipboard until the activity is in the foreground.
            handler.postDelayed(this::captureClipboardAndStart, 500);
        }
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) {
            // Retry after the app window has actually become active.
            handler.postDelayed(this::captureClipboardAndStart, 300);
        }
    }

    @Override
    protected void onPause() {
        if (clipboardManager != null && clipboardListener != null) {
            clipboardManager.removePrimaryClipChangedListener(clipboardListener);
            clipboardListener = null;
        }
        super.onPause();
    }

    private void captureClipboardAndStart() {
        if (clipboardManager == null || !clipboardManager.hasPrimaryClip()) {
            return;
        }

        ClipData clip = clipboardManager.getPrimaryClip();
        if (clip == null || clip.getItemCount() == 0) {
            return;
        }

        CharSequence copied = clip.getItemAt(0).coerceToText(this);
        if (copied == null) {
            return;
        }

        String value = copied.toString().trim();
        if (value.isEmpty()) {
            return;
        }

        String link = value.split("\\s+")[0].trim();
        if (!link.startsWith("https://") && !link.startsWith("http://")) {
            return;
        }

        // Always show the copied link, even if it was handled previously.
        if (linkInput != null) {
            String visible = linkInput.getText().toString().trim();
            if (!link.equals(visible)) {
                linkInput.setText(link);
            }
        }

        // Do not automatically queue the same link repeatedly.
        String previous = getPreferences(MODE_PRIVATE)
                .getString("last_auto_link", "");
        if (link.equals(previous)) {
            return;
        }

        getPreferences(MODE_PRIVATE).edit()
                .putString("last_auto_link", link)
                .apply();

        if (status != null) {
            status.setText("New copied link detected. Checking automatically...");
        }
        processLink();
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacks(progressPoll);
        if (clipboardManager != null && clipboardListener != null) {
            clipboardManager.removePrimaryClipChangedListener(clipboardListener);
        }
        super.onDestroy();
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleIncomingIntent(intent);
    }

    private void handleIncomingIntent(Intent intent) {
        if (intent == null) {
            return;
        }

        if (Intent.ACTION_SEND.equals(intent.getAction())) {
            String shared = intent.getStringExtra(Intent.EXTRA_TEXT);
            if (shared != null) {
                linkInput.setText(shared.trim());
            }
        } else if (Intent.ACTION_VIEW.equals(intent.getAction()) && intent.getData() != null) {
            linkInput.setText(intent.getData().toString());
        }
    }

    private void buildScreen() {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);

        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(22), dp(30), dp(22), dp(24));
        page.setBackgroundColor(Color.rgb(246, 248, 252));

        TextView eyebrow = new TextView(this);
        eyebrow.setText("VIDEO TOOLS");
        eyebrow.setTextSize(11);
        eyebrow.setTypeface(null, Typeface.BOLD);
        eyebrow.setTextColor(BLUE);
        page.addView(eyebrow);

        TextView title = new TextView(this);
        title.setText("Universal Video\nDownloader");
        title.setTextSize(29);
        title.setLineSpacing(dp(2), 1f);
        title.setTypeface(null, Typeface.BOLD);
        title.setTextColor(NAVY);
        LinearLayout.LayoutParams titleP = params(-1, -2);
        titleP.topMargin = dp(7);
        page.addView(title, titleP);

        TextView subtitle = new TextView(this);
        subtitle.setText("Copy a supported media link, then open this app. It will check the clipboard automatically.");
        subtitle.setTextSize(14);
        subtitle.setTextColor(MUTED);
        LinearLayout.LayoutParams subP = params(-1, -2);
        subP.topMargin = dp(8);
        page.addView(subtitle, subP);

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(16), dp(16), dp(16), dp(16));
        card.setBackgroundColor(Color.WHITE);
        LinearLayout.LayoutParams cardP = params(-1, -2);
        cardP.topMargin = dp(24);
        page.addView(card, cardP);

        TextView label = new TextView(this);
        label.setText("VIDEO LINK");
        label.setTextSize(11);
        label.setTypeface(null, Typeface.BOLD);
        label.setTextColor(MUTED);
        card.addView(label);

        linkInput = new EditText(this);
        linkInput.setHint("https://…");
        linkInput.setTextSize(14);
        linkInput.setSingleLine(false);
        linkInput.setMinLines(2);
        linkInput.setPadding(dp(10), dp(10), dp(10), dp(10));
        linkInput.setTextColor(NAVY);
        LinearLayout.LayoutParams inputP = params(-1, -2);
        inputP.topMargin = dp(8);
        card.addView(linkInput, inputP);

        Button paste = new Button(this);
        paste.setText("Paste from clipboard");
        LinearLayout.LayoutParams pasteP = params(-1, -2);
        pasteP.topMargin = dp(8);
        card.addView(paste, pasteP);
        paste.setOnClickListener(v -> pasteClipboard());

        Button check = new Button(this);
        check.setText("Check link / Download");
        check.setTextColor(Color.WHITE);
        check.setBackgroundTintList(
                android.content.res.ColorStateList.valueOf(BLUE));
        LinearLayout.LayoutParams checkP = params(-1, -2);
        checkP.topMargin = dp(8);
        card.addView(check, checkP);
        check.setOnClickListener(v -> processLink());

        progressBar = new ProgressBar(
                this, null, android.R.attr.progressBarStyleHorizontal);
        progressBar.setMax(100);
        progressBar.setProgress(0);
        LinearLayout.LayoutParams progressP = params(-1, dp(8));
        progressP.topMargin = dp(12);
        card.addView(progressBar, progressP);

        status = new TextView(this);
        status.setText("Ready — copy a link and open the app.");
        status.setTextSize(14);
        status.setTextColor(NAVY);
        status.setPadding(dp(2), dp(14), dp(2), dp(4));
        card.addView(status);

        TextView historyTitle = new TextView(this);
        historyTitle.setText("Recent downloads");
        historyTitle.setTextSize(18);
        historyTitle.setTypeface(null, Typeface.BOLD);
        historyTitle.setTextColor(NAVY);
        LinearLayout.LayoutParams htP = params(-1, -2);
        htP.topMargin = dp(24);
        page.addView(historyTitle, htP);

        history = new TextView(this);
        history.setTextSize(13);
        history.setTextColor(MUTED);
        history.setPadding(dp(12), dp(12), dp(12), dp(12));
        history.setBackgroundColor(Color.WHITE);
        LinearLayout.LayoutParams histP = params(-1, -2);
        histP.topMargin = dp(10);
        page.addView(history, histP);

        TextView note = new TextView(this);
        note.setText("Platform note: this version downloads direct video-file URLs. It identifies social-platform links but does not extract arbitrary videos from YouTube, Instagram, Facebook, Reddit or X. Use only media you are authorised to download. Private, login-protected and DRM-protected content is not bypassed.");
        note.setTextSize(11);
        note.setTextColor(MUTED);
        LinearLayout.LayoutParams noteP = params(-1, -2);
        noteP.topMargin = dp(18);
        page.addView(note, noteP);

        scroll.addView(page);
        setContentView(scroll);
    }

    private void pasteClipboard() {
        ClipboardManager cm =
                (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);

        if (cm != null && cm.hasPrimaryClip()) {
            ClipData clip = cm.getPrimaryClip();
            if (clip != null && clip.getItemCount() > 0) {
                CharSequence text = clip.getItemAt(0).coerceToText(this);
                if (text != null) {
                    linkInput.setText(text.toString().trim());
                    status.setText("Link pasted. Tap Check link / Download.");
                    return;
                }
            }
        }

        status.setText("Clipboard is empty. Copy a video link first.");
    }

    private void processLink() {
        String raw = linkInput.getText().toString().trim();
        if (raw.isEmpty()) {
            status.setText("Please paste a link first.");
            return;
        }

        String candidate = raw.split("\\s+")[0].trim();
        Uri uri = Uri.parse(candidate);
        String scheme = uri.getScheme();

        if (scheme == null
                || !(scheme.equalsIgnoreCase("http")
                || scheme.equalsIgnoreCase("https"))
                || uri.getHost() == null) {
            status.setText("Invalid link. Please enter a complete http:// or https:// address.");
            return;
        }

        String host = uri.getHost().toLowerCase(Locale.ROOT);
        String platform = detectPlatform(host);

        if ("Direct video".equals(platform)) {
            status.setText("Checking whether this link serves a direct video file...");
            new Thread(() -> {
                String contentType = checkVideoContentType(candidate);
                runOnUiThread(() -> {
                    if ((contentType != null
                            && contentType.toLowerCase(Locale.ROOT).startsWith("video/"))
                            || hasVideoExtension(uri.getPath())) {
                        status.setText("Direct video confirmed. Starting download...");
                        startDirectDownload(candidate,
                                uri.getPath() == null
                                        ? ""
                                        : uri.getPath().toLowerCase(Locale.ROOT));
                    } else {
                        status.setText("This address did not return a direct video file. It may be a webpage or social-media post. This version downloads direct video URLs only.");
                    }
                });
            }).start();
            return;
        }

        if ("Instagram".equals(platform)
                && (uri.getPath() == null
                || !uri.getPath().matches("/(reel|reels|p|tv)/[^/]+/?"))) {
            status.setText("Instagram detected, but the Reel/post ID is missing. Please check the link.");
            return;
        }

        status.setText(platform
                + " detected. This version cannot fetch arbitrary social-media videos. "
                + "A platform-approved or otherwise authorised media source is required.");
    }

    private boolean hasVideoExtension(String path) {
        if (path == null) {
            return false;
        }
        String lower = path.toLowerCase(Locale.ROOT);
        return lower.matches(".*\\.(mp4|m4v|mov|webm|mkv)$");
    }

    private String checkVideoContentType(String link) {
        HttpURLConnection connection = null;
        try {
            connection = (HttpURLConnection) new URL(link).openConnection();
            connection.setRequestMethod("HEAD");
            connection.setConnectTimeout(12000);
            connection.setReadTimeout(12000);
            connection.setInstanceFollowRedirects(true);
            connection.setRequestProperty(
                    "User-Agent", "UniversalVideoDownloader/1.3");

            int code = connection.getResponseCode();
            String type = connection.getContentType();
            return (code >= 200 && code < 400) ? type : null;
        } catch (Exception e) {
            return null;
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    private String detectPlatform(String host) {
        if (host.equals("instagram.com") || host.endsWith(".instagram.com")) {
            return "Instagram";
        }
        if (host.equals("youtube.com") || host.endsWith(".youtube.com")
                || host.equals("youtu.be")) {
            return "YouTube";
        }
        if (host.equals("reddit.com") || host.endsWith(".reddit.com")
                || host.equals("redd.it")) {
            return "Reddit";
        }
        if (host.equals("facebook.com") || host.endsWith(".facebook.com")
                || host.equals("fb.watch")) {
            return "Facebook";
        }
        if (host.equals("x.com") || host.endsWith(".x.com")
                || host.equals("twitter.com") || host.endsWith(".twitter.com")) {
            return "X (Twitter)";
        }
        return "Direct video";
    }

    private void startDirectDownload(String url, String path) {
        try {
            String ext = "mp4";
            int dot = path == null ? -1 : path.lastIndexOf('.');
            if (dot >= 0 && dot < path.length() - 1) {
                String candidateExt =
                        path.substring(dot + 1).toLowerCase(Locale.ROOT);
                if (candidateExt.matches("mp4|m4v|mov|webm|mkv")) {
                    ext = candidateExt;
                }
            }

            String filename =
                    "video_" + System.currentTimeMillis() + "." + ext;

            DownloadManager.Request request =
                    new DownloadManager.Request(Uri.parse(url));
            request.setTitle("Video download");
            request.setDescription("Downloading video file");
            request.setMimeType("video/*");
            request.setNotificationVisibility(
                    DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
            request.setAllowedOverMetered(true);
            request.setAllowedOverRoaming(false);
            request.setDestinationInExternalPublicDir(
                    Environment.DIRECTORY_DOWNLOADS, filename);

            DownloadManager manager =
                    (DownloadManager) getSystemService(Context.DOWNLOAD_SERVICE);
            long id = manager.enqueue(request);

            activeDownloadId = id;
            getPreferences(MODE_PRIVATE).edit()
                    .putLong("last_download_id", id).apply();

            progressBar.setIndeterminate(false);
            progressBar.setProgress(0);
            status.setText("Download queued. Checking progress...");
            handler.removeCallbacks(progressPoll);
            handler.post(progressPoll);
            refreshHistory();
        } catch (Exception e) {
            status.setText("Could not start download: " + e.getMessage());
        }
    }

    private void updateDownloadProgress(long id) {
        DownloadManager manager =
                (DownloadManager) getSystemService(DOWNLOAD_SERVICE);
        Cursor cursor = null;

        try {
            cursor = manager.query(
                    new DownloadManager.Query().setFilterById(id));

            if (cursor == null || !cursor.moveToFirst()) {
                activeDownloadId = -1;
                return;
            }

            int state = cursor.getInt(
                    cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS));
            long downloaded = cursor.getLong(
                    cursor.getColumnIndexOrThrow(
                            DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR));
            long total = cursor.getLong(
                    cursor.getColumnIndexOrThrow(
                            DownloadManager.COLUMN_TOTAL_SIZE_BYTES));

            if (state == DownloadManager.STATUS_SUCCESSFUL) {
                progressBar.setIndeterminate(false);
                progressBar.setProgress(100);
                status.setText(
                        "Download complete. Saved in your phone's Downloads folder.");
                activeDownloadId = -1;
                refreshHistory();
            } else if (state == DownloadManager.STATUS_FAILED) {
                int reason = cursor.getInt(
                        cursor.getColumnIndexOrThrow(
                                DownloadManager.COLUMN_REASON));
                progressBar.setIndeterminate(false);
                status.setText(
                        "Download failed. Android error code: " + reason);
                activeDownloadId = -1;
                refreshHistory();
            } else if (state == DownloadManager.STATUS_RUNNING && total > 0) {
                progressBar.setIndeterminate(false);
                int percent = (int) ((downloaded * 100L) / total);
                progressBar.setProgress(percent);
                status.setText("Downloading... " + percent + "% ("
                        + formatBytes(downloaded) + " of "
                        + formatBytes(total) + ")");
            } else if (state == DownloadManager.STATUS_RUNNING) {
                progressBar.setIndeterminate(true);
                status.setText("Downloading... "
                        + formatBytes(downloaded) + " received");
            } else {
                progressBar.setIndeterminate(false);
                status.setText("Download queued or waiting for network...");
            }
        } catch (Exception e) {
            status.setText(
                    "Download is running. Check the Android notification for details.");
            activeDownloadId = -1;
        } finally {
            if (cursor != null) {
                cursor.close();
            }
        }
    }

    private String formatBytes(long bytes) {
        if (bytes < 1024) {
            return bytes + " B";
        }
        if (bytes < 1024 * 1024) {
            return String.format(Locale.US, "%.1f KB", bytes / 1024.0);
        }
        return String.format(Locale.US, "%.1f MB",
                bytes / (1024.0 * 1024.0));
    }

    private void refreshHistory() {
        if (history == null) {
            return;
        }

        DownloadManager manager =
                (DownloadManager) getSystemService(DOWNLOAD_SERVICE);
        if (manager == null) {
            history.setText("Download history is not available on this device.");
            return;
        }

        Cursor cursor = null;
        StringBuilder result = new StringBuilder();

        try {
            cursor = manager.query(new DownloadManager.Query().setFilterByStatus(
                    DownloadManager.STATUS_PENDING
                            | DownloadManager.STATUS_RUNNING
                            | DownloadManager.STATUS_PAUSED
                            | DownloadManager.STATUS_SUCCESSFUL
                            | DownloadManager.STATUS_FAILED));

            int count = 0;
            while (cursor != null && cursor.moveToNext() && count < 8) {
                String name = cursor.getString(
                        cursor.getColumnIndexOrThrow(
                                DownloadManager.COLUMN_TITLE));
                int state = cursor.getInt(
                        cursor.getColumnIndexOrThrow(
                                DownloadManager.COLUMN_STATUS));

                String label;
                if (state == DownloadManager.STATUS_SUCCESSFUL) {
                    label = "Completed";
                } else if (state == DownloadManager.STATUS_FAILED) {
                    label = "Failed";
                } else if (state == DownloadManager.STATUS_RUNNING) {
                    label = "Downloading";
                } else if (state == DownloadManager.STATUS_PAUSED) {
                    label = "Paused";
                } else {
                    label = "Queued";
                }

                result.append("• ").append(name)
                        .append(" — ").append(label).append("\n");
                count++;
            }

            history.setText(
                    count == 0 ? "No downloads yet." : result.toString());
        } catch (Exception e) {
            history.setText("Could not read download history.");
        } finally {
            if (cursor != null) {
                cursor.close();
            }
        }
    }

    private LinearLayout.LayoutParams params(int width, int height) {
        return new LinearLayout.LayoutParams(width, height);
    }

    private int dp(int value) {
        return (int) (value
                * getResources().getDisplayMetrics().density);
    }
}

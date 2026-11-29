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
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.Locale;

public class MainActivity extends Activity {
    private EditText linkInput;
    private TextView status;
    private TextView history;
    private static final int NAVY = Color.rgb(22, 35, 58);
    private static final int BLUE = Color.rgb(35, 99, 210);
    private static final int MUTED = Color.rgb(100, 112, 130);

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        buildScreen();
        handleIncomingIntent(getIntent());
        refreshHistory();
    }

    @Override protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleIncomingIntent(intent);
    }

    private void handleIncomingIntent(Intent intent) {
        if (intent == null) return;
        if (Intent.ACTION_SEND.equals(intent.getAction())) {
            String shared = intent.getStringExtra(Intent.EXTRA_TEXT);
            if (shared != null) linkInput.setText(shared.trim());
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
        title.setText("Universal Video\\nDownloader");
        title.setTextSize(29);
        title.setLineSpacing(dp(2), 1f);
        title.setTypeface(null, Typeface.BOLD);
        title.setTextColor(NAVY);
        LinearLayout.LayoutParams titleP = params(-1, -2);
        titleP.topMargin = dp(7);
        page.addView(title, titleP);

        TextView subtitle = new TextView(this);
        subtitle.setText("Paste a link to check its source and download options.");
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
        check.setBackgroundTintList(android.content.res.ColorStateList.valueOf(BLUE));
        LinearLayout.LayoutParams checkP = params(-1, -2);
        checkP.topMargin = dp(8);
        card.addView(check, checkP);
        check.setOnClickListener(v -> processLink());

        status = new TextView(this);
        status.setText("Ready — paste a link to begin.");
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
        note.setText("Platform note: public links are not always downloadable. This version downloads direct video-file URLs and identifies supported social platforms. Platform downloads require an official or otherwise authorised media source. Private, login-protected and DRM-protected content is not bypassed.");
        note.setTextSize(11);
        note.setTextColor(MUTED);
        LinearLayout.LayoutParams noteP = params(-1, -2);
        noteP.topMargin = dp(18);
        page.addView(note, noteP);

        scroll.addView(page);
        setContentView(scroll);
    }

    private void pasteClipboard() {
        ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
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
        if (scheme == null || !(scheme.equalsIgnoreCase("http") || scheme.equalsIgnoreCase("https")) || uri.getHost() == null) {
            status.setText("Invalid link. Please enter a complete http:// or https:// address.");
            return;
        }

        String host = uri.getHost().toLowerCase(Locale.ROOT);
        String platform = detectPlatform(host);

        if ("Direct video".equals(platform)) {
            String path = uri.getPath() == null ? "" : uri.getPath().toLowerCase(Locale.ROOT);
            if (path.matches(".*\\.(mp4|m4v|mov|webm)$")) {
                startDirectDownload(candidate, path);
            } else {
                status.setText("Website link detected, but it is not a recognised direct video file. This build downloads direct MP4, M4V, MOV or WEBM links only.");
            }
            return;
        }

        if ("Instagram".equals(platform) &&
                (uri.getPath() == null || !uri.getPath().matches("/(reel|reels|p|tv)/[^/]+/?"))) {
            status.setText("Instagram detected, but the Reel/post ID is missing. Please check the link.");
            return;
        }

        status.setText(platform + " detected. This starter build cannot fetch arbitrary social-media videos. A platform-approved or otherwise authorised media source is needed. No social-media password is requested.");
    }

    private String detectPlatform(String host) {
        if (host.equals("instagram.com") || host.endsWith(".instagram.com")) return "Instagram";
        if (host.equals("youtube.com") || host.endsWith(".youtube.com") || host.equals("youtu.be")) return "YouTube";
        if (host.equals("reddit.com") || host.endsWith(".reddit.com") || host.equals("redd.it")) return "Reddit";
        if (host.equals("facebook.com") || host.endsWith(".facebook.com") || host.equals("fb.watch")) return "Facebook";
        if (host.equals("x.com") || host.endsWith(".x.com") || host.equals("twitter.com") || host.endsWith(".twitter.com")) return "X (Twitter)";
        return "Direct video";
    }

    private void startDirectDownload(String url, String path) {
        try {
            String ext = path.substring(path.lastIndexOf('.') + 1);
            String filename = "video_" + System.currentTimeMillis() + "." + ext;
            DownloadManager.Request request = new DownloadManager.Request(Uri.parse(url));
            request.setTitle("Video download");
            request.setDescription("Downloading video file");
            request.setMimeType("video/*");
            request.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
            request.setAllowedOverMetered(true);
            request.setAllowedOverRoaming(false);
            request.setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, filename);
            DownloadManager manager = (DownloadManager) getSystemService(Context.DOWNLOAD_SERVICE);
            long id = manager.enqueue(request);
            getPreferences(MODE_PRIVATE).edit().putLong("last_download_id", id).apply();
            status.setText("Download queued. Android will show progress and notify you when it finishes.");
            refreshHistory();
        } catch (Exception e) {
            status.setText("Could not start download: " + e.getMessage());
        }
    }

    private void refreshHistory() {
        if (history == null) return;
        DownloadManager manager = (DownloadManager) getSystemService(DOWNLOAD_SERVICE);
        if (manager == null) {
            history.setText("Download history is not available on this device.");
            return;
        }
        Cursor cursor = null;
        StringBuilder result = new StringBuilder();
        try {
            cursor = manager.query(new DownloadManager.Query().setFilterByStatus(
                    DownloadManager.STATUS_PENDING | DownloadManager.STATUS_RUNNING |
                    DownloadManager.STATUS_PAUSED | DownloadManager.STATUS_SUCCESSFUL |
                    DownloadManager.STATUS_FAILED));
            int count = 0;
            while (cursor != null && cursor.moveToNext() && count < 8) {
                String name = cursor.getString(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_TITLE));
                int state = cursor.getInt(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS));
                String label;
                if (state == DownloadManager.STATUS_SUCCESSFUL) label = "Completed";
                else if (state == DownloadManager.STATUS_FAILED) label = "Failed";
                else if (state == DownloadManager.STATUS_RUNNING) label = "Downloading";
                else if (state == DownloadManager.STATUS_PAUSED) label = "Paused";
                else label = "Queued";
                result.append("• ").append(name).append(" — ").append(label).append("\\n");
                count++;
            }
            history.setText(count == 0 ? "No downloads yet." : result.toString());
        } catch (Exception e) {
            history.setText("Could not read download history.");
        } finally {
            if (cursor != null) cursor.close();
        }
    }

    private LinearLayout.LayoutParams params(int w, int h) {
        return new LinearLayout.LayoutParams(w, h);
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density);
    }
}

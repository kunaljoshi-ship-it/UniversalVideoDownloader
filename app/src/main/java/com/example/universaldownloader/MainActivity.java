package com.example.universaldownloader;

import android.app.Activity;
import android.app.DownloadManager;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.graphics.Typeface;
import android.graphics.Color;
import android.text.InputType;
import java.net.URL;
import java.util.Locale;

public class MainActivity extends Activity {
    private EditText linkInput;
    private TextView status;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        buildScreen();
        if (Intent.ACTION_SEND.equals(getIntent().getAction())) {
            String shared = getIntent().getStringExtra(Intent.EXTRA_TEXT);
            if (shared != null) linkInput.setText(shared);
        }
    }

    private void buildScreen() {
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(22), dp(34), dp(22), dp(22));
        page.setBackgroundColor(Color.rgb(248, 249, 252));

        TextView title = new TextView(this);
        title.setText("Universal Video Downloader");
        title.setTextSize(24);
        title.setTypeface(null, Typeface.BOLD);
        title.setTextColor(Color.rgb(25, 35, 55));
        page.addView(title);

        TextView subtitle = new TextView(this);
        subtitle.setText("Paste a video link. We’ll identify the source and check whether a permitted download is available.");
        subtitle.setTextSize(14);
        subtitle.setTextColor(Color.DKGRAY);
        LinearLayout.LayoutParams sp = params(-1, -2);
        sp.topMargin = dp(10);
        page.addView(subtitle, sp);

        linkInput = new EditText(this);
        linkInput.setHint("Paste YouTube, Instagram, Reddit or MP4 link");
        linkInput.setTextSize(15);
        linkInput.setSingleLine(false);
        linkInput.setMinLines(2);
        linkInput.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        LinearLayout.LayoutParams ip = params(-1, -2);
        ip.topMargin = dp(24);
        page.addView(linkInput, ip);

        Button check = new Button(this);
        check.setText("Check link");
        LinearLayout.LayoutParams bp = params(-1, -2);
        bp.topMargin = dp(14);
        page.addView(check, bp);
        check.setOnClickListener(v -> processLink());

        status = new TextView(this);
        status.setText("Ready. No account sign-in is required by this app.");
        status.setTextSize(14);
        status.setTextColor(Color.rgb(45, 55, 75));
        LinearLayout.LayoutParams tp = params(-1, -2);
        tp.topMargin = dp(22);
        page.addView(status, tp);

        TextView note = new TextView(this);
        note.setText("Note: Social platforms may restrict downloading. This starter version downloads direct video files (such as MP4) and identifies social links. Platform-specific downloads must use official or otherwise authorised access; it will not bypass private accounts, DRM or access controls.");
        note.setTextSize(12);
        note.setTextColor(Color.GRAY);
        LinearLayout.LayoutParams np = params(-1, -2);
        np.topMargin = dp(28);
        page.addView(note, np);

        setContentView(page);
    }

    private void processLink() {
        String raw = linkInput.getText().toString().trim();
        if (raw.isEmpty()) { status.setText("Please paste a link first."); return; }

        String candidate = raw.split("\\s+")[0];
        Uri uri = Uri.parse(candidate);
        String scheme = uri.getScheme();
        if (scheme == null || !(scheme.equalsIgnoreCase("http") || scheme.equalsIgnoreCase("https")) || uri.getHost() == null) {
            status.setText("That does not look like a valid web link. Please use a full https:// URL.");
            return;
        }

        String host = uri.getHost().toLowerCase(Locale.ROOT);
        String platform = detectPlatform(host);
        if (platform.equals("Direct video")) {
            String path = uri.getPath() == null ? "" : uri.getPath().toLowerCase(Locale.ROOT);
            if (path.matches(".*\\.(mp4|m4v|mov|webm)$")) {
                startDirectDownload(candidate);
            } else {
                status.setText("This is a direct website link, but it does not end in a recognised video-file extension. The server may still provide a video, but this starter version cannot verify it safely.");
            }
            return;
        }

        if (platform.equals("Instagram") && (uri.getPath() == null || !uri.getPath().matches("/(reel|reels|p|tv)/[^/]+/?"))) {
            status.setText("Instagram link detected, but the Reel/post ID is missing or invalid. Example format: https://www.instagram.com/reel/REAL_REEL_ID/");
            return;
        }

        status.setText(platform + " link detected. To download this item, the app needs a platform-approved or otherwise authorised media source. It will not ask for your social-media password or bypass private-content/DRM restrictions. Try a direct MP4 link in this starter build.");
    }

    private String detectPlatform(String host) {
        if (host.equals("instagram.com") || host.endsWith(".instagram.com")) return "Instagram";
        if (host.equals("youtube.com") || host.endsWith(".youtube.com") || host.equals("youtu.be")) return "YouTube";
        if (host.equals("reddit.com") || host.endsWith(".reddit.com") || host.equals("redd.it")) return "Reddit";
        if (host.equals("facebook.com") || host.endsWith(".facebook.com") || host.equals("fb.watch")) return "Facebook";
        if (host.equals("x.com") || host.endsWith(".x.com") || host.equals("twitter.com") || host.endsWith(".twitter.com")) return "X (Twitter)";
        return "Direct video";
    }

    private void startDirectDownload(String url) {
        try {
            DownloadManager.Request request = new DownloadManager.Request(Uri.parse(url));
            request.setTitle("Video download");
            request.setDescription("Downloading video file");
            request.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
            request.setAllowedOverMetered(true);
            request.setAllowedOverRoaming(false);
            request.setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS,
                    "video_" + System.currentTimeMillis() + ".mp4");
            DownloadManager manager = (DownloadManager) getSystemService(Context.DOWNLOAD_SERVICE);
            manager.enqueue(request);
            status.setText("Download started. Check your phone’s Downloads folder and notification shade for progress.");
        } catch (Exception e) {
            status.setText("Could not start download: " + e.getMessage());
        }
    }

    private LinearLayout.LayoutParams params(int w, int h) {
        return new LinearLayout.LayoutParams(w, h);
    }
    private int dp(int value) {
        return (int)(value * getResources().getDisplayMetrics().density);
    }
}

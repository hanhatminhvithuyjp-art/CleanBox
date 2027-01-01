package com.tvadvisor.scanner;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.URL;
import java.util.Locale;

/** Bilingual (VI / EN) TV scanner, speed test, shortcuts, bloat cleaner & GitHub updater. */
public class MainActivity extends Activity {

    private static final String CURRENT_VERSION = "1.1.0";
    private static final String SELF_REPO = "hanhatminhvithuyjp-art/CleanBox";

    private LinearLayout contentBox;
    private TextView titleView;
    private TextView statusText;
    private Button updateBtn;
    private Button speedBtn;
    private Button langBtn;
    private Button rescanBtn;
    private ProgressBar progressBar;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private boolean isVi = true;
    private BoxScanner.ScanResult lastResult;
    private String latestUpdateTag = null;
    private String latestUpdateUrl = null;
    private String speedResultText = null;

    private String t(String vi, String en) {
        return isVi ? vi : en;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        String sysLang = Locale.getDefault().getLanguage();
        isVi = sysLang == null || sysLang.isEmpty() || sysLang.startsWith("vi");

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.parseColor("#0D1117"));
        root.setPadding(dp(26), dp(18), dp(26), dp(18));

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);

        titleView = new TextView(this);
        titleView.setTextColor(Color.WHITE);
        titleView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20);
        titleView.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        header.addView(titleView);

        updateBtn = makeButton("", "#DA3633");
        updateBtn.setVisibility(View.GONE);
        setRightMargin(updateBtn, 8);
        updateBtn.setOnClickListener(v -> {
            if (latestUpdateUrl != null) {
                downloadDirectApk(latestUpdateUrl, "CleanBox-" + latestUpdateTag + ".apk");
            }
        });
        header.addView(updateBtn);

        speedBtn = makeButton("", "#8957E5");
        setRightMargin(speedBtn, 8);
        speedBtn.setOnClickListener(v -> runSpeedTest());
        header.addView(speedBtn);

        langBtn = makeButton("", "#30363D");
        setRightMargin(langBtn, 8);
        langBtn.setOnClickListener(v -> {
            isVi = !isVi;
            updateStaticLabels();
            if (lastResult != null) {
                renderResult(lastResult);
            }
        });
        header.addView(langBtn);

        rescanBtn = makeButton("", "#238636");
        rescanBtn.setOnClickListener(v -> runScan());
        header.addView(rescanBtn);
        root.addView(header);

        statusText = new TextView(this);
        statusText.setTextColor(Color.parseColor("#8B949E"));
        statusText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        statusText.setPadding(0, dp(6), 0, dp(6));
        root.addView(statusText);

        progressBar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        progressBar.setMax(100);
        progressBar.setVisibility(View.GONE);
        root.addView(progressBar);

        ScrollView scroll = new ScrollView(this);
        scroll.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        contentBox = new LinearLayout(this);
        contentBox.setOrientation(LinearLayout.VERTICAL);
        contentBox.setPadding(0, dp(8), 0, dp(16));
        scroll.addView(contentBox);
        root.addView(scroll);

        setContentView(root);
        updateStaticLabels();
        runScan();
        checkSelfUpdate();
    }

    private void setRightMargin(View v, int dpVal) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.rightMargin = dp(dpVal);
        v.setLayoutParams(lp);
    }

    private void updateStaticLabels() {
        titleView.setText(t("CleanBox v" + CURRENT_VERSION + " — Quét & Tối Ưu Box",
                "CleanBox v" + CURRENT_VERSION + " — TV Box Scanner"));
        speedBtn.setText(t("Test mạng", "Speed Test"));
        langBtn.setText(isVi ? "EN / Tiếng Việt" : "English / VI");
        rescanBtn.setText(t("Quét lại", "Rescan"));
        if (latestUpdateTag != null) {
            updateBtn.setText(t("Cập nhật ", "Update ") + latestUpdateTag);
        }
    }

    private void checkSelfUpdate() {
        new Thread(() -> {
            try {
                JSONObject rel = fetchLatestRelease(SELF_REPO);
                String tag = rel.optString("tag_name", "");
                String cleanTag = tag.startsWith("v") ? tag.substring(1) : tag;
                if (isNewerVersion(cleanTag, CURRENT_VERSION)) {
                    JSONArray assets = rel.getJSONArray("assets");
                    for (int i = 0; i < assets.length(); i++) {
                        JSONObject a = assets.getJSONObject(i);
                        if (a.getString("name").endsWith(".apk")) {
                            latestUpdateTag = tag;
                            latestUpdateUrl = a.getString("browser_download_url");
                            mainHandler.post(() -> {
                                updateBtn.setText(t("Cập nhật ", "Update ") + tag);
                                updateBtn.setVisibility(View.VISIBLE);
                            });
                            break;
                        }
                    }
                }
            } catch (Exception ignored) {
            }
        }).start();
    }

    private boolean isNewerVersion(String remote, String current) {
        if (remote == null || remote.isEmpty()) return false;
        String[] rParts = remote.split("\\.");
        String[] cParts = current.split("\\.");
        int len = Math.max(rParts.length, cParts.length);
        for (int i = 0; i < len; i++) {
            int rv = i < rParts.length ? parseIntSafe(rParts[i]) : 0;
            int cv = i < cParts.length ? parseIntSafe(cParts[i]) : 0;
            if (rv > cv) return true;
            if (rv < cv) return false;
        }
        return false;
    }

    private int parseIntSafe(String s) {
        try {
            return Integer.parseInt(s.replaceAll("[^0-9]", ""));
        } catch (Exception e) {
            return 0;
        }
    }

    private void runSpeedTest() {
        speedBtn.setEnabled(false);
        statusText.setText(t("Đang đo độ trễ (Ping) và tốc độ tải mạng...", "Testing network latency and download speed..."));
        new Thread(() -> {
            try {
                long t0 = System.currentTimeMillis();
                try (Socket s = new Socket()) {
                    s.connect(new InetSocketAddress("1.1.1.1", 443), 5000);
                }
                long pingMs = System.currentTimeMillis() - t0;

                URL url = new URL("https://speed.cloudflare.com/__down?bytes=3000000");
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestProperty("User-Agent", "CleanBox/" + CURRENT_VERSION);
                conn.setConnectTimeout(10000);
                conn.setReadTimeout(15000);
                long dlStart = System.currentTimeMillis();
                InputStream in = conn.getInputStream();
                byte[] buf = new byte[32768];
                long totalBytes = 0;
                int n;
                while ((n = in.read(buf)) != -1) {
                    totalBytes += n;
                }
                in.close();
                double secs = Math.max(0.05, (System.currentTimeMillis() - dlStart) / 1000.0);
                double mbps = (totalBytes * 8.0) / (secs * 1_000_000.0);

                String qualityVi = mbps >= 25 ? "Đủ mượt cho 4K!" : (mbps >= 8 ? "Tốt cho Full HD 1080p" : "Mạng hơi yếu");
                String qualityEn = mbps >= 25 ? "Smooth for 4K!" : (mbps >= 8 ? "Good for 1080p HD" : "Slow connection");
                String resVi = String.format(Locale.US, "Ping: %d ms  |  Tốc độ tải: %.1f Mbps (%s)", pingMs, mbps, qualityVi);
                String resEn = String.format(Locale.US, "Ping: %d ms  |  Download: %.1f Mbps (%s)", pingMs, mbps, qualityEn);

                mainHandler.post(() -> {
                    speedBtn.setEnabled(true);
                    speedResultText = t(resVi, resEn);
                    statusText.setText(speedResultText);
                    if (lastResult != null) {
                        renderResult(lastResult);
                    }
                });
            } catch (Exception e) {
                mainHandler.post(() -> {
                    speedBtn.setEnabled(true);
                    statusText.setText(t("Lỗi đo mạng: ", "Speed test failed: ") + e.getMessage());
                });
            }
        }).start();
    }

    private void runScan() {
        contentBox.removeAllViews();
        statusText.setText(t(
                "Đang quét phần cứng, bộ nhớ và danh sách ứng dụng trên Box...",
                "Scanning hardware, storage and installed packages..."));
        new Thread(() -> {
            BoxScanner.ScanResult res = BoxScanner.scan(this);
            mainHandler.post(() -> {
                lastResult = res;
                renderResult(res);
            });
        }).start();
    }

    private void renderResult(BoxScanner.ScanResult res) {
        contentBox.removeAllViews();
        statusText.setText(speedResultText != null
                ? speedResultText
                : t("Hoàn tất quét • Hồ sơ: ", "Scan complete • Profile: ") + res.boxProfile);

        // 1. Hardware & Storage card
        LinearLayout infoCard = makeCard("#161B22");
        addLine(infoCard, t("THÔNG TIN THIẾT BỊ & BỘ NHỚ", "DEVICE HARDWARE & STORAGE"), "#58A6FF", 14, true);
        addLine(infoCard,
                "Model: " + res.manufacturer + " " + res.model
                + "  |  Android " + res.androidVersion + " (SDK " + res.sdkInt + ")"
                + "  |  CPU: " + res.abi,
                "#E6EDF3", 14, false);
        addLine(infoCard,
                t("RAM: trống ", "RAM: free ") + res.availRamMb + t(" MB / tổng ", " MB / total ") + res.totalRamMb + " MB"
                + t("  |  App TV: ", "  |  TV Apps: ") + res.tvAppCount
                + t("  |  App ngoài: ", "  |  Non-TV Apps: ") + res.nonTvAppCount,
                "#E6EDF3", 14, false);
        boolean lowStorage = res.availStorageMb < 500;
        addLine(infoCard,
                t("Bộ nhớ trong: trống ", "Internal Storage: free ") + res.availStorageMb
                + t(" MB / tổng ", " MB / total ") + res.totalStorageMb + " MB"
                + (lowStorage ? t("  [CẢNH BÁO: ĐẦY BỘ NHỚ]", "  [LOW STORAGE WARNING]") : ""),
                lowStorage ? "#FFA657" : "#7EE787", 13, lowStorage);
        addLine(infoCard,
                t("Launcher mặc định: ", "Default Home Launcher: ") + res.currentHome,
                "#7EE787", 13, false);
        contentBox.addView(infoCard);

        // 2. Quick Settings Shortcuts card
        LinearLayout shortcutCard = makeCard("#161B22");
        addLine(shortcutCard, t("LỐI TẮT CÀI ĐẶT ẨN", "QUICK SETTINGS SHORTCUTS"), "#D2A8FF", 14, true);
        LinearLayout scRow = new LinearLayout(this);
        scRow.setOrientation(LinearLayout.HORIZONTAL);
        scRow.setPadding(0, dp(6), 0, dp(2));
        addShortcutButton(scRow, t("Nhà phát triển", "Developer"), Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS);
        addShortcutButton(scRow, t("Trợ năng", "Accessibility"), Settings.ACTION_ACCESSIBILITY_SETTINGS);
        addShortcutButton(scRow, t("Quản lý App", "Apps"), Settings.ACTION_MANAGE_APPLICATIONS_SETTINGS);
        addShortcutButton(scRow, "Wi-Fi", Settings.ACTION_WIFI_SETTINGS);
        shortcutCard.addView(scRow);
        contentBox.addView(shortcutCard);

        // 3. Recommendations
        TextView secTitle = new TextView(this);
        secTitle.setText(t(
                "ĐỀ XUẤT PHÙ HỢP CHO BOX (Tích hợp 4 nguồn)",
                "RECOMMENDED FOR YOUR BOX (4 Integrated Sources)"));
        secTitle.setTextColor(Color.parseColor("#F0F6FC"));
        secTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        secTitle.setPadding(0, dp(10), 0, dp(8));
        contentBox.addView(secTitle);

        for (BoxScanner.Recommendation rec : res.recommendations) {
            LinearLayout card = makeCard("#161B22");
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);

            LinearLayout left = new LinearLayout(this);
            left.setOrientation(LinearLayout.VERTICAL);
            left.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

            String badge = isVi ? rec.badgeVi : rec.badgeEn;
            String reason = isVi ? rec.reasonVi : rec.reasonEn;
            addLine(left, rec.title + "   [" + badge + "]",
                    rec.installed ? "#7EE787" : "#58A6FF", 15, true);
            addLine(left, reason, "#C9D1D9", 13, false);
            row.addView(left);

            Button btn = makeButton(
                    rec.installed ? t("Cài lại / Cập nhật", "Reinstall / Update") : t("Tải & Cài đặt", "Download & Install"),
                    rec.installed ? "#30363D" : "#1F6FEB");
            btn.setOnClickListener(v -> downloadFromRepo(rec));
            row.addView(btn);

            card.addView(row);
            contentBox.addView(card);
        }

        // 4. Detected Bloatware with 1-click App Info
        LinearLayout bloatCard = makeCard("#161B22");
        if (res.detectedBloat.isEmpty()) {
            addLine(bloatCard,
                    t("GÓI RÁC / QUẢNG CÁO PHÁT HIỆN: Không có (Box đã rất sạch!)",
                      "DETECTED BLOATWARE / ADS: None (Your box is clean!)"),
                    "#7EE787", 14, true);
        } else {
            addLine(bloatCard,
                    t("GÓI RÁC / QUẢNG CÁO ĐANG BẬT (", "ENABLED BLOATWARE / ADS (")
                    + res.detectedBloat.size() + t(" gói) — Bấm để Tắt/Gỡ:", " packages) — Click to Disable:"),
                    "#FFA657", 14, true);
            for (String pkg : res.detectedBloat) {
                LinearLayout bRow = new LinearLayout(this);
                bRow.setOrientation(LinearLayout.HORIZONTAL);
                bRow.setGravity(Gravity.CENTER_VERTICAL);
                bRow.setPadding(0, dp(4), 0, dp(4));

                TextView pkgTv = new TextView(this);
                pkgTv.setText("• " + pkg);
                pkgTv.setTextColor(Color.parseColor("#C9D1D9"));
                pkgTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
                pkgTv.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
                bRow.addView(pkgTv);

                Button infoBtn = makeButton(t("Tắt / Gỡ", "Disable"), "#9E6A03");
                infoBtn.setOnClickListener(v -> openAppDetails(pkg));
                bRow.addView(infoBtn);
                bloatCard.addView(bRow);
            }
        }
        contentBox.addView(bloatCard);
    }

    private void addShortcutButton(LinearLayout row, String label, String action) {
        Button b = makeButton(label, "#21262D");
        setRightMargin(b, 8);
        b.setOnClickListener(v -> {
            try {
                Intent i = new Intent(action);
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(i);
            } catch (Exception e) {
                Toast.makeText(this, t("Thiết bị này ẩn mục cài đặt đó.", "Settings screen unavailable on this ROM."), Toast.LENGTH_SHORT).show();
            }
        });
        row.addView(b);
    }

    private void openAppDetails(String pkg) {
        try {
            Intent i = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
            i.setData(Uri.parse("package:" + pkg));
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
        } catch (Exception e) {
            Toast.makeText(this, e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private JSONObject fetchLatestRelease(String repo) throws Exception {
        URL apiUrl = new URL("https://api.github.com/repos/" + repo + "/releases/latest");
        HttpURLConnection conn = (HttpURLConnection) apiUrl.openConnection();
        conn.setRequestProperty("User-Agent", "CleanBox/" + CURRENT_VERSION);
        conn.setConnectTimeout(15000);
        conn.setReadTimeout(15000);
        BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream()));
        StringBuilder jsonSb = new StringBuilder();
        String line;
        while ((line = br.readLine()) != null) {
            jsonSb.append(line);
        }
        br.close();
        return new JSONObject(jsonSb.toString());
    }

    private void downloadFromRepo(BoxScanner.Recommendation rec) {
        progressBar.setVisibility(View.VISIBLE);
        progressBar.setProgress(0);
        statusText.setText(t("Đang tìm bản mới nhất của ", "Checking latest release for ") + rec.title + "...");

        new Thread(() -> {
            try {
                JSONObject release = fetchLatestRelease(rec.repo);
                JSONArray assets = release.getJSONArray("assets");
                String dlUrl = null;
                String fileName = null;
                for (int i = 0; i < assets.length(); i++) {
                    JSONObject a = assets.getJSONObject(i);
                    String name = a.getString("name");
                    if (name.endsWith(".apk") && name.contains(rec.assetHint)) {
                        dlUrl = a.getString("browser_download_url");
                        fileName = name;
                        break;
                    }
                }
                if (dlUrl == null) {
                    for (int i = 0; i < assets.length(); i++) {
                        JSONObject a = assets.getJSONObject(i);
                        String name = a.getString("name");
                        if (name.endsWith(".apk")) {
                            dlUrl = a.getString("browser_download_url");
                            fileName = name;
                            break;
                        }
                    }
                }
                if (dlUrl == null) {
                    throw new RuntimeException(t("Không tìm thấy file .apk trong release.", "No .apk asset found."));
                }
                downloadAndInstallInternal(dlUrl, fileName);
            } catch (Exception e) {
                mainHandler.post(() -> {
                    progressBar.setVisibility(View.GONE);
                    statusText.setText(t("Lỗi: ", "Error: ") + e.getMessage());
                    Toast.makeText(this, t("Lỗi tải: ", "Download error: ") + e.getMessage(), Toast.LENGTH_LONG).show();
                });
            }
        }).start();
    }

    private void downloadDirectApk(String dlUrl, String fileName) {
        progressBar.setVisibility(View.VISIBLE);
        progressBar.setProgress(0);
        new Thread(() -> {
            try {
                downloadAndInstallInternal(dlUrl, fileName);
            } catch (Exception e) {
                mainHandler.post(() -> {
                    progressBar.setVisibility(View.GONE);
                    statusText.setText(t("Lỗi: ", "Error: ") + e.getMessage());
                });
            }
        }).start();
    }

    private void downloadAndInstallInternal(String dlUrl, String fileName) throws Exception {
        mainHandler.post(() -> statusText.setText(t("Đang tải ", "Downloading ") + fileName + "..."));
        File apksDir = new File(getCacheDir(), "apks");
        apksDir.mkdirs();
        File outFile = new File(apksDir, fileName);

        HttpURLConnection dlConn = (HttpURLConnection) new URL(dlUrl).openConnection();
        dlConn.setRequestProperty("User-Agent", "CleanBox/" + CURRENT_VERSION);
        dlConn.setInstanceFollowRedirects(true);
        int total = dlConn.getContentLength();

        InputStream in = dlConn.getInputStream();
        FileOutputStream fos = new FileOutputStream(outFile);
        byte[] buf = new byte[16384];
        int read;
        long downloaded = 0;
        while ((read = in.read(buf)) != -1) {
            fos.write(buf, 0, read);
            downloaded += read;
            if (total > 0) {
                int pct = (int) (downloaded * 100 / total);
                mainHandler.post(() -> progressBar.setProgress(pct));
            }
        }
        fos.close();
        in.close();

        mainHandler.post(() -> {
            progressBar.setVisibility(View.GONE);
            statusText.setText(t("Đã tải xong ", "Downloaded ") + fileName + t(". Đang mở trình cài đặt...", ". Launching installer..."));
            Uri uri = ApkFileProvider.uriForFile(outFile);
            Intent intent = new Intent(Intent.ACTION_VIEW);
            intent.setDataAndType(uri, "application/vnd.android.package-archive");
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
        });
    }

    private LinearLayout makeCard(String bgHex) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable gd = new GradientDrawable();
        gd.setColor(Color.parseColor(bgHex));
        gd.setCornerRadius(dp(10));
        gd.setStroke(dp(1), Color.parseColor("#30363D"));
        card.setBackground(gd);
        card.setPadding(dp(16), dp(12), dp(16), dp(12));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(10);
        card.setLayoutParams(lp);
        return card;
    }

    private Button makeButton(String text, String colorHex) {
        Button b = new Button(this);
        b.setText(text);
        b.setTextColor(Color.WHITE);
        b.setAllCaps(false);
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        b.setFocusable(true);
        b.setFocusableInTouchMode(false);
        b.setPadding(dp(14), dp(8), dp(14), dp(8));

        GradientDrawable normal = new GradientDrawable();
        normal.setColor(Color.parseColor(colorHex));
        normal.setCornerRadius(dp(8));

        GradientDrawable focused = new GradientDrawable();
        focused.setColor(Color.parseColor(colorHex));
        focused.setCornerRadius(dp(8));
        focused.setStroke(dp(3), Color.parseColor("#F0F6FC"));

        StateListDrawable sld = new StateListDrawable();
        sld.addState(new int[]{android.R.attr.state_focused}, focused);
        sld.addState(new int[]{}, normal);
        b.setBackground(sld);
        return b;
    }

    private void addLine(LinearLayout parent, String text, String colorHex, int sp, boolean bold) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextColor(Color.parseColor(colorHex));
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        if (bold) {
            tv.setTypeface(null, android.graphics.Typeface.BOLD);
        }
        tv.setPadding(0, dp(2), 0, dp(2));
        parent.addView(tv);
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}

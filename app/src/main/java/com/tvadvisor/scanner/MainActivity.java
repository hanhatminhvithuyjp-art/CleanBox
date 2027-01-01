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
import java.net.URL;
import java.util.Locale;

/** Bilingual (VI / EN) TV scanner & installer integrating CleanYourTV / VGS / Tellyscope / TidyTV. */
public class MainActivity extends Activity {

    private LinearLayout contentBox;
    private TextView titleView;
    private TextView statusText;
    private Button langBtn;
    private Button rescanBtn;
    private ProgressBar progressBar;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private boolean isVi = true;
    private BoxScanner.ScanResult lastResult;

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
        root.setPadding(dp(28), dp(20), dp(28), dp(20));

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);

        titleView = new TextView(this);
        titleView.setTextColor(Color.WHITE);
        titleView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 22);
        titleView.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        header.addView(titleView);

        langBtn = makeButton("", "#30363D");
        LinearLayout.LayoutParams lpLang = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lpLang.rightMargin = dp(10);
        langBtn.setLayoutParams(lpLang);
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
    }

    private void updateStaticLabels() {
        titleView.setText(t("CleanBox — Quét & Đề Xuất Cho Box", "CleanBox — TV Box Scanner & Setup"));
        langBtn.setText(isVi ? "EN / Tiếng Việt" : "English / VI");
        rescanBtn.setText(t("Quét lại", "Rescan"));
    }

    private void runScan() {
        contentBox.removeAllViews();
        statusText.setText(t(
                "Đang quét cấu hình phần cứng và danh sách ứng dụng trên Box...",
                "Scanning device hardware and installed packages..."));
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
        statusText.setText(t("Hoàn tất quét • Hồ sơ: ", "Scan complete • Profile: ") + res.boxProfile);

        LinearLayout infoCard = makeCard("#161B22");
        addLine(infoCard, t("THÔNG TIN THIẾT BỊ", "DEVICE HARDWARE"), "#58A6FF", 14, true);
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
        addLine(infoCard,
                t("Launcher mặc định: ", "Default Home Launcher: ") + res.currentHome,
                "#7EE787", 13, false);
        contentBox.addView(infoCard);

        TextView secTitle = new TextView(this);
        secTitle.setText(t(
                "ĐỀ XUẤT PHÙ HỢP CHO BOX (Tích hợp 4 nguồn)",
                "RECOMMENDED FOR YOUR BOX (4 Integrated Sources)"));
        secTitle.setTextColor(Color.parseColor("#F0F6FC"));
        secTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        secTitle.setPadding(0, dp(14), 0, dp(8));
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
            btn.setOnClickListener(v -> downloadAndInstall(rec));
            row.addView(btn);

            card.addView(row);
            contentBox.addView(card);
        }

        LinearLayout bloatCard = makeCard("#161B22");
        if (res.detectedBloat.isEmpty()) {
            addLine(bloatCard,
                    t("GÓI RÁC / QUẢNG CÁO PHÁT HIỆN: Không có (Box đã rất sạch!)",
                      "DETECTED BLOATWARE / ADS: None (Your box is clean!)"),
                    "#7EE787", 14, true);
        } else {
            addLine(bloatCard,
                    t("GÓI RÁC / QUẢNG CÁO ĐANG BẬT (", "ENABLED BLOATWARE / ADS (")
                    + res.detectedBloat.size() + t(" gói)", " packages)"),
                    "#FFA657", 14, true);
            StringBuilder sb = new StringBuilder();
            for (String b : res.detectedBloat) {
                sb.append("• ").append(b).append("\n");
            }
            sb.append(t(
                    "→ Dùng CleanTV by VGS / Tellyscope / TidyTV ở trên hoặc tool PC để tắt an toàn.",
                    "→ Use CleanTV by VGS / Tellyscope / TidyTV above or the PC tool to disable safely."));
            addLine(bloatCard, sb.toString(), "#C9D1D9", 12, false);
        }
        contentBox.addView(bloatCard);
    }

    private void downloadAndInstall(BoxScanner.Recommendation rec) {
        progressBar.setVisibility(View.VISIBLE);
        progressBar.setProgress(0);
        statusText.setText(t("Đang tìm bản mới nhất của ", "Checking latest release for ") + rec.title + "...");

        new Thread(() -> {
            try {
                URL apiUrl = new URL("https://api.github.com/repos/" + rec.repo + "/releases/latest");
                HttpURLConnection conn = (HttpURLConnection) apiUrl.openConnection();
                conn.setRequestProperty("User-Agent", "CleanBox/1.0");
                conn.setConnectTimeout(15000);
                conn.setReadTimeout(15000);

                BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                StringBuilder jsonSb = new StringBuilder();
                String line;
                while ((line = br.readLine()) != null) {
                    jsonSb.append(line);
                }
                br.close();

                JSONObject release = new JSONObject(jsonSb.toString());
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

                final String fn = fileName;
                mainHandler.post(() -> statusText.setText(t("Đang tải ", "Downloading ") + fn + "..."));

                File apksDir = new File(getCacheDir(), "apks");
                apksDir.mkdirs();
                File outFile = new File(apksDir, fn);

                HttpURLConnection dlConn = (HttpURLConnection) new URL(dlUrl).openConnection();
                dlConn.setRequestProperty("User-Agent", "CleanBox/1.0");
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
                    statusText.setText(t("Đã tải xong ", "Downloaded ") + fn + t(". Đang mở trình cài đặt...", ". Launching installer..."));
                    launchInstaller(outFile);
                });
            } catch (Exception e) {
                mainHandler.post(() -> {
                    progressBar.setVisibility(View.GONE);
                    statusText.setText(t("Lỗi: ", "Error: ") + e.getMessage());
                    Toast.makeText(this, t("Lỗi tải: ", "Download error: ") + e.getMessage(), Toast.LENGTH_LONG).show();
                });
            }
        }).start();
    }

    private void launchInstaller(File apkFile) {
        Uri uri = ApkFileProvider.uriForFile(apkFile);
        Intent intent = new Intent(Intent.ACTION_VIEW);
        intent.setDataAndType(uri, "application/vnd.android.package-archive");
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(intent);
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
        b.setPadding(dp(16), dp(8), dp(16), dp(8));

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

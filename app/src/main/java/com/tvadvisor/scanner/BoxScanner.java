package com.tvadvisor.scanner;

import android.app.ActivityManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.os.Build;
import android.os.Environment;
import android.os.StatFs;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Scans the Android TV / Box hardware and installed packages to recommend matching tools. */
public class BoxScanner {

    public static class Recommendation {
        public final String title;
        public final String badgeVi;
        public final String badgeEn;
        public final String reasonVi;
        public final String reasonEn;
        public final String repo;
        public final String assetHint;
        public final boolean installed;

        public Recommendation(String title, String badgeVi, String badgeEn,
                              String reasonVi, String reasonEn,
                              String repo, String assetHint, boolean installed) {
            this.title = title;
            this.badgeVi = badgeVi;
            this.badgeEn = badgeEn;
            this.reasonVi = reasonVi;
            this.reasonEn = reasonEn;
            this.repo = repo;
            this.assetHint = assetHint;
            this.installed = installed;
        }
    }

    public static class ScanResult {
        public String manufacturer;
        public String model;
        public String androidVersion;
        public int sdkInt;
        public String abi;
        public long totalRamMb;
        public long availRamMb;
        public long totalStorageMb;
        public long availStorageMb;
        public String currentHome;
        public int tvAppCount;
        public int nonTvAppCount;
        public String boxProfile;
        public List<String> detectedBloat = new ArrayList<>();
        public List<Recommendation> recommendations = new ArrayList<>();
    }

    private static final String[] KNOWN_BLOAT = {
        "com.google.android.tvlauncher",
        "com.google.android.tvrecommendations",
        "com.google.android.leanbacklauncher",
        "com.google.android.leanbacklauncher.partnercustomizer",
        "com.google.android.backdrop",
        "com.google.android.videos",
        "com.google.android.music",
        "com.droidlogic.otaupgrade",
        "com.mitv.tvhome",
        "com.xiaomi.mitv.shop",
        "com.xiaomi.mitv.upgrade",
        "com.tcl.tvweishi",
        "com.tcl.bi",
        "com.tcl.browser",
        "com.tcl.appmarket2",
        "com.hisense.service.ad",
        "com.jamdeo.tv.vod",
        "com.amazon.avod",
        "com.netflix.ninja",
        "com.android.printspooler",
        "com.android.camera2"
    };

    public static ScanResult scan(Context ctx) {
        ScanResult r = new ScanResult();
        r.manufacturer = Build.MANUFACTURER;
        r.model = Build.MODEL;
        r.androidVersion = Build.VERSION.RELEASE;
        r.sdkInt = Build.VERSION.SDK_INT;
        String[] abis = Build.SUPPORTED_ABIS;
        r.abi = (abis != null && abis.length > 0) ? abis[0] : "armeabi-v7a";

        ActivityManager am = (ActivityManager) ctx.getSystemService(Context.ACTIVITY_SERVICE);
        ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
        am.getMemoryInfo(mi);
        r.totalRamMb = mi.totalMem / (1024 * 1024);
        r.availRamMb = mi.availMem / (1024 * 1024);

        StatFs stat = new StatFs(Environment.getDataDirectory().getPath());
        r.totalStorageMb = (stat.getBlockCountLong() * stat.getBlockSizeLong()) / (1024 * 1024);
        r.availStorageMb = (stat.getAvailableBlocksLong() * stat.getBlockSizeLong()) / (1024 * 1024);

        PackageManager pm = ctx.getPackageManager();
        Intent homeIntent = new Intent(Intent.ACTION_MAIN);
        homeIntent.addCategory(Intent.CATEGORY_HOME);
        ResolveInfo homeInfo = pm.resolveActivity(homeIntent, PackageManager.MATCH_DEFAULT_ONLY);
        r.currentHome = (homeInfo != null && homeInfo.activityInfo != null)
                ? homeInfo.activityInfo.packageName : "Unknown";

        Intent tvIntent = new Intent(Intent.ACTION_MAIN);
        tvIntent.addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER);
        List<ResolveInfo> tvApps = pm.queryIntentActivities(tvIntent, 0);
        Set<String> tvPkgs = new HashSet<>();
        for (ResolveInfo ri : tvApps) {
            tvPkgs.add(ri.activityInfo.packageName);
        }
        r.tvAppCount = tvPkgs.size();

        Intent phoneIntent = new Intent(Intent.ACTION_MAIN);
        phoneIntent.addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> phoneApps = pm.queryIntentActivities(phoneIntent, 0);
        Set<String> nonTvPkgs = new HashSet<>();
        for (ResolveInfo ri : phoneApps) {
            String p = ri.activityInfo.packageName;
            if (!tvPkgs.contains(p)) {
                nonTvPkgs.add(p);
            }
        }
        r.nonTvAppCount = nonTvPkgs.size();

        Set<String> enabledPkgs = new HashSet<>();
        List<PackageInfo> installed = pm.getInstalledPackages(0);
        for (PackageInfo pi : installed) {
            if (pi.applicationInfo != null && pi.applicationInfo.enabled) {
                enabledPkgs.add(pi.packageName);
            }
        }

        for (String b : KNOWN_BLOAT) {
            if (enabledPkgs.contains(b)) {
                r.detectedBloat.add(b);
            }
        }

        String mfg = r.manufacturer == null ? "" : r.manufacturer.toLowerCase();
        if (mfg.contains("tcl")) {
            r.boxProfile = "TCL TV / Google TV";
        } else if (mfg.contains("xiaomi") || mfg.contains("mitv")) {
            r.boxProfile = "Xiaomi TV / Mi Box";
        } else if (mfg.contains("sony")) {
            r.boxProfile = "Sony BRAVIA";
        } else if (mfg.contains("amlogic") || mfg.contains("rockchip") || mfg.contains("allwinner")) {
            r.boxProfile = "Android TV Box (" + r.manufacturer + ")";
        } else {
            r.boxProfile = "Android TV / Box (" + r.manufacturer + ")";
        }

        String abiKey = r.abi.contains("arm64") ? "arm64-v8a"
                : (r.abi.contains("armeabi") ? "armeabi-v7a" : "universal");

        boolean hasNonTv = r.nonTvAppCount > 0;
        boolean lowRam = r.totalRamMb <= 1500;

        if (hasNonTv || !lowRam) {
            r.recommendations.add(new Recommendation(
                "LTvLauncher (FLauncher Fork)",
                "PHÙ HỢP NHẤT",
                "BEST MATCH",
                "Hiện đủ " + r.tvAppCount + " app TV + " + r.nonTvAppCount + " app cài ngoài, nhẹ (~45 MB RAM), 100% miễn phí.",
                "Shows all " + r.tvAppCount + " TV + " + r.nonTvAppCount + " sideloaded apps, lightweight (~45 MB RAM), 100% free.",
                "leanbitlab-org/LtvLauncher",
                abiKey,
                enabledPkgs.contains("com.leanbitlab.ltvL")
            ));
        }

        r.recommendations.add(new Recommendation(
            "Lite TV Launcher",
            lowRam ? "KHUYÊN DÙNG (RAM THẤP)" : "SIÊU NHẸ (44 KB)",
            lowRam ? "RECOMMENDED (LOW RAM)" : "ULTRA LIGHT (44 KB)",
            "Chỉ 44 KB, tốn ~22 MB RAM. Phù hợp Box RAM yếu (<= 1.5 GB), chỉ hiện app chuẩn TV.",
            "Only 44 KB, ~22 MB RAM. Ideal for low-RAM boxes (<= 1.5 GB), TV apps only.",
            "anujmv/lite-tv-launcher",
            ".apk",
            enabledPkgs.contains("dev.lite.launcher")
        ));

        boolean tvBroInstalled = enabledPkgs.contains("com.phlox.tvwebbrowser");
        r.recommendations.add(new Recommendation(
            "TV Bro Browser",
            tvBroInstalled ? "ĐÃ CÀI" : "CẦN THIẾT",
            tvBroInstalled ? "INSTALLED" : "ESSENTIAL",
            "Trình duyệt ~4 MB cho remote TV, giúp tải APK trực tiếp khi Morphe/ReVanced yêu cầu.",
            "~4 MB TV remote-friendly browser for downloading APKs (Morphe/ReVanced).",
            "truefedex/tv-bro",
            "geckoExcluded",
            tvBroInstalled
        ));

        r.recommendations.add(new Recommendation(
            "CleanTV by VGS",
            "NGUỒN DỌN RÁC #1",
            "DEBLOAT SOURCE #1",
            "Tích hợp danh sách tắt quảng cáo/bloatware theo model, hỗ trợ tiếng Việt & tiếng Anh.",
            "Per-model ad & bloatware disabler over Wi-Fi ADB with one-tap restore.",
            "vgscity/vgs-cleantv",
            ".apk",
            enabledPkgs.contains("com.vgs.cleantv")
        ));

        r.recommendations.add(new Recommendation(
            "Tellyscope",
            "NGUỒN DỌN RÁC #2",
            "DEBLOAT SOURCE #2",
            "Nhẹ ~4 MB, cài APK từ xa và tắt bloatware theo hồ sơ CleanYourTV.",
            "~4 MB ADB toolkit for remote APK install, file transfer, and CleanYourTV lists.",
            "man15h/tellyscope",
            ".apk",
            enabledPkgs.contains("in.tellyscope")
        ));

        r.recommendations.add(new Recommendation(
            "TidyTV",
            "NGUỒN DỌN RÁC #3",
            "DEBLOAT SOURCE #3",
            "Áp dụng profile CleanYourTV, tự sao lưu và khôi phục 1 chạm.",
            "Applies CleanYourTV per-model lists with automatic backup & one-tap restore.",
            "jolan94/tidytv",
            "TidyTV.apk",
            enabledPkgs.contains("dev.winkle.tidytv")
        ));

        return r;
    }
}

# CleanBox

> **GitHub About (mô tả ngắn):** Lightweight, bilingual (VI/EN) Android TV & TV Box scanner that detects hardware specs, finds bloatware, and recommends/installs the best ad-free launchers & debloat tools in one click.

**CleanBox** là ứng dụng siêu nhẹ (~562 KB), **song ngữ Tiếng Việt / English**, giúp quét cấu hình phần cứng và ứng dụng trên **Android TV / Android TV Box**, từ đó tự động đề xuất và cài đặt bộ giao diện (Launcher), trình duyệt và công cụ dọn rác phù hợp nhất chỉ với 1 chạm — **không cần root, không cần máy tính**.

![CleanBox Screenshot](docs/screenshot.png)

---

## Tính năng chính / Key Features

* **Quét phần cứng & ứng dụng tự động (Hardware & App Scanner):**
  * Tự nhận diện hãng sản xuất, model, phiên bản Android / SDK, kiến trúc CPU (`armeabi-v7a`, `arm64-v8a`), tổng RAM và RAM trống.
  * Phân loại chính xác số lượng **App chuẩn TV (`Leanback`)** và **App cài ngoài (`Non-TV`)**, kèm tên Launcher mặc định hiện tại.
* **Đề xuất thông minh (tích hợp 4 nguồn mã nguồn mở):**
  * **LTvLauncher** *(FLauncher Fork)* — Tự chọn đúng bản CPU của Box; hiển thị đầy đủ cả app TV lẫn app cài ngoài (~45 MB RAM, 100% miễn phí).
  * **Lite TV Launcher** — Siêu nhẹ 44 KB (~22 MB RAM), tối ưu cho Box cấu hình yếu (RAM ≤ 1.5 GB).
  * **TV Bro Browser** — Trình duyệt ~4 MB thiết kế cho remote TV, hỗ trợ tải APK trực tiếp (hữu ích khi dùng Morphe / ReVanced).
  * **CleanTV by VGS · Tellyscope · TidyTV** — Các công cụ dọn rác / tắt quảng cáo an toàn qua Wi-Fi ADB theo hồ sơ của CleanYourTV.
* **Tải & Cài đặt 1 chạm (One-Click GitHub Install):**
  * Tự động lấy bản phát hành mới nhất từ GitHub Releases khớp với CPU của thiết bị và mở trình cài đặt ngay trên TV.
* **Phát hiện gói rác (Bloatware Detector):**
  * Quét và liệt kê các gói quảng cáo/dịch vụ nền thừa đang bật trên TV hoặc Android Box.
* **Song ngữ tức thì (Bilingual VI / EN):**
  * Tự nhận diện ngôn ngữ hệ thống và có nút **`EN / Tiếng Việt`** ngay góc trên bên phải để chuyển đổi nhanh.

---

## Cài đặt nhanh / Quick Install

1. Tải file **`CleanBox-v1.0.apk`** từ mục [Releases](../../releases).
2. Chép vào USB cắm lên TV/Box (hoặc gửi qua app *Send Files to TV* / cài qua ADB: `adb install CleanBox-v1.0.apk`).
3. Mở **CleanBox** trên TV — app sẽ tự động quét và đề xuất gói phù hợp nhất cho máy của bạn.

## Thiết bị hỗ trợ / Compatibility

* **Hệ điều hành:** Android 6.0 (API 23) trở lên — hỗ trợ cả **Android TV**, **Google TV** và **Android Box AOSP** (Amlogic, Rockchip, Allwinner, Xiaomi Mi Box, TCL, Sony, Onn, FPT Play Box...).
* **Điều khiển:** Hỗ trợ cả **Remote TV (D-pad)** lẫn **Chuột / Air Mouse**.

---

## Tự biên dịch / Build from source

```bash
./gradlew assembleDebug
```

File APK đầu ra: `app/build/outputs/apk/debug/app-debug.apk`.

## Ghi công / Credits

CleanBox tổng hợp hồ sơ và liên kết cài đặt từ các dự án mã nguồn mở:
- [CleanYourTV](https://github.com/Gathin23/cleanyourtv)
- [LTvLauncher](https://github.com/leanbitlab-org/LtvLauncher)
- [Lite TV Launcher](https://github.com/anujmv/lite-tv-launcher)
- [TV Bro](https://github.com/truefedex/tv-bro)
- [CleanTV by VGS](https://github.com/vgscity/vgs-cleantv) · [Tellyscope](https://github.com/man15h/tellyscope) · [TidyTV](https://github.com/jolan94/tidytv)

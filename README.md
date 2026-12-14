# Img2Img Cam

Aplikasi kamera Android (Jetpack Compose + CameraX) yang memotret, mengirim foto ke API
`img2img`, lalu menampilkan hasilnya — bisa disimpan ke galeri atau diulang.

## APK release

Hasil build otomatis ada di **`release/Img2ImgCam-v1.0.apk`** (di-commit oleh GitHub
Actions) dan bisa diunduh juga dari tab **Actions → run terakhir → Artifacts**.

- Signing: keystore dibuat otomatis tiap build CI dengan password `android`
  (alias `camerax`) — untuk demo/evaluasi. Kalau nanti mau rilis serius, buat
  keystore sendiri dan simpan di GitHub Secrets.
- Build ulang: cukup push perubahan ke `app/**` / `*.gradle.kts`, workflow
  `build-apk.yml` jalan otomatis; atau jalankan manual dari tab Actions
  (**Run workflow**).

## Cara menjalankan (dev)

1. Buka folder ini di **Android Studio** (Giraffe/Hub atau lebih baru).
2. Tunggu Gradle sync selesai.
3. Jalankan ke device/emulator dengan kamera (API 26+).

> File `gradlew` binary wrapper tidak ikut ter-commit; kalau sync minta wrapper,
> Android Studio akan menawarkan generate ulang, atau jalankan `gradle wrapper` sekali.

## Konfigurasi API

Di `app/src/main/java/com/example/img2imgcam/api/ApiService.kt`:

```kotlin
private const val BASE_URL = "https://api.contohmu.com/" // ganti (wajib akhir "/")
const val API_TOKEN = "Bearer YOUR_TOKEN_HERE"           // ganti
```

Endpoint yang dipanggil: `POST {BASE_URL}img2img` (multipart: `image`, `prompt`,
header `Authorization`). Prompt bisa diganti di `CameraScreen.kt`.

Respons didukung dua bentuk: `imageBase64` atau `output` (base64 maupun URL gambar).

## Alur aplikasi

1. Minta izin kamera → preview live.
2. Tombol 📷 → foto diproses (`ImageProxy.toBitmap()` + rotasi otomatis).
3. Foto dikirim ke API → hasil ditampilkan penuh layar.
4. **Ulangi** = kembali ke kamera, **Simpan** = simpan JPEG ke `Pictures/Img2ImgCam`.

## Struktur

```
app/src/main/java/com/example/img2imgcam/
├── MainActivity.kt          # Activity + request izin
├── ui/CameraScreen.kt       # UI kamera, capture, proses, hasil, simpan
├── api/ApiService.kt        # Retrofit + ApiClient
└── utils/ImageUtils.kt      # base64 ↔ bitmap, request body, load URL
```

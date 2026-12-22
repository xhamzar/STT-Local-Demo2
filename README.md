# STT Lokal

Aplikasi Android (Kotlin + Jetpack Compose) untuk menguji **speech-to-text on-device (offline)** menggunakan API bawaan Android (`SpeechRecognizer.createOnDeviceSpeechRecognizer`, Android 12+/13+).

## Fitur
- Status ketersediaan engine on-device & level API Android
- Input kode bahasa BCP-47 (default `id-ID`, chip cepat `id-ID`, `en-US`, `en-GB`)
- Visualizer level suara real-time (`onRmsChanged`)
- Teks parsial langsung saat berbicara & hasil akhir yang bisa disalin
- Pengukuran latensi (ms) dari akhir bicara hingga hasil akhir
- Tombol unduh model bahasa offline & cek dukungan bahasa
- Log riwayat pengujian selama sesi berjalan
- Panduan pengujian & troubleshooting dalam aplikasi

---

## Build & Rilis Otomatis via GitHub Actions

File workflow disimpan di `ci/android-release.yml` (agar push dari AI Studio tidak terblokir izin `workflows` GitHub App). Setelah berhasil push ke GitHub, aktifkan sekali saja:
1. Di halaman repo GitHub, buka `ci/android-release.yml` lalu salin isinya (atau pindahkan file tersebut).
2. Buat file baru di **`.github/workflows/android-release.yml`** (bisa lewat menu **Add file → Create new file** atau **Actions → set up a workflow yourself**).
3. Tempel isi file tersebut lalu klik **Commit changes**.

Setelah aktif:
- **Push ke `main` / `master` atau Pull Request**: menjalankan unit test dan menghasilkan artifact `stt-lokal-debug-apk`.
- **Push tag `v*` (mis. `v1.0.0`) atau Run workflow manual**: membangun **signed release APK & AAB**, memverifikasi tanda tangan APK, mengunggah sebagai artifact, dan (untuk tag `v*`) otomatis mempublikasikan **GitHub Release**.

### 1. Buat keystore rilis (sekali saja)

Jalankan di komputer lokal (wajib memakai alias **`upload`** agar sesuai dengan konfigurasi signing di `app/build.gradle.kts`):

```bash
keytool -genkeypair -v \
  -keystore my-upload-key.jks \
  -alias upload \
  -keyalg RSA \
  -keysize 2048 \
  -validity 10000
```

Simpan file `my-upload-key.jks` dan password-nya di tempat aman (file `.jks` sudah diabaikan oleh `.gitignore`).

### 2. Encode keystore ke Base64

- **Linux**:
  ```bash
  base64 -w 0 my-upload-key.jks
  ```
- **macOS**:
  ```bash
  base64 -i my-upload-key.jks | tr -d '\n'
  ```
- **Windows (PowerShell)**:
  ```powershell
  [Convert]::ToBase64String([IO.File]::ReadAllBytes("my-upload-key.jks"))
  ```

### 3. Tambahkan GitHub Secrets

Buka repository GitHub Anda → **Settings** → **Secrets and variables** → **Actions** → **New repository secret**, lalu tambahkan 3 secret berikut:

| Nama Secret | Isi |
|---|---|
| `KEYSTORE_BASE64` | Hasil base64 dari file `my-upload-key.jks` |
| `STORE_PASSWORD` | Password keystore |
| `KEY_PASSWORD` | Password key `upload` |

### 4. Rilis APK versi baru

1. Naikkan `versionCode` dan `versionName` di `app/build.gradle.kts` bila diperlukan.
2. Commit & buat tag rilis:
   ```bash
   git tag v1.0.0
   git push origin v1.0.0
   ```
3. Tunggu workflow **Android Build & Release** selesai di tab **Actions**. File `stt-lokal-v1.0.0.apk` dan `stt-lokal-v1.0.0.aab` akan langsung tersedia di halaman **Releases**.

> **Catatan**: Anda juga bisa menjalankan rilis tanpa membuat tag lewat tab **Actions** → **Android Build & Release** → **Run workflow**.

---

## Cara Test di HP (Offline)
1. Install APK di HP Android 13+.
2. Pastikan status engine menunjukkan **available**.
3. Unduh model bahasa offline (`id-ID`) melalui tombol di aplikasi atau di pengaturan sistem Google Speech Recognition.
4. Aktifkan **mode pesawat**, ketuk **Start speaking**, ucapkan satu kalimat, lalu lihat hasil transkrip dan latensi (ms).

<div align="center">

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="./assets/framr-icon-dark.svg">
  <source media="(prefers-color-scheme: light)" srcset="./assets/framr-icon-light.svg">
  <img src="./assets/framr-icon-dark.svg" width="112" height="112" alt="Framr Logo" />
</picture>

# Framr

**Galeri foto & video Android modern dengan estetika iOS 26 Liquid Glass.**

Ringan, cepat 60 FPS, bebas iklan, dan dilengkapi Brankas Privat serta Trash otomatis 15 hari.

<p>
  <a href="https://github.com/krm-sudo/Framr/actions/workflows/build-apk.yml">
    <img src="https://github.com/krm-sudo/Framr/actions/workflows/build-apk.yml/badge.svg" alt="Build Status" />
  </a>
  <img src="https://img.shields.io/badge/version-v1.6.0-0A84FF?style=flat-square" alt="Version" />
  <img src="https://img.shields.io/badge/Android-8.0%2B-34C759?style=flat-square&logo=android&logoColor=white" alt="Android 8.0+" />
  <img src="https://img.shields.io/badge/Kotlin-2.3.10-7F52FF?style=flat-square&logo=kotlin&logoColor=white" alt="Kotlin" />
  <img src="https://img.shields.io/badge/Compose-Jetpack-4285F4?style=flat-square&logo=jetpackcompose&logoColor=white" alt="Jetpack Compose" />
  <img src="https://img.shields.io/badge/Glass-Backdrop-1C1C1E?style=flat-square" alt="Kyant0 Backdrop" />
</p>

<p>
  <a href="#-fitur-utama">Fitur</a> •
  <a href="#-ikon-aplikasi">Ikon</a> •
  <a href="#-teknologi">Teknologi</a> •
  <a href="#-build-apk-dari-termux">Build APK</a>
</p>

</div>

---

## ✨ Fitur Utama

- **iOS 26 Liquid Glass Dock** — Kapsul mengambang dengan pembiasan GPU real-time (*vibrancy*, *blur*, *lens*, dan *chromatic aberration*) via `io.github.kyant0:backdrop`. Lensa tetesan air mengikuti geseran jari secara mulus 60 FPS dan halaman baru berpindah saat jari dilepas.
- **Smart Sortir (Kategori Pintar)** — Otomatis mengelompokkan media ke **Favorit**, **Screenshots**, **Video**, **Movies**, **Selfie**, **Kamera**, dan **Unduhan** tepat di halaman utama.
- **Brankas Privat (Pull-Down Unlock)** — Tarik layar utama Galeri ke bawah hingga ikon gembok terbuka, lalu verifikasi sidik jari / kunci layar HP untuk membuka koleksi tersembunyi.
- **Trash 15 Hari** — File yang dihapus dipindahkan ke folder aman `framr_trash` (dengan `.nomedia`) dan otomatis dibersihkan setelah 15 hari lewat WorkManager. Dilengkapi **Pilih Semua**, **Pulihkan**, dan **Hapus Permanen**.
- **Multi-Select & Pindah Folder** — Tekan tahan foto/video untuk memilih banyak item sekaligus, lalu **Bagikan**, **Pindah ke Folder** (termasuk buat folder baru), **Sembunyikan**, atau **Hapus ke Trash**.
- **Viewer & Video Player Nyaman** — Swipe kiri/kanan antar media, zoom cubit/ketuk ganda, menu titik tiga `...` bergaya Liquid Glass, kontrol Play/Pause satu tangan, **double-tap ±10 detik**, kecepatan putar `0.5×–2×`, serta *preview* waktu saat menggeser *scrubber*.
- **Kustomisasi Tampilan** — Tema `Sistem | Terang | Gelap`, kepadatan grid `3 / 4 Kolom`, font **Inter** bawaan aplikasi, tombol kembali melayang di setiap halaman, dan 3 pilihan ikon aplikasi.

---

## 🎨 Ikon Aplikasi

Framr hadir dengan monogram geometris **Fluid F** minimalis tanpa efek kaca di home screen, tersedia dalam 3 varian yang bisa diganti langsung dari menu **Setelan → Tampilan**:

<div align="center">

| Light (Default) | Dark | Stone |
| :---: | :---: | :---: |
| <img src="./assets/framr-icon-light.svg" width="84" alt="Framr Light Icon" /> | <img src="./assets/framr-icon-dark.svg" width="84" alt="Framr Dark Icon" /> | <img src="./assets/framr-icon-stone.svg" width="84" alt="Framr Stone Icon" /> |

</div>

---

## 🛠 Teknologi

| Komponen | Library / Engine |
| :--- | :--- |
| Bahasa & UI | **Kotlin 2.3.10** + **Jetpack Compose** (BOM `2026.02.00`) |
| Liquid Glass | [`io.github.kyant0:backdrop`](https://github.com/Kyant0/AndroidLiquidGlass) `1.0.6` & [`Haze`](https://github.com/chrisbanes/haze) `1.7.2` |
| Thumbnail & Media | **Coil** `2.7.0` (`RGB_565` caching) & **Media3 ExoPlayer** `1.5.0` |
| Keamanan & Jadwal | **AndroidX Biometric** `1.1.0` & **WorkManager** `2.10.0` |
| Pengaturan & Font | **DataStore Preferences** `1.1.1` & **Inter** static TTF |
| Splash Screen | **AndroidX Core SplashScreen** `1.0.1` |

---

## 🚀 Build APK dari Termux

1. Ekstrak source code di Termux lalu masuk ke folder project:
   ```bash
   cd ~/Framr
   unzip -o /sdcard/Download/Framr-v1.6.zip
   ```
2. Push perubahan ke branch `main`:
   ```bash
   git add .
   git commit -m "Update Framr"
   git push
   ```
3. Buka tab **Actions** di repositori GitHub → pilih run terbaru **Build Framr APK** → tunggu centang hijau → unduh **`Framr-apk`** di bagian **Artifacts** (build rilis teroptimasi 60 FPS).

---

<div align="center">

Dibuat oleh **Fathan**

Terinspirasi dari estetika Liquid Glass pada **iOS 26** & **[BitChord](https://github.com/kushagrasinghx/BitChord)**

</div>

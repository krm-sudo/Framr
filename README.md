# Framr

Aplikasi galeri Android modern (Kotlin + Jetpack Compose + Haze) dengan UI **Liquid Glass** selektif, ikon **Fluid F** (3 varian bisa diganti: Light / Dark / Stone), deteksi folder otomatis, **`framr_trash` (15 hari)**, dan **Brankas Privat** dengan kunci layar HP / biometrik.

Dibuat oleh **Fathan**.

## Cara Build APK dari Termux (via GitHub Actions)

1. Ekstrak file `Framr-starter.zip` di Termux:
   ```bash
   pkg update && pkg install -y git unzip
   unzip Framr-starter.zip -d ~/Framr
   cd ~/Framr
   ```
2. Buat repository kosong baru di GitHub bernama `Framr` (jangan centang README).
3. Inisialisasi git dan push:
   ```bash
   git init -b main
   git add .
   git commit -m "Initial Framr starter"
   git remote add origin https://github.com/<USERNAME_KAMU>/Framr.git
   git push -u origin main
   ```
4. Buka halaman repo GitHub kamu → tab **Actions** → tunggu workflow **Build Framr APK** selesai (ikon centang hijau).
5. Klik run tersebut → scroll ke bagian **Artifacts** → download **`Framr-debug-apk`** → ekstrak & install APK di HP!

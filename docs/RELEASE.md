# Rilis APK Personal Life

## Prasyarat pemilik

- Pastikan perubahan versi sudah merged ke `main` dan verifikasi CI lulus.
- Keystore rilis harus tetap sama untuk seluruh pembaruan. Simpan salinan aman di luar repository; jangan commit atau mengunggahnya sebagai artifact.
- Tambahkan GitHub Actions repository secrets berikut sebelum membuat tag:
  - `KEYSTORE_BASE64`: isi keystore dalam Base64 satu baris.
  - `STORE_PASSWORD`: kata sandi keystore.
  - `KEY_ALIAS`: alias key rilis.
  - `KEY_PASSWORD`: kata sandi key.

Encode keystore secara lokal tanpa menampilkan hasilnya ke terminal atau menyimpannya di repository. Contoh PowerShell untuk menyalin nilai ke clipboard:

```powershell
[Convert]::ToBase64String([IO.File]::ReadAllBytes('D:\secure\personal-life-release.jks')) | Set-Clipboard
```

Tempel hasilnya langsung ke secret `KEYSTORE_BASE64`. Jangan menaruh nilai secret atau path keystore di issue, log, atau file proyek.

## Membuat rilis

1. Pemilik memilih versi dan commit `main` yang sudah disetujui, misalnya `v1.0.0`.
2. Buat dan push tag pada commit tersebut:

   ```powershell
   git tag -a v1.0.0 -m "Personal Life v1.0.0"
   git push origin v1.0.0
   ```

3. Workflow `Android` menjalankan build debug dan unit test, lalu membangun `assembleRelease` dengan secret signing. `apksigner` memverifikasi APK sebelum workflow membuat GitHub Release.
4. Periksa tab Actions dan Release. APK terbit sebagai `app-release.apk`; `versionName` mengikuti nama tag dan `versionCode` memakai nomor run workflow.

Workflow memakai tag `v*`; push branch biasa hanya menjalankan build debug dan unit test. T-049 tetap memerlukan uji pengingat oleh pemilik di HP Xiaomi.

## Pemulihan kegagalan

- Jika secret belum lengkap, build signed berhenti sebelum proses signing.
- Jika workflow gagal, baca log Actions tanpa menyalin nilai secret. Perbaiki konfigurasi atau kode, lalu gunakan tag versi baru setelah perubahan merged.
- Jangan mengganti keystore untuk memperbaiki kegagalan. Pembaruan APK dengan sertifikat berbeda tidak dapat memasang di atas aplikasi yang sudah terpasang.

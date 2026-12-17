# Panduan Executor

Tahap 1 sudah diterima di main. Mulai Tahap 2, semua perubahan masuk lewat branch dan PR. Hanya pemilik yang meninjau dan melakukan merge.

## Mulai satu tugas

1. Baca [AGENTS](../AGENTS.md), [indeks tugas](tasks/INDEX.md) dan kontraknya. Aktifkan penjaga lokal sekali per clone dengan `git config core.hooksPath .githooks`. Jangan melewati hook. Dilarang commit atau push langsung ke main, merge PR sendiri, force-push, menulis ulang history, atau menghapus branch orang lain.
2. Pilih satu tugas yang ditunjuk berstatus `todo`. Periksa dependensi lintas fitur dengan `gh pr view <no> --json state`. Hanya `MERGED` membuktikan `done`. Jika belum, laporkan **menunggu merge** dan berhenti. PR tertutup tanpa merge belum selesai. Dalam satu branch, lanjutkan tugas berikutnya setelah commit sebelumnya lulus.
3. Untuk fitur baru jalankan `git checkout main`, `git pull --ff-only`, lalu `git checkout -b feat/<fitur>`. Gunakan `fix/<topik>` atau `chore/<topik>` bila tercantum di indeks. Untuk tugas lanjutan checkout branch fitur yang sama. Pastikan branch dan diff benar sebelum bekerja.

## Gerbang independen

T-001 hanya menahan langkah Fase 5. T-002 hanya menahan rute Fase 6. T-005 menilai launcher secara terpisah. Untuk Fase 2, 3, 4 dan 7, gunakan emulator tanpa menunggu pemeriksaan pemilik. Persetujuan PR dan REVIEW GATE produk tetap berlaku. Hasil T-001 dan T-002 dicatat mengikuti [panduan Xiaomi](PROBE.md).

## Implementasi dan verifikasi

- Tandai `in-progress`. Batasi perubahan sesuai daftar tugas dan gunakan komponen yang ada. Jangan refactor, mengubah versi, menambah library, menebak desain atau melemahkan test. Semua kontrol interaktif memakai ID stabil dari `TestTags.kt`.
- **Executor hanya boleh menyentuh emulator-5554.** Dilarang memakai HP, perangkat lain, `-AllowPhysical`, `install-phone.ps1`, atau perintah yang memilih semua perangkat. Seluruh pemeriksaan [DEVICE-ONLY] dilakukan manual oleh pemilik. Jangan menandai lulus dari hasil emulator.
- Jalankan `.\scripts\verify.ps1 -Flow <nama>` lalu `.\scripts\verify.ps1 -Flow 00_smoke`. Maestro langsung hanya untuk `maestro --device emulator-5554 hierarchy`. Periksa laporan dan screenshot di `build/maestro/`. Jangan mengedit flow kecuali ditugaskan, menambahkan `optional` untuk meloloskan test atau memasang jeda buatan.
- Skrip membangun APK, menjalankan unit test, memasang kedua APK debug pada emulator terpilih, memeriksa migrasi dan transaksi Room, lalu memvalidasi sintaks YAML dan menjalankan Maestro. T-003 dan T-004 sudah digabung ke pemeriksaan tersebut dan 00_smoke. Untuk flow yang masih di `.maestro/flows/planned/`, gunakan nama dasarnya lewat `-Flow`. Setelah lulus, pindahkan ke direktori induk dan ubah hanya jalur `../_common/` menjadi `_common/`. Jalankan ulang dari lokasi aktif. Cakupan tiap tugas mengizinkan kedua jalur tersebut.
- Gboard dapat menampilkan tutorial stylus di atas aplikasi dan menerima teks Maestro. Sesudah verifikasi target virtual, skrip menyimpan nilai `stylus_handwriting_enabled`, menonaktifkannya selama flow, lalu mengembalikannya di blok `finally`. Jika proses dimatikan paksa, periksa pengaturan emulator sebelum pengujian berikutnya. Periksa screenshot untuk membedakan teks di kolom aplikasi dan di keyboard.
- Jika emulator mati, flow keliru, desain kurang, atau kesalahan yang sama gagal diperbaiki tiga kali, berhenti dan catat di [BLOCKERS](BLOCKERS.md).

## Serah terima

1. Periksa `git diff --cached --name-only`. Satu commit per tugas, subjek `T-0XX: <judul>`, nama flow di badan commit. Status satu fitur tetap `in-progress` sampai PR terbuka. Laporkan hasil dan tunggu penugasan berikutnya untuk tugas nonfinal.
2. Pada tugas terakhir (maksimal lima per fitur), periksa `git diff --name-only main...HEAD` terhadap gabungan daftar izin. Jika ada file lain, berhenti. Jalankan `git push -u origin <branch>` lalu `gh pr create --base main --head <branch>`. Gunakan [template PR](../.github/pull_request_template.md) untuk daftar tugas, flow, pemeriksaan pemilik, daftar file di luar lingkup yang harus kosong, serta kendala.
3. Status `in-review` di indeks commit terakhir fitur berlaku ketika `gh pr view <branch> --json number,state` membuktikan PR terbuka. Jika publikasi gagal, status efektif masih `in-progress`. Laporkan nomor PR dan tautannya. Jangan mulai fitur yang bergantung padanya. Setelah pemilik merge, verifikasi `gh pr view <no> --json state`, sinkronkan main, buat branch berikutnya dan bawa pembaruan `done` pada commit tugas berikutnya. Hormati setiap REVIEW GATE.

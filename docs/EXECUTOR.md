# Panduan Builder

Builder menggabungkan peran Architect dan Worker. Baca AGENTS.md, UI_V3_DELTA.md, prototipe V3 (Catatan Desain, Design Tokens dan state), papan tugas dan BLOCKERS.md. Kontrak V3 ada di INDEX.md. Kontrak lama merupakan riwayat.

## Git dan PR

- Aktifkan `git config core.hooksPath .githooks`. Sinkronkan main lewat checkout dan pull --ff-only. Buat branch per fitur, gunakan branch dependensi yang telah lulus untuk pekerjaan bertingkat. Satu PR per fitur ke main. Cantumkan "merge PR #N lebih dulu" pada PR bertingkat.
- Satu commit per tugas dengan subjek `T-0XX: <judul>`. Periksa diff sebelum commit. Dilarang commit/push main, merge sendiri, force-push, menulis ulang history, atau menghapus branch. Hanya pemilik meninjau dan merge.
- Maksimal tiga PR terbuka. Setelah mencapai batas tersebut, laporkan dan berhenti. Jika PR telah merge, tandai tugas done berdasarkan hasil `gh pr view <no> --json state` pada commit berikutnya. Status PR terbuka in-review.
- Deskripsi PR mencantumkan ringkasan, daftar tugas, hasil verifikasi, perubahan flow/test dan alasannya, dependensi baru, keputusan Builder, area rawan bug, item [DEVICE-ONLY] serta PR prasyarat.

## Implementasi dan verifikasi

- Tandai in-progress. Kerjakan berantai sesuai dependensi dan batas rilis. Gunakan pola Task, repository interface, Hilt, StateFlow, desain final dan TestTags dari data-testid. Layar memakai token dan komponen design system.
- Setelah tiap tugas jalankan `./gradlew assembleDebug testDebugUnitTest`. Setelah fitur selesai jalankan `.\scripts\verify.ps1 -Flow <nama>` kemudian `.\scripts\verify.ps1 -Flow 00_smoke`. Skrip menguji build, unit test, Room (instrumen), sintaks YAML dan flow pada emulator. Periksa screenshot dan laporan.
- Flow kritis 3–6 langkah (setup terpisah). Flow lama boleh berubah ketika desain berubah sengaja, melalui commit terpisah berawalan test:. Penghapusan fitur Mood mencakup test dan flow khususnya. Jangan melemahkan test, menambah @Ignore atau jeda buatan. Gunakan extendedWaitUntil/idling jika perlu.
- Simpan skema historis dan uji setiap migrasi. Tidak ada destructive migration. Prioritaskan Compose/Android bawaan, patok versi dependensi baru bila diperlukan.
- T-001 hanya mengesahkan sumber langkah HP. T-002 dan T-005 tetap menahan rute/launcher di HP. Tugas perangkat manual tidak menahan fitur emulator independen.

## Keamanan dan kendala

- Hanya `emulator-5554`. Jangan menyentuh HP fisik, perangkat lain, -AllowPhysical, install-phone.ps1 atau perintah adb yang memilih semua perangkat. Pemilik memakai install-phone.ps1 untuk HP. Tugas [DEVICE-ONLY] diberi status needs-device-check.
- Skrip verify.ps1 mengembalikan setting stylus Gboard usai flow di blok finally. Jika proses dihentikan paksa, periksa setting emulator sebelum pengujian berikutnya.
- Simpan kredensial dan keystore di luar Git. Jangan menyimpan data pribadi atau data contoh produksi.
- Jika keputusan produk/desain belum tersedia atau error yang sama gagal tiga kali, catat reproduksi, hasil harapan/aktual dan upaya di BLOCKERS.md. Lanjutkan pekerjaan independen. Berhenti apabila tiga PR terbuka atau semua tugas tersisa terblokir.

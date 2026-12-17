# Papan tugas Executor

Tahap 1 Architect menyiapkan fondasi dan pemeriksaan awal. Fase produk mengikuti [AGENTS.md](../../AGENTS.md). Persiapan teknis tidak menutup gerbang perangkat. Tugas pemeriksaan fisik menunggu build uji integrasi tahap 5 Architect.

| ID | Judul | Fase | Dependensi | Status |
| --- | --- | --- | --- | --- |
| [T-001](T-001.md) | [DEVICE-ONLY] Uji sumber langkah Mi Fitness | 0 | none | blocked |
| [T-002](T-002.md) | [DEVICE-ONLY] Uji lokasi latar belakang Xiaomi | 0 | none | blocked |
| **REVIEW GATE** | Bukti perangkat disetujui pemilik | 0 | T-001, T-002 | pending |
| [T-003](T-003.md) | Periksa navigasi lima tab | 1 | T-001, T-002 | todo |
| [T-004](T-004.md) | Periksa migrasi database awal | 1 | T-003 | todo |
| **REVIEW GATE** | Tinjau APK, tampilan dua tema dan skema | 1 | T-004 | pending |

## Gerbang berikutnya

Tugas implementasi fase berikutnya akan dirinci setelah komponen dan kontrak Architect tersedia. Jangan memulai dari tabel ini.

| Fase | REVIEW GATE |
| --- | --- |
| 2 | Task dari Home tersimpan, CRUD dan reminder berfungsi. |
| 3 | Jurnal dapat dicari dan autosave bertahan setelah aplikasi ditutup. |
| 4 | Nutrisi dan sesi workout tersimpan, kalori Home cocok. |
| 5 | [DEVICE-ONLY] Sumber Mi Fitness, grafik dan akurasi sensor Xiaomi diverifikasi. |
| 6 | [DEVICE-ONLY] Lokasi bertahan di HyperOS, rute tujuh hari tersedia. |
| 7 | [DEVICE-ONLY] Pintasan membuka aplikasi terpasang dan jalur cadangan diuji. |
| 8 | Pemulihan JSON, tema dan rilis bertanda tangan diverifikasi. |

Di setiap gerbang, reviewer memeriksa diff, build, test, hasil perangkat dan kesesuaian desain. Tunggu persetujuan sebelum memulai fase berikutnya.

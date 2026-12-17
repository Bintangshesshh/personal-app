# T-0XX: <judul>

Fitur: <fitur> | Branch: `feat/<fitur>` | Fase: <n> | Dependensi: <ID atau none>

Tujuan: <satu layar atau satu use case>

File yang BOLEH diubah/dibuat:
- `docs/tasks/INDEX.md` (status saja)
- `<path implementasi>`
- `<path pengujian>`

File yang DILARANG disentuh: semua selain di atas

Referensi: <kontrak, token, komponen, desain>
Flow Maestro: `.maestro/flows/<nama>.yaml`

Langkah:
1. Periksa status PR dependensi. Jika belum MERGED, laporkan “menunggu merge” dan berhenti. Checkout branch fitur yang sudah ada, atau buat dari main terbaru sesuai [panduan](../EXECUTOR.md).
2. Tandai `in-progress`. <Tulis perubahan kecil, signature dan test yang diperlukan.>
3. Verifikasi hanya di emulator-5554. Untuk [DEVICE-ONLY], tulis instruksi manual bagi pemilik dan tunggu hasilnya.
4. Commit satu kali dengan subjek `T-0XX: <judul>` dan nama flow di badan commit. Bila ini tugas terakhir, push branch, buka PR ke main lewat gh CLI lalu catat `in-review`. Hanya tetapkan `done` setelah `gh pr view <no> --json state` membuktikan MERGED.

Kriteria selesai (bisa dicek):
- [ ] `assembleDebug` dan `testDebugUnitTest` lulus melalui skrip, termasuk `<nama test>`.
- [ ] `.\scripts\verify.ps1 -Flow <nama>` dan `.\scripts\verify.ps1 -Flow 00_smoke` LULUS.
- [ ] <Perilaku terukur, termasuk keadaan kosong dan ID yang diuji.>
- [ ] <Jika [DEVICE-ONLY], bukti manual dari pemilik tanpa data pribadi.>

Jika buntu, berhenti dan catat kendala di docs/BLOCKERS.md. Jangan menebak.

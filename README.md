# Sistem Informasi Akademik SMP Dharma Pertiwi

Aplikasi desktop Java Swing (NetBeans) dengan database SQLite, jadi tidak perlu XAMPP atau MySQL.
Untuk memahami isi program, baca [PANDUAN.md](PANDUAN.md).

## Cara menjalankan

1. Buka proyek di NetBeans (**File > Open Project**).
2. Klik kanan proyek > **Clean and Build**.
3. Tekan **F6 (Run Project)**. Jangan memakai Shift+F6 pada file selain `Main.java`.

## Akun login

| Aktor | Username | Password |
|---|---|---|
| Admin | `admin` | `admin123` |
| Kepala Sekolah (pilih aktor Guru) | `kepsek` | `guru123` |
| Wakil Kepala Sekolah (pilih aktor Guru) | `wakasek` | `guru123` |
| Guru & staf | `G003` s/d `G042` | `guru123` |
| Siswa | NIS, contoh `2026001` | `siswa123` |

## Pemenuhan ketentuan

| Ketentuan | Implementasi |
|---|---|
| Aktor admin, guru, siswa | Pilihan "Masuk sebagai" di login |
| Login dan dashboard | `FormLogin`, `PanelDashboard` |
| Absensi guru dan siswa | `FormAbsensiGuru`, `FormAbsensiSiswa` |
| Minimal 7 form | 20 form |
| 1 transaksi | Pembayaran SPP |
| 4 report | Data Siswa, Absensi Siswa, Absensi Guru, Pembayaran SPP |
| SPP belum lunas | Kartu ujian tidak bisa dicetak dan nilai ujian dikunci |
| Akses siswa | Bayar SPP, Absensi, Nilai Ujian, Raport, Jadwal & Kartu Ujian (ditambah Ganti Password akun sendiri) |

## Catatan data

- 603 siswa berasal dari file Excel sekolah. NIS dibuat sementara karena tidak ada di Excel.
- 42 guru dan staf: 33 dari file `STRUKTURAL 2627` dan 9 guru tambahan dari PDF jadwal. ID login (`G001` dst.) dibuat sementara.
  NIP, jenis kelamin, dan wali kelas belum ada datanya; isi lewat menu **Data Guru & Staf** dan **Data Kelas**.
- Jadwal KBM berasal dari PDF `Jadwal KBM Guru DP_Semua Tingkat_2627` (tabel `pengajar`, `jadwal_kbm`, `kegiatan_sekolah`).
- Nilai, absensi siswa, jadwal ujian, dan pembayaran SPP adalah data contoh.
- Alamat dan rekening sekolah adalah data contoh. Ubah lewat menu **Pengaturan Sekolah**.
- Database berisi data pribadi siswa, jadi jangan unggah ke repository **Public**.
- Script `database/db_akademik_smp.sql` bisa dipakai untuk membuat ulang file database lewat DB Browser for SQLite.

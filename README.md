# Sistem Informasi Akademik Berbasis Desktop — SMP Dharma Pertiwi

Aplikasi desktop Java Swing (NetBeans) dengan database **SQLite**.
Tidak perlu XAMPP atau MySQL, karena seluruh database tersimpan di satu file: `database/db_akademik_smp.db`.

## 1. Cara menjalankan

1. Buka NetBeans, pilih **File > Open Project**, lalu pilih folder proyek ini.
   File `nbproject/build-impl.xml` dibuat otomatis oleh NetBeans saat proyek dibuka.
2. Pastikan driver SQLite terpasang: di **Projects > Libraries** harus ada `sqlite-jdbc-3.40.0.0.jar`
   (sudah ada di folder `lib`). Jika belum muncul, klik kanan **Libraries > Add JAR/Folder**, lalu pilih file
   jar tersebut dari folder `lib`.
3. Tekan **F6 (Run Project)**. Kelas utamanya adalah `akademik.Main`.

File database **sudah siap pakai** di `database/db_akademik_smp.db`, jadi tidak perlu import apa pun.
Lokasi file database diatur di `db.properties` (`db.file=database/db_akademik_smp.db`).

## 2. Cara memasukkan / membuat ulang database SQLite

Gunakan cara ini bila file `.db` hilang, rusak, atau ingin dikembalikan ke data awal.

**Cara A — DB Browser for SQLite (disarankan)**
1. Buka **DB Browser for SQLite**.
2. Pilih menu **File > Import > Database from SQL file...**, lalu pilih `database/db_akademik_smp.sql`.
3. Saat diminta membuat database baru, simpan dengan nama `db_akademik_smp.db` di folder `database` proyek
   (timpa file lama bila ada).
4. Tunggu hingga selesai, lalu klik **Write Changes** (Ctrl+S) dan **tutup DB Browser** sebelum menjalankan aplikasi.

**Cara B — file .db yang sudah ada**
Buka `database/db_akademik_smp.db` di DB Browser (**File > Open Database**) untuk melihat atau mengedit isi tabel
lewat tab **Browse Data**. Setelah mengedit, klik **Write Changes**.

**Cara C — command line** (bila `sqlite3.exe` terpasang)
```
sqlite3 database/db_akademik_smp.db < database/db_akademik_smp.sql
```

> Jangan biarkan DB Browser terbuka dengan perubahan yang belum disimpan saat aplikasi berjalan,
> karena database akan terkunci ("database is locked").

## 3. Isi database

- **603 siswa asli** dari file `DATA SISWA KELAS 7/8/9 UKS 2627.xlsx`, terbagi dalam 18 kelas:
  7A–7F, 8A–8G, dan 9A–9E.
- **NIS dibuat sementara** karena tidak ada di file Excel. Formatnya angkatan + nomor urut:
  kelas 7 = `2026001…`, kelas 8 = `2025001…`, kelas 9 = `2024001…`.
  NIS asli bisa diganti lewat DB Browser.
- Tempat lahir terisi bila ditulis di kolom tanggal lahir (contoh "Depok, 13 April 2013").
- 28 siswa tanggal lahirnya kosong karena di Excel kosong atau tidak lengkap (tanpa tahun).
  Lengkapi lewat menu **Data Siswa**.
- Data BB/TB (UKS) **tidak dimasukkan** karena tidak dipakai sistem akademik.
- Guru, nilai, absensi, jadwal ujian, dan pembayaran SPP adalah **data contoh (dummy)** untuk demonstrasi.

## 4. Akun login

| Aktor | Username | Password |
|---|---|---|
| Admin | `admin` | `admin123` |
| Guru | `G001` s/d `G008` | `guru123` (G001 = Matematika, wali kelas VII A) |
| Siswa | NIS, misalnya `2026001` | `siswa123` |

Contoh siswa untuk demo aturan SPP:
`2026001` lunas Juli–Desember (boleh UTS & UAS), `2026010` lunas Juli–September (UAS diblokir),
dan `2026007` belum bayar (UTS & UAS diblokir).

## 5. Pemenuhan ketentuan proyek

| Ketentuan | Implementasi |
|---|---|
| Aktor admin, guru, siswa | Pilihan "Masuk sebagai" di login; menu berbeda per aktor (`MenuUtama.buildMenu`) |
| Login | `FormLogin` (password di-hash SHA-256) |
| Dashboard | `PanelDashboard` — isi berbeda untuk admin, guru, dan siswa |
| Absensi guru & siswa | `FormAbsensiGuru` dan `FormAbsensiSiswa` |
| Minimal 7 form | 18 form |
| 1 transaksi | **Pembayaran SPP** (master–detail, commit/rollback) |
| 4 report | 8 laporan + raport, kartu ujian, jadwal ujian, kwitansi |
| SPP belum lunas → tidak bisa cetak kartu & ikut ujian | `SppService.bolehUjian()`: tombol kartu ujian nonaktif, nilai UTS/UAS dikunci, ditandai "TIDAK BOLEH IKUT UJIAN" |
| Hak akses siswa | Pembayaran SPP, Absensi, Nilai Ujian, Raport, Jadwal & Kartu Ujian |

### Aturan lunas SPP
- **UTS**: 3 bulan pertama semester harus lunas (Ganjil: Juli–September).
- **UAS**: seluruh 6 bulan semester harus lunas (Ganjil: Juli–Desember).
- Pembayaran transfer dari siswa berstatus **Menunggu Verifikasi** sampai diverifikasi admin.

## 6. Struktur proyek

```
├── database/
│   ├── db_akademik_smp.db     database SQLite siap pakai
│   └── db_akademik_smp.sql    script SQL (untuk import / membuat ulang)
├── lib/sqlite-jdbc-3.40.0.0.jar
├── db.properties              lokasi file database
└── src/akademik/
    ├── config/   Koneksi (SQLite), SqliteFunctions, DB, Session, DBException
    ├── util/     UI, Report, ReportPanel, SppService
    └── view/     login, menu utama, dashboard, master, akademik, keuangan, siswa, laporan
```

`SqliteFunctions` menambahkan fungsi DATE_FORMAT, TIME_FORMAT, CONCAT, IF, CURDATE, YEAR, dan MONTH ke SQLite,
lengkap dengan nama hari dan bulan berbahasa Indonesia.

## 7. Catatan

- Data sekolah (alamat, kepala sekolah, rekening) adalah data dummy. Ubah lewat menu **Pengaturan Sekolah**.
- Nilai Akhir = 30% Tugas + 30% UTS + 40% UAS. Predikat: A ≥ 90, B ≥ 80, C ≥ 70, D < 70.
- **Privasi:** database berisi data pribadi siswa (nama & tanggal lahir). Jangan unggah ke repository GitHub yang
  bersifat **Public**.

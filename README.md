# Sistem Informasi Akademik Berbasis Desktop — SMP Dharma Pertiwi

Aplikasi desktop Java Swing (NetBeans). Database bisa memakai **MySQL (XAMPP)**, yaitu pengaturan default,
atau **SQLite**. Nama database MySQL adalah **`db_akademik_smp`** dan ditulis langsung di `src/akademik/Main.java` (`DB_NAME`).

## 1. Cara menjalankan dengan MySQL (XAMPP) — default

1. Jalankan **XAMPP Control Panel**, lalu klik **Start** pada **Apache** dan **MySQL**.
2. Buka `http://localhost/phpmyadmin`, buka tab **Import**, klik **Choose File**, pilih
   `database/db_akademik_smp.sql`, lalu klik **Import/Go** di bagian bawah halaman.
   Database `db_akademik_smp` akan otomatis dibuat (603 siswa + seluruh tabel). Tidak perlu membuat database dulu.
3. Buka NetBeans, pilih **File > Open Project**, lalu pilih folder proyek ini.
   File `nbproject/build-impl.xml` dibuat otomatis oleh NetBeans saat proyek dibuka.
4. Pastikan di **Projects > Libraries** ada `mysql-connector-java-5.1.23-bin.jar` dan `sqlite-jdbc-3.40.0.0.jar`
   (keduanya ada di folder `lib`). Jika belum muncul, klik kanan **Libraries > Add JAR/Folder**.
5. Klik kanan proyek > **Clean and Build** (sekali saja di awal), lalu tekan **F6 (Run Project)**.
   Aplikasi selalu dimulai dari **halaman Login** (kelas utama `akademik.Main`).

> **Jangan memakai Run File (Shift+F6) pada file selain `Main.java`.** Jika muncul pesan
> *"Class akademik.config.DB does not have a main method"*, berarti yang dijalankan adalah file DB.java.
> Gunakan **F6 (Run Project)**, atau klik kanan `Main.java` > **Run File**. Bila F6 masih menanyakan kelas utama,
> buka klik kanan proyek > **Properties > Run > Main Class** lalu isi `akademik.Main`.

### Desain form (GUI Builder)

Semua form dibuat dengan format GUI Builder NetBeans: setiap form punya file `.java` dan `.form`.
Buka file form (misalnya `FormLogin.java`) lalu klik tab **Design** untuk melihat dan mengubah tampilan secara
drag-and-drop. Kode di dalam `initComponents()` dibuat otomatis oleh NetBeans, sedangkan logika program ada di
method `setup()` dan method lain di bawahnya.

Komponen khusus yang dipakai di desain (ada di paket `akademik.util`): `FlatButton` (tombol berwarna, ubah warna lewat
properti **color**), `StatCard` (kartu dashboard), `GradientPanel` & `Logo` (halaman login), dan `Avatar` (menu).
Jika tab Design menampilkan pesan kelas tidak ditemukan, lakukan **Clean and Build** terlebih dahulu.

Jika user/password MySQL Anda bukan `root` dengan password kosong, ubah `DB_USER` dan `DB_PASSWORD` di `src/akademik/Main.java`.
Import ulang file yang sama kapan saja untuk mengembalikan database ke data awal
(**perhatian:** database lama `db_akademik_smp` akan dihapus dan diganti).

## 2. Alternatif: memakai SQLite (tanpa XAMPP)

Ubah `PAKAI_SQLITE = true` di `src/akademik/config/Koneksi.java`. Aplikasi akan memakai file `database/db_akademik_smp.db`
yang sudah siap pakai. Untuk membuat ulang file tersebut, gunakan salah satu cara berikut.

**Cara A — DB Browser for SQLite (disarankan)**
1. Buka **DB Browser for SQLite**.
2. Pilih menu **File > Import > Database from SQL file...**, lalu pilih `database/db_akademik_smp_sqlite.sql`.
3. Saat diminta membuat database baru, simpan dengan nama `db_akademik_smp.db` di folder `database` proyek
   (timpa file lama bila ada).
4. Tunggu hingga selesai, lalu klik **Write Changes** (Ctrl+S) dan **tutup DB Browser** sebelum menjalankan aplikasi.

**Cara B — file .db yang sudah ada**
Buka `database/db_akademik_smp.db` di DB Browser (**File > Open Database**) untuk melihat atau mengedit isi tabel
lewat tab **Browse Data**. Setelah mengedit, klik **Write Changes**.

**Cara C — command line** (bila `sqlite3.exe` terpasang)
```
sqlite3 database/db_akademik_smp.db < database/db_akademik_smp_sqlite.sql
```

> Jangan biarkan DB Browser terbuka dengan perubahan yang belum disimpan saat aplikasi berjalan,
> karena database akan terkunci ("database is locked").

## 3. Isi database

- **603 siswa asli** dari file `DATA SISWA KELAS 7/8/9 UKS 2627.xlsx`, terbagi dalam 18 kelas:
  7A–7F, 8A–8G, dan 9A–9E.
- Kolom data siswa mengikuti format file Excel sekolah:
  **Kelas, No Absen, Nama Lengkap, Tanggal Lahir, Jenis Kelamin, BB (kg), TB (cm)**, ditambah **NIS** untuk login.
- **NIS dibuat sementara** karena tidak ada di file Excel. Formatnya angkatan + nomor urut:
  kelas 7 = `2026001…`, kelas 8 = `2025001…`, kelas 9 = `2024001…`. Siswa baru yang ditambahkan lewat
  menu Data Siswa otomatis mendapat NIS berikutnya bila kolom NIS dikosongkan.
- No Absen kelas 7C, 7D, dan 7E kosong di Excel, sehingga diberi nomor sesuai urutan baris.
- Tanggal lahir yang ditulis dalam berbagai format (contoh "Depok, 13 April 2013", "25/10/2011") sudah diseragamkan.
  30 siswa tanggal lahirnya kosong karena di Excel kosong, tidak lengkap, atau salah ketik.
- BB/TB seperti "48 kg" atau "160cm" disimpan sebagai angka. BB/TB yang tertukar diperbaiki, dan nilai yang tidak wajar
  dikosongkan. Data yang belum lengkap bisa dilengkapi lewat menu **Data Siswa** (Ubah).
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
| Minimal 7 form | 21 form GUI Builder (.java + .form) |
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
│   ├── db_akademik_smp.sql        script MySQL  -> import lewat phpMyAdmin
│   ├── db_akademik_smp.db         database SQLite siap pakai
│   └── db_akademik_smp_sqlite.sql script SQLite -> import lewat DB Browser for SQLite
├── lib/                           mysql-connector-java-5.1.23-bin.jar, sqlite-jdbc-3.40.0.0.jar
├── src/akademik/Main.java        nama database & koneksi MySQL (DB_NAME, DB_USER, ...)
└── src/akademik/
    ├── config/   Koneksi (MySQL & SQLite), SqliteFunctions, DB, Session, DBException
    ├── util/     UI, Report, ReportPanel, SppService, FlatButton, StatCard, GradientPanel, Logo, Avatar
    └── view/                         (setiap form = .java + .form)
        ├── FormLogin, MenuUtama, PanelDashboard, DialogGantiPassword
        ├── master/    FormSiswa, FormGuru, FormKelas, FormMapel, FormPengaturan
        ├── akademik/  FormJadwalUjian, FormAbsensiGuru, FormMonitorAbsensiGuru,
        │              FormAbsensiSiswa, FormMonitorAbsensiSiswa, FormInputNilai
        ├── keuangan/  FormTransaksiSpp (admin), FormBayarSpp (siswa), PanelBulanSpp
        ├── siswa/     FormNilaiSiswa, FormRaport, FormJadwalSiswa
        └── laporan/   FormLaporan
```

Query aplikasi ditulis dengan gaya MySQL. Saat memakai SQLite, `SqliteFunctions` menambahkan fungsi DATE_FORMAT,
TIME_FORMAT, CONCAT, IF, CURDATE, YEAR, dan MONTH (dengan nama hari & bulan berbahasa Indonesia).
Perbedaan sintaks lainnya ditangani oleh `DB.upsert()` dan `DB.groupConcat()`.

## 7. Catatan

- Data sekolah (alamat, kepala sekolah, rekening) adalah data dummy. Ubah lewat menu **Pengaturan Sekolah**.
- Nilai Akhir = 30% Tugas + 30% UTS + 40% UAS. Predikat: A ≥ 90, B ≥ 80, C ≥ 70, D < 70.
- **Privasi:** database berisi data pribadi siswa (nama & tanggal lahir). Jangan unggah ke repository GitHub yang
  bersifat **Public**.

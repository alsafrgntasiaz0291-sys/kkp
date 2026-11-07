# Sistem Informasi Akademik Berbasis Desktop — SMP Dharma Pertiwi

Aplikasi desktop Java Swing (NetBeans) dengan database MySQL/MariaDB (XAMPP).

## 1. Cara menjalankan

1. Jalankan **XAMPP Control Panel**, lalu klik **Start** pada **MySQL** (dan Apache bila ingin memakai phpMyAdmin).
2. Buka `http://localhost/phpmyadmin`, buka tab **Import**, pilih file `database/db_akademik_smp.sql`, lalu klik **Go**.
   Database `db_akademik_smp` akan terbentuk beserta data contoh.
3. Buka NetBeans, pilih **File > Open Project**, lalu pilih folder `SistemAkademikSMP`.
   File `nbproject/build-impl.xml` dibuat otomatis oleh NetBeans saat proyek dibuka.
4. Pastikan driver MySQL terpasang: di **Projects > Libraries** harus ada
   `mysql-connector-java-5.1.23-bin.jar` (sudah ada di folder `lib`). Jika belum muncul, klik kanan
   **Libraries > Add JAR/Folder**, lalu pilih file jar di folder `lib`.
5. Tekan **F6 (Run Project)**. Kelas utamanya adalah `akademik.Main`.

Jika user/password MySQL Anda bukan `root` dengan password kosong, ubah file `db.properties`.

## 2. Akun demo

| Aktor | Username | Password | Keterangan |
|---|---|---|---|
| Admin | `admin` | `admin123` | Petugas TU |
| Guru | `G001` s/d `G008` | `guru123` | G001 = Matematika (wali kelas VII A) |
| Siswa | `2026001` | `siswa123` | SPP lunas Jul–Des → boleh UTS & UAS |
| Siswa | `2026002` | `siswa123` | lunas Jul–Sep → boleh UTS, **UAS diblokir** |
| Siswa | `2026003` | `siswa123` | belum bayar → **UTS & UAS diblokir** |
| Siswa | `2025002` | `siswa123` | Okt–Nov **menunggu verifikasi** admin |

Pada halaman login, pilih aktor (Admin/Guru/Siswa) terlebih dahulu, lalu isi username dan password.

## 3. Pemenuhan ketentuan proyek

| Ketentuan | Implementasi |
|---|---|
| Aktor admin, guru, siswa | Pilihan "Masuk sebagai" di login; menu berbeda per aktor (`MenuUtama.buildMenu`) |
| Login | `FormLogin` (password di-hash SHA-256) |
| Dashboard | `PanelDashboard` — isi berbeda untuk admin, guru, dan siswa |
| Absensi guru & siswa | `FormAbsensiGuru` (absen masuk/pulang; admin memantau) dan `FormAbsensiSiswa` (siswa absen mandiri; guru/admin memantau & koreksi) |
| Minimal 7 form | 18 form: Login, Dashboard, Siswa, Guru, Kelas, Mapel, Pengaturan, Jadwal Ujian, Absensi Guru, Absensi Siswa, Input Nilai, Transaksi SPP, Bayar SPP, Nilai Ujian, Raport, Jadwal & Kartu Ujian, Laporan, Ganti Password |
| 1 transaksi | **Pembayaran SPP** (master–detail `pembayaran_spp` + `detail_pembayaran_spp`, disimpan dalam 1 transaksi database commit/rollback) |
| 4 report | 8 laporan di menu Laporan (lihat poin 4), ditambah Raport, Kartu Ujian, Jadwal Ujian, dan Kwitansi |
| SPP belum lunas → tidak bisa cetak kartu & ikut ujian | `SppService.bolehUjian()`: tombol Cetak Kartu Ujian nonaktif, kolom nilai UTS/UAS dikunci di Input Nilai, dan siswa ditandai "TIDAK BOLEH IKUT UJIAN" di Laporan Kelayakan Ujian |
| Hak akses siswa | Siswa hanya punya menu: Pembayaran SPP, Absensi, Nilai Ujian, Raport (lihat/cetak), dan Jadwal & Kartu Ujian (unduh jadwal) |

### Aturan lunas SPP
- **UTS**: 3 bulan pertama semester harus lunas (Ganjil: Juli–September, Genap: Januari–Maret).
- **UAS**: seluruh 6 bulan semester harus lunas (Ganjil: Juli–Desember, Genap: Januari–Juni).
- Pembayaran transfer dari siswa berstatus **Menunggu Verifikasi** dan belum dihitung lunas
  sampai admin memverifikasinya di menu **Transaksi SPP**.

## 4. Daftar laporan

1. Laporan Data Siswa (per kelas)
2. Laporan Data Guru
3. Rekap Absensi Siswa (per kelas & periode)
4. Rekap Absensi Guru (per periode)
5. Laporan Pembayaran SPP (per periode & status, beserta total pemasukan)
6. Laporan Tunggakan SPP & Kelayakan Ujian (daftar peserta ujian)
7. Laporan Nilai Siswa (per kelas & mapel)
8. Raport Siswa

Semua laporan tampil di jendela preview dengan dua tombol:
- **Cetak / Simpan PDF**: pilih printer *Microsoft Print to PDF* untuk menyimpan sebagai PDF.
- **Unduh (HTML)**: menyimpan laporan sebagai file.

Laporan dibuat tanpa library tambahan, jadi tidak perlu JasperReports/iReport.

## 5. Struktur proyek

```
SistemAkademikSMP/
├── database/db_akademik_smp.sql   script database + data contoh
├── lib/                           driver MySQL (JDBC)
├── db.properties                  konfigurasi koneksi
└── src/akademik/
    ├── Main.java
    ├── config/   Koneksi, DB (helper query + transaksi), Session, DBException
    ├── util/     UI (komponen tampilan), Report & ReportPanel (laporan), SppService (aturan SPP)
    └── view/
        ├── FormLogin, MenuUtama, PanelDashboard, DialogGantiPassword, BasePanel
        ├── master/    FormSiswa, FormGuru, FormKelas, FormMapel, FormPengaturan
        ├── akademik/  FormJadwalUjian, FormAbsensiGuru, FormAbsensiSiswa, FormInputNilai
        ├── keuangan/  FormTransaksiSpp (admin), FormBayarSpp (siswa), PanelBulanSpp
        ├── siswa/     FormNilaiSiswa, FormRaport, FormJadwalSiswa
        └── laporan/   FormLaporan
```

## 6. Tabel database

`pengaturan`, `users`, `siswa`, `guru`, `kelas`, `mapel`, `jadwal_ujian`, `nilai`,
`absensi_siswa`, `absensi_guru`, `pembayaran_spp`, `detail_pembayaran_spp`.

## 7. Catatan

- Data sekolah (alamat, kota, kepala sekolah, rekening) di data contoh adalah **data dummy**.
  Ubah melalui menu **Pengaturan Sekolah** saat login sebagai admin.
- Nilai Akhir = 30% Tugas + 30% UTS + 40% UAS. Predikat: A ≥ 90, B ≥ 80, C ≥ 70, D < 70.
- Logo: letakkan `logo.png` di `src/akademik/img/` untuk mengganti logo bawaan pada halaman login.
- Form dibuat dengan kode Swing (bukan drag-and-drop GUI Builder), sehingga tetap bisa dibuka dan dijalankan
  di NetBeans 8.2 maupun Apache NetBeans dengan JDK 8 atau versi yang lebih baru.

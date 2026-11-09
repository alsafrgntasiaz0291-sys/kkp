# Panduan Memahami Program

Baca berurutan dari atas. Kamu cukup memahami 5 alur di bawah ini.

## Gambaran singkat

- `Main.java` membuka `FormLogin`.
- Setelah login, `MenuUtama` menampilkan menu sesuai aktor (admin, guru, atau siswa).
- Setiap menu membuka satu form. Form mengambil dan menyimpan data lewat kelas `DB`.
- Seluruh data ada di satu file SQLite: `database/db_akademik_smp.db`.

## Cara membaca sebuah form

| Bagian | Isi | Perlu dipelajari? |
|---|---|---|
| `setup()` | Mengisi data awal dan memasang aksi tombol | Ya |
| Method lain (`tambah`, `simpan`, ...) | Logika tiap tombol | Ya |
| `initComponents()` | Kode tampilan, dibuat otomatis oleh NetBeans | Tidak |

## Tiga perintah database

Semua form hanya memakai ini (file `config/DB.java`):

```java
DB.rows("SELECT ...", nilai);   // ambil banyak baris
DB.row("SELECT ...", nilai);    // ambil satu baris
DB.exec("INSERT/UPDATE/DELETE ...", nilai);  // ubah data
```

Tanda `?` di dalam SQL diisi berurutan oleh `nilai`.

## 5 alur utama

**1. Login** — `view/FormLogin.java`, method `login()`
Program mencari baris di tabel `users` yang cocok dengan username, peran, dan password. Kalau ketemu, data pengguna disimpan di `Session` lalu `MenuUtama` dibuka.

**2. Hak akses** — `view/MenuUtama.java`, method `buildMenu()`
Tiga cabang `if` menentukan menu untuk admin, guru, dan siswa. Siswa hanya punya menu Pembayaran SPP, Absensi, Nilai Ujian, Raport, serta Jadwal & Kartu Ujian.

**3. Absensi** — `FormAbsensiSiswa.absen()` dan `FormAbsensiGuru.absenMasuk()`
Mengecek apakah hari ini sudah absen. Kalau belum, satu baris disimpan ke tabel absensi.

**4. Transaksi SPP** — `SppService.simpan()`
Satu transaksi disimpan ke dua tabel: `pembayaran_spp` (kepala) dan `detail_pembayaran_spp` (per bulan). `DB.tx` memastikan keduanya tersimpan bersama atau batal bersama.
Siswa membayar lewat `FormBayarSpp.bayar()` dengan status *Menunggu Verifikasi*. Admin mengubahnya menjadi *Lunas* lewat `FormTransaksiSpp.verifikasi()`.

**5. Aturan SPP dan ujian** — `SppService.tunggakan()`
Menghasilkan daftar bulan yang belum lunas: UTS wajib 3 bulan pertama semester, UAS wajib 6 bulan.
- Daftar tidak kosong: tombol kartu ujian mati (`FormJadwalSiswa.load()`).
- Kolom nilai ujian terkunci (`FormInputNilai`).

## Nilai

`FormInputNilai.hitungAkhir()`: Nilai Akhir = 30% Tugas + 30% UTS + 40% UAS.

## Yang tidak perlu dipelajari

File berikut hanya pendukung tampilan dan teknis:
`util/UI.java`, `FlatButton`, `StatCard`, `GradientPanel`, `RoundPanel`, `Logo`, `Avatar`, `Report`, `ReportPanel`, `config/SqliteFunctions.java`.

## Tabel database

`users` (akun), `siswa`, `guru`, `kelas`, `mapel`, `jadwal_ujian`, `nilai`, `absensi_siswa`, `absensi_guru`, `pembayaran_spp`, `detail_pembayaran_spp`, `pengaturan`, `pengajar` (kode guru dan mapel di jadwal), `jadwal_kbm`, `kegiatan_sekolah` (upacara, istirahat, dan sejenisnya).

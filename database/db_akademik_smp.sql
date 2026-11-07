-- =====================================================================
--  DATABASE  : db_akademik_smp
--  APLIKASI  : Sistem Informasi Akademik Berbasis Desktop
--              SMP Dharma Pertiwi (Java NetBeans + MySQL/MariaDB)
--  CARA PAKAI: buka phpMyAdmin (XAMPP) > tab Import > pilih file ini > Go
-- =====================================================================

DROP DATABASE IF EXISTS db_akademik_smp;
CREATE DATABASE db_akademik_smp CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
USE db_akademik_smp;

-- ---------------------------------------------------------------------
-- 1. PENGATURAN SEKOLAH (tahun ajaran & semester aktif, nominal SPP)
-- ---------------------------------------------------------------------
CREATE TABLE pengaturan (
  id               INT PRIMARY KEY,
  nama_sekolah     VARCHAR(100) NOT NULL,
  alamat_sekolah   VARCHAR(200),
  kota             VARCHAR(50),
  kepala_sekolah   VARCHAR(100),
  nip_kepsek       VARCHAR(30),
  tahun_ajaran     VARCHAR(9)  NOT NULL,
  semester         ENUM('Ganjil','Genap') NOT NULL,
  nominal_spp      INT NOT NULL,
  rekening_sekolah VARCHAR(150)
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- 2. MASTER DATA
-- ---------------------------------------------------------------------
CREATE TABLE mapel (
  kode_mapel  VARCHAR(10) PRIMARY KEY,
  nama_mapel  VARCHAR(60) NOT NULL,
  kkm         INT NOT NULL DEFAULT 75,
  no_urut     INT NOT NULL DEFAULT 1
) ENGINE=InnoDB;

CREATE TABLE guru (
  nip            VARCHAR(20) PRIMARY KEY,
  nama           VARCHAR(100) NOT NULL,
  jenis_kelamin  ENUM('L','P') NOT NULL,
  kode_mapel     VARCHAR(10) NULL,
  no_hp          VARCHAR(20),
  alamat         VARCHAR(200),
  CONSTRAINT fk_guru_mapel FOREIGN KEY (kode_mapel) REFERENCES mapel(kode_mapel)
    ON UPDATE CASCADE ON DELETE SET NULL
) ENGINE=InnoDB;

CREATE TABLE kelas (
  id_kelas    VARCHAR(10) PRIMARY KEY,
  nama_kelas  VARCHAR(20) NOT NULL,
  tingkat     ENUM('7','8','9') NOT NULL,
  nip_wali    VARCHAR(20) NULL,
  CONSTRAINT fk_kelas_wali FOREIGN KEY (nip_wali) REFERENCES guru(nip)
    ON UPDATE CASCADE ON DELETE SET NULL
) ENGINE=InnoDB;

CREATE TABLE siswa (
  nis            VARCHAR(20) PRIMARY KEY,
  nama           VARCHAR(100) NOT NULL,
  jenis_kelamin  ENUM('L','P') NOT NULL,
  tempat_lahir   VARCHAR(50),
  tanggal_lahir  DATE,
  id_kelas       VARCHAR(10) NOT NULL,
  nama_ortu      VARCHAR(100),
  no_hp          VARCHAR(20),
  alamat         VARCHAR(200),
  CONSTRAINT fk_siswa_kelas FOREIGN KEY (id_kelas) REFERENCES kelas(id_kelas)
    ON UPDATE CASCADE
) ENGINE=InnoDB;

-- Akun login untuk 3 aktor: admin, guru, siswa
-- password disimpan dalam bentuk hash SHA-256
CREATE TABLE users (
  id_user   INT AUTO_INCREMENT PRIMARY KEY,
  username  VARCHAR(30) NOT NULL UNIQUE,
  password  VARCHAR(64) NOT NULL,
  nama      VARCHAR(100) NOT NULL,
  role      ENUM('admin','guru','siswa') NOT NULL,
  ref_id    VARCHAR(20) NULL COMMENT 'NIP untuk guru, NIS untuk siswa'
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- 3. AKADEMIK
-- ---------------------------------------------------------------------
CREATE TABLE jadwal_ujian (
  id_jadwal     INT AUTO_INCREMENT PRIMARY KEY,
  tahun_ajaran  VARCHAR(9) NOT NULL,
  semester      ENUM('Ganjil','Genap') NOT NULL,
  jenis_ujian   ENUM('UTS','UAS') NOT NULL,
  id_kelas      VARCHAR(10) NOT NULL,
  kode_mapel    VARCHAR(10) NOT NULL,
  tanggal       DATE NOT NULL,
  jam_mulai     TIME NOT NULL,
  jam_selesai   TIME NOT NULL,
  ruang         VARCHAR(20),
  CONSTRAINT fk_jadwal_kelas FOREIGN KEY (id_kelas) REFERENCES kelas(id_kelas)
    ON UPDATE CASCADE ON DELETE CASCADE,
  CONSTRAINT fk_jadwal_mapel FOREIGN KEY (kode_mapel) REFERENCES mapel(kode_mapel)
    ON UPDATE CASCADE ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE nilai (
  id_nilai      INT AUTO_INCREMENT PRIMARY KEY,
  nis           VARCHAR(20) NOT NULL,
  kode_mapel    VARCHAR(10) NOT NULL,
  tahun_ajaran  VARCHAR(9) NOT NULL,
  semester      ENUM('Ganjil','Genap') NOT NULL,
  nilai_tugas   DECIMAL(5,2) NULL,
  nilai_uts     DECIMAL(5,2) NULL,
  nilai_uas     DECIMAL(5,2) NULL,
  nilai_akhir   DECIMAL(5,2) NULL,
  predikat      CHAR(1) NULL,
  nip_guru      VARCHAR(20) NULL,
  UNIQUE KEY uk_nilai (nis, kode_mapel, tahun_ajaran, semester),
  CONSTRAINT fk_nilai_siswa FOREIGN KEY (nis) REFERENCES siswa(nis)
    ON UPDATE CASCADE ON DELETE CASCADE,
  CONSTRAINT fk_nilai_mapel FOREIGN KEY (kode_mapel) REFERENCES mapel(kode_mapel)
    ON UPDATE CASCADE,
  CONSTRAINT fk_nilai_guru FOREIGN KEY (nip_guru) REFERENCES guru(nip)
    ON UPDATE CASCADE ON DELETE SET NULL
) ENGINE=InnoDB;

CREATE TABLE absensi_siswa (
  id_absensi  INT AUTO_INCREMENT PRIMARY KEY,
  nis         VARCHAR(20) NOT NULL,
  tanggal     DATE NOT NULL,
  jam         TIME NULL,
  status      ENUM('Hadir','Izin','Sakit','Alpha') NOT NULL,
  keterangan  VARCHAR(200),
  UNIQUE KEY uk_absen_siswa (nis, tanggal),
  CONSTRAINT fk_absen_siswa FOREIGN KEY (nis) REFERENCES siswa(nis)
    ON UPDATE CASCADE ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE absensi_guru (
  id_absensi  INT AUTO_INCREMENT PRIMARY KEY,
  nip         VARCHAR(20) NOT NULL,
  tanggal     DATE NOT NULL,
  jam_masuk   TIME NULL,
  jam_pulang  TIME NULL,
  status      ENUM('Hadir','Izin','Sakit','Alpha') NOT NULL,
  keterangan  VARCHAR(200),
  UNIQUE KEY uk_absen_guru (nip, tanggal),
  CONSTRAINT fk_absen_guru FOREIGN KEY (nip) REFERENCES guru(nip)
    ON UPDATE CASCADE ON DELETE CASCADE
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- 4. TRANSAKSI PEMBAYARAN SPP (master - detail)
--    urutan bulan mengikuti tahun ajaran: 1=Juli ... 6=Desember (Ganjil)
--                                         7=Januari ... 12=Juni (Genap)
-- ---------------------------------------------------------------------
CREATE TABLE pembayaran_spp (
  no_transaksi  VARCHAR(20) PRIMARY KEY,
  nis           VARCHAR(20) NOT NULL,
  tanggal       DATETIME NOT NULL,
  tahun_ajaran  VARCHAR(9) NOT NULL,
  total         INT NOT NULL,
  metode        VARCHAR(30) NOT NULL,
  no_referensi  VARCHAR(50) NULL,
  status        ENUM('Menunggu Verifikasi','Lunas','Ditolak') NOT NULL,
  id_petugas    INT NULL,
  keterangan    VARCHAR(200),
  CONSTRAINT fk_bayar_siswa FOREIGN KEY (nis) REFERENCES siswa(nis)
    ON UPDATE CASCADE ON DELETE CASCADE,
  CONSTRAINT fk_bayar_petugas FOREIGN KEY (id_petugas) REFERENCES users(id_user)
    ON DELETE SET NULL
) ENGINE=InnoDB;

CREATE TABLE detail_pembayaran_spp (
  id_detail     INT AUTO_INCREMENT PRIMARY KEY,
  no_transaksi  VARCHAR(20) NOT NULL,
  urutan        TINYINT NOT NULL,
  bulan         VARCHAR(20) NOT NULL,
  nominal       INT NOT NULL,
  CONSTRAINT fk_detail_bayar FOREIGN KEY (no_transaksi) REFERENCES pembayaran_spp(no_transaksi)
    ON UPDATE CASCADE ON DELETE CASCADE
) ENGINE=InnoDB;

-- =====================================================================
--  DATA AWAL (DUMMY) - silakan ubah lewat aplikasi
-- =====================================================================
INSERT INTO pengaturan VALUES
(1, 'SMP Dharma Pertiwi', 'Jl. Pendidikan No. 1', 'Jakarta', 'Dra. Sri Wahyuni, M.Pd.',
 '196805121994032005', '2026/2027', 'Ganjil', 150000,
 'Bank BRI 0123-01-000456-50-1 a.n. SMP Dharma Pertiwi');

INSERT INTO mapel VALUES
('PAI',  'Pendidikan Agama',                 75, 1),
('PKN',  'Pendidikan Pancasila',             75, 2),
('BIN',  'Bahasa Indonesia',                 75, 3),
('MTK',  'Matematika',                       70, 4),
('IPA',  'Ilmu Pengetahuan Alam',            70, 5),
('IPS',  'Ilmu Pengetahuan Sosial',          75, 6),
('BIG',  'Bahasa Inggris',                   75, 7),
('PJOK', 'Pendidikan Jasmani & Olahraga',    75, 8);

INSERT INTO guru VALUES
('G001', 'Budi Santoso, S.Pd.',    'L', 'MTK',  '081234560001', 'Jakarta'),
('G002', 'Siti Rahmawati, S.Pd.',  'P', 'BIN',  '081234560002', 'Jakarta'),
('G003', 'Andi Wijaya, S.Pd.',     'L', 'BIG',  '081234560003', 'Jakarta'),
('G004', 'Dewi Lestari, S.Si.',    'P', 'IPA',  '081234560004', 'Jakarta'),
('G005', 'Agus Prasetyo, S.Pd.',   'L', 'IPS',  '081234560005', 'Jakarta'),
('G006', 'Rina Marlina, S.Pd.',    'P', 'PKN',  '081234560006', 'Jakarta'),
('G007', 'H. Ahmad Fauzan, S.Ag.', 'L', 'PAI',  '081234560007', 'Jakarta'),
('G008', 'Yusuf Hidayat, S.Pd.',   'L', 'PJOK', '081234560008', 'Jakarta');

INSERT INTO kelas VALUES
('7A', 'VII A',  '7', 'G001'),
('8A', 'VIII A', '8', 'G002'),
('9A', 'IX A',   '9', 'G003');

INSERT INTO siswa VALUES
('2026001', 'Ahmad Fauzi',        'L', 'Jakarta', '2013-03-14', '7A', 'Bapak Hasan',    '081300000001', 'Jakarta'),
('2026002', 'Nabila Putri',       'P', 'Bogor',   '2013-07-02', '7A', 'Ibu Sari',       '081300000002', 'Jakarta'),
('2026003', 'Rizky Ramadhan',     'L', 'Jakarta', '2013-11-21', '7A', 'Bapak Darto',    '081300000003', 'Jakarta'),
('2025001', 'Salsabila Azzahra',  'P', 'Depok',   '2012-02-10', '8A', 'Bapak Yanto',    '081300000004', 'Jakarta'),
('2025002', 'Dimas Saputra',      'L', 'Jakarta', '2012-05-30', '8A', 'Ibu Wati',       '081300000005', 'Jakarta'),
('2025003', 'Aulia Rahma',        'P', 'Bekasi',  '2012-09-17', '8A', 'Bapak Rahmat',   '081300000006', 'Jakarta'),
('2024001', 'Fajar Nugroho',      'L', 'Jakarta', '2011-01-05', '9A', 'Bapak Slamet',   '081300000007', 'Jakarta'),
('2024002', 'Putri Ayu Lestari',  'P', 'Tangerang','2011-06-12','9A', 'Ibu Ningsih',    '081300000008', 'Jakarta'),
('2024003', 'Bayu Pratama',       'L', 'Jakarta', '2011-10-28', '9A', 'Bapak Joko',     '081300000009', 'Jakarta');

-- Akun: admin/admin123, guru (NIP)/guru123, siswa (NIS)/siswa123
INSERT INTO users (username, password, nama, role, ref_id) VALUES
('admin', SHA2('admin123', 256), 'Administrator TU', 'admin', NULL);
INSERT INTO users (username, password, nama, role, ref_id)
  SELECT nip, SHA2('guru123', 256), nama, 'guru', nip FROM guru;
INSERT INTO users (username, password, nama, role, ref_id)
  SELECT nis, SHA2('siswa123', 256), nama, 'siswa', nis FROM siswa;

-- Jadwal UTS & UAS semester Ganjil 2026/2027 untuk semua kelas
INSERT INTO jadwal_ujian (tahun_ajaran, semester, jenis_ujian, id_kelas, kode_mapel, tanggal, jam_mulai, jam_selesai, ruang)
SELECT '2026/2027', 'Ganjil', j.jenis, k.id_kelas, j.kode_mapel, j.tanggal, j.mulai, j.selesai, CONCAT('Ruang ', k.id_kelas)
FROM kelas k CROSS JOIN (
  SELECT 'UTS' jenis, 'MTK' kode_mapel, '2026-10-05' tanggal, '07:30:00' mulai, '09:00:00' selesai UNION ALL
  SELECT 'UTS', 'BIN', '2026-10-05', '09:30:00', '11:00:00' UNION ALL
  SELECT 'UTS', 'IPA', '2026-10-06', '07:30:00', '09:00:00' UNION ALL
  SELECT 'UTS', 'BIG', '2026-10-06', '09:30:00', '11:00:00' UNION ALL
  SELECT 'UTS', 'IPS', '2026-10-07', '07:30:00', '09:00:00' UNION ALL
  SELECT 'UTS', 'PKN', '2026-10-07', '09:30:00', '11:00:00' UNION ALL
  SELECT 'UTS', 'PAI', '2026-10-08', '07:30:00', '09:00:00' UNION ALL
  SELECT 'UTS', 'PJOK','2026-10-08', '09:30:00', '11:00:00' UNION ALL
  SELECT 'UAS', 'MTK', '2026-12-07', '07:30:00', '09:00:00' UNION ALL
  SELECT 'UAS', 'BIN', '2026-12-07', '09:30:00', '11:00:00' UNION ALL
  SELECT 'UAS', 'IPA', '2026-12-08', '07:30:00', '09:00:00' UNION ALL
  SELECT 'UAS', 'BIG', '2026-12-08', '09:30:00', '11:00:00' UNION ALL
  SELECT 'UAS', 'IPS', '2026-12-09', '07:30:00', '09:00:00' UNION ALL
  SELECT 'UAS', 'PKN', '2026-12-09', '09:30:00', '11:00:00' UNION ALL
  SELECT 'UAS', 'PAI', '2026-12-10', '07:30:00', '09:00:00' UNION ALL
  SELECT 'UAS', 'PJOK','2026-12-10', '09:30:00', '11:00:00'
) j;

-- Transaksi SPP contoh (nominal Rp150.000/bulan)
-- 2026001, 2025001, 2024001 : lunas Juli-Des  -> boleh UTS & UAS
-- 2026002, 2025002, 2024002 : lunas Juli-Sep  -> boleh UTS, UAS diblokir
-- 2025002 juga punya pembayaran Okt-Nov yang MENUNGGU VERIFIKASI admin
-- 2025003 : lunas Juli-Agu  -> UTS & UAS diblokir
-- 2026003, 2024003 : belum bayar sama sekali -> diblokir
INSERT INTO pembayaran_spp VALUES
('SPP20260714001', '2026001', '2026-07-14 08:15:00', '2026/2027', 900000, 'Tunai',         NULL,        'Lunas', 1, NULL),
('SPP20260715001', '2026002', '2026-07-15 09:00:00', '2026/2027', 450000, 'Tunai',         NULL,        'Lunas', 1, NULL),
('SPP20260715002', '2025001', '2026-07-15 10:20:00', '2026/2027', 900000, 'Transfer Bank', 'TRF-55120', 'Lunas', 1, NULL),
('SPP20260716001', '2025002', '2026-07-16 08:40:00', '2026/2027', 450000, 'Tunai',         NULL,        'Lunas', 1, NULL),
('SPP20260716002', '2025003', '2026-07-16 11:05:00', '2026/2027', 300000, 'Tunai',         NULL,        'Lunas', 1, NULL),
('SPP20260717001', '2024001', '2026-07-17 08:30:00', '2026/2027', 900000, 'Tunai',         NULL,        'Lunas', 1, NULL),
('SPP20260717002', '2024002', '2026-07-17 09:10:00', '2026/2027', 450000, 'Transfer Bank', 'TRF-55187', 'Lunas', 1, NULL),
('SPP20261105001', '2025002', '2026-11-05 19:22:00', '2026/2027', 300000, 'Transfer Bank', 'TRF-88213', 'Menunggu Verifikasi', NULL, NULL);

INSERT INTO detail_pembayaran_spp (no_transaksi, urutan, bulan, nominal)
SELECT t.no_trx, b.urutan, b.nama, 150000 FROM (
  SELECT 'SPP20260714001' no_trx, 1 dari, 6 sampai UNION ALL
  SELECT 'SPP20260715001', 1, 3 UNION ALL
  SELECT 'SPP20260715002', 1, 6 UNION ALL
  SELECT 'SPP20260716001', 1, 3 UNION ALL
  SELECT 'SPP20260716002', 1, 2 UNION ALL
  SELECT 'SPP20260717001', 1, 6 UNION ALL
  SELECT 'SPP20260717002', 1, 3 UNION ALL
  SELECT 'SPP20261105001', 4, 5
) t JOIN (
  SELECT 1 urutan, 'Juli 2026' nama UNION ALL SELECT 2, 'Agustus 2026' UNION ALL
  SELECT 3, 'September 2026' UNION ALL SELECT 4, 'Oktober 2026' UNION ALL
  SELECT 5, 'November 2026' UNION ALL SELECT 6, 'Desember 2026'
) b ON b.urutan BETWEEN t.dari AND t.sampai;

-- Nilai semester Genap 2025/2026 (lengkap) untuk siswa kelas 8A & 9A
INSERT INTO nilai (nis, kode_mapel, tahun_ajaran, semester, nilai_tugas, nilai_uts, nilai_uas, nip_guru)
SELECT s.nis, g.kode_mapel, '2025/2026', 'Genap',
       72 + CRC32(CONCAT(s.nis, g.kode_mapel, 'T')) % 26,
       68 + CRC32(CONCAT(s.nis, g.kode_mapel, 'U')) % 30,
       66 + CRC32(CONCAT(s.nis, g.kode_mapel, 'A')) % 32,
       g.nip
FROM siswa s CROSS JOIN guru g
WHERE s.id_kelas IN ('8A', '9A') AND g.kode_mapel IS NOT NULL;

-- Nilai semester Ganjil 2026/2027 (tugas + UTS). Siswa yang SPP-nya belum lunas
-- untuk UTS tidak memiliki nilai UTS karena tidak dapat mengikuti ujian.
INSERT INTO nilai (nis, kode_mapel, tahun_ajaran, semester, nilai_tugas, nilai_uts, nip_guru)
SELECT s.nis, g.kode_mapel, '2026/2027', 'Ganjil',
       70 + CRC32(CONCAT(s.nis, g.kode_mapel, 't')) % 28,
       IF(s.nis IN ('2026003', '2025003', '2024003'), NULL, 65 + CRC32(CONCAT(s.nis, g.kode_mapel, 'u')) % 34),
       g.nip
FROM siswa s CROSS JOIN guru g
WHERE g.kode_mapel IS NOT NULL;

UPDATE nilai SET nilai_akhir = ROUND(0.3 * nilai_tugas + 0.3 * nilai_uts + 0.4 * nilai_uas, 2)
WHERE nilai_tugas IS NOT NULL AND nilai_uts IS NOT NULL AND nilai_uas IS NOT NULL;
UPDATE nilai SET predikat = CASE WHEN nilai_akhir >= 90 THEN 'A' WHEN nilai_akhir >= 80 THEN 'B'
                                 WHEN nilai_akhir >= 70 THEN 'C' ELSE 'D' END
WHERE nilai_akhir IS NOT NULL;

-- Absensi contoh 2-6 November 2026
INSERT INTO absensi_siswa (nis, tanggal, jam, status, keterangan)
SELECT s.nis, d.tgl,
       CASE CRC32(CONCAT(s.nis, d.tgl)) % 20 WHEN 0 THEN NULL WHEN 1 THEN NULL WHEN 2 THEN NULL ELSE '06:50:00' END,
       CASE CRC32(CONCAT(s.nis, d.tgl)) % 20 WHEN 0 THEN 'Sakit' WHEN 1 THEN 'Izin' WHEN 2 THEN 'Alpha' ELSE 'Hadir' END,
       CASE CRC32(CONCAT(s.nis, d.tgl)) % 20 WHEN 0 THEN 'Demam' WHEN 1 THEN 'Acara keluarga' WHEN 2 THEN 'Tidak ada keterangan' ELSE NULL END
FROM siswa s CROSS JOIN (
  SELECT '2026-11-02' tgl UNION ALL SELECT '2026-11-03' UNION ALL SELECT '2026-11-04'
  UNION ALL SELECT '2026-11-05' UNION ALL SELECT '2026-11-06'
) d;

INSERT INTO absensi_guru (nip, tanggal, jam_masuk, jam_pulang, status, keterangan)
SELECT g.nip, d.tgl,
       IF(CRC32(CONCAT(g.nip, d.tgl)) % 15 = 0, NULL, '06:45:00'),
       IF(CRC32(CONCAT(g.nip, d.tgl)) % 15 = 0, NULL, '14:30:00'),
       IF(CRC32(CONCAT(g.nip, d.tgl)) % 15 = 0, 'Izin', 'Hadir'),
       IF(CRC32(CONCAT(g.nip, d.tgl)) % 15 = 0, 'Dinas luar', NULL)
FROM guru g CROSS JOIN (
  SELECT '2026-11-02' tgl UNION ALL SELECT '2026-11-03' UNION ALL SELECT '2026-11-04'
  UNION ALL SELECT '2026-11-05' UNION ALL SELECT '2026-11-06'
) d;

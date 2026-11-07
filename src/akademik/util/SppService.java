package akademik.util;

import akademik.config.DB;
import akademik.config.Session;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Logika bisnis pembayaran SPP dan aturan kelayakan ujian.
 *
 * ATURAN: siswa hanya boleh mencetak kartu ujian & mengikuti ujian bila SPP sudah LUNAS:
 *  - UTS : 3 bulan pertama semester (Ganjil: Juli-September, Genap: Januari-Maret)
 *  - UAS : seluruh 6 bulan semester (Ganjil: Juli-Desember, Genap: Januari-Juni)
 * Pembayaran yang masih "Menunggu Verifikasi" belum dihitung lunas.
 */
public final class SppService {

    /** Urutan bulan dalam satu tahun ajaran (1 = Juli ... 12 = Juni). */
    public static final String[] BULAN = {"Juli", "Agustus", "September", "Oktober", "November", "Desember",
        "Januari", "Februari", "Maret", "April", "Mei", "Juni"};

    private SppService() {
    }

    public static String labelBulan(int urutan, String ta) {
        String[] y = ta.split("/");
        return BULAN[urutan - 1] + " " + (urutan <= 6 ? y[0] : y[1]);
    }

    public static String namaUjian(String jenis) {
        return "UTS".equals(jenis) ? "Ujian Tengah Semester (UTS)" : "Ujian Akhir Semester (UAS)";
    }

    /** Bulan yang wajib lunas untuk jenis ujian pada semester tertentu. */
    public static List<Integer> bulanWajib(String semester, String jenis) {
        int start = "Genap".equals(semester) ? 7 : 1;
        int n = "UTS".equals(jenis) ? 3 : 6;
        List<Integer> out = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            out.add(start + i);
        }
        return out;
    }

    /** Status per bulan (urutan -> "Lunas" / "Menunggu Verifikasi"). Bulan yang tidak ada = belum bayar. */
    public static Map<Integer, String> statusBulan(String nis, String ta) {
        Map<Integer, String> m = new HashMap<>();
        for (Object[] r : DB.rows("SELECT d.urutan, p.status FROM detail_pembayaran_spp d "
                + "JOIN pembayaran_spp p ON p.no_transaksi = d.no_transaksi "
                + "WHERE p.nis = ? AND p.tahun_ajaran = ? AND p.status <> 'Ditolak'", nis, ta)) {
            int u = DB.toInt(r[0]);
            if (!"Lunas".equals(m.get(u))) {
                m.put(u, DB.str(r[1]));
            }
        }
        return m;
    }

    /** Daftar bulan yang belum lunas (tunggakan) untuk ujian tertentu pada periode aktif. */
    public static List<String> tunggakan(String nis, String jenis) {
        Map<Integer, String> st = statusBulan(nis, Session.tahunAjaran);
        List<String> out = new ArrayList<>();
        for (int b : bulanWajib(Session.semester, jenis)) {
            if (!"Lunas".equals(st.get(b))) {
                out.add(labelBulan(b, Session.tahunAjaran));
            }
        }
        return out;
    }

    public static boolean bolehUjian(String nis, String jenis) {
        return tunggakan(nis, jenis).isEmpty();
    }

    /** Jumlah bulan lunas pada semester aktif. */
    public static int jumlahLunasSemester(String nis) {
        Map<Integer, String> st = statusBulan(nis, Session.tahunAjaran);
        int n = 0;
        for (int b : bulanWajib(Session.semester, "UAS")) {
            if ("Lunas".equals(st.get(b))) {
                n++;
            }
        }
        return n;
    }

    public static String noTransaksiBaru() {
        String prefix = "SPP" + LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE);
        Object last = DB.value("SELECT MAX(no_transaksi) FROM pembayaran_spp WHERE no_transaksi LIKE ?", prefix + "%");
        int seq = last == null ? 1 : Integer.parseInt(last.toString().substring(prefix.length())) + 1;
        return prefix + String.format("%03d", seq);
    }

    /**
     * Menyimpan transaksi pembayaran (header + detail) dalam satu transaksi database.
     * @return nomor transaksi
     */
    public static String simpan(String nis, List<Integer> bulan, String metode, String noRef,
            String status, Integer idPetugas, String ket) {
        if (nis == null) {
            throw new IllegalArgumentException("Pilih siswa terlebih dahulu.");
        }
        if (bulan.isEmpty()) {
            throw new IllegalArgumentException("Pilih minimal satu bulan yang akan dibayar.");
        }
        String ta = Session.tahunAjaran;
        Map<Integer, String> st = statusBulan(nis, ta);
        for (int b : bulan) {
            if (st.containsKey(b)) {
                throw new IllegalArgumentException("SPP bulan " + labelBulan(b, ta) + " sudah dibayar / sedang diverifikasi.");
            }
        }
        String no = noTransaksiBaru();
        int nominal = Session.nominalSpp;
        DB.tx(() -> {
            DB.exec("INSERT INTO pembayaran_spp (no_transaksi, nis, tanggal, tahun_ajaran, total, metode, "
                    + "no_referensi, status, id_petugas, keterangan) VALUES (?,?,?,?,?,?,?,?,?,?)",
                    no, nis, LocalDateTime.now().withNano(0), ta, nominal * bulan.size(), metode,
                    noRef, status, idPetugas, ket);
            for (int b : bulan) {
                DB.exec("INSERT INTO detail_pembayaran_spp (no_transaksi, urutan, bulan, nominal) VALUES (?,?,?,?)",
                        no, b, labelBulan(b, ta), nominal);
            }
        });
        return no;
    }

    /** Kwitansi / bukti pembayaran. */
    public static Report kwitansi(String noTransaksi) {
        Object[] h = DB.row("SELECT p.no_transaksi, p.tanggal, s.nis, s.nama, IFNULL(k.nama_kelas,'-'), p.tahun_ajaran, "
                + "p.metode, IFNULL(p.no_referensi,'-'), p.status, p.total, u.nama, p.keterangan "
                + "FROM pembayaran_spp p JOIN siswa s ON s.nis = p.nis LEFT JOIN kelas k ON k.id_kelas = s.id_kelas "
                + "LEFT JOIN users u ON u.id_user = p.id_petugas WHERE p.no_transaksi = ?", noTransaksi);
        if (h == null) {
            throw new IllegalArgumentException("Transaksi tidak ditemukan.");
        }
        List<Object[]> det = new ArrayList<>();
        for (Object[] r : DB.rows("SELECT bulan, nominal FROM detail_pembayaran_spp WHERE no_transaksi = ? ORDER BY urutan",
                noTransaksi)) {
            det.add(new Object[]{"SPP bulan " + r[0], UI.rupiah(DB.toLong(r[1]))});
        }
        long total = DB.toLong(h[9]);
        Report r = new Report("Kwitansi Pembayaran SPP");
        r.info("No. Transaksi", DB.str(h[0]), "Tanggal", UI.tgl(DB.toDate(h[1])),
                "NIS", DB.str(h[2]), "Nama Siswa", DB.str(h[3]),
                "Kelas", DB.str(h[4]), "Tahun Ajaran", DB.str(h[5]),
                "Metode Bayar", DB.str(h[6]), "No. Referensi", DB.str(h[7]),
                "Status", DB.str(h[8]).toUpperCase(), "Keterangan", h[11] == null ? "-" : DB.str(h[11]));
        r.table(new String[]{"Uraian", "Jumlah"}, det, new Object[]{"TOTAL", UI.rupiah(total)}, true);
        r.para("Terbilang: " + UI.terbilang(total));
        if (!"Lunas".equals(DB.str(h[8]))) {
            r.html("<p><font color='#B91C1C'><b>Catatan: pembayaran ini BELUM SAH sebelum diverifikasi oleh petugas TU.</b></font></p>");
        }
        r.ttd(new String[]{"Petugas / Bendahara", h[10] == null ? "(.......................)" : DB.str(h[10]), ""});
        return r;
    }
}

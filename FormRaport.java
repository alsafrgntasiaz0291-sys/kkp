package akademik.view.siswa;

import akademik.config.DB;
import akademik.config.Session;
import akademik.util.Report;
import akademik.util.ReportPanel;
import akademik.util.UI;
import akademik.util.UI.Item;
import akademik.view.BasePanel;
import java.awt.BorderLayout;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.border.LineBorder;

/**
 * FORM RAPORT (Siswa) - lihat raport, cetak raport, dan unduh raport.
 */
public class FormRaport extends BasePanel {

    private final JComboBox<Item> cbPeriode = UI.combo();
    private final ReportPanel viewer = new ReportPanel(null);

    public FormRaport() {
        super("Raport", "Laporan hasil belajar per semester - klik \"Cetak\" untuk mencetak raport");
        FormNilaiSiswa.loadPeriode(cbPeriode, Session.refId);
        cbPeriode.addActionListener(e -> run(this::tampil));
        body.add(UI.row(new JLabel("Periode raport:"), cbPeriode), BorderLayout.NORTH);
        viewer.setBorder(new LineBorder(UI.BORDER));
        body.add(viewer, BorderLayout.CENTER);
        tampil();
    }

    private void tampil() {
        String p = UI.id(cbPeriode);
        if (p != null) {
            String[] tp = p.split("\\|");
            viewer.setReport(build(Session.refId, tp[0], tp[1]));
        }
    }

    public static String deskripsi(String predikat) {
        if (predikat == null) {
            return "-";
        }
        switch (predikat) {
            case "A":
                return "Sangat baik dalam menguasai seluruh kompetensi.";
            case "B":
                return "Baik dalam menguasai sebagian besar kompetensi.";
            case "C":
                return "Cukup dalam menguasai kompetensi, perlu ditingkatkan.";
            default:
                return "Perlu bimbingan dalam menguasai kompetensi.";
        }
    }

    /** Membuat dokumen raport seorang siswa (dipakai juga oleh menu Laporan admin/guru). */
    public static Report build(String nis, String ta, String sem) {
        Object[] s = Session.infoSiswa(nis);
        if (s == null) {
            throw new IllegalArgumentException("Data siswa tidak ditemukan.");
        }
        Report r = new Report("Laporan Hasil Belajar Siswa", "Tahun Ajaran " + ta + " - Semester " + sem);
        r.info("Nama Siswa", DB.str(s[1]), "Kelas", DB.str(s[3]),
                "NIS", nis, "Semester", sem,
                "Nama Sekolah", Session.namaSekolah, "Tahun Ajaran", ta);

        List<Object[]> rows = new ArrayList<>();
        double sum = 0;
        int n = 0;
        for (Object[] x : DB.rows("SELECT m.nama_mapel, m.kkm, n.nilai_akhir, n.predikat FROM mapel m "
                + "LEFT JOIN nilai n ON n.kode_mapel = m.kode_mapel AND n.nis = ? AND n.tahun_ajaran = ? AND n.semester = ? "
                + "ORDER BY m.no_urut", nis, ta, sem)) {
            Double akhir = DB.toDouble(x[2]);
            String pred = x[3] == null ? null : x[3].toString();
            if (akhir != null) {
                sum += akhir;
                n++;
            }
            rows.add(new Object[]{x[0], x[1], UI.angka(x[2]), pred == null ? "-" : pred,
                akhir == null ? "-" : akhir >= DB.toInt(x[1]) ? "Tuntas" : "Belum Tuntas", deskripsi(pred)});
        }
        double rata = n == 0 ? 0 : sum / n;
        r.section("A. Nilai Akademik");
        r.table(new String[]{"Mata Pelajaran", "KKM", "Nilai Akhir", "Predikat", "Ketuntasan", "Deskripsi"}, rows,
                new Object[]{"Jumlah / Rata-rata", "", UI.angka(sum) + " / " + (n == 0 ? "-" : UI.angka(rata)), "", "", ""}, true);

        LocalDate[] rg = Session.rentangSemester(ta, sem);
        Object[] abs = DB.row("SELECT SUM(status='Sakit'), SUM(status='Izin'), SUM(status='Alpha') FROM absensi_siswa "
                + "WHERE nis = ? AND tanggal BETWEEN ? AND ?", nis, rg[0], rg[1]);
        List<Object[]> hadir = new ArrayList<>();
        hadir.add(new Object[]{"Sakit", DB.toInt(abs[0]) + " hari"});
        hadir.add(new Object[]{"Izin", DB.toInt(abs[1]) + " hari"});
        hadir.add(new Object[]{"Tanpa Keterangan", DB.toInt(abs[2]) + " hari"});
        r.section("B. Ketidakhadiran");
        r.table(new String[]{"Keterangan", "Jumlah"}, hadir, null, true);

        r.section("C. Catatan Wali Kelas");
        String catatan;
        if (n == 0) {
            catatan = "Nilai semester ini belum lengkap.";
        } else if (rata >= 85) {
            catatan = "Prestasi sangat baik, pertahankan dan terus tingkatkan semangat belajar.";
        } else if (rata >= 75) {
            catatan = "Prestasi baik, tingkatkan lagi ketekunan dalam belajar.";
        } else {
            catatan = "Perlu meningkatkan kedisiplinan dan kesungguhan dalam belajar.";
        }
        r.html("<table border='1' cellpadding='6' cellspacing='0' width='100%'><tr><td>" + Report.esc(catatan)
                + "</td></tr></table>");

        r.ttd(new String[]{"Orang Tua / Wali", s[5] == null ? "(.......................)" : DB.str(s[5]), ""},
                new String[]{"Wali Kelas", s[4] == null ? "(.......................)" : DB.str(s[4]),
                    s[6] == null ? "" : "NIP. " + s[6]});
        r.ttdTengah("Mengetahui, Kepala Sekolah", Session.kepalaSekolah, "NIP. " + Session.nipKepsek);
        return r;
    }
}

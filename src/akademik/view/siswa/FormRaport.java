package akademik.view.siswa;

import akademik.config.DB;
import akademik.config.Session;
import akademik.util.Report;
import akademik.util.ReportPanel;
import akademik.util.UI;
import akademik.util.UI.Item;
import java.awt.BorderLayout;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.border.LineBorder;

/**
 * FORM RAPORT (Siswa) - lihat raport, cetak raport, dan unduh raport.
 */
public class FormRaport extends javax.swing.JPanel {

    public FormRaport() {
        initComponents();
        setup();
    }

    private void setup() {
        FormNilaiSiswa.loadPeriode(cbPeriode, Session.refId);
        cbPeriode.addActionListener(e -> UI.run(this, this::tampil));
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

    /**
     * This method is called from within the constructor to initialize the form.
     * WARNING: Do NOT modify this code. The content of this method is always
     * regenerated by the Form Editor.
     */
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {
        setBackground(new java.awt.Color(243, 245, 252));
        setBorder(javax.swing.BorderFactory.createEmptyBorder(18, 22, 18, 22));
        setLayout(new java.awt.BorderLayout(0, 14));

        jPanel1 = new javax.swing.JPanel();
        jPanel1.setOpaque(false);
        jPanel1.setBorder(javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createMatteBorder(0, 5, 0, 0, new java.awt.Color(229, 38, 127)), javax.swing.BorderFactory.createEmptyBorder(0, 12, 0, 0)));
        jPanel1.setLayout(new java.awt.BorderLayout(0, 2));
        lblRaport = new javax.swing.JLabel();
        lblRaport.setText("Raport");
        lblRaport.setFont(new java.awt.Font("Segoe UI", 1, 22));
        lblRaport.setForeground(new java.awt.Color(43, 33, 131));
        jPanel1.add(lblRaport, java.awt.BorderLayout.NORTH);

        lblLaporanHasilBelajar = new javax.swing.JLabel();
        lblLaporanHasilBelajar.setText("Laporan hasil belajar per semester - klik \"Cetak\" untuk mencetak raport");
        lblLaporanHasilBelajar.setForeground(new java.awt.Color(91, 100, 128));
        jPanel1.add(lblLaporanHasilBelajar, java.awt.BorderLayout.CENTER);

        add(jPanel1, java.awt.BorderLayout.NORTH);

        jPanel2 = new javax.swing.JPanel();
        jPanel2.setOpaque(false);
        jPanel2.setLayout(new java.awt.BorderLayout(14, 14));
        jPanel3 = new javax.swing.JPanel();
        jPanel3.setOpaque(false);
        jPanel3.setLayout(new java.awt.FlowLayout(0, 8, 4));
        lblPeriodeRaport = new javax.swing.JLabel();
        lblPeriodeRaport.setText("Periode raport:");
        jPanel3.add(lblPeriodeRaport);

        cbPeriode = UI.combo();
        jPanel3.add(cbPeriode);

        jPanel2.add(jPanel3, java.awt.BorderLayout.NORTH);

        viewer = new akademik.util.ReportPanel();
        viewer.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(221, 225, 240), 1, false));
        jPanel2.add(viewer, java.awt.BorderLayout.CENTER);

        add(jPanel2, java.awt.BorderLayout.CENTER);

    }// </editor-fold>//GEN-END:initComponents

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JComboBox<akademik.util.UI.Item> cbPeriode;
    private javax.swing.JPanel jPanel1;
    private javax.swing.JPanel jPanel2;
    private javax.swing.JPanel jPanel3;
    private javax.swing.JLabel lblLaporanHasilBelajar;
    private javax.swing.JLabel lblPeriodeRaport;
    private javax.swing.JLabel lblRaport;
    private akademik.util.ReportPanel viewer;
    // End of variables declaration//GEN-END:variables
}

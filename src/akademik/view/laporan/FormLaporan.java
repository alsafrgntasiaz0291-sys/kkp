package akademik.view.laporan;

import akademik.config.DB;
import akademik.config.Session;
import akademik.util.FlatButton;
import akademik.util.Report;
import akademik.util.UI;
import akademik.util.UI.Item;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSpinner;

/**
 * FORM LAPORAN (Admin) - 4 laporan: Data Siswa, Absensi Siswa, Absensi Guru, Pembayaran SPP.
 */
public class FormLaporan extends javax.swing.JPanel {

    private static final String R_SISWA = "Laporan Data Siswa";
    private static final String R_ABS_SISWA = "Rekap Absensi Siswa";
    private static final String R_ABS_GURU = "Rekap Absensi Guru";
    private static final String R_SPP = "Laporan Pembayaran SPP";

    public FormLaporan() {
        initComponents();
        setup();
    }

    private void setup() {
        UI.loadCombo(cbKelas, "Semua Kelas", "SELECT id_kelas, nama_kelas FROM kelas ORDER BY tingkat, id_kelas");
        LocalDate[] sem = Session.rentangSemester(Session.tahunAjaran, Session.semester);
        UI.setDate(spDari, sem[0]);
        UI.setDate(spSampai, LocalDate.now().isBefore(sem[1]) ? LocalDate.now() : sem[1]);
        btnTampil.addActionListener(e -> UI.run(this, this::tampil));
    }

    private void tampil() {
        LocalDate dari = UI.getDate(spDari);
        LocalDate sampai = UI.getDate(spSampai);
        if (dari.isAfter(sampai)) {
            throw new IllegalArgumentException("Tanggal awal tidak boleh melebihi tanggal akhir.");
        }
        Report r;
        switch (UI.id(cbJenis)) {
            case R_SISWA:
                r = laporanSiswa(UI.id(cbKelas));
                break;
            case R_ABS_SISWA:
                r = rekapAbsensiSiswa(UI.id(cbKelas), dari, sampai);
                break;
            case R_ABS_GURU:
                r = rekapAbsensiGuru(dari, sampai);
                break;
            default:
                r = laporanSpp(dari, sampai, UI.id(cbStatus));
        }
        r.show(this);
    }

    private String namaKelas(String id) {
        return id == null ? "Semua Kelas" : "Kelas " + DB.str(DB.value("SELECT nama_kelas FROM kelas WHERE id_kelas = ?", id));
    }

    private String periode(LocalDate a, LocalDate b) {
        return "Periode " + UI.tgl(a) + " s.d. " + UI.tgl(b);
    }

    private String[] ttdKepsek() {
        return new String[]{"Kepala Sekolah", Session.kepalaSekolah, "NIP. " + Session.nipKepsek};
    }

    private Report laporanSiswa(String kelas) {
        Report r = new Report(R_SISWA, namaKelas(kelas) + " - " + Session.periode());
        List<Object[]> rows = new ArrayList<>();
        for (Object[] x : DB.rows("SELECT k.nama_kelas, s.no_absen, s.nis, s.nama, s.tanggal_lahir, s.jenis_kelamin, "
                + "s.berat_badan, s.tinggi_badan FROM siswa s LEFT JOIN kelas k ON k.id_kelas = s.id_kelas "
                + "WHERE (? IS NULL OR s.id_kelas = ?) ORDER BY k.tingkat, s.id_kelas, s.no_absen, s.nama", kelas, kelas)) {
            x[4] = UI.tgl(DB.toDate(x[4]));
            x[6] = UI.angka(x[6]);
            x[7] = UI.angka(x[7]);
            rows.add(x);
        }
        r.table(new String[]{"Kelas", "No Absen", "NIS", "Nama Lengkap", "Tanggal Lahir", "Jenis Kelamin", "BB (kg)", "TB (cm)"},
                rows, null, false);
        r.para("Jumlah siswa: " + rows.size() + " orang.");
        return r.ttd(ttdKepsek());
    }

    private Report rekapAbsensiSiswa(String kelas, LocalDate dari, LocalDate sampai) {
        Report r = new Report(R_ABS_SISWA, namaKelas(kelas) + " - " + periode(dari, sampai));
        List<Object[]> rows = new ArrayList<>();
        for (Object[] x : DB.rows("SELECT s.nis, s.nama, k.nama_kelas, SUM(a.status='Hadir'), SUM(a.status='Izin'), "
                + "SUM(a.status='Sakit'), SUM(a.status='Alpha') FROM siswa s "
                + "LEFT JOIN kelas k ON k.id_kelas = s.id_kelas "
                + "LEFT JOIN absensi_siswa a ON a.nis = s.nis AND a.tanggal BETWEEN ? AND ? "
                + "WHERE (? IS NULL OR s.id_kelas = ?) GROUP BY s.nis, s.nama, k.nama_kelas, k.tingkat, s.no_absen "
                + "ORDER BY k.tingkat, k.nama_kelas, s.no_absen, s.nama", dari, sampai, kelas, kelas)) {
            rows.add(new Object[]{x[0], x[1], x[2], DB.toInt(x[3]), DB.toInt(x[4]), DB.toInt(x[5]), DB.toInt(x[6])});
        }
        r.table(new String[]{"NIS", "Nama Siswa", "Kelas", "Hadir", "Izin", "Sakit", "Alpha"}, rows);
        return r.ttd(ttdKepsek());
    }

    private Report rekapAbsensiGuru(LocalDate dari, LocalDate sampai) {
        Report r = new Report(R_ABS_GURU, periode(dari, sampai));
        List<Object[]> rows = new ArrayList<>();
        for (Object[] x : DB.rows("SELECT g.nip, g.nama, IFNULL(m.nama_mapel,'-'), SUM(a.status='Hadir'), SUM(a.status='Izin'), "
                + "SUM(a.status='Sakit'), SUM(a.status='Alpha') FROM guru g "
                + "LEFT JOIN mapel m ON m.kode_mapel = g.kode_mapel "
                + "LEFT JOIN absensi_guru a ON a.nip = g.nip AND a.tanggal BETWEEN ? AND ? "
                + "GROUP BY g.nip, g.nama, m.nama_mapel ORDER BY g.nama", dari, sampai)) {
            rows.add(new Object[]{x[0], x[1], x[2], DB.toInt(x[3]), DB.toInt(x[4]), DB.toInt(x[5]), DB.toInt(x[6])});
        }
        r.table(new String[]{"NIP", "Nama Guru", "Mata Pelajaran", "Hadir", "Izin", "Sakit", "Alpha"}, rows);
        return r.ttd(ttdKepsek());
    }

    private Report laporanSpp(LocalDate dari, LocalDate sampai, String status) {
        Report r = new Report(R_SPP, periode(dari, sampai) + (status == null ? "" : " - Status " + status));
        List<Object[]> rows = new ArrayList<>();
        long totalLunas = 0;
        for (Object[] x : DB.rows("SELECT p.no_transaksi, DATE_FORMAT(p.tanggal,'%d-%m-%Y'), s.nis, s.nama, IFNULL(k.nama_kelas,'-'), "
                + "(SELECT GROUP_CONCAT(d.bulan, ', ') FROM detail_pembayaran_spp d "
                + "WHERE d.no_transaksi = p.no_transaksi), p.metode, p.status, p.total FROM pembayaran_spp p "
                + "JOIN siswa s ON s.nis = p.nis LEFT JOIN kelas k ON k.id_kelas = s.id_kelas "
                + "WHERE DATE(p.tanggal) BETWEEN ? AND ? AND (? IS NULL OR p.status = ?) ORDER BY p.tanggal",
                dari, sampai, status, status)) {
            long t = DB.toLong(x[8]);
            if ("Lunas".equals(x[7])) {
                totalLunas += t;
            }
            x[8] = UI.rupiah(t);
            rows.add(x);
        }
        r.table(new String[]{"No. Transaksi", "Tanggal", "NIS", "Nama Siswa", "Kelas", "Bulan", "Metode", "Status", "Jumlah"}, rows,
                new Object[]{"TOTAL PEMASUKAN (LUNAS)", "", "", "", "", "", "", "", UI.rupiah(totalLunas)}, true);
        r.para("Terbilang: " + UI.terbilang(totalLunas));
        return r.ttd(new String[]{"Bendahara", Session.nama, ""});
    }

    /**
     * This method is called from within the constructor to initialize the form.
     * WARNING: Do NOT modify this code. The content of this method is always
     * regenerated by the Form Editor.
     */
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {
        java.awt.GridBagConstraints gridBagConstraints;

        setBackground(new java.awt.Color(243, 245, 252));
        setBorder(javax.swing.BorderFactory.createEmptyBorder(18, 22, 18, 22));
        setLayout(new java.awt.BorderLayout(0, 14));

        jPanel1 = new javax.swing.JPanel();
        jPanel1.setOpaque(false);
        jPanel1.setBorder(javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createMatteBorder(0, 5, 0, 0, new java.awt.Color(229, 38, 127)), javax.swing.BorderFactory.createEmptyBorder(0, 12, 0, 0)));
        jPanel1.setLayout(new java.awt.BorderLayout(0, 2));
        lblLaporan = new javax.swing.JLabel();
        lblLaporan.setText("Laporan");
        lblLaporan.setFont(new java.awt.Font("Segoe UI", 1, 22));
        lblLaporan.setForeground(new java.awt.Color(43, 33, 131));
        jPanel1.add(lblLaporan, java.awt.BorderLayout.NORTH);

        lblPilihJenisLaporan = new javax.swing.JLabel();
        lblPilihJenisLaporan.setText("Pilih jenis laporan, lalu klik Tampilkan.");
        lblPilihJenisLaporan.setForeground(new java.awt.Color(91, 100, 128));
        jPanel1.add(lblPilihJenisLaporan, java.awt.BorderLayout.CENTER);

        add(jPanel1, java.awt.BorderLayout.NORTH);

        jPanel2 = new javax.swing.JPanel();
        jPanel2.setOpaque(false);
        jPanel2.setLayout(new java.awt.BorderLayout(14, 14));
        jPanel3 = new javax.swing.JPanel();
        jPanel3.setBorder(javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(221, 225, 240), 1, true), javax.swing.BorderFactory.createEmptyBorder(12, 14, 12, 14)));
        jPanel3.setLayout(new java.awt.BorderLayout(0, 10));
        lblParameterLaporan = new javax.swing.JLabel();
        lblParameterLaporan.setText("Parameter Laporan");
        lblParameterLaporan.setFont(new java.awt.Font("Segoe UI", 1, 15));
        lblParameterLaporan.setForeground(new java.awt.Color(43, 33, 131));
        jPanel3.add(lblParameterLaporan, java.awt.BorderLayout.NORTH);

        jPanel4 = new javax.swing.JPanel();
        jPanel4.setOpaque(false);
        jPanel4.setLayout(new java.awt.BorderLayout(0, 12));
        jPanel5 = new javax.swing.JPanel();
        jPanel5.setLayout(new java.awt.GridBagLayout());
        lblJenisLaporan = new javax.swing.JLabel();
        lblJenisLaporan.setText("Jenis Laporan");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.anchor = 17;
        gridBagConstraints.insets = new java.awt.Insets(5, 4, 5, 12);
        jPanel5.add(lblJenisLaporan, gridBagConstraints);

        cbJenis = UI.comboOf(R_SISWA, R_SISWA, R_ABS_SISWA, R_ABS_SISWA, R_ABS_GURU, R_ABS_GURU, R_SPP, R_SPP);
        cbJenis.setPreferredSize(new java.awt.Dimension(320, 24));
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.fill = 2;
        gridBagConstraints.anchor = 17;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(5, 4, 5, 12);
        jPanel5.add(cbJenis, gridBagConstraints);

        lblKelas = new javax.swing.JLabel();
        lblKelas.setText("Kelas");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.anchor = 17;
        gridBagConstraints.insets = new java.awt.Insets(5, 4, 5, 12);
        jPanel5.add(lblKelas, gridBagConstraints);

        cbKelas = UI.combo();
        cbKelas.setPreferredSize(new java.awt.Dimension(320, 24));
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.fill = 2;
        gridBagConstraints.anchor = 17;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(5, 4, 5, 12);
        jPanel5.add(cbKelas, gridBagConstraints);

        lblDariTanggal = new javax.swing.JLabel();
        lblDariTanggal.setText("Dari Tanggal");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 2;
        gridBagConstraints.anchor = 17;
        gridBagConstraints.insets = new java.awt.Insets(5, 4, 5, 12);
        jPanel5.add(lblDariTanggal, gridBagConstraints);

        spDari = UI.dateSpinner();
        spDari.setPreferredSize(new java.awt.Dimension(320, 24));
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 2;
        gridBagConstraints.fill = 2;
        gridBagConstraints.anchor = 17;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(5, 4, 5, 12);
        jPanel5.add(spDari, gridBagConstraints);

        lblSampaiTanggal = new javax.swing.JLabel();
        lblSampaiTanggal.setText("Sampai Tanggal");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 3;
        gridBagConstraints.anchor = 17;
        gridBagConstraints.insets = new java.awt.Insets(5, 4, 5, 12);
        jPanel5.add(lblSampaiTanggal, gridBagConstraints);

        spSampai = UI.dateSpinner();
        spSampai.setPreferredSize(new java.awt.Dimension(320, 24));
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 3;
        gridBagConstraints.fill = 2;
        gridBagConstraints.anchor = 17;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(5, 4, 5, 12);
        jPanel5.add(spSampai, gridBagConstraints);

        lblStatusPembayaran = new javax.swing.JLabel();
        lblStatusPembayaran.setText("Status Pembayaran");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 4;
        gridBagConstraints.anchor = 17;
        gridBagConstraints.insets = new java.awt.Insets(5, 4, 5, 12);
        jPanel5.add(lblStatusPembayaran, gridBagConstraints);

        cbStatus = UI.comboOf(null, "Semua Status", "Lunas", "Lunas", "Menunggu Verifikasi", "Menunggu Verifikasi", "Ditolak", "Ditolak");
        cbStatus.setPreferredSize(new java.awt.Dimension(320, 24));
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 4;
        gridBagConstraints.fill = 2;
        gridBagConstraints.anchor = 17;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(5, 4, 5, 12);
        jPanel5.add(cbStatus, gridBagConstraints);

        jPanel4.add(jPanel5, java.awt.BorderLayout.CENTER);

        jPanel6 = new javax.swing.JPanel();
        jPanel6.setOpaque(false);
        jPanel6.setLayout(new java.awt.FlowLayout(0, 8, 4));
        btnTampil = new akademik.util.FlatButton();
        btnTampil.setText("Tampilkan Laporan");
        jPanel6.add(btnTampil);

        jPanel4.add(jPanel6, java.awt.BorderLayout.SOUTH);

        jPanel3.add(jPanel4, java.awt.BorderLayout.CENTER);

        jPanel2.add(jPanel3, java.awt.BorderLayout.NORTH);

        add(jPanel2, java.awt.BorderLayout.CENTER);

    }// </editor-fold>//GEN-END:initComponents

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private akademik.util.FlatButton btnTampil;
    private javax.swing.JComboBox<akademik.util.UI.Item> cbJenis;
    private javax.swing.JComboBox<akademik.util.UI.Item> cbKelas;
    private javax.swing.JComboBox<akademik.util.UI.Item> cbStatus;
    private javax.swing.JPanel jPanel1;
    private javax.swing.JPanel jPanel2;
    private javax.swing.JPanel jPanel3;
    private javax.swing.JPanel jPanel4;
    private javax.swing.JPanel jPanel5;
    private javax.swing.JPanel jPanel6;
    private javax.swing.JLabel lblDariTanggal;
    private javax.swing.JLabel lblJenisLaporan;
    private javax.swing.JLabel lblKelas;
    private javax.swing.JLabel lblLaporan;
    private javax.swing.JLabel lblParameterLaporan;
    private javax.swing.JLabel lblPilihJenisLaporan;
    private javax.swing.JLabel lblSampaiTanggal;
    private javax.swing.JLabel lblStatusPembayaran;
    private javax.swing.JSpinner spDari;
    private javax.swing.JSpinner spSampai;
    // End of variables declaration//GEN-END:variables
}

package akademik.view.siswa;

import akademik.config.DB;
import akademik.config.Session;
import akademik.util.FlatButton;
import akademik.util.Report;
import akademik.util.SppService;
import akademik.util.UI;
import akademik.util.UI.Item;
import akademik.view.akademik.FormJadwalUjian;
import java.awt.BorderLayout;
import java.util.List;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;

/**
 * FORM JADWAL & KARTU UJIAN (Siswa)
 *  - lihat & unduh jadwal ujian kelasnya
 *  - cetak kartu ujian -> DITOLAK bila SPP belum lunas (siswa tidak dapat mengikuti ujian)
 */
public class FormJadwalSiswa extends javax.swing.JPanel {

    private final DefaultTableModel model = UI.model("Hari, Tanggal", "Jam", "Mata Pelajaran", "Ruang");
    private String idKelas;

    public FormJadwalSiswa() {
        initComponents();
        setup();
    }

    private void setup() {
        Object[] s = Session.infoSiswa(Session.refId);
        idKelas = s == null ? null : DB.str(s[2]);
        String namaKelas = s == null ? "-" : DB.str(s[3]);
        lblSubjudul.setText(Session.periode());
        lblKelas.setText("  Kelas: " + namaKelas + "   ");
        lblJudulTabel.setText("Jadwal Ujian Kelas " + namaKelas);
        UI.widths(table, 240, 120, 260, 120);
        btnUnduh.addActionListener(e -> run(() -> FormJadwalUjian.laporan(UI.id(cbJenis), idKelas).save(this)));
        btnLihat.addActionListener(e -> run(() -> FormJadwalUjian.laporan(UI.id(cbJenis), idKelas).show(this)));
        btnKartu.addActionListener(e -> run(this::cetakKartu));
        cbJenis.addActionListener(e -> run(this::load));
        load();
    }

    private void run(Runnable r) {
        UI.run(this, r);
    }

    private void load() {
        String jenis = UI.id(cbJenis);
        UI.fill(model, DB.rows("SELECT DATE_FORMAT(j.tanggal,'%W, %d %M %Y'), "
                + "CONCAT(TIME_FORMAT(j.jam_mulai,'%H:%i'),' - ',TIME_FORMAT(j.jam_selesai,'%H:%i')), m.nama_mapel, j.ruang "
                + "FROM jadwal_ujian j JOIN mapel m ON m.kode_mapel = j.kode_mapel WHERE j.id_kelas = ? AND j.tahun_ajaran = ? "
                + "AND j.semester = ? AND j.jenis_ujian = ? ORDER BY j.tanggal, j.jam_mulai",
                idKelas, Session.tahunAjaran, Session.semester, jenis));
        List<String> t = SppService.tunggakan(Session.refId, jenis);
        btnKartu.setEnabled(t.isEmpty()); // kartu ujian tidak bisa dicetak bila SPP belum lunas
        btnKartu.setToolTipText(t.isEmpty() ? null : "Lunasi SPP terlebih dahulu untuk mencetak kartu ujian");
        if (t.isEmpty()) {
            UI.setAlert(lblStatus, "<b>SPP LUNAS.</b> Anda dapat mencetak kartu ujian dan mengikuti " + SppService.namaUjian(jenis) + ".",
                    UI.SUCCESS);
        } else {
            UI.setAlert(lblStatus, "<b>SPP BELUM LUNAS</b> untuk bulan: " + String.join(", ", t) + ".<br>"
                    + "Anda <b>tidak dapat mencetak kartu ujian</b> dan <b>tidak dapat mengikuti ujian</b> sebelum melunasi SPP "
                    + "(menu Pembayaran SPP).", UI.DANGER);
        }
    }

    private void cetakKartu() {
        String jenis = UI.id(cbJenis);
        List<String> t = SppService.tunggakan(Session.refId, jenis);
        if (!t.isEmpty()) {
            UI.error(this, "Kartu ujian tidak dapat dicetak.\n\nAnda belum melunasi SPP bulan:\n- " + String.join("\n- ", t)
                    + "\n\nSiswa yang belum melunasi SPP tidak dapat mengikuti ujian.\n"
                    + "Silakan lakukan pembayaran pada menu Pembayaran SPP.\n"
                    + "(Pembayaran transfer harus diverifikasi admin terlebih dahulu.)");
            return;
        }
        if (model.getRowCount() == 0) {
            throw new IllegalArgumentException("Jadwal " + jenis + " untuk kelas Anda belum tersedia.");
        }
        kartu(Session.refId, jenis).show(this);
    }

    /** Kartu peserta ujian. */
    public static Report kartu(String nis, String jenis) {
        Object[] s = Session.infoSiswa(nis);
        String noPeserta = jenis + "-" + Session.tahunAjaran.replace("/", "") + "-" + ("Ganjil".equals(Session.semester) ? "1" : "2")
                + "-" + nis;
        List<Object[]> jadwal = DB.rows("SELECT DATE_FORMAT(j.tanggal,'%W, %d %M %Y'), "
                + "CONCAT(TIME_FORMAT(j.jam_mulai,'%H:%i'),' - ',TIME_FORMAT(j.jam_selesai,'%H:%i')), m.nama_mapel, j.ruang, '' "
                + "FROM jadwal_ujian j JOIN mapel m ON m.kode_mapel = j.kode_mapel WHERE j.id_kelas = ? AND j.tahun_ajaran = ? "
                + "AND j.semester = ? AND j.jenis_ujian = ? ORDER BY j.tanggal, j.jam_mulai",
                s[2], Session.tahunAjaran, Session.semester, jenis);
        Report r = new Report("Kartu Peserta " + SppService.namaUjian(jenis), Session.periode());
        r.info("No. Peserta", noPeserta, "Kelas", DB.str(s[3]),
                "Nama Siswa", DB.str(s[1]), "NIS", nis,
                "Status SPP", "LUNAS (terverifikasi)", "Wali Kelas", s[4] == null ? "-" : DB.str(s[4]));
        r.table(new String[]{"Hari, Tanggal", "Jam", "Mata Pelajaran", "Ruang", "Paraf Pengawas"}, jadwal);
        r.html("<p><b>Ketentuan:</b><br>1. Kartu ini wajib dibawa dan ditunjukkan kepada pengawas setiap mengikuti ujian.<br>"
                + "2. Peserta hadir 15 menit sebelum ujian dimulai.<br>3. Kartu tidak boleh dipinjamkan kepada orang lain.</p>");
        r.ttd(new String[]{"Kepala Sekolah", Session.kepalaSekolah, "NIP. " + Session.nipKepsek});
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
        lblJadwalKartuUjian = new javax.swing.JLabel();
        lblJadwalKartuUjian.setText("Jadwal & Kartu Ujian");
        lblJadwalKartuUjian.setFont(new java.awt.Font("Segoe UI", 1, 22));
        lblJadwalKartuUjian.setForeground(new java.awt.Color(43, 33, 131));
        jPanel1.add(lblJadwalKartuUjian, java.awt.BorderLayout.NORTH);

        lblSubjudul = new javax.swing.JLabel();
        lblSubjudul.setText("Tahun Ajaran");
        lblSubjudul.setForeground(new java.awt.Color(91, 100, 128));
        jPanel1.add(lblSubjudul, java.awt.BorderLayout.CENTER);

        add(jPanel1, java.awt.BorderLayout.NORTH);

        jPanel2 = new javax.swing.JPanel();
        jPanel2.setOpaque(false);
        jPanel2.setLayout(new java.awt.BorderLayout(14, 14));
        jPanel3 = new javax.swing.JPanel();
        jPanel3.setBorder(javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(221, 225, 240), 1, true), javax.swing.BorderFactory.createEmptyBorder(12, 14, 12, 14)));
        jPanel3.setLayout(new java.awt.BorderLayout(0, 10));
        jPanel4 = new javax.swing.JPanel();
        jPanel4.setOpaque(false);
        jPanel4.setLayout(new java.awt.BorderLayout(0, 8));
        jPanel5 = new javax.swing.JPanel();
        jPanel5.setOpaque(false);
        jPanel5.setLayout(new java.awt.FlowLayout(0, 8, 4));
        lblJenisUjian = new javax.swing.JLabel();
        lblJenisUjian.setText("Jenis Ujian:");
        jPanel5.add(lblJenisUjian);

        cbJenis = UI.comboOf("UTS", "UTS - Ujian Tengah Semester", "UAS", "UAS - Ujian Akhir Semester");
        jPanel5.add(cbJenis);

        lblKelas = new javax.swing.JLabel();
        lblKelas.setText("  Kelas: -   ");
        jPanel5.add(lblKelas);

        btnLihat = new akademik.util.FlatButton();
        btnLihat.setText("Lihat / Cetak Jadwal");
        btnLihat.setColor(new java.awt.Color(3, 105, 161));
        jPanel5.add(btnLihat);

        btnUnduh = new akademik.util.FlatButton();
        btnUnduh.setText("Unduh Jadwal Ujian");
        btnUnduh.setColor(new java.awt.Color(21, 128, 61));
        jPanel5.add(btnUnduh);

        btnKartu = new akademik.util.FlatButton();
        btnKartu.setText("Cetak Kartu Ujian");
        jPanel5.add(btnKartu);

        jPanel4.add(jPanel5, java.awt.BorderLayout.NORTH);

        lblStatus = new javax.swing.JLabel();
        lblStatus.setOpaque(true);
        jPanel4.add(lblStatus, java.awt.BorderLayout.CENTER);

        jPanel3.add(jPanel4, java.awt.BorderLayout.CENTER);

        jPanel2.add(jPanel3, java.awt.BorderLayout.NORTH);

        jPanel6 = new javax.swing.JPanel();
        jPanel6.setBorder(javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(221, 225, 240), 1, true), javax.swing.BorderFactory.createEmptyBorder(12, 14, 12, 14)));
        jPanel6.setLayout(new java.awt.BorderLayout(0, 10));
        jScrollPane1 = new javax.swing.JScrollPane();
        jScrollPane1.setOpaque(false);
        jScrollPane1.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(221, 225, 240), 1, false));
        table = UI.table(model);
        jScrollPane1.setViewportView(table);

        jPanel6.add(jScrollPane1, java.awt.BorderLayout.CENTER);

        lblJudulTabel = new javax.swing.JLabel();
        lblJudulTabel.setText("Jadwal Ujian Kelas");
        lblJudulTabel.setFont(new java.awt.Font("Segoe UI", 1, 15));
        lblJudulTabel.setForeground(new java.awt.Color(43, 33, 131));
        jPanel6.add(lblJudulTabel, java.awt.BorderLayout.NORTH);

        jPanel2.add(jPanel6, java.awt.BorderLayout.CENTER);

        add(jPanel2, java.awt.BorderLayout.CENTER);

    }// </editor-fold>//GEN-END:initComponents

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private akademik.util.FlatButton btnKartu;
    private akademik.util.FlatButton btnLihat;
    private akademik.util.FlatButton btnUnduh;
    private javax.swing.JComboBox<akademik.util.UI.Item> cbJenis;
    private javax.swing.JPanel jPanel1;
    private javax.swing.JPanel jPanel2;
    private javax.swing.JPanel jPanel3;
    private javax.swing.JPanel jPanel4;
    private javax.swing.JPanel jPanel5;
    private javax.swing.JPanel jPanel6;
    private javax.swing.JScrollPane jScrollPane1;
    private javax.swing.JLabel lblJadwalKartuUjian;
    private javax.swing.JLabel lblJenisUjian;
    private javax.swing.JLabel lblJudulTabel;
    private javax.swing.JLabel lblKelas;
    private javax.swing.JLabel lblStatus;
    private javax.swing.JLabel lblSubjudul;
    private javax.swing.JTable table;
    // End of variables declaration//GEN-END:variables
}

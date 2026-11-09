package akademik.view.akademik;

import akademik.config.DB;
import akademik.config.Session;
import akademik.util.FlatButton;
import akademik.util.Report;
import akademik.util.SppService;
import akademik.util.UI;
import akademik.util.UI.Item;
import java.awt.BorderLayout;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;

/**
 * FORM JADWAL UJIAN - Admin: kelola jadwal UTS/UAS. Guru: hanya melihat & mencetak.
 */
public class FormJadwalUjian extends javax.swing.JPanel {

    static final String SQL_HARI = "DATE_FORMAT(j.tanggal,'%W, %d %M %Y')";
    static final String SQL_JAM = "CONCAT(TIME_FORMAT(j.jam_mulai,'%H:%i'),' - ',TIME_FORMAT(j.jam_selesai,'%H:%i'))";

    private final boolean editable;
    private final DefaultTableModel model = UI.model("ID", "Jenis", "Hari, Tanggal", "Jam", "Kelas", "Mata Pelajaran", "Ruang");
    private Integer selectedId;

    /** @param editable true untuk admin (boleh mengubah), false untuk guru (hanya lihat) */
    public FormJadwalUjian(boolean editable) {
        this.editable = editable;
        initComponents();
        setup();
    }

    private void setup() {
        lblSubjudul.setText(Session.periode() + (editable ? "" : "  (hanya lihat)"));
        pnlForm.setVisible(editable);
        String sqlKelas = "SELECT id_kelas, nama_kelas FROM kelas ORDER BY tingkat, id_kelas";
        UI.loadCombo(cbKelas, null, sqlKelas);
        UI.loadCombo(cbFKelas, "Semua Kelas", sqlKelas);
        UI.loadCombo(cbMapel, null, "SELECT kode_mapel, nama_mapel FROM mapel ORDER BY no_urut");
        UI.setTime(spMulai, LocalTime.of(7, 30));
        UI.setTime(spSelesai, LocalTime.of(9, 0));
        UI.widths(table, 40, 60, 220, 110, 90, 220, 100);
        if (editable) {
            btnTambah.addActionListener(e -> run(this::tambah));
            btnUbah.addActionListener(e -> run(this::ubah));
            btnHapus.addActionListener(e -> run(this::hapus));
            btnBersih.addActionListener(e -> bersih());
            table.getSelectionModel().addListSelectionListener(e -> {
                if (!e.getValueIsAdjusting()) {
                    run(this::pilih);
                }
            });
        }
        btnCetak.addActionListener(e -> run(() -> laporan(UI.id(cbFJenis), UI.id(cbFKelas)).show(this)));
        cbFJenis.addActionListener(e -> run(this::load));
        cbFKelas.addActionListener(e -> run(this::load));
        load();
    }

    private void run(Runnable r) {
        UI.run(this, r);
    }

    private void load() {
        String jenis = UI.id(cbFJenis);
        String kelas = UI.id(cbFKelas);
        UI.fill(model, DB.rows("SELECT j.id_jadwal, j.jenis_ujian, " + SQL_HARI + ", " + SQL_JAM + ", k.nama_kelas, m.nama_mapel, j.ruang "
                + "FROM jadwal_ujian j JOIN kelas k ON k.id_kelas = j.id_kelas JOIN mapel m ON m.kode_mapel = j.kode_mapel "
                + "WHERE j.tahun_ajaran = ? AND j.semester = ? AND (? IS NULL OR j.jenis_ujian = ?) AND (? IS NULL OR j.id_kelas = ?) "
                + "ORDER BY j.jenis_ujian DESC, j.tanggal, j.jam_mulai, k.tingkat, k.id_kelas",
                Session.tahunAjaran, Session.semester, jenis, jenis, kelas, kelas));
    }

    private void pilih() {
        String id = UI.selected(table, 0);
        if (id == null) {
            return;
        }
        Object[] r = DB.row("SELECT jenis_ujian, id_kelas, kode_mapel, tanggal, jam_mulai, jam_selesai, ruang "
                + "FROM jadwal_ujian WHERE id_jadwal = ?", Integer.valueOf(id));
        if (r == null) {
            return;
        }
        selectedId = Integer.valueOf(id);
        UI.select(cbJenis, DB.str(r[0]));
        UI.select(cbKelas, DB.str(r[1]));
        UI.select(cbMapel, DB.str(r[2]));
        UI.setDate(spTanggal, DB.toDate(r[3]));
        UI.setTime(spMulai, DB.toTime(r[4]));
        UI.setTime(spSelesai, DB.toTime(r[5]));
        txtRuang.setText(DB.str(r[6]));
    }

    private void validasi(int excludeId) {
        if (UI.id(cbKelas) == null || UI.id(cbMapel) == null) {
            throw new IllegalArgumentException("Kelas dan mata pelajaran wajib dipilih.");
        }
        LocalTime mulai = UI.getTime(spMulai);
        LocalTime selesai = UI.getTime(spSelesai);
        if (!selesai.isAfter(mulai)) {
            throw new IllegalArgumentException("Jam selesai harus lebih besar dari jam mulai.");
        }
        int dobel = DB.toInt(DB.value("SELECT COUNT(*) FROM jadwal_ujian WHERE tahun_ajaran = ? AND semester = ? "
                + "AND jenis_ujian = ? AND id_kelas = ? AND kode_mapel = ? AND id_jadwal <> ?",
                Session.tahunAjaran, Session.semester, UI.id(cbJenis), UI.id(cbKelas), UI.id(cbMapel), excludeId));
        if (dobel > 0) {
            throw new IllegalArgumentException("Mata pelajaran ini sudah dijadwalkan untuk kelas & jenis ujian yang sama.");
        }
        int bentrok = DB.toInt(DB.value("SELECT COUNT(*) FROM jadwal_ujian WHERE id_kelas = ? AND tanggal = ? "
                + "AND id_jadwal <> ? AND jam_mulai < ? AND jam_selesai > ?",
                UI.id(cbKelas), UI.getDate(spTanggal), excludeId, selesai, mulai));
        if (bentrok > 0) {
            throw new IllegalArgumentException("Jadwal bentrok dengan ujian lain di kelas yang sama pada jam tersebut.");
        }
    }

    private void tambah() {
        validasi(0);
        DB.exec("INSERT INTO jadwal_ujian (tahun_ajaran, semester, jenis_ujian, id_kelas, kode_mapel, tanggal, jam_mulai, "
                + "jam_selesai, ruang) VALUES (?,?,?,?,?,?,?,?,?)", Session.tahunAjaran, Session.semester, UI.id(cbJenis),
                UI.id(cbKelas), UI.id(cbMapel), UI.getDate(spTanggal), UI.getTime(spMulai), UI.getTime(spSelesai),
                txtRuang.getText().trim());
        UI.info(this, "Jadwal ujian berhasil ditambahkan.");
        bersih();
        load();
    }

    private void ubah() {
        if (selectedId == null) {
            throw new IllegalArgumentException("Pilih jadwal pada tabel terlebih dahulu.");
        }
        validasi(selectedId);
        DB.exec("UPDATE jadwal_ujian SET jenis_ujian = ?, id_kelas = ?, kode_mapel = ?, tanggal = ?, jam_mulai = ?, "
                + "jam_selesai = ?, ruang = ? WHERE id_jadwal = ?", UI.id(cbJenis), UI.id(cbKelas), UI.id(cbMapel),
                UI.getDate(spTanggal), UI.getTime(spMulai), UI.getTime(spSelesai), txtRuang.getText().trim(), selectedId);
        UI.info(this, "Jadwal ujian berhasil diubah.");
        bersih();
        load();
    }

    private void hapus() {
        if (selectedId == null) {
            throw new IllegalArgumentException("Pilih jadwal pada tabel terlebih dahulu.");
        }
        if (UI.confirm(this, "Hapus jadwal ujian yang dipilih?")) {
            DB.exec("DELETE FROM jadwal_ujian WHERE id_jadwal = ?", selectedId);
            bersih();
            load();
        }
    }

    private void bersih() {
        selectedId = null;
        txtRuang.setText("");
        UI.setDate(spTanggal, LocalDate.now());
        table.clearSelection();
    }

    /** Laporan jadwal ujian (dipakai juga oleh siswa untuk "unduh jadwal ujian"). */
    public static Report laporan(String jenis, String idKelas) {
        Report r = new Report("Jadwal " + (jenis == null ? "Ujian" : SppService.namaUjian(jenis)), Session.periode());
        if (idKelas != null) {
            Object nama = DB.value("SELECT nama_kelas FROM kelas WHERE id_kelas = ?", idKelas);
            r.info("Kelas", DB.str(nama), "Tahun Ajaran", Session.tahunAjaran);
        }
        List<Object[]> rows = DB.rows("SELECT j.jenis_ujian, " + SQL_HARI + ", " + SQL_JAM + ", k.nama_kelas, m.nama_mapel, j.ruang "
                + "FROM jadwal_ujian j JOIN kelas k ON k.id_kelas = j.id_kelas JOIN mapel m ON m.kode_mapel = j.kode_mapel "
                + "WHERE j.tahun_ajaran = ? AND j.semester = ? AND (? IS NULL OR j.jenis_ujian = ?) AND (? IS NULL OR j.id_kelas = ?) "
                + "ORDER BY j.jenis_ujian DESC, j.tanggal, j.jam_mulai, k.tingkat, k.id_kelas",
                Session.tahunAjaran, Session.semester, jenis, jenis, idKelas, idKelas);
        r.table(new String[]{"Ujian", "Hari, Tanggal", "Jam", "Kelas", "Mata Pelajaran", "Ruang"}, rows);
        r.para("Catatan: hanya siswa yang telah melunasi SPP yang dapat mencetak kartu ujian dan mengikuti ujian.");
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
        java.awt.GridBagConstraints gridBagConstraints;

        setBackground(new java.awt.Color(243, 245, 252));
        setBorder(javax.swing.BorderFactory.createEmptyBorder(18, 22, 18, 22));
        setLayout(new java.awt.BorderLayout(0, 14));

        jPanel1 = new javax.swing.JPanel();
        jPanel1.setOpaque(false);
        jPanel1.setBorder(javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createMatteBorder(0, 5, 0, 0, new java.awt.Color(229, 38, 127)), javax.swing.BorderFactory.createEmptyBorder(0, 12, 0, 0)));
        jPanel1.setLayout(new java.awt.BorderLayout(0, 2));
        lblJadwalUjian = new javax.swing.JLabel();
        lblJadwalUjian.setText("Jadwal Ujian");
        lblJadwalUjian.setFont(new java.awt.Font("Segoe UI", 1, 22));
        lblJadwalUjian.setForeground(new java.awt.Color(43, 33, 131));
        jPanel1.add(lblJadwalUjian, java.awt.BorderLayout.NORTH);

        lblSubjudul = new javax.swing.JLabel();
        lblSubjudul.setText("Tahun Ajaran");
        lblSubjudul.setForeground(new java.awt.Color(91, 100, 128));
        jPanel1.add(lblSubjudul, java.awt.BorderLayout.CENTER);

        add(jPanel1, java.awt.BorderLayout.NORTH);

        jPanel2 = new javax.swing.JPanel();
        jPanel2.setOpaque(false);
        jPanel2.setLayout(new java.awt.BorderLayout(14, 14));
        pnlForm = new javax.swing.JPanel();
        pnlForm.setBorder(javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(221, 225, 240), 1, true), javax.swing.BorderFactory.createEmptyBorder(12, 14, 12, 14)));
        pnlForm.setLayout(new java.awt.BorderLayout(0, 10));
        lblFormJadwalUjian = new javax.swing.JLabel();
        lblFormJadwalUjian.setText("Form Jadwal Ujian");
        lblFormJadwalUjian.setFont(new java.awt.Font("Segoe UI", 1, 15));
        lblFormJadwalUjian.setForeground(new java.awt.Color(43, 33, 131));
        pnlForm.add(lblFormJadwalUjian, java.awt.BorderLayout.NORTH);

        jPanel3 = new javax.swing.JPanel();
        jPanel3.setOpaque(false);
        jPanel3.setLayout(new java.awt.BorderLayout(0, 0));
        jPanel4 = new javax.swing.JPanel();
        jPanel4.setOpaque(false);
        jPanel4.setLayout(new java.awt.GridBagLayout());
        lblJenisUjian = new javax.swing.JLabel();
        lblJenisUjian.setText("Jenis Ujian");
        lblJenisUjian.setForeground(new java.awt.Color(27, 27, 58));
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.anchor = 17;
        gridBagConstraints.insets = new java.awt.Insets(4, 4, 4, 12);
        jPanel4.add(lblJenisUjian, gridBagConstraints);

        cbJenis = UI.comboOf("UTS", "UTS - Ujian Tengah Semester", "UAS", "UAS - Ujian Akhir Semester");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.fill = 2;
        gridBagConstraints.anchor = 17;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(4, 4, 4, 12);
        jPanel4.add(cbJenis, gridBagConstraints);

        lblKelas = new javax.swing.JLabel();
        lblKelas.setText("Kelas");
        lblKelas.setForeground(new java.awt.Color(27, 27, 58));
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 2;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.anchor = 17;
        gridBagConstraints.insets = new java.awt.Insets(4, 4, 4, 12);
        jPanel4.add(lblKelas, gridBagConstraints);

        cbKelas = UI.combo();
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 3;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.fill = 2;
        gridBagConstraints.anchor = 17;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(4, 4, 4, 12);
        jPanel4.add(cbKelas, gridBagConstraints);

        lblMataPelajaran = new javax.swing.JLabel();
        lblMataPelajaran.setText("Mata Pelajaran");
        lblMataPelajaran.setForeground(new java.awt.Color(27, 27, 58));
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 4;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.anchor = 17;
        gridBagConstraints.insets = new java.awt.Insets(4, 4, 4, 12);
        jPanel4.add(lblMataPelajaran, gridBagConstraints);

        cbMapel = UI.combo();
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 5;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.fill = 2;
        gridBagConstraints.anchor = 17;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(4, 4, 4, 12);
        jPanel4.add(cbMapel, gridBagConstraints);

        lblTanggal = new javax.swing.JLabel();
        lblTanggal.setText("Tanggal");
        lblTanggal.setForeground(new java.awt.Color(27, 27, 58));
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 6;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.anchor = 17;
        gridBagConstraints.insets = new java.awt.Insets(4, 4, 4, 12);
        jPanel4.add(lblTanggal, gridBagConstraints);

        spTanggal = UI.dateSpinner();
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 7;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.fill = 2;
        gridBagConstraints.anchor = 17;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(4, 4, 4, 12);
        jPanel4.add(spTanggal, gridBagConstraints);

        lblJamMulai = new javax.swing.JLabel();
        lblJamMulai.setText("Jam Mulai");
        lblJamMulai.setForeground(new java.awt.Color(27, 27, 58));
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.anchor = 17;
        gridBagConstraints.insets = new java.awt.Insets(4, 4, 4, 12);
        jPanel4.add(lblJamMulai, gridBagConstraints);

        spMulai = UI.timeSpinner();
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.fill = 2;
        gridBagConstraints.anchor = 17;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(4, 4, 4, 12);
        jPanel4.add(spMulai, gridBagConstraints);

        lblJamSelesai = new javax.swing.JLabel();
        lblJamSelesai.setText("Jam Selesai");
        lblJamSelesai.setForeground(new java.awt.Color(27, 27, 58));
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 2;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.anchor = 17;
        gridBagConstraints.insets = new java.awt.Insets(4, 4, 4, 12);
        jPanel4.add(lblJamSelesai, gridBagConstraints);

        spSelesai = UI.timeSpinner();
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 3;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.fill = 2;
        gridBagConstraints.anchor = 17;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(4, 4, 4, 12);
        jPanel4.add(spSelesai, gridBagConstraints);

        lblRuang = new javax.swing.JLabel();
        lblRuang.setText("Ruang");
        lblRuang.setForeground(new java.awt.Color(27, 27, 58));
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 4;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.anchor = 17;
        gridBagConstraints.insets = new java.awt.Insets(4, 4, 4, 12);
        jPanel4.add(lblRuang, gridBagConstraints);

        txtRuang = new javax.swing.JTextField();
        txtRuang.setColumns(16);
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 5;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.fill = 2;
        gridBagConstraints.anchor = 17;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(4, 4, 4, 12);
        jPanel4.add(txtRuang, gridBagConstraints);

        jPanel3.add(jPanel4, java.awt.BorderLayout.CENTER);

        jPanel5 = new javax.swing.JPanel();
        jPanel5.setOpaque(false);
        jPanel5.setLayout(new java.awt.FlowLayout(0, 8, 4));
        btnTambah = new akademik.util.FlatButton();
        btnTambah.setText("Tambah");
        btnTambah.setColor(new java.awt.Color(21, 128, 61));
        jPanel5.add(btnTambah);

        btnUbah = new akademik.util.FlatButton();
        btnUbah.setText("Ubah");
        jPanel5.add(btnUbah);

        btnHapus = new akademik.util.FlatButton();
        btnHapus.setText("Hapus");
        btnHapus.setColor(new java.awt.Color(185, 28, 28));
        jPanel5.add(btnHapus);

        btnBersih = new akademik.util.FlatButton();
        btnBersih.setText("Bersihkan");
        btnBersih.setColor(new java.awt.Color(91, 100, 128));
        jPanel5.add(btnBersih);

        jPanel3.add(jPanel5, java.awt.BorderLayout.SOUTH);

        pnlForm.add(jPanel3, java.awt.BorderLayout.CENTER);

        jPanel2.add(pnlForm, java.awt.BorderLayout.NORTH);

        jPanel6 = new javax.swing.JPanel();
        jPanel6.setBorder(javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(221, 225, 240), 1, true), javax.swing.BorderFactory.createEmptyBorder(12, 14, 12, 14)));
        jPanel6.setLayout(new java.awt.BorderLayout(0, 10));
        lblDaftarJadwalUjian = new javax.swing.JLabel();
        lblDaftarJadwalUjian.setText("Daftar Jadwal Ujian");
        lblDaftarJadwalUjian.setFont(new java.awt.Font("Segoe UI", 1, 15));
        lblDaftarJadwalUjian.setForeground(new java.awt.Color(43, 33, 131));
        jPanel6.add(lblDaftarJadwalUjian, java.awt.BorderLayout.NORTH);

        jPanel7 = new javax.swing.JPanel();
        jPanel7.setOpaque(false);
        jPanel7.setLayout(new java.awt.BorderLayout(0, 8));
        jPanel8 = new javax.swing.JPanel();
        jPanel8.setOpaque(false);
        jPanel8.setLayout(new java.awt.FlowLayout(0, 8, 4));
        lblJenis = new javax.swing.JLabel();
        lblJenis.setText("Jenis:");
        jPanel8.add(lblJenis);

        cbFJenis = UI.comboOf(null, "Semua Ujian", "UTS", "UTS", "UAS", "UAS");
        jPanel8.add(cbFJenis);

        lblKelas2 = new javax.swing.JLabel();
        lblKelas2.setText("Kelas:");
        jPanel8.add(lblKelas2);

        cbFKelas = UI.combo();
        jPanel8.add(cbFKelas);

        btnCetak = new akademik.util.FlatButton();
        btnCetak.setText("Cetak Jadwal");
        btnCetak.setColor(new java.awt.Color(181, 23, 106));
        jPanel8.add(btnCetak);

        jPanel7.add(jPanel8, java.awt.BorderLayout.NORTH);

        jScrollPane1 = new javax.swing.JScrollPane();
        jScrollPane1.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(221, 225, 240), 1, false));
        table = UI.table(model);
        jScrollPane1.setViewportView(table);

        jPanel7.add(jScrollPane1, java.awt.BorderLayout.CENTER);

        jPanel6.add(jPanel7, java.awt.BorderLayout.CENTER);

        jPanel2.add(jPanel6, java.awt.BorderLayout.CENTER);

        add(jPanel2, java.awt.BorderLayout.CENTER);

    }// </editor-fold>//GEN-END:initComponents

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private akademik.util.FlatButton btnBersih;
    private akademik.util.FlatButton btnCetak;
    private akademik.util.FlatButton btnHapus;
    private akademik.util.FlatButton btnTambah;
    private akademik.util.FlatButton btnUbah;
    private javax.swing.JComboBox<akademik.util.UI.Item> cbFJenis;
    private javax.swing.JComboBox<akademik.util.UI.Item> cbFKelas;
    private javax.swing.JComboBox<akademik.util.UI.Item> cbJenis;
    private javax.swing.JComboBox<akademik.util.UI.Item> cbKelas;
    private javax.swing.JComboBox<akademik.util.UI.Item> cbMapel;
    private javax.swing.JPanel jPanel1;
    private javax.swing.JPanel jPanel2;
    private javax.swing.JPanel jPanel3;
    private javax.swing.JPanel jPanel4;
    private javax.swing.JPanel jPanel5;
    private javax.swing.JPanel jPanel6;
    private javax.swing.JPanel jPanel7;
    private javax.swing.JPanel jPanel8;
    private javax.swing.JScrollPane jScrollPane1;
    private javax.swing.JLabel lblDaftarJadwalUjian;
    private javax.swing.JLabel lblFormJadwalUjian;
    private javax.swing.JLabel lblJadwalUjian;
    private javax.swing.JLabel lblJamMulai;
    private javax.swing.JLabel lblJamSelesai;
    private javax.swing.JLabel lblJenis;
    private javax.swing.JLabel lblJenisUjian;
    private javax.swing.JLabel lblKelas;
    private javax.swing.JLabel lblKelas2;
    private javax.swing.JLabel lblMataPelajaran;
    private javax.swing.JLabel lblRuang;
    private javax.swing.JLabel lblSubjudul;
    private javax.swing.JLabel lblTanggal;
    private javax.swing.JPanel pnlForm;
    private javax.swing.JSpinner spMulai;
    private javax.swing.JSpinner spSelesai;
    private javax.swing.JSpinner spTanggal;
    private javax.swing.JTable table;
    private javax.swing.JTextField txtRuang;
    // End of variables declaration//GEN-END:variables
}

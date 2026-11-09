package akademik.view.akademik;

import akademik.config.DB;
import akademik.config.Session;
import akademik.util.FlatButton;
import akademik.util.UI;
import akademik.util.UI.Item;
import java.awt.BorderLayout;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;

/**
 * FORM JADWAL KBM - Admin: melihat semua jadwal dan mengganti guru. Guru: melihat jadwal mengajarnya.
 */
public class FormJadwalKbm extends javax.swing.JPanel {

    private static final String URUT_HARI = "instr('SeninSelasaRabuKamisJumatSabtu', %s.hari)";

    private final DefaultTableModel model = UI.model("ID", "Hari", "Jam Ke", "Waktu", "Kelas", "Mata Pelajaran / Kegiatan", "Guru");
    private Integer selectedId;

    public FormJadwalKbm() {
        initComponents();
        setup();
    }

    private void setup() {
        boolean admin = Session.isAdmin();
        lblSubjudul.setText(Session.periode() + (admin ? "  |  klik baris untuk mengganti guru" : "  |  jadwal mengajar Anda"));
        UI.loadCombo(cbKelas, "Semua Kelas", "SELECT id_kelas, nama_kelas FROM kelas ORDER BY tingkat, id_kelas");
        UI.widths(table, 40, 70, 60, 110, 80, 260, 260);
        pnlUbah.setVisible(admin);
        lblGuru.setVisible(admin);
        cbGuru.setVisible(admin);
        if (admin) {
            UI.loadCombo(cbGuru, "Semua Guru", "SELECT DISTINCT g.nip, g.nama FROM guru g JOIN pengajar p ON p.nip = g.nip ORDER BY g.nama");
            UI.loadCombo(cbPengajar, null, "SELECT p.kode_pengajar, p.kode_pengajar || ' - ' || p.nama_mapel || ' kls ' || p.kelas_ajar "
                    + "|| ' - ' || g.nama FROM pengajar p JOIN guru g ON g.nip = p.nip "
                    + "ORDER BY CAST(p.kode_pengajar AS INTEGER), p.kode_pengajar");
            UI.select(cbKelas, "7A");
            btnUbah.addActionListener(e -> run(this::ubah));
            cbGuru.addActionListener(e -> run(this::load));
            table.getSelectionModel().addListSelectionListener(e -> {
                if (!e.getValueIsAdjusting()) {
                    run(this::pilih);
                }
            });
        }
        cbHari.addActionListener(e -> run(this::load));
        cbKelas.addActionListener(e -> run(this::load));
        load();
    }

    private void run(Runnable r) {
        UI.run(this, r);
    }

    /** Jadwal pelajaran digabung dengan kegiatan sekolah (upacara, istirahat, dll.). */
    private void load() {
        String hari = UI.id(cbHari);
        String kelas = UI.id(cbKelas);
        String guru = Session.isGuru() ? Session.refId : UI.id(cbGuru);
        UI.fill(model, DB.rows("SELECT id, hari, jam, waktu, kelas, nama, guru FROM ("
                + "SELECT CAST(b.id_kbm AS TEXT) id, b.hari, b.jam_ke jam, substr(b.jam_mulai,1,5) || ' - ' || substr(b.jam_selesai,1,5) waktu, "
                + "k.nama_kelas kelas, p.nama_mapel nama, g.nama guru, " + String.format(URUT_HARI, "b") + " urut, b.jam_mulai mulai, b.id_kelas idk "
                + "FROM jadwal_kbm b JOIN kelas k ON k.id_kelas = b.id_kelas JOIN pengajar p ON p.kode_pengajar = b.kode_pengajar "
                + "JOIN guru g ON g.nip = p.nip "
                + "WHERE (? IS NULL OR b.hari = ?) AND (? IS NULL OR b.id_kelas = ?) AND (? IS NULL OR p.nip = ?) "
                + "UNION ALL "
                + "SELECT '-', s.hari, IFNULL(s.jam_ke,'-'), IFNULL(substr(s.jam_mulai,1,5) || ' - ' || substr(s.jam_selesai,1,5),'-'), "
                + "'Semua', s.nama_kegiatan, '-', " + String.format(URUT_HARI, "s") + ", s.jam_mulai, '' "
                + "FROM kegiatan_sekolah s WHERE ? IS NULL AND (? IS NULL OR s.hari = ?)) "
                + "ORDER BY urut, IFNULL(mulai,''), idk",
                hari, hari, kelas, kelas, guru, guru, guru, hari, hari));
    }

    private void pilih() {
        String id = UI.selected(table, 0);
        if (id == null || "-".equals(id)) {
            selectedId = null;
            return;
        }
        selectedId = Integer.valueOf(id);
        UI.select(cbPengajar, DB.str(DB.value("SELECT kode_pengajar FROM jadwal_kbm WHERE id_kbm = ?", selectedId)));
    }

    private void ubah() {
        if (selectedId == null) {
            throw new IllegalArgumentException("Pilih jam pelajaran pada tabel terlebih dahulu.");
        }
        String kode = UI.id(cbPengajar);
        int bentrok = DB.toInt(DB.value("SELECT COUNT(*) FROM jadwal_kbm b "
                + "JOIN jadwal_kbm x ON x.hari = b.hari AND x.jam_ke = b.jam_ke AND x.id_kbm <> b.id_kbm "
                + "JOIN pengajar p ON p.kode_pengajar = x.kode_pengajar "
                + "WHERE b.id_kbm = ? AND p.nip = (SELECT nip FROM pengajar WHERE kode_pengajar = ?)", selectedId, kode));
        if (bentrok > 0) {
            throw new IllegalArgumentException("Guru tersebut sudah mengajar di kelas lain pada jam yang sama.");
        }
        DB.exec("UPDATE jadwal_kbm SET kode_pengajar = ? WHERE id_kbm = ?", kode, selectedId);
        UI.info(this, "Jadwal berhasil diubah.");
        load();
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
        lblJadwalKbm = new javax.swing.JLabel();
        lblJadwalKbm.setText("Jadwal KBM");
        lblJadwalKbm.setFont(new java.awt.Font("Segoe UI", 1, 22));
        lblJadwalKbm.setForeground(new java.awt.Color(43, 33, 131));
        jPanel1.add(lblJadwalKbm, java.awt.BorderLayout.NORTH);

        lblSubjudul = new javax.swing.JLabel();
        lblSubjudul.setText("Tahun Ajaran");
        lblSubjudul.setForeground(new java.awt.Color(91, 100, 128));
        jPanel1.add(lblSubjudul, java.awt.BorderLayout.CENTER);

        add(jPanel1, java.awt.BorderLayout.NORTH);

        jPanel2 = new javax.swing.JPanel();
        jPanel2.setOpaque(false);
        jPanel2.setLayout(new java.awt.BorderLayout(14, 14));
        pnlUbah = new javax.swing.JPanel();
        pnlUbah.setBorder(javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(221, 225, 240), 1, true), javax.swing.BorderFactory.createEmptyBorder(12, 14, 12, 14)));
        pnlUbah.setLayout(new java.awt.BorderLayout(0, 10));
        lblGantiGuru = new javax.swing.JLabel();
        lblGantiGuru.setText("Ganti Guru");
        lblGantiGuru.setFont(new java.awt.Font("Segoe UI", 1, 15));
        lblGantiGuru.setForeground(new java.awt.Color(43, 33, 131));
        pnlUbah.add(lblGantiGuru, java.awt.BorderLayout.NORTH);

        jPanel3 = new javax.swing.JPanel();
        jPanel3.setOpaque(false);
        jPanel3.setLayout(new java.awt.FlowLayout(0, 8, 4));
        lblGuruMapel = new javax.swing.JLabel();
        lblGuruMapel.setText("Guru & Mapel:");
        jPanel3.add(lblGuruMapel);

        cbPengajar = UI.combo();
        jPanel3.add(cbPengajar);

        btnUbah = new akademik.util.FlatButton();
        btnUbah.setText("Ubah");
        jPanel3.add(btnUbah);

        pnlUbah.add(jPanel3, java.awt.BorderLayout.CENTER);

        jPanel2.add(pnlUbah, java.awt.BorderLayout.NORTH);

        jPanel4 = new javax.swing.JPanel();
        jPanel4.setBorder(javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(221, 225, 240), 1, true), javax.swing.BorderFactory.createEmptyBorder(12, 14, 12, 14)));
        jPanel4.setLayout(new java.awt.BorderLayout(0, 10));
        lblDaftarJadwal = new javax.swing.JLabel();
        lblDaftarJadwal.setText("Daftar Jadwal");
        lblDaftarJadwal.setFont(new java.awt.Font("Segoe UI", 1, 15));
        lblDaftarJadwal.setForeground(new java.awt.Color(43, 33, 131));
        jPanel4.add(lblDaftarJadwal, java.awt.BorderLayout.NORTH);

        jPanel5 = new javax.swing.JPanel();
        jPanel5.setOpaque(false);
        jPanel5.setLayout(new java.awt.BorderLayout(0, 8));
        jPanel6 = new javax.swing.JPanel();
        jPanel6.setOpaque(false);
        jPanel6.setLayout(new java.awt.FlowLayout(0, 8, 4));
        lblHari = new javax.swing.JLabel();
        lblHari.setText("Hari:");
        jPanel6.add(lblHari);

        cbHari = UI.comboOf(null, "Semua Hari", "Senin", "Senin", "Selasa", "Selasa", "Rabu", "Rabu", "Kamis", "Kamis", "Jumat", "Jumat", "Sabtu", "Sabtu");
        jPanel6.add(cbHari);

        lblKelas = new javax.swing.JLabel();
        lblKelas.setText("Kelas:");
        jPanel6.add(lblKelas);

        cbKelas = UI.combo();
        jPanel6.add(cbKelas);

        lblGuru = new javax.swing.JLabel();
        lblGuru.setText("Guru:");
        jPanel6.add(lblGuru);

        cbGuru = UI.combo();
        jPanel6.add(cbGuru);

        jPanel5.add(jPanel6, java.awt.BorderLayout.NORTH);

        jScrollPane1 = new javax.swing.JScrollPane();
        jScrollPane1.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(221, 225, 240), 1, false));
        table = UI.table(model);
        jScrollPane1.setViewportView(table);

        jPanel5.add(jScrollPane1, java.awt.BorderLayout.CENTER);

        jPanel4.add(jPanel5, java.awt.BorderLayout.CENTER);

        jPanel2.add(jPanel4, java.awt.BorderLayout.CENTER);

        add(jPanel2, java.awt.BorderLayout.CENTER);

    }// </editor-fold>//GEN-END:initComponents

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private akademik.util.FlatButton btnUbah;
    private javax.swing.JComboBox<akademik.util.UI.Item> cbGuru;
    private javax.swing.JComboBox<akademik.util.UI.Item> cbHari;
    private javax.swing.JComboBox<akademik.util.UI.Item> cbKelas;
    private javax.swing.JComboBox<akademik.util.UI.Item> cbPengajar;
    private javax.swing.JPanel jPanel1;
    private javax.swing.JPanel jPanel2;
    private javax.swing.JPanel jPanel3;
    private javax.swing.JPanel jPanel4;
    private javax.swing.JPanel jPanel5;
    private javax.swing.JPanel jPanel6;
    private javax.swing.JScrollPane jScrollPane1;
    private javax.swing.JLabel lblDaftarJadwal;
    private javax.swing.JLabel lblGantiGuru;
    private javax.swing.JLabel lblGuru;
    private javax.swing.JLabel lblGuruMapel;
    private javax.swing.JLabel lblHari;
    private javax.swing.JLabel lblJadwalKbm;
    private javax.swing.JLabel lblKelas;
    private javax.swing.JLabel lblSubjudul;
    private javax.swing.JPanel pnlUbah;
    private javax.swing.JTable table;
    // End of variables declaration//GEN-END:variables
}

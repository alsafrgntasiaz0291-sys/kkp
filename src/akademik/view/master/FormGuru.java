package akademik.view.master;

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
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;

/**
 * FORM DATA GURU & STAF (Admin) - kelola data guru/staf beserta jabatan dan akun loginnya.
 */
public class FormGuru extends javax.swing.JPanel {

    public static final String DEFAULT_PASS = "guru123";

    private final DefaultTableModel model = UI.model("NIP / ID", "Nama", "Jabatan", "L/P", "Mata Pelajaran", "No. HP", "Wali Kelas");
    private String selectedNip;

    public FormGuru() {
        initComponents();
        setup();
    }

    private void setup() {
        UI.loadCombo(cbMapel, "- Belum ditentukan -", "SELECT kode_mapel, nama_mapel FROM mapel ORDER BY no_urut");
        UI.widths(table, 70, 220, 320, 40, 150, 110, 80);
        btnTambah.addActionListener(e -> run(this::tambah));
        btnUbah.addActionListener(e -> run(this::ubah));
        btnHapus.addActionListener(e -> run(this::hapus));
        btnReset.addActionListener(e -> run(this::resetPassword));
        btnBersih.addActionListener(e -> bersih());
        btnCari.addActionListener(e -> run(this::load));
        txtCari.addActionListener(e -> run(this::load));
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                run(this::pilih);
            }
        });
        load();
    }

    private void run(Runnable r) {
        UI.run(this, r);
    }

    private void load() {
        String q = "%" + txtCari.getText().trim() + "%";
        UI.fill(model, DB.rows("SELECT g.nip, g.nama, IFNULL(g.jabatan,'-'), IFNULL(g.jenis_kelamin,'-'), "
                + "IFNULL(m.nama_mapel,'-'), IFNULL(g.no_hp,'-'), "
                + "IFNULL((SELECT GROUP_CONCAT(k.nama_kelas) FROM kelas k WHERE k.nip_wali = g.nip),'-') "
                + "FROM guru g LEFT JOIN mapel m ON m.kode_mapel = g.kode_mapel "
                + "WHERE g.nip LIKE ? OR g.nama LIKE ? ORDER BY g.nip", q, q));
    }

    private void pilih() {
        String nip = UI.selected(table, 0);
        if (nip == null) {
            return;
        }
        Object[] r = DB.row("SELECT nip, nama, jenis_kelamin, kode_mapel, no_hp, alamat, jabatan FROM guru WHERE nip = ?", nip);
        if (r == null) {
            return;
        }
        selectedNip = nip;
        txtNip.setText(DB.str(r[0]));
        txtNip.setEditable(false);
        txtNama.setText(DB.str(r[1]));
        UI.select(cbJk, r[2] == null ? null : r[2].toString());
        UI.select(cbMapel, r[3] == null ? null : r[3].toString());
        txtHp.setText(DB.str(r[4]));
        txtAlamat.setText(DB.str(r[5]));
        txtJabatan.setText(DB.str(r[6]));
    }

    private void validasi() {
        if (txtNip.getText().trim().isEmpty() || txtNama.getText().trim().isEmpty()) {
            throw new IllegalArgumentException("NIP dan Nama wajib diisi.");
        }
    }

    private void tambah() {
        validasi();
        String nip = txtNip.getText().trim();
        if (DB.toInt(DB.value("SELECT COUNT(*) FROM users WHERE username = ?", nip)) > 0) {
            throw new IllegalArgumentException("NIP / username " + nip + " sudah terdaftar.");
        }
        DB.tx(() -> {
            DB.exec("INSERT INTO guru (nip, nama, jabatan, jenis_kelamin, kode_mapel, no_hp, alamat) VALUES (?,?,?,?,?,?,?)",
                    nip, txtNama.getText().trim(), txtJabatan.getText().trim(), UI.id(cbJk), UI.id(cbMapel),
                    txtHp.getText().trim(), txtAlamat.getText().trim());
            DB.exec("INSERT INTO users (username, password, nama, role, ref_id) VALUES (?,?,?,'guru',?)",
                    nip, Session.hash(DEFAULT_PASS), txtNama.getText().trim(), nip);
        });
        UI.info(this, "Data guru berhasil ditambahkan.\nAkun login -> username: " + nip + ", password: " + DEFAULT_PASS);
        bersih();
        load();
    }

    private void ubah() {
        if (selectedNip == null) {
            throw new IllegalArgumentException("Pilih data guru pada tabel terlebih dahulu.");
        }
        validasi();
        DB.tx(() -> {
            DB.exec("UPDATE guru SET nama = ?, jabatan = ?, jenis_kelamin = ?, kode_mapel = ?, no_hp = ?, alamat = ? WHERE nip = ?",
                    txtNama.getText().trim(), txtJabatan.getText().trim(), UI.id(cbJk), UI.id(cbMapel), txtHp.getText().trim(),
                    txtAlamat.getText().trim(), selectedNip);
            DB.exec("UPDATE users SET nama = ? WHERE role = 'guru' AND ref_id = ?", txtNama.getText().trim(), selectedNip);
        });
        UI.info(this, "Data guru berhasil diubah.");
        bersih();
        load();
    }

    private void hapus() {
        if (selectedNip == null) {
            throw new IllegalArgumentException("Pilih data guru pada tabel terlebih dahulu.");
        }
        if (!UI.confirm(this, "Hapus guru " + txtNama.getText() + " beserta akun dan data absensinya?")) {
            return;
        }
        DB.tx(() -> {
            DB.exec("DELETE FROM users WHERE role = 'guru' AND ref_id = ?", selectedNip);
            DB.exec("DELETE FROM guru WHERE nip = ?", selectedNip);
        });
        UI.info(this, "Data guru berhasil dihapus.");
        bersih();
        load();
    }

    private void resetPassword() {
        if (selectedNip == null) {
            throw new IllegalArgumentException("Pilih data guru pada tabel terlebih dahulu.");
        }
        if (UI.confirm(this, "Reset password guru " + txtNama.getText() + " menjadi '" + DEFAULT_PASS + "'?")) {
            DB.exec("UPDATE users SET password = ? WHERE role = 'guru' AND ref_id = ?", Session.hash(DEFAULT_PASS), selectedNip);
            UI.info(this, "Password berhasil direset.");
        }
    }

    private void bersih() {
        selectedNip = null;
        txtNip.setEditable(true);
        for (JTextField t : new JTextField[]{txtNip, txtNama, txtJabatan, txtHp, txtAlamat}) {
            t.setText("");
        }
        cbJk.setSelectedIndex(0);
        if (cbMapel.getItemCount() > 0) {
            cbMapel.setSelectedIndex(0);
        }
        table.clearSelection();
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
        lblDataGuruStaf = new javax.swing.JLabel();
        lblDataGuruStaf.setText("Data Guru & Staf");
        lblDataGuruStaf.setFont(new java.awt.Font("Segoe UI", 1, 22));
        lblDataGuruStaf.setForeground(new java.awt.Color(43, 33, 131));
        jPanel1.add(lblDataGuruStaf, java.awt.BorderLayout.NORTH);

        lblAkunLoginDibuat = new javax.swing.JLabel();
        lblAkunLoginDibuat.setText("Akun login dibuat otomatis: username = NIP / ID, password awal = guru123");
        lblAkunLoginDibuat.setForeground(new java.awt.Color(91, 100, 128));
        jPanel1.add(lblAkunLoginDibuat, java.awt.BorderLayout.CENTER);

        add(jPanel1, java.awt.BorderLayout.NORTH);

        jPanel2 = new javax.swing.JPanel();
        jPanel2.setOpaque(false);
        jPanel2.setLayout(new java.awt.BorderLayout(14, 14));
        jPanel3 = new javax.swing.JPanel();
        jPanel3.setBorder(javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(221, 225, 240), 1, true), javax.swing.BorderFactory.createEmptyBorder(12, 14, 12, 14)));
        jPanel3.setLayout(new java.awt.BorderLayout(0, 10));
        lblFormGuruStaf = new javax.swing.JLabel();
        lblFormGuruStaf.setText("Form Guru & Staf");
        lblFormGuruStaf.setFont(new java.awt.Font("Segoe UI", 1, 15));
        lblFormGuruStaf.setForeground(new java.awt.Color(43, 33, 131));
        jPanel3.add(lblFormGuruStaf, java.awt.BorderLayout.NORTH);

        jPanel4 = new javax.swing.JPanel();
        jPanel4.setOpaque(false);
        jPanel4.setLayout(new java.awt.BorderLayout(0, 0));
        jPanel5 = new javax.swing.JPanel();
        jPanel5.setOpaque(false);
        jPanel5.setLayout(new java.awt.GridBagLayout());
        lblNipId = new javax.swing.JLabel();
        lblNipId.setText("NIP / ID");
        lblNipId.setForeground(new java.awt.Color(27, 27, 58));
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.anchor = 17;
        gridBagConstraints.insets = new java.awt.Insets(4, 4, 4, 12);
        jPanel5.add(lblNipId, gridBagConstraints);

        txtNip = new javax.swing.JTextField();
        txtNip.setColumns(16);
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.fill = 2;
        gridBagConstraints.anchor = 17;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(4, 4, 4, 12);
        jPanel5.add(txtNip, gridBagConstraints);

        lblNamaLengkap = new javax.swing.JLabel();
        lblNamaLengkap.setText("Nama Lengkap");
        lblNamaLengkap.setForeground(new java.awt.Color(27, 27, 58));
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 2;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.anchor = 17;
        gridBagConstraints.insets = new java.awt.Insets(4, 4, 4, 12);
        jPanel5.add(lblNamaLengkap, gridBagConstraints);

        txtNama = new javax.swing.JTextField();
        txtNama.setColumns(16);
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 3;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.fill = 2;
        gridBagConstraints.anchor = 17;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(4, 4, 4, 12);
        jPanel5.add(txtNama, gridBagConstraints);

        lblJabatan = new javax.swing.JLabel();
        lblJabatan.setText("Jabatan");
        lblJabatan.setForeground(new java.awt.Color(27, 27, 58));
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 4;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.anchor = 17;
        gridBagConstraints.insets = new java.awt.Insets(4, 4, 4, 12);
        jPanel5.add(lblJabatan, gridBagConstraints);

        txtJabatan = new javax.swing.JTextField();
        txtJabatan.setColumns(16);
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 5;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.fill = 2;
        gridBagConstraints.anchor = 17;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(4, 4, 4, 12);
        jPanel5.add(txtJabatan, gridBagConstraints);

        lblJenisKelamin = new javax.swing.JLabel();
        lblJenisKelamin.setText("Jenis Kelamin");
        lblJenisKelamin.setForeground(new java.awt.Color(27, 27, 58));
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.anchor = 17;
        gridBagConstraints.insets = new java.awt.Insets(4, 4, 4, 12);
        jPanel5.add(lblJenisKelamin, gridBagConstraints);

        cbJk = UI.comboOf(null, "- Belum diisi -", "L", "Laki-laki", "P", "Perempuan");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.fill = 2;
        gridBagConstraints.anchor = 17;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(4, 4, 4, 12);
        jPanel5.add(cbJk, gridBagConstraints);

        lblMataPelajaran = new javax.swing.JLabel();
        lblMataPelajaran.setText("Mata Pelajaran");
        lblMataPelajaran.setForeground(new java.awt.Color(27, 27, 58));
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 2;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.anchor = 17;
        gridBagConstraints.insets = new java.awt.Insets(4, 4, 4, 12);
        jPanel5.add(lblMataPelajaran, gridBagConstraints);

        cbMapel = UI.combo();
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 3;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.fill = 2;
        gridBagConstraints.anchor = 17;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(4, 4, 4, 12);
        jPanel5.add(cbMapel, gridBagConstraints);

        lblNoHp = new javax.swing.JLabel();
        lblNoHp.setText("No. HP");
        lblNoHp.setForeground(new java.awt.Color(27, 27, 58));
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 4;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.anchor = 17;
        gridBagConstraints.insets = new java.awt.Insets(4, 4, 4, 12);
        jPanel5.add(lblNoHp, gridBagConstraints);

        txtHp = new javax.swing.JTextField();
        txtHp.setColumns(16);
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 5;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.fill = 2;
        gridBagConstraints.anchor = 17;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(4, 4, 4, 12);
        jPanel5.add(txtHp, gridBagConstraints);

        lblAlamat = new javax.swing.JLabel();
        lblAlamat.setText("Alamat");
        lblAlamat.setForeground(new java.awt.Color(27, 27, 58));
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 2;
        gridBagConstraints.anchor = 17;
        gridBagConstraints.insets = new java.awt.Insets(4, 4, 4, 12);
        jPanel5.add(lblAlamat, gridBagConstraints);

        txtAlamat = new javax.swing.JTextField();
        txtAlamat.setColumns(16);
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 2;
        gridBagConstraints.fill = 2;
        gridBagConstraints.anchor = 17;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(4, 4, 4, 12);
        jPanel5.add(txtAlamat, gridBagConstraints);

        jPanel4.add(jPanel5, java.awt.BorderLayout.CENTER);

        jPanel6 = new javax.swing.JPanel();
        jPanel6.setOpaque(false);
        jPanel6.setLayout(new java.awt.FlowLayout(0, 8, 4));
        btnTambah = new akademik.util.FlatButton();
        btnTambah.setText("Tambah");
        btnTambah.setColor(new java.awt.Color(21, 128, 61));
        jPanel6.add(btnTambah);

        btnUbah = new akademik.util.FlatButton();
        btnUbah.setText("Ubah");
        jPanel6.add(btnUbah);

        btnHapus = new akademik.util.FlatButton();
        btnHapus.setText("Hapus");
        btnHapus.setColor(new java.awt.Color(185, 28, 28));
        jPanel6.add(btnHapus);

        btnReset = new akademik.util.FlatButton();
        btnReset.setText("Reset Password");
        btnReset.setColor(new java.awt.Color(194, 65, 12));
        jPanel6.add(btnReset);

        btnBersih = new akademik.util.FlatButton();
        btnBersih.setText("Bersihkan");
        btnBersih.setColor(new java.awt.Color(91, 100, 128));
        jPanel6.add(btnBersih);

        jPanel4.add(jPanel6, java.awt.BorderLayout.SOUTH);

        jPanel3.add(jPanel4, java.awt.BorderLayout.CENTER);

        jPanel2.add(jPanel3, java.awt.BorderLayout.NORTH);

        jPanel7 = new javax.swing.JPanel();
        jPanel7.setBorder(javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(221, 225, 240), 1, true), javax.swing.BorderFactory.createEmptyBorder(12, 14, 12, 14)));
        jPanel7.setLayout(new java.awt.BorderLayout(0, 10));
        lblDaftarGuruStaf = new javax.swing.JLabel();
        lblDaftarGuruStaf.setText("Daftar Guru & Staf");
        lblDaftarGuruStaf.setFont(new java.awt.Font("Segoe UI", 1, 15));
        lblDaftarGuruStaf.setForeground(new java.awt.Color(43, 33, 131));
        jPanel7.add(lblDaftarGuruStaf, java.awt.BorderLayout.NORTH);

        jPanel8 = new javax.swing.JPanel();
        jPanel8.setOpaque(false);
        jPanel8.setLayout(new java.awt.BorderLayout(0, 8));
        jPanel9 = new javax.swing.JPanel();
        jPanel9.setOpaque(false);
        jPanel9.setLayout(new java.awt.FlowLayout(0, 8, 4));
        lblCariNipNama = new javax.swing.JLabel();
        lblCariNipNama.setText("Cari NIP / Nama:");
        jPanel9.add(lblCariNipNama);

        txtCari = new javax.swing.JTextField();
        txtCari.setColumns(16);
        jPanel9.add(txtCari);

        btnCari = new akademik.util.FlatButton();
        btnCari.setText("Cari");
        btnCari.setColor(new java.awt.Color(3, 105, 161));
        jPanel9.add(btnCari);

        jPanel8.add(jPanel9, java.awt.BorderLayout.NORTH);

        jScrollPane1 = new javax.swing.JScrollPane();
        jScrollPane1.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(221, 225, 240), 1, false));
        table = UI.table(model);
        jScrollPane1.setViewportView(table);

        jPanel8.add(jScrollPane1, java.awt.BorderLayout.CENTER);

        jPanel7.add(jPanel8, java.awt.BorderLayout.CENTER);

        jPanel2.add(jPanel7, java.awt.BorderLayout.CENTER);

        add(jPanel2, java.awt.BorderLayout.CENTER);

    }// </editor-fold>//GEN-END:initComponents

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private akademik.util.FlatButton btnBersih;
    private akademik.util.FlatButton btnCari;
    private akademik.util.FlatButton btnHapus;
    private akademik.util.FlatButton btnReset;
    private akademik.util.FlatButton btnTambah;
    private akademik.util.FlatButton btnUbah;
    private javax.swing.JComboBox<akademik.util.UI.Item> cbJk;
    private javax.swing.JComboBox<akademik.util.UI.Item> cbMapel;
    private javax.swing.JPanel jPanel1;
    private javax.swing.JPanel jPanel2;
    private javax.swing.JPanel jPanel3;
    private javax.swing.JPanel jPanel4;
    private javax.swing.JPanel jPanel5;
    private javax.swing.JPanel jPanel6;
    private javax.swing.JPanel jPanel7;
    private javax.swing.JPanel jPanel8;
    private javax.swing.JPanel jPanel9;
    private javax.swing.JScrollPane jScrollPane1;
    private javax.swing.JLabel lblAkunLoginDibuat;
    private javax.swing.JLabel lblAlamat;
    private javax.swing.JLabel lblCariNipNama;
    private javax.swing.JLabel lblDaftarGuruStaf;
    private javax.swing.JLabel lblDataGuruStaf;
    private javax.swing.JLabel lblFormGuruStaf;
    private javax.swing.JLabel lblJabatan;
    private javax.swing.JLabel lblJenisKelamin;
    private javax.swing.JLabel lblMataPelajaran;
    private javax.swing.JLabel lblNamaLengkap;
    private javax.swing.JLabel lblNipId;
    private javax.swing.JLabel lblNoHp;
    private javax.swing.JTable table;
    private javax.swing.JTextField txtAlamat;
    private javax.swing.JTextField txtCari;
    private javax.swing.JTextField txtHp;
    private javax.swing.JTextField txtJabatan;
    private javax.swing.JTextField txtNama;
    private javax.swing.JTextField txtNip;
    // End of variables declaration//GEN-END:variables
}

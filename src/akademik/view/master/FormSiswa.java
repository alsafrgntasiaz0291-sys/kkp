package akademik.view.master;

import akademik.config.DB;
import akademik.config.Session;
import akademik.util.FlatButton;
import akademik.util.UI;
import akademik.util.UI.Item;
import java.awt.BorderLayout;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import javax.swing.table.DefaultTableModel;

/**
 * FORM DATA SISWA (Admin) - kolom mengikuti format data sekolah:
 * Kelas, No Absen, Nama Lengkap, Tanggal Lahir, Jenis Kelamin, BB (kg), TB (cm).
 * NIS dipakai sebagai username login siswa dan dibuat otomatis bila dikosongkan.
 */
public class FormSiswa extends javax.swing.JPanel {

    public static final String DEFAULT_PASS = "siswa123";
    private static final DateTimeFormatter TGL = DateTimeFormatter.ofPattern("d-M-yyyy");

    private final DefaultTableModel model = UI.model("Kelas", "No Absen", "NIS", "Nama Lengkap", "Tanggal Lahir",
            "Jenis Kelamin", "BB (kg)", "TB (cm)");
    private String selectedNis;

    public FormSiswa() {
        initComponents();
        setup();
    }

    private void setup() {
        String sqlKelas = "SELECT id_kelas, nama_kelas FROM kelas ORDER BY tingkat, id_kelas";
        UI.loadCombo(cbKelas, null, sqlKelas);
        UI.loadCombo(cbFilter, "Semua Kelas", sqlKelas);
        txtNis.setToolTipText("Kosongkan untuk dibuat otomatis");
        txtTgl.setToolTipText("Format: hari-bulan-tahun, contoh 10-05-2014. Boleh dikosongkan.");
        txtBb.setToolTipText("Berat badan dalam kg, boleh dikosongkan");
        txtTb.setToolTipText("Tinggi badan dalam cm, boleh dikosongkan");
        UI.widths(table, 70, 70, 90, 280, 150, 100, 70, 70);

        btnTambah.addActionListener(e -> run(this::tambah));
        btnUbah.addActionListener(e -> run(this::ubah));
        btnHapus.addActionListener(e -> run(this::hapus));
        btnReset.addActionListener(e -> run(this::resetPassword));
        btnBersih.addActionListener(e -> run(this::bersih));
        btnCari.addActionListener(e -> run(this::load));
        txtCari.addActionListener(e -> run(this::load));
        cbFilter.addActionListener(e -> run(this::load));
        cbKelas.addActionListener(e -> {
            if (selectedNis == null) {
                run(this::saranNoAbsen);
            }
        });
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                run(this::pilih);
            }
        });
        load();
        saranNoAbsen();
    }

    private void run(Runnable r) {
        UI.run(this, r);
    }

    private void load() {
        String q = "%" + txtCari.getText().trim() + "%";
        String kelas = UI.id(cbFilter);
        List<Object[]> rows = new ArrayList<>();
        for (Object[] r : DB.rows("SELECT k.nama_kelas, s.no_absen, s.nis, s.nama, s.tanggal_lahir, s.jenis_kelamin, "
                + "s.berat_badan, s.tinggi_badan FROM siswa s LEFT JOIN kelas k ON k.id_kelas = s.id_kelas "
                + "WHERE (s.nis LIKE ? OR s.nama LIKE ?) AND (? IS NULL OR s.id_kelas = ?) "
                + "ORDER BY k.tingkat, s.id_kelas, s.no_absen, s.nama", q, q, kelas, kelas)) {
            LocalDate tgl = DB.toDate(r[4]);
            r[4] = tgl == null ? "-" : UI.tgl(tgl);
            r[6] = r[6] == null ? "-" : UI.angka(r[6]);
            r[7] = r[7] == null ? "-" : UI.angka(r[7]);
            rows.add(r);
        }
        UI.fill(model, rows);
        lblJumlah.setText("Jumlah: " + rows.size() + " siswa");
    }

    private void pilih() {
        String nis = UI.selected(table, 2);
        if (nis == null) {
            return;
        }
        Object[] r = DB.row("SELECT nis, id_kelas, no_absen, nama, tanggal_lahir, jenis_kelamin, berat_badan, tinggi_badan "
                + "FROM siswa WHERE nis = ?", nis);
        if (r == null) {
            return;
        }
        selectedNis = nis;
        txtNis.setText(DB.str(r[0]));
        txtNis.setEditable(false);
        UI.select(cbKelas, DB.str(r[1]));
        spAbsen.setValue(r[2] == null ? 1 : DB.toInt(r[2]));
        txtNama.setText(DB.str(r[3]));
        LocalDate tgl = DB.toDate(r[4]);
        txtTgl.setText(tgl == null ? "" : tgl.format(DateTimeFormatter.ofPattern("dd-MM-yyyy")));
        UI.select(cbJk, DB.str(r[5]));
        txtBb.setText(r[6] == null ? "" : UI.angka(r[6]));
        txtTb.setText(r[7] == null ? "" : UI.angka(r[7]));
    }

    /** No absen berikutnya di kelas terpilih (untuk siswa baru). */
    private void saranNoAbsen() {
        String kelas = UI.id(cbKelas);
        if (kelas != null) {
            spAbsen.setValue(DB.toInt(DB.value("SELECT IFNULL(MAX(no_absen),0) + 1 FROM siswa WHERE id_kelas = ?", kelas)));
        }
    }

    /** NIS otomatis: tahun angkatan + nomor urut 3 digit, contoh 2026001. */
    private String nisBaru(String idKelas) {
        int tingkat = DB.toInt(DB.value("SELECT tingkat FROM kelas WHERE id_kelas = ?", idKelas));
        int angkatan = Integer.parseInt(Session.tahunAjaran.substring(0, 4)) - (tingkat - 7);
        Object max = DB.value("SELECT MAX(nis) FROM siswa WHERE nis LIKE ?", angkatan + "___");
        int seq = max == null ? 1 : Integer.parseInt(max.toString().substring(4)) + 1;
        return angkatan + String.format("%03d", seq);
    }

    private LocalDate tanggal() {
        String s = txtTgl.getText().trim().replace('/', '-').replace('.', '-');
        if (s.isEmpty()) {
            return null;
        }
        try {
            return LocalDate.parse(s, TGL);
        } catch (DateTimeParseException ex) {
            throw new IllegalArgumentException("Format tanggal lahir salah. Gunakan hari-bulan-tahun, contoh 10-05-2014.");
        }
    }

    private Double angka(JTextField f, String nama) {
        String s = f.getText().trim().toLowerCase().replace("kg", "").replace("cm", "").replace(',', '.').trim();
        if (s.isEmpty()) {
            return null;
        }
        try {
            double d = Double.parseDouble(s);
            if (d <= 0 || d > 250) {
                throw new NumberFormatException();
            }
            return d;
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException(nama + " harus berupa angka, contoh 45 atau 45.5.");
        }
    }

    private void validasi(String nisSendiri) {
        if (txtNama.getText().trim().isEmpty()) {
            throw new IllegalArgumentException("Nama lengkap wajib diisi.");
        }
        if (UI.id(cbKelas) == null) {
            throw new IllegalArgumentException("Data kelas masih kosong. Tambahkan kelas terlebih dahulu.");
        }
        int dobel = DB.toInt(DB.value("SELECT COUNT(*) FROM siswa WHERE id_kelas = ? AND no_absen = ? AND nis <> ?",
                UI.id(cbKelas), spAbsen.getValue(), nisSendiri == null ? "" : nisSendiri));
        if (dobel > 0) {
            throw new IllegalArgumentException("No absen " + spAbsen.getValue() + " sudah dipakai siswa lain di kelas ini.");
        }
    }

    private void tambah() {
        validasi(null);
        LocalDate tgl = tanggal();
        Double bb = angka(txtBb, "BB (kg)");
        Double tb = angka(txtTb, "TB (cm)");
        String nis = txtNis.getText().trim().isEmpty() ? nisBaru(UI.id(cbKelas)) : txtNis.getText().trim();
        if (DB.toInt(DB.value("SELECT COUNT(*) FROM users WHERE username = ?", nis)) > 0) {
            throw new IllegalArgumentException("NIS " + nis + " sudah terdaftar.");
        }
        String nama = txtNama.getText().trim();
        DB.tx(() -> {
            DB.exec("INSERT INTO siswa (nis, id_kelas, no_absen, nama, tanggal_lahir, jenis_kelamin, berat_badan, tinggi_badan) "
                    + "VALUES (?,?,?,?,?,?,?,?)", nis, UI.id(cbKelas), spAbsen.getValue(), nama, tgl, UI.id(cbJk), bb, tb);
            DB.exec("INSERT INTO users (username, password, nama, role, ref_id) VALUES (?,?,?,'siswa',?)",
                    nis, Session.hash(DEFAULT_PASS), nama, nis);
        });
        UI.info(this, "Data siswa berhasil ditambahkan.\nAkun login -> username: " + nis + ", password: " + DEFAULT_PASS);
        bersih();
        load();
    }

    private void ubah() {
        if (selectedNis == null) {
            throw new IllegalArgumentException("Pilih data siswa pada tabel terlebih dahulu.");
        }
        validasi(selectedNis);
        LocalDate tgl = tanggal();
        Double bb = angka(txtBb, "BB (kg)");
        Double tb = angka(txtTb, "TB (cm)");
        String nama = txtNama.getText().trim();
        String nis = selectedNis;
        DB.tx(() -> {
            DB.exec("UPDATE siswa SET id_kelas = ?, no_absen = ?, nama = ?, tanggal_lahir = ?, jenis_kelamin = ?, "
                    + "berat_badan = ?, tinggi_badan = ? WHERE nis = ?", UI.id(cbKelas), spAbsen.getValue(), nama, tgl,
                    UI.id(cbJk), bb, tb, nis);
            DB.exec("UPDATE users SET nama = ? WHERE role = 'siswa' AND ref_id = ?", nama, nis);
        });
        UI.info(this, "Data siswa berhasil diubah.");
        bersih();
        load();
    }

    private void hapus() {
        if (selectedNis == null) {
            throw new IllegalArgumentException("Pilih data siswa pada tabel terlebih dahulu.");
        }
        if (!UI.confirm(this, "Hapus siswa " + txtNama.getText() + "?\nSeluruh nilai, absensi, dan pembayaran SPP siswa ini ikut terhapus.")) {
            return;
        }
        String nis = selectedNis;
        DB.tx(() -> {
            DB.exec("DELETE FROM users WHERE role = 'siswa' AND ref_id = ?", nis);
            DB.exec("DELETE FROM siswa WHERE nis = ?", nis);
        });
        UI.info(this, "Data siswa berhasil dihapus.");
        bersih();
        load();
    }

    private void resetPassword() {
        if (selectedNis == null) {
            throw new IllegalArgumentException("Pilih data siswa pada tabel terlebih dahulu.");
        }
        if (UI.confirm(this, "Reset password siswa " + txtNama.getText() + " menjadi '" + DEFAULT_PASS + "'?")) {
            DB.exec("UPDATE users SET password = ? WHERE role = 'siswa' AND ref_id = ?", Session.hash(DEFAULT_PASS), selectedNis);
            UI.info(this, "Password berhasil direset.");
        }
    }

    private void bersih() {
        selectedNis = null;
        txtNis.setEditable(true);
        for (JTextField t : new JTextField[]{txtNis, txtNama, txtTgl, txtBb, txtTb}) {
            t.setText("");
        }
        table.clearSelection();
        saranNoAbsen();
        txtNama.requestFocus();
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
        lblDataSiswa = new javax.swing.JLabel();
        lblDataSiswa.setText("Data Siswa");
        lblDataSiswa.setFont(new java.awt.Font("Segoe UI", 1, 22));
        lblDataSiswa.setForeground(new java.awt.Color(43, 33, 131));
        jPanel1.add(lblDataSiswa, java.awt.BorderLayout.NORTH);

        lblAkunLoginSiswa = new javax.swing.JLabel();
        lblAkunLoginSiswa.setText("Akun login siswa dibuat otomatis: username = NIS, password awal = siswa123");
        lblAkunLoginSiswa.setForeground(new java.awt.Color(91, 100, 128));
        jPanel1.add(lblAkunLoginSiswa, java.awt.BorderLayout.CENTER);

        add(jPanel1, java.awt.BorderLayout.NORTH);

        jPanel2 = new javax.swing.JPanel();
        jPanel2.setOpaque(false);
        jPanel2.setLayout(new java.awt.BorderLayout(14, 14));
        jPanel3 = new javax.swing.JPanel();
        jPanel3.setBorder(javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(221, 225, 240), 1, true), javax.swing.BorderFactory.createEmptyBorder(12, 14, 12, 14)));
        jPanel3.setLayout(new java.awt.BorderLayout(0, 10));
        lblFormSiswa = new javax.swing.JLabel();
        lblFormSiswa.setText("Form Siswa");
        lblFormSiswa.setFont(new java.awt.Font("Segoe UI", 1, 15));
        lblFormSiswa.setForeground(new java.awt.Color(43, 33, 131));
        jPanel3.add(lblFormSiswa, java.awt.BorderLayout.NORTH);

        jPanel4 = new javax.swing.JPanel();
        jPanel4.setOpaque(false);
        jPanel4.setLayout(new java.awt.BorderLayout(0, 0));
        jPanel5 = new javax.swing.JPanel();
        jPanel5.setOpaque(false);
        jPanel5.setLayout(new java.awt.GridBagLayout());
        lblKelas = new javax.swing.JLabel();
        lblKelas.setText("Kelas");
        lblKelas.setForeground(new java.awt.Color(27, 27, 58));
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.anchor = 17;
        gridBagConstraints.insets = new java.awt.Insets(4, 4, 4, 12);
        jPanel5.add(lblKelas, gridBagConstraints);

        cbKelas = UI.combo();
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.fill = 2;
        gridBagConstraints.anchor = 17;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(4, 4, 4, 12);
        jPanel5.add(cbKelas, gridBagConstraints);

        lblNoAbsen = new javax.swing.JLabel();
        lblNoAbsen.setText("No Absen");
        lblNoAbsen.setForeground(new java.awt.Color(27, 27, 58));
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 2;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.anchor = 17;
        gridBagConstraints.insets = new java.awt.Insets(4, 4, 4, 12);
        jPanel5.add(lblNoAbsen, gridBagConstraints);

        spAbsen = new JSpinner(new SpinnerNumberModel(1, 1, 99, 1));
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 3;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.fill = 2;
        gridBagConstraints.anchor = 17;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(4, 4, 4, 12);
        jPanel5.add(spAbsen, gridBagConstraints);

        lblNis = new javax.swing.JLabel();
        lblNis.setText("NIS");
        lblNis.setForeground(new java.awt.Color(27, 27, 58));
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 4;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.anchor = 17;
        gridBagConstraints.insets = new java.awt.Insets(4, 4, 4, 12);
        jPanel5.add(lblNis, gridBagConstraints);

        txtNis = new javax.swing.JTextField();
        txtNis.setColumns(16);
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 5;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.fill = 2;
        gridBagConstraints.anchor = 17;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(4, 4, 4, 12);
        jPanel5.add(txtNis, gridBagConstraints);

        lblNamaLengkap = new javax.swing.JLabel();
        lblNamaLengkap.setText("Nama Lengkap");
        lblNamaLengkap.setForeground(new java.awt.Color(27, 27, 58));
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.anchor = 17;
        gridBagConstraints.insets = new java.awt.Insets(4, 4, 4, 12);
        jPanel5.add(lblNamaLengkap, gridBagConstraints);

        txtNama = new javax.swing.JTextField();
        txtNama.setColumns(16);
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.fill = 2;
        gridBagConstraints.anchor = 17;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(4, 4, 4, 12);
        jPanel5.add(txtNama, gridBagConstraints);

        lblTglLahirDd = new javax.swing.JLabel();
        lblTglLahirDd.setText("Tgl Lahir (dd-mm-yyyy)");
        lblTglLahirDd.setForeground(new java.awt.Color(27, 27, 58));
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 2;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.anchor = 17;
        gridBagConstraints.insets = new java.awt.Insets(4, 4, 4, 12);
        jPanel5.add(lblTglLahirDd, gridBagConstraints);

        txtTgl = new javax.swing.JTextField();
        txtTgl.setColumns(16);
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 3;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.fill = 2;
        gridBagConstraints.anchor = 17;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(4, 4, 4, 12);
        jPanel5.add(txtTgl, gridBagConstraints);

        lblJenisKelamin = new javax.swing.JLabel();
        lblJenisKelamin.setText("Jenis Kelamin");
        lblJenisKelamin.setForeground(new java.awt.Color(27, 27, 58));
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 4;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.anchor = 17;
        gridBagConstraints.insets = new java.awt.Insets(4, 4, 4, 12);
        jPanel5.add(lblJenisKelamin, gridBagConstraints);

        cbJk = UI.comboOf("L", "L - Laki-laki", "P", "P - Perempuan");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 5;
        gridBagConstraints.gridy = 1;
        gridBagConstraints.fill = 2;
        gridBagConstraints.anchor = 17;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(4, 4, 4, 12);
        jPanel5.add(cbJk, gridBagConstraints);

        lblBbKg = new javax.swing.JLabel();
        lblBbKg.setText("BB (kg)");
        lblBbKg.setForeground(new java.awt.Color(27, 27, 58));
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 2;
        gridBagConstraints.anchor = 17;
        gridBagConstraints.insets = new java.awt.Insets(4, 4, 4, 12);
        jPanel5.add(lblBbKg, gridBagConstraints);

        txtBb = new javax.swing.JTextField();
        txtBb.setColumns(16);
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 2;
        gridBagConstraints.fill = 2;
        gridBagConstraints.anchor = 17;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(4, 4, 4, 12);
        jPanel5.add(txtBb, gridBagConstraints);

        lblTbCm = new javax.swing.JLabel();
        lblTbCm.setText("TB (cm)");
        lblTbCm.setForeground(new java.awt.Color(27, 27, 58));
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 2;
        gridBagConstraints.gridy = 2;
        gridBagConstraints.anchor = 17;
        gridBagConstraints.insets = new java.awt.Insets(4, 4, 4, 12);
        jPanel5.add(lblTbCm, gridBagConstraints);

        txtTb = new javax.swing.JTextField();
        txtTb.setColumns(16);
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 3;
        gridBagConstraints.gridy = 2;
        gridBagConstraints.fill = 2;
        gridBagConstraints.anchor = 17;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(4, 4, 4, 12);
        jPanel5.add(txtTb, gridBagConstraints);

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

        lblNisKosongDibuat = new javax.swing.JLabel();
        lblNisKosongDibuat.setText("NIS kosong = dibuat otomatis.  Tanggal lahir, BB, dan TB boleh menyusul.");
        lblNisKosongDibuat.setForeground(new java.awt.Color(91, 100, 128));
        jPanel6.add(lblNisKosongDibuat);

        jPanel4.add(jPanel6, java.awt.BorderLayout.SOUTH);

        jPanel3.add(jPanel4, java.awt.BorderLayout.CENTER);

        jPanel2.add(jPanel3, java.awt.BorderLayout.NORTH);

        jPanel7 = new javax.swing.JPanel();
        jPanel7.setBorder(javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(221, 225, 240), 1, true), javax.swing.BorderFactory.createEmptyBorder(12, 14, 12, 14)));
        jPanel7.setLayout(new java.awt.BorderLayout(0, 10));
        lblDaftarSiswa = new javax.swing.JLabel();
        lblDaftarSiswa.setText("Daftar Siswa");
        lblDaftarSiswa.setFont(new java.awt.Font("Segoe UI", 1, 15));
        lblDaftarSiswa.setForeground(new java.awt.Color(43, 33, 131));
        jPanel7.add(lblDaftarSiswa, java.awt.BorderLayout.NORTH);

        jPanel8 = new javax.swing.JPanel();
        jPanel8.setOpaque(false);
        jPanel8.setLayout(new java.awt.BorderLayout(0, 8));
        jPanel9 = new javax.swing.JPanel();
        jPanel9.setLayout(new java.awt.BorderLayout(0, 0));
        jPanel10 = new javax.swing.JPanel();
        jPanel10.setOpaque(false);
        jPanel10.setLayout(new java.awt.FlowLayout(0, 8, 4));
        lblKelas2 = new javax.swing.JLabel();
        lblKelas2.setText("Kelas:");
        jPanel10.add(lblKelas2);

        cbFilter = UI.combo();
        jPanel10.add(cbFilter);

        lblCariNisNama = new javax.swing.JLabel();
        lblCariNisNama.setText("Cari NIS / Nama:");
        jPanel10.add(lblCariNisNama);

        txtCari = new javax.swing.JTextField();
        txtCari.setColumns(16);
        jPanel10.add(txtCari);

        btnCari = new akademik.util.FlatButton();
        btnCari.setText("Cari");
        btnCari.setColor(new java.awt.Color(3, 105, 161));
        jPanel10.add(btnCari);

        jPanel9.add(jPanel10, java.awt.BorderLayout.WEST);

        jPanel11 = new javax.swing.JPanel();
        jPanel11.setOpaque(false);
        jPanel11.setLayout(new java.awt.FlowLayout(2, 8, 4));
        lblJumlah = new javax.swing.JLabel();
        lblJumlah.setText("Jumlah: 0 siswa");
        lblJumlah.setFont(new java.awt.Font("Segoe UI", 1, 13));
        jPanel11.add(lblJumlah);

        jPanel9.add(jPanel11, java.awt.BorderLayout.EAST);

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
    private javax.swing.JComboBox<akademik.util.UI.Item> cbFilter;
    private javax.swing.JComboBox<akademik.util.UI.Item> cbJk;
    private javax.swing.JComboBox<akademik.util.UI.Item> cbKelas;
    private javax.swing.JPanel jPanel1;
    private javax.swing.JPanel jPanel10;
    private javax.swing.JPanel jPanel11;
    private javax.swing.JPanel jPanel2;
    private javax.swing.JPanel jPanel3;
    private javax.swing.JPanel jPanel4;
    private javax.swing.JPanel jPanel5;
    private javax.swing.JPanel jPanel6;
    private javax.swing.JPanel jPanel7;
    private javax.swing.JPanel jPanel8;
    private javax.swing.JPanel jPanel9;
    private javax.swing.JScrollPane jScrollPane1;
    private javax.swing.JLabel lblAkunLoginSiswa;
    private javax.swing.JLabel lblBbKg;
    private javax.swing.JLabel lblCariNisNama;
    private javax.swing.JLabel lblDaftarSiswa;
    private javax.swing.JLabel lblDataSiswa;
    private javax.swing.JLabel lblFormSiswa;
    private javax.swing.JLabel lblJenisKelamin;
    private javax.swing.JLabel lblJumlah;
    private javax.swing.JLabel lblKelas;
    private javax.swing.JLabel lblKelas2;
    private javax.swing.JLabel lblNamaLengkap;
    private javax.swing.JLabel lblNis;
    private javax.swing.JLabel lblNisKosongDibuat;
    private javax.swing.JLabel lblNoAbsen;
    private javax.swing.JLabel lblTbCm;
    private javax.swing.JLabel lblTglLahirDd;
    private javax.swing.JSpinner spAbsen;
    private javax.swing.JTable table;
    private javax.swing.JTextField txtBb;
    private javax.swing.JTextField txtCari;
    private javax.swing.JTextField txtNama;
    private javax.swing.JTextField txtNis;
    private javax.swing.JTextField txtTb;
    private javax.swing.JTextField txtTgl;
    // End of variables declaration//GEN-END:variables
}

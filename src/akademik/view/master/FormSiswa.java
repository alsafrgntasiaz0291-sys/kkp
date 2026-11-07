package akademik.view.master;

import akademik.config.DB;
import akademik.config.Session;
import akademik.util.UI;
import akademik.util.UI.Item;
import akademik.view.BasePanel;
import java.awt.BorderLayout;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JButton;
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
public class FormSiswa extends BasePanel {

    public static final String DEFAULT_PASS = "siswa123";
    private static final DateTimeFormatter TGL = DateTimeFormatter.ofPattern("d-M-yyyy");

    private final JComboBox<Item> cbKelas = UI.combo();
    private final JSpinner spAbsen = new JSpinner(new SpinnerNumberModel(1, 1, 99, 1));
    private final JTextField txtNis = UI.field();
    private final JTextField txtNama = UI.field();
    private final JTextField txtTgl = UI.field();
    private final JComboBox<Item> cbJk = UI.comboOf("L", "L - Laki-laki", "P", "P - Perempuan");
    private final JTextField txtBb = UI.field();
    private final JTextField txtTb = UI.field();
    private final JTextField txtCari = UI.field();
    private final JComboBox<Item> cbFilter = UI.combo();
    private final JLabel lblJumlah = new JLabel();
    private final DefaultTableModel model = UI.model("Kelas", "No Absen", "NIS", "Nama Lengkap", "Tanggal Lahir",
            "Jenis Kelamin", "BB (kg)", "TB (cm)");
    private final JTable table = UI.table(model);
    private String selectedNis;

    public FormSiswa() {
        super("Data Siswa", "Akun login siswa dibuat otomatis: username = NIS, password awal = " + DEFAULT_PASS);
        String sqlKelas = "SELECT id_kelas, nama_kelas FROM kelas ORDER BY tingkat, id_kelas";
        UI.loadCombo(cbKelas, null, sqlKelas);
        UI.loadCombo(cbFilter, "Semua Kelas", sqlKelas);
        txtNis.setToolTipText("Kosongkan untuk dibuat otomatis");
        txtTgl.setToolTipText("Format: hari-bulan-tahun, contoh 10-05-2014. Boleh dikosongkan.");
        txtBb.setToolTipText("Berat badan dalam kg, boleh dikosongkan");
        txtTb.setToolTipText("Tinggi badan dalam cm, boleh dikosongkan");

        JPanel form = UI.form(3, "Kelas", cbKelas, "No Absen", spAbsen, "NIS", txtNis,
                "Nama Lengkap", txtNama, "Tgl Lahir (dd-mm-yyyy)", txtTgl, "Jenis Kelamin", cbJk,
                "BB (kg)", txtBb, "TB (cm)", txtTb);
        JButton bTambah = UI.button("Tambah", UI.SUCCESS);
        JButton bUbah = UI.button("Ubah", UI.PRIMARY);
        JButton bHapus = UI.button("Hapus", UI.DANGER);
        JButton bReset = UI.button("Reset Password", UI.WARNING);
        JButton bBersih = UI.button("Bersihkan", UI.GRAY);
        JLabel hint = new JLabel("NIS kosong = dibuat otomatis.  Tanggal lahir, BB, dan TB boleh menyusul.");
        hint.setForeground(UI.GRAY);
        JPanel top = new JPanel(new BorderLayout());
        top.add(form, BorderLayout.CENTER);
        top.add(UI.row(bTambah, bUbah, bHapus, bReset, bBersih, hint), BorderLayout.SOUTH);
        body.add(UI.card("Form Siswa", top), BorderLayout.NORTH);

        JButton bCari = UI.button("Cari", UI.INFO);
        JPanel list = new JPanel(new BorderLayout(0, 8));
        JPanel tools = new JPanel(new BorderLayout());
        tools.add(UI.row(new JLabel("Kelas:"), cbFilter, new JLabel("Cari NIS / Nama:"), txtCari, bCari), BorderLayout.WEST);
        lblJumlah.setFont(UI.BOLD);
        tools.add(UI.rowRight(lblJumlah), BorderLayout.EAST);
        list.add(tools, BorderLayout.NORTH);
        list.add(UI.scroll(table), BorderLayout.CENTER);
        body.add(UI.card("Daftar Siswa", list), BorderLayout.CENTER);
        UI.widths(table, 70, 70, 90, 280, 150, 100, 70, 70);

        bTambah.addActionListener(e -> run(this::tambah));
        bUbah.addActionListener(e -> run(this::ubah));
        bHapus.addActionListener(e -> run(this::hapus));
        bReset.addActionListener(e -> run(this::resetPassword));
        bBersih.addActionListener(e -> run(this::bersih));
        bCari.addActionListener(e -> run(this::load));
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
}

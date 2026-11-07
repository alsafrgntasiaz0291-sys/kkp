package akademik.view.master;

import akademik.config.DB;
import akademik.config.Session;
import akademik.util.UI;
import akademik.util.UI.Item;
import akademik.view.BasePanel;
import java.awt.BorderLayout;
import java.time.LocalDate;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;

/**
 * FORM DATA SISWA (Admin) - tambah, ubah, hapus, cari siswa + pembuatan akun login siswa.
 */
public class FormSiswa extends BasePanel {

    public static final String DEFAULT_PASS = "siswa123";

    private final JTextField txtNis = UI.field();
    private final JTextField txtNama = UI.field();
    private final JTextField txtTempat = UI.field();
    private final JTextField txtOrtu = UI.field();
    private final JTextField txtHp = UI.field();
    private final JTextField txtCari = UI.field();
    private final JTextArea txtAlamat = UI.area(2);
    private final JSpinner spTgl = UI.dateSpinner();
    private final JComboBox<Item> cbJk = UI.comboOf("L", "Laki-laki", "P", "Perempuan");
    private final JComboBox<Item> cbKelas = UI.combo();
    private final JComboBox<Item> cbFilter = UI.combo();
    private final DefaultTableModel model = UI.model("NIS", "Nama Siswa", "L/P", "Tempat, Tgl Lahir", "Kelas",
            "Orang Tua/Wali", "No. HP");
    private final JTable table = UI.table(model);
    private String selectedNis;

    public FormSiswa() {
        super("Data Siswa", "Akun login siswa dibuat otomatis: username = NIS, password awal = " + DEFAULT_PASS);
        String sqlKelas = "SELECT id_kelas, nama_kelas FROM kelas ORDER BY tingkat, id_kelas";
        UI.loadCombo(cbKelas, null, sqlKelas);
        UI.loadCombo(cbFilter, "Semua Kelas", sqlKelas);
        UI.setDate(spTgl, LocalDate.of(2013, 1, 1));

        JPanel form = UI.form(3, "NIS", txtNis, "Nama Lengkap", txtNama, "Jenis Kelamin", cbJk,
                "Kelas", cbKelas, "Tempat Lahir", txtTempat, "Tanggal Lahir", spTgl,
                "Orang Tua/Wali", txtOrtu, "No. HP", txtHp, "Alamat", new JScrollPane(txtAlamat));
        JButton bTambah = UI.button("Tambah", UI.SUCCESS);
        JButton bUbah = UI.button("Ubah", UI.PRIMARY);
        JButton bHapus = UI.button("Hapus", UI.DANGER);
        JButton bReset = UI.button("Reset Password", UI.WARNING);
        JButton bBersih = UI.button("Bersihkan", UI.GRAY);
        JPanel top = new JPanel(new BorderLayout());
        top.add(form, BorderLayout.CENTER);
        top.add(UI.row(bTambah, bUbah, bHapus, bReset, bBersih), BorderLayout.SOUTH);
        body.add(UI.card("Form Siswa", top), BorderLayout.NORTH);

        JButton bCari = UI.button("Cari", UI.INFO);
        JPanel list = new JPanel(new BorderLayout(0, 8));
        list.add(UI.row(new JLabel("Cari NIS / Nama:"), txtCari, new JLabel("Kelas:"), cbFilter, bCari), BorderLayout.NORTH);
        list.add(UI.scroll(table), BorderLayout.CENTER);
        body.add(UI.card("Daftar Siswa", list), BorderLayout.CENTER);
        UI.widths(table, 90, 200, 40, 200, 80, 180, 120);

        bTambah.addActionListener(e -> run(this::tambah));
        bUbah.addActionListener(e -> run(this::ubah));
        bHapus.addActionListener(e -> run(this::hapus));
        bReset.addActionListener(e -> run(this::resetPassword));
        bBersih.addActionListener(e -> bersih());
        bCari.addActionListener(e -> run(this::load));
        txtCari.addActionListener(e -> run(this::load));
        cbFilter.addActionListener(e -> run(this::load));
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                run(this::pilih);
            }
        });
        load();
    }

    private void load() {
        String q = "%" + txtCari.getText().trim() + "%";
        String kelas = UI.id(cbFilter);
        UI.fill(model, DB.rows("SELECT s.nis, s.nama, s.jenis_kelamin, "
                + "CONCAT(IFNULL(s.tempat_lahir,'-'), ', ', IFNULL(DATE_FORMAT(s.tanggal_lahir,'%d-%m-%Y'),'-')), "
                + "k.nama_kelas, s.nama_ortu, s.no_hp FROM siswa s LEFT JOIN kelas k ON k.id_kelas = s.id_kelas "
                + "WHERE (s.nis LIKE ? OR s.nama LIKE ?) AND (? IS NULL OR s.id_kelas = ?) ORDER BY k.tingkat, s.id_kelas, s.nama",
                q, q, kelas, kelas));
    }

    private void pilih() {
        String nis = UI.selected(table, 0);
        if (nis == null) {
            return;
        }
        Object[] r = DB.row("SELECT nis, nama, jenis_kelamin, tempat_lahir, tanggal_lahir, id_kelas, nama_ortu, no_hp, alamat "
                + "FROM siswa WHERE nis = ?", nis);
        if (r == null) {
            return;
        }
        selectedNis = nis;
        txtNis.setText(DB.str(r[0]));
        txtNis.setEditable(false);
        txtNama.setText(DB.str(r[1]));
        UI.select(cbJk, DB.str(r[2]));
        txtTempat.setText(DB.str(r[3]));
        UI.setDate(spTgl, r[4] == null ? LocalDate.of(2013, 1, 1) : DB.toDate(r[4]));
        UI.select(cbKelas, DB.str(r[5]));
        txtOrtu.setText(DB.str(r[6]));
        txtHp.setText(DB.str(r[7]));
        txtAlamat.setText(DB.str(r[8]));
    }

    private void validasi() {
        if (txtNis.getText().trim().isEmpty() || txtNama.getText().trim().isEmpty()) {
            throw new IllegalArgumentException("NIS dan Nama wajib diisi.");
        }
        if (UI.id(cbKelas) == null) {
            throw new IllegalArgumentException("Data kelas masih kosong. Tambahkan kelas terlebih dahulu.");
        }
    }

    private void tambah() {
        validasi();
        String nis = txtNis.getText().trim();
        if (DB.toInt(DB.value("SELECT COUNT(*) FROM users WHERE username = ?", nis)) > 0) {
            throw new IllegalArgumentException("NIS " + nis + " sudah terdaftar.");
        }
        DB.tx(() -> {
            DB.exec("INSERT INTO siswa (nis, nama, jenis_kelamin, tempat_lahir, tanggal_lahir, id_kelas, nama_ortu, no_hp, alamat) "
                    + "VALUES (?,?,?,?,?,?,?,?,?)", nis, txtNama.getText().trim(), UI.id(cbJk), txtTempat.getText().trim(),
                    UI.getDate(spTgl), UI.id(cbKelas), txtOrtu.getText().trim(), txtHp.getText().trim(), txtAlamat.getText().trim());
            DB.exec("INSERT INTO users (username, password, nama, role, ref_id) VALUES (?,?,?,'siswa',?)",
                    nis, Session.hash(DEFAULT_PASS), txtNama.getText().trim(), nis);
        });
        UI.info(this, "Data siswa berhasil ditambahkan.\nAkun login -> username: " + nis + ", password: " + DEFAULT_PASS);
        bersih();
        load();
    }

    private void ubah() {
        if (selectedNis == null) {
            throw new IllegalArgumentException("Pilih data siswa pada tabel terlebih dahulu.");
        }
        validasi();
        DB.tx(() -> {
            DB.exec("UPDATE siswa SET nama = ?, jenis_kelamin = ?, tempat_lahir = ?, tanggal_lahir = ?, id_kelas = ?, "
                    + "nama_ortu = ?, no_hp = ?, alamat = ? WHERE nis = ?", txtNama.getText().trim(), UI.id(cbJk),
                    txtTempat.getText().trim(), UI.getDate(spTgl), UI.id(cbKelas), txtOrtu.getText().trim(),
                    txtHp.getText().trim(), txtAlamat.getText().trim(), selectedNis);
            DB.exec("UPDATE users SET nama = ? WHERE role = 'siswa' AND ref_id = ?", txtNama.getText().trim(), selectedNis);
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
        DB.tx(() -> {
            DB.exec("DELETE FROM users WHERE role = 'siswa' AND ref_id = ?", selectedNis);
            DB.exec("DELETE FROM siswa WHERE nis = ?", selectedNis);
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
        for (JTextField t : new JTextField[]{txtNis, txtNama, txtTempat, txtOrtu, txtHp}) {
            t.setText("");
        }
        txtAlamat.setText("");
        UI.setDate(spTgl, LocalDate.of(2013, 1, 1));
        table.clearSelection();
        txtNis.requestFocus();
    }
}

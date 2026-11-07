package akademik.view.master;

import akademik.config.DB;
import akademik.config.Session;
import akademik.util.UI;
import akademik.util.UI.Item;
import akademik.view.BasePanel;
import java.awt.BorderLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;

/**
 * FORM DATA GURU (Admin) - CRUD guru + akun login guru.
 */
public class FormGuru extends BasePanel {

    public static final String DEFAULT_PASS = "guru123";

    private final JTextField txtNip = UI.field();
    private final JTextField txtNama = UI.field();
    private final JTextField txtHp = UI.field();
    private final JTextField txtAlamat = UI.field();
    private final JTextField txtCari = UI.field();
    private final JComboBox<Item> cbJk = UI.comboOf("L", "Laki-laki", "P", "Perempuan");
    private final JComboBox<Item> cbMapel = UI.combo();
    private final DefaultTableModel model = UI.model("NIP / ID", "Nama Guru", "L/P", "Mata Pelajaran", "No. HP",
            "Alamat", "Wali Kelas");
    private final JTable table = UI.table(model);
    private String selectedNip;

    public FormGuru() {
        super("Data Guru", "Akun login guru dibuat otomatis: username = NIP, password awal = " + DEFAULT_PASS);
        UI.loadCombo(cbMapel, "- Belum ditentukan -", "SELECT kode_mapel, nama_mapel FROM mapel ORDER BY no_urut");

        JPanel form = UI.form(3, "NIP / ID Guru", txtNip, "Nama Lengkap", txtNama, "Jenis Kelamin", cbJk,
                "Mata Pelajaran", cbMapel, "No. HP", txtHp, "Alamat", txtAlamat);
        JButton bTambah = UI.button("Tambah", UI.SUCCESS);
        JButton bUbah = UI.button("Ubah", UI.PRIMARY);
        JButton bHapus = UI.button("Hapus", UI.DANGER);
        JButton bReset = UI.button("Reset Password", UI.WARNING);
        JButton bBersih = UI.button("Bersihkan", UI.GRAY);
        JPanel top = new JPanel(new BorderLayout());
        top.add(form, BorderLayout.CENTER);
        top.add(UI.row(bTambah, bUbah, bHapus, bReset, bBersih), BorderLayout.SOUTH);
        body.add(UI.card("Form Guru", top), BorderLayout.NORTH);

        JButton bCari = UI.button("Cari", UI.INFO);
        JPanel list = new JPanel(new BorderLayout(0, 8));
        list.add(UI.row(new JLabel("Cari NIP / Nama:"), txtCari, bCari), BorderLayout.NORTH);
        list.add(UI.scroll(table), BorderLayout.CENTER);
        body.add(UI.card("Daftar Guru", list), BorderLayout.CENTER);
        UI.widths(table, 90, 200, 40, 180, 120, 160, 90);

        bTambah.addActionListener(e -> run(this::tambah));
        bUbah.addActionListener(e -> run(this::ubah));
        bHapus.addActionListener(e -> run(this::hapus));
        bReset.addActionListener(e -> run(this::resetPassword));
        bBersih.addActionListener(e -> bersih());
        bCari.addActionListener(e -> run(this::load));
        txtCari.addActionListener(e -> run(this::load));
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                run(this::pilih);
            }
        });
        load();
    }

    private void load() {
        String q = "%" + txtCari.getText().trim() + "%";
        UI.fill(model, DB.rows("SELECT g.nip, g.nama, g.jenis_kelamin, IFNULL(m.nama_mapel,'-'), g.no_hp, g.alamat, "
                + "IFNULL((SELECT GROUP_CONCAT(k.nama_kelas) FROM kelas k WHERE k.nip_wali = g.nip),'-') "
                + "FROM guru g LEFT JOIN mapel m ON m.kode_mapel = g.kode_mapel "
                + "WHERE g.nip LIKE ? OR g.nama LIKE ? ORDER BY g.nip", q, q));
    }

    private void pilih() {
        String nip = UI.selected(table, 0);
        if (nip == null) {
            return;
        }
        Object[] r = DB.row("SELECT nip, nama, jenis_kelamin, kode_mapel, no_hp, alamat FROM guru WHERE nip = ?", nip);
        if (r == null) {
            return;
        }
        selectedNip = nip;
        txtNip.setText(DB.str(r[0]));
        txtNip.setEditable(false);
        txtNama.setText(DB.str(r[1]));
        UI.select(cbJk, DB.str(r[2]));
        UI.select(cbMapel, r[3] == null ? null : r[3].toString());
        txtHp.setText(DB.str(r[4]));
        txtAlamat.setText(DB.str(r[5]));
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
            DB.exec("INSERT INTO guru (nip, nama, jenis_kelamin, kode_mapel, no_hp, alamat) VALUES (?,?,?,?,?,?)",
                    nip, txtNama.getText().trim(), UI.id(cbJk), UI.id(cbMapel), txtHp.getText().trim(), txtAlamat.getText().trim());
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
            DB.exec("UPDATE guru SET nama = ?, jenis_kelamin = ?, kode_mapel = ?, no_hp = ?, alamat = ? WHERE nip = ?",
                    txtNama.getText().trim(), UI.id(cbJk), UI.id(cbMapel), txtHp.getText().trim(), txtAlamat.getText().trim(),
                    selectedNip);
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
        for (JTextField t : new JTextField[]{txtNip, txtNama, txtHp, txtAlamat}) {
            t.setText("");
        }
        cbMapel.setSelectedIndex(0);
        table.clearSelection();
    }
}

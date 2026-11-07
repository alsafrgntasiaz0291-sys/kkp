package akademik.view.master;

import akademik.config.DB;
import akademik.util.UI;
import akademik.util.UI.Item;
import akademik.view.BasePanel;
import java.awt.BorderLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;

/**
 * FORM DATA KELAS (Admin) - CRUD kelas dan penentuan wali kelas.
 */
public class FormKelas extends BasePanel {

    private final JTextField txtId = UI.field();
    private final JTextField txtNama = UI.field();
    private final JComboBox<Item> cbTingkat = UI.comboOf("7", "Kelas 7", "8", "Kelas 8", "9", "Kelas 9");
    private final JComboBox<Item> cbWali = UI.combo();
    private final DefaultTableModel model = UI.model("Kode Kelas", "Nama Kelas", "Tingkat", "Wali Kelas", "Jumlah Siswa");
    private final JTable table = UI.table(model);
    private String selectedId;

    public FormKelas() {
        super("Data Kelas", "Kelola rombongan belajar dan wali kelas");
        UI.loadCombo(cbWali, "- Belum ada -", "SELECT nip, CONCAT(nama, ' (', nip, ')') FROM guru ORDER BY nama");

        JPanel form = UI.form(2, "Kode Kelas (contoh: 7A)", txtId, "Nama Kelas (contoh: VII A)", txtNama,
                "Tingkat", cbTingkat, "Wali Kelas", cbWali);
        JButton bTambah = UI.button("Tambah", UI.SUCCESS);
        JButton bUbah = UI.button("Ubah", UI.PRIMARY);
        JButton bHapus = UI.button("Hapus", UI.DANGER);
        JButton bBersih = UI.button("Bersihkan", UI.GRAY);
        JPanel top = new JPanel(new BorderLayout());
        top.add(form, BorderLayout.CENTER);
        top.add(UI.row(bTambah, bUbah, bHapus, bBersih), BorderLayout.SOUTH);
        body.add(UI.card("Form Kelas", top), BorderLayout.NORTH);
        body.add(UI.card("Daftar Kelas", UI.scroll(table)), BorderLayout.CENTER);

        bTambah.addActionListener(e -> run(this::tambah));
        bUbah.addActionListener(e -> run(this::ubah));
        bHapus.addActionListener(e -> run(this::hapus));
        bBersih.addActionListener(e -> bersih());
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                run(this::pilih);
            }
        });
        load();
    }

    private void load() {
        UI.fill(model, DB.rows("SELECT k.id_kelas, k.nama_kelas, k.tingkat, IFNULL(g.nama,'-'), "
                + "(SELECT COUNT(*) FROM siswa s WHERE s.id_kelas = k.id_kelas) "
                + "FROM kelas k LEFT JOIN guru g ON g.nip = k.nip_wali ORDER BY k.tingkat, k.id_kelas"));
    }

    private void pilih() {
        String id = UI.selected(table, 0);
        if (id == null) {
            return;
        }
        Object[] r = DB.row("SELECT id_kelas, nama_kelas, tingkat, nip_wali FROM kelas WHERE id_kelas = ?", id);
        if (r == null) {
            return;
        }
        selectedId = id;
        txtId.setText(DB.str(r[0]));
        txtId.setEditable(false);
        txtNama.setText(DB.str(r[1]));
        UI.select(cbTingkat, DB.str(r[2]));
        UI.select(cbWali, r[3] == null ? null : r[3].toString());
    }

    private void validasi() {
        if (txtId.getText().trim().isEmpty() || txtNama.getText().trim().isEmpty()) {
            throw new IllegalArgumentException("Kode dan nama kelas wajib diisi.");
        }
    }

    private void tambah() {
        validasi();
        DB.exec("INSERT INTO kelas (id_kelas, nama_kelas, tingkat, nip_wali) VALUES (?,?,?,?)",
                txtId.getText().trim().toUpperCase(), txtNama.getText().trim(), UI.id(cbTingkat), UI.id(cbWali));
        UI.info(this, "Data kelas berhasil ditambahkan.");
        bersih();
        load();
    }

    private void ubah() {
        if (selectedId == null) {
            throw new IllegalArgumentException("Pilih data kelas pada tabel terlebih dahulu.");
        }
        validasi();
        DB.exec("UPDATE kelas SET nama_kelas = ?, tingkat = ?, nip_wali = ? WHERE id_kelas = ?",
                txtNama.getText().trim(), UI.id(cbTingkat), UI.id(cbWali), selectedId);
        UI.info(this, "Data kelas berhasil diubah.");
        bersih();
        load();
    }

    private void hapus() {
        if (selectedId == null) {
            throw new IllegalArgumentException("Pilih data kelas pada tabel terlebih dahulu.");
        }
        if (UI.confirm(this, "Hapus kelas " + txtNama.getText() + "?\n(Kelas yang masih memiliki siswa tidak dapat dihapus.)")) {
            DB.exec("DELETE FROM kelas WHERE id_kelas = ?", selectedId);
            UI.info(this, "Data kelas berhasil dihapus.");
            bersih();
            load();
        }
    }

    private void bersih() {
        selectedId = null;
        txtId.setEditable(true);
        txtId.setText("");
        txtNama.setText("");
        cbWali.setSelectedIndex(0);
        table.clearSelection();
    }
}

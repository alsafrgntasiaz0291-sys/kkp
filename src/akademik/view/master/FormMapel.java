package akademik.view.master;

import akademik.config.DB;
import akademik.util.UI;
import akademik.view.BasePanel;
import java.awt.BorderLayout;
import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import javax.swing.table.DefaultTableModel;

/**
 * FORM DATA MATA PELAJARAN (Admin) - CRUD mapel dan KKM.
 */
public class FormMapel extends BasePanel {

    private final JTextField txtKode = UI.field();
    private final JTextField txtNama = UI.field();
    private final JSpinner spKkm = new JSpinner(new SpinnerNumberModel(75, 0, 100, 1));
    private final JSpinner spUrut = new JSpinner(new SpinnerNumberModel(1, 1, 50, 1));
    private final DefaultTableModel model = UI.model("Kode", "Mata Pelajaran", "KKM", "No. Urut Raport", "Guru Pengampu");
    private final JTable table = UI.table(model);
    private String selectedKode;

    public FormMapel() {
        super("Data Mata Pelajaran", "KKM = Kriteria Ketuntasan Minimal; No. urut menentukan urutan di raport");
        JPanel form = UI.form(2, "Kode Mapel", txtKode, "Nama Mata Pelajaran", txtNama, "KKM", spKkm, "No. Urut Raport", spUrut);
        JButton bTambah = UI.button("Tambah", UI.SUCCESS);
        JButton bUbah = UI.button("Ubah", UI.PRIMARY);
        JButton bHapus = UI.button("Hapus", UI.DANGER);
        JButton bBersih = UI.button("Bersihkan", UI.GRAY);
        JPanel top = new JPanel(new BorderLayout());
        top.add(form, BorderLayout.CENTER);
        top.add(UI.row(bTambah, bUbah, bHapus, bBersih), BorderLayout.SOUTH);
        body.add(UI.card("Form Mata Pelajaran", top), BorderLayout.NORTH);
        body.add(UI.card("Daftar Mata Pelajaran", UI.scroll(table)), BorderLayout.CENTER);
        UI.widths(table, 80, 260, 60, 110, 300);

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
        UI.fill(model, DB.rows("SELECT m.kode_mapel, m.nama_mapel, m.kkm, m.no_urut, "
                + "IFNULL((SELECT " + DB.groupConcat("g.nama", ", ") + " FROM guru g WHERE g.kode_mapel = m.kode_mapel),'-') "
                + "FROM mapel m ORDER BY m.no_urut, m.kode_mapel"));
    }

    private void pilih() {
        String kode = UI.selected(table, 0);
        if (kode == null) {
            return;
        }
        Object[] r = DB.row("SELECT kode_mapel, nama_mapel, kkm, no_urut FROM mapel WHERE kode_mapel = ?", kode);
        if (r == null) {
            return;
        }
        selectedKode = kode;
        txtKode.setText(DB.str(r[0]));
        txtKode.setEditable(false);
        txtNama.setText(DB.str(r[1]));
        spKkm.setValue(DB.toInt(r[2]));
        spUrut.setValue(DB.toInt(r[3]));
    }

    private void validasi() {
        if (txtKode.getText().trim().isEmpty() || txtNama.getText().trim().isEmpty()) {
            throw new IllegalArgumentException("Kode dan nama mata pelajaran wajib diisi.");
        }
    }

    private void tambah() {
        validasi();
        DB.exec("INSERT INTO mapel (kode_mapel, nama_mapel, kkm, no_urut) VALUES (?,?,?,?)",
                txtKode.getText().trim().toUpperCase(), txtNama.getText().trim(), spKkm.getValue(), spUrut.getValue());
        UI.info(this, "Mata pelajaran berhasil ditambahkan.");
        bersih();
        load();
    }

    private void ubah() {
        if (selectedKode == null) {
            throw new IllegalArgumentException("Pilih mata pelajaran pada tabel terlebih dahulu.");
        }
        validasi();
        DB.exec("UPDATE mapel SET nama_mapel = ?, kkm = ?, no_urut = ? WHERE kode_mapel = ?",
                txtNama.getText().trim(), spKkm.getValue(), spUrut.getValue(), selectedKode);
        UI.info(this, "Mata pelajaran berhasil diubah.");
        bersih();
        load();
    }

    private void hapus() {
        if (selectedKode == null) {
            throw new IllegalArgumentException("Pilih mata pelajaran pada tabel terlebih dahulu.");
        }
        if (UI.confirm(this, "Hapus mata pelajaran " + txtNama.getText() + "?\n(Mapel yang sudah memiliki nilai tidak dapat dihapus.)")) {
            DB.exec("DELETE FROM mapel WHERE kode_mapel = ?", selectedKode);
            UI.info(this, "Mata pelajaran berhasil dihapus.");
            bersih();
            load();
        }
    }

    private void bersih() {
        selectedKode = null;
        txtKode.setEditable(true);
        txtKode.setText("");
        txtNama.setText("");
        spKkm.setValue(75);
        spUrut.setValue(model.getRowCount() + 1);
        table.clearSelection();
    }
}

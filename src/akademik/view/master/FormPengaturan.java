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
import javax.swing.JSpinner;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;

/**
 * FORM PENGATURAN SEKOLAH (Admin) - identitas sekolah, tahun ajaran & semester aktif, nominal SPP.
 */
public class FormPengaturan extends BasePanel {

    private final JTextField txtNama = UI.field();
    private final JTextField txtAlamat = UI.field();
    private final JTextField txtKota = UI.field();
    private final JTextField txtKepsek = UI.field();
    private final JTextField txtNip = UI.field();
    private final JTextField txtTa = UI.field();
    private final JTextField txtRekening = UI.field();
    private final JComboBox<Item> cbSemester = UI.comboOf("Ganjil", "Ganjil (Juli - Desember)", "Genap", "Genap (Januari - Juni)");
    private final JSpinner spSpp = new JSpinner(new SpinnerNumberModel(150000, 0, 10000000, 5000));

    public FormPengaturan() {
        super("Pengaturan Sekolah", "Data ini digunakan pada kop laporan, raport, kartu ujian, dan perhitungan SPP");
        JPanel form = UI.form(2, "Nama Sekolah", txtNama, "Alamat", txtAlamat, "Kota", txtKota,
                "Kepala Sekolah", txtKepsek, "NIP Kepala Sekolah", txtNip, "Tahun Ajaran Aktif (2026/2027)", txtTa,
                "Semester Aktif", cbSemester, "Nominal SPP per Bulan (Rp)", spSpp, "Rekening Sekolah", txtRekening);
        JButton bSimpan = UI.button("Simpan Pengaturan", UI.PRIMARY);
        bSimpan.addActionListener(e -> run(this::simpan));
        JLabel note = UI.alert();
        UI.setAlert(note, "Mengubah <b>tahun ajaran / semester aktif</b> akan mengubah jadwal ujian, input nilai, "
                + "dan aturan kelayakan ujian (SPP) yang berlaku untuk seluruh pengguna.", UI.INFO);
        JPanel p = new JPanel(new BorderLayout(0, 12));
        p.add(form, BorderLayout.NORTH);
        p.add(note, BorderLayout.CENTER);
        p.add(UI.row(bSimpan), BorderLayout.SOUTH);
        body.add(UI.card("Identitas & Periode Akademik", p), BorderLayout.NORTH);
        load();
    }

    private void load() {
        Session.loadPengaturan();
        txtNama.setText(Session.namaSekolah);
        txtAlamat.setText(Session.alamatSekolah);
        txtKota.setText(Session.kota);
        txtKepsek.setText(Session.kepalaSekolah);
        txtNip.setText(Session.nipKepsek);
        txtTa.setText(Session.tahunAjaran);
        UI.select(cbSemester, Session.semester);
        spSpp.setValue(Session.nominalSpp);
        txtRekening.setText(Session.rekening);
    }

    private void simpan() {
        String ta = txtTa.getText().trim();
        if (!ta.matches("\\d{4}/\\d{4}") || Integer.parseInt(ta.substring(5)) != Integer.parseInt(ta.substring(0, 4)) + 1) {
            throw new IllegalArgumentException("Format tahun ajaran harus seperti 2026/2027.");
        }
        if (txtNama.getText().trim().isEmpty()) {
            throw new IllegalArgumentException("Nama sekolah wajib diisi.");
        }
        DB.exec("UPDATE pengaturan SET nama_sekolah = ?, alamat_sekolah = ?, kota = ?, kepala_sekolah = ?, nip_kepsek = ?, "
                + "tahun_ajaran = ?, semester = ?, nominal_spp = ?, rekening_sekolah = ? WHERE id = 1",
                txtNama.getText().trim(), txtAlamat.getText().trim(), txtKota.getText().trim(), txtKepsek.getText().trim(),
                txtNip.getText().trim(), ta, UI.id(cbSemester), spSpp.getValue(), txtRekening.getText().trim());
        load();
        UI.info(this, "Pengaturan berhasil disimpan.\nLogout lalu login kembali agar judul aplikasi ikut diperbarui.");
    }
}

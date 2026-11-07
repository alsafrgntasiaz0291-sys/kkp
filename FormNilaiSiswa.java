package akademik.view.siswa;

import akademik.config.DB;
import akademik.config.Session;
import akademik.util.UI;
import akademik.util.UI.Item;
import akademik.view.BasePanel;
import java.awt.BorderLayout;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;

/**
 * FORM LIHAT NILAI UJIAN (Siswa) - nilai tugas, UTS, UAS dan nilai akhir per mata pelajaran.
 */
public class FormNilaiSiswa extends BasePanel {

    private final JComboBox<Item> cbPeriode = UI.combo();
    private final JLabel lblRata = new JLabel();
    private final DefaultTableModel model = UI.model("Mata Pelajaran", "KKM", "Tugas", "UTS", "UAS", "Nilai Akhir",
            "Predikat", "Keterangan");
    private final JTable table = UI.table(model);

    public FormNilaiSiswa() {
        super("Nilai Ujian", "Nilai yang telah diinput oleh guru mata pelajaran");
        loadPeriode(cbPeriode, Session.refId);
        cbPeriode.addActionListener(e -> run(this::load));
        lblRata.setFont(UI.BOLD);
        JLabel note = UI.alert();
        UI.setAlert(note, "Nilai UTS/UAS yang kosong berarti belum diinput guru, atau Anda tidak mengikuti ujian "
                + "karena SPP belum lunas.", UI.INFO);
        JPanel top = new JPanel(new BorderLayout(0, 8));
        top.add(UI.row(new JLabel("Periode:"), cbPeriode, new JLabel("    "), lblRata), BorderLayout.NORTH);
        top.add(note, BorderLayout.CENTER);
        body.add(UI.card(null, top), BorderLayout.NORTH);
        body.add(UI.card("Daftar Nilai", UI.scroll(table)), BorderLayout.CENTER);
        UI.statusColumns(table, 7);
        UI.widths(table, 260, 50, 70, 70, 70, 90, 70, 110);
        load();
    }

    /** Mengisi combo periode (tahun ajaran | semester) yang pernah memiliki nilai + periode aktif. */
    static void loadPeriode(JComboBox<Item> cb, String nis) {
        cb.removeAllItems();
        String aktif = Session.tahunAjaran + "|" + Session.semester;
        cb.addItem(new Item(aktif, Session.tahunAjaran + " - " + Session.semester + " (aktif)"));
        for (Object[] r : DB.rows("SELECT DISTINCT tahun_ajaran, semester FROM nilai WHERE nis = ? "
                + "ORDER BY tahun_ajaran DESC, semester DESC", nis)) {
            String id = r[0] + "|" + r[1];
            if (!id.equals(aktif)) {
                cb.addItem(new Item(id, r[0] + " - " + r[1]));
            }
        }
    }

    private void load() {
        String p = UI.id(cbPeriode);
        if (p == null) {
            return;
        }
        String[] tp = p.split("\\|");
        List<Object[]> rows = new ArrayList<>();
        double sum = 0;
        int n = 0;
        for (Object[] r : DB.rows("SELECT m.nama_mapel, m.kkm, n.nilai_tugas, n.nilai_uts, n.nilai_uas, n.nilai_akhir, n.predikat "
                + "FROM mapel m LEFT JOIN nilai n ON n.kode_mapel = m.kode_mapel AND n.nis = ? AND n.tahun_ajaran = ? "
                + "AND n.semester = ? ORDER BY m.no_urut", Session.refId, tp[0], tp[1])) {
            Double akhir = DB.toDouble(r[5]);
            String ket = akhir == null ? "-" : akhir >= DB.toInt(r[1]) ? "Tuntas" : "Belum Tuntas";
            if (akhir != null) {
                sum += akhir;
                n++;
            }
            rows.add(new Object[]{r[0], r[1], UI.angka(r[2]), UI.angka(r[3]), UI.angka(r[4]), UI.angka(r[5]),
                r[6] == null ? "-" : r[6], ket});
        }
        UI.fill(model, rows);
        lblRata.setText(n == 0 ? "Rata-rata nilai akhir: -" : "Rata-rata nilai akhir: " + UI.angka(sum / n));
    }
}

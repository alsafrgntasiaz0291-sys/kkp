package akademik.view.akademik;

import akademik.config.DB;
import akademik.config.Session;
import akademik.util.SppService;
import akademik.util.UI;
import akademik.util.UI.Item;
import akademik.view.BasePanel;
import java.awt.BorderLayout;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;

/**
 * FORM INPUT NILAI (Guru) - input nilai tugas, UTS, dan UAS untuk mata pelajaran yang diampu.
 * Siswa yang belum lunas SPP tidak dapat mengikuti ujian, sehingga kolom UTS/UAS-nya dikunci.
 */
public class FormInputNilai extends BasePanel {

    private static final int C_NIS = 0, C_IZIN_UTS = 2, C_IZIN_UAS = 3, C_TUGAS = 4, C_UTS = 5, C_UAS = 6, C_AKHIR = 7, C_PRED = 8;

    private final JComboBox<Item> cbKelas = UI.combo();
    private final JLabel lblInfo = UI.alert();
    private final DefaultTableModel model = new DefaultTableModel(new String[]{"NIS", "Nama Siswa", "Izin UTS", "Izin UAS",
        "Tugas", "UTS", "UAS", "Nilai Akhir", "Predikat"}, 0) {
        @Override
        public boolean isCellEditable(int row, int col) {
            if (col == C_TUGAS) {
                return true;
            }
            if (col == C_UTS) {
                return "Boleh".equals(getValueAt(row, C_IZIN_UTS));
            }
            if (col == C_UAS) {
                return "Boleh".equals(getValueAt(row, C_IZIN_UAS));
            }
            return false;
        }
    };
    private final JTable table = UI.table(model);
    private Object[] mapel;

    public FormInputNilai() {
        super("Input Nilai", Session.periode() + "  |  Nilai Akhir = 30% Tugas + 30% UTS + 40% UAS");
        mapel = Session.mapelGuru();
        table.setAutoCreateRowSorter(false);
        table.setSurrendersFocusOnKeystroke(true);
        table.putClientProperty("terminateEditOnFocusLost", Boolean.TRUE);
        UI.statusColumns(table, C_IZIN_UTS, C_IZIN_UAS);
        UI.widths(table, 90, 230, 80, 80, 70, 70, 70, 90, 70);
        UI.loadCombo(cbKelas, null, "SELECT id_kelas, nama_kelas FROM kelas ORDER BY tingkat, id_kelas");

        JButton bTampil = UI.button("Tampilkan", UI.INFO);
        JButton bSimpan = UI.button("Simpan Nilai", UI.SUCCESS);
        bTampil.addActionListener(e -> run(this::load));
        cbKelas.addActionListener(e -> run(this::load));
        bSimpan.addActionListener(e -> run(this::simpan));

        String namaMapel = mapel == null ? "-" : mapel[1] + " (KKM " + mapel[2] + ")";
        JPanel top = new JPanel(new BorderLayout(0, 8));
        top.add(UI.row(new JLabel("Mata Pelajaran: "), bold(namaMapel), new JLabel("   Kelas:"), cbKelas, bTampil, bSimpan),
                BorderLayout.NORTH);
        UI.setAlert(lblInfo, "Kolom <b>UTS/UAS terkunci</b> untuk siswa yang SPP-nya belum lunas, karena siswa tersebut "
                + "<b>tidak dapat mengikuti ujian</b>. Klik dua kali pada sel untuk mengisi nilai (0 - 100).", UI.INFO);
        top.add(lblInfo, BorderLayout.CENTER);
        body.add(UI.card("Pilih Kelas", top), BorderLayout.NORTH);
        body.add(UI.card("Daftar Nilai Siswa", UI.scroll(table)), BorderLayout.CENTER);

        if (mapel == null) {
            bSimpan.setEnabled(false);
            UI.setAlert(lblInfo, "Anda belum memiliki mata pelajaran. Hubungi admin untuk mengatur mata pelajaran pada Data Guru.", UI.DANGER);
        } else {
            load();
        }
    }

    private JLabel bold(String s) {
        JLabel l = new JLabel(s);
        l.setFont(UI.BOLD);
        return l;
    }

    private void load() {
        if (mapel == null || UI.id(cbKelas) == null) {
            return;
        }
        List<Object[]> rows = new ArrayList<>();
        for (Object[] r : DB.rows("SELECT s.nis, s.nama, n.nilai_tugas, n.nilai_uts, n.nilai_uas, n.nilai_akhir, n.predikat "
                + "FROM siswa s LEFT JOIN nilai n ON n.nis = s.nis AND n.kode_mapel = ? AND n.tahun_ajaran = ? AND n.semester = ? "
                + "WHERE s.id_kelas = ? ORDER BY s.nama", mapel[0], Session.tahunAjaran, Session.semester, UI.id(cbKelas))) {
            String nis = DB.str(r[0]);
            rows.add(new Object[]{nis, r[1],
                SppService.bolehUjian(nis, "UTS") ? "Boleh" : "Diblokir",
                SppService.bolehUjian(nis, "UAS") ? "Boleh" : "Diblokir",
                txt(r[2]), txt(r[3]), txt(r[4]), r[5] == null ? "-" : UI.angka(r[5]), r[6] == null ? "-" : r[6]});
        }
        UI.fill(model, rows);
    }

    private static String txt(Object o) {
        return o == null ? "" : UI.angka(o);
    }

    private Double parse(Object v, String nama, String kolom) {
        String s = v == null ? "" : v.toString().trim().replace(',', '.');
        if (s.isEmpty() || "-".equals(s)) {
            return null;
        }
        try {
            double d = Double.parseDouble(s);
            if (d < 0 || d > 100) {
                throw new NumberFormatException();
            }
            return d;
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("Nilai " + kolom + " untuk " + nama + " tidak valid (harus angka 0 - 100).");
        }
    }

    public static Double hitungAkhir(Double tugas, Double uts, Double uas) {
        if (tugas == null || uts == null || uas == null) {
            return null;
        }
        return Math.round((0.3 * tugas + 0.3 * uts + 0.4 * uas) * 100) / 100.0;
    }

    public static String predikat(Double akhir) {
        if (akhir == null) {
            return null;
        }
        if (akhir >= 90) {
            return "A";
        }
        if (akhir >= 80) {
            return "B";
        }
        return akhir >= 70 ? "C" : "D";
    }

    private void simpan() {
        if (table.isEditing()) {
            table.getCellEditor().stopCellEditing();
        }
        int n = 0;
        List<String> ditolak = new ArrayList<>();
        for (int i = 0; i < model.getRowCount(); i++) {
            String nis = DB.str(model.getValueAt(i, C_NIS));
            String nama = DB.str(model.getValueAt(i, 1));
            Double tugas = parse(model.getValueAt(i, C_TUGAS), nama, "Tugas");
            Double uts = parse(model.getValueAt(i, C_UTS), nama, "UTS");
            Double uas = parse(model.getValueAt(i, C_UAS), nama, "UAS");
            if (tugas == null && uts == null && uas == null) {
                continue;
            }
            // validasi ulang aturan SPP saat menyimpan
            if (uts != null && !SppService.bolehUjian(nis, "UTS")) {
                ditolak.add(nama + " (UTS)");
                uts = null;
            }
            if (uas != null && !SppService.bolehUjian(nis, "UAS")) {
                ditolak.add(nama + " (UAS)");
                uas = null;
            }
            Double akhir = hitungAkhir(tugas, uts, uas);
            DB.exec("INSERT INTO nilai (nis, kode_mapel, tahun_ajaran, semester, nilai_tugas, nilai_uts, nilai_uas, nilai_akhir, "
                    + "predikat, nip_guru) VALUES (?,?,?,?,?,?,?,?,?,?) ON CONFLICT(nis, kode_mapel, tahun_ajaran, semester) "
                    + "DO UPDATE SET nilai_tugas = excluded.nilai_tugas, nilai_uts = excluded.nilai_uts, "
                    + "nilai_uas = excluded.nilai_uas, nilai_akhir = excluded.nilai_akhir, "
                    + "predikat = excluded.predikat, nip_guru = excluded.nip_guru",
                    nis, mapel[0], Session.tahunAjaran, Session.semester, tugas, uts, uas, akhir, predikat(akhir), Session.refId);
            n++;
        }
        String msg = n + " data nilai berhasil disimpan.";
        if (!ditolak.isEmpty()) {
            msg += "\n\nNilai ujian berikut TIDAK disimpan karena SPP siswa belum lunas:\n- " + String.join("\n- ", ditolak);
        }
        UI.info(this, msg);
        load();
    }
}

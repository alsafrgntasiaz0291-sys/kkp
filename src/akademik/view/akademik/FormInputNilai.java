package akademik.view.akademik;

import akademik.config.DB;
import akademik.config.Session;
import akademik.util.FlatButton;
import akademik.util.SppService;
import akademik.util.UI;
import akademik.util.UI.Item;
import java.awt.BorderLayout;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;

/**
 * FORM INPUT NILAI (Guru) - input nilai tugas, UTS, dan UAS untuk mata pelajaran yang diampu.
 * Siswa yang belum lunas SPP tidak dapat mengikuti ujian, sehingga kolom UTS/UAS-nya dikunci.
 */
public class FormInputNilai extends javax.swing.JPanel {

    private static final int C_NIS = 0, C_IZIN_UTS = 2, C_IZIN_UAS = 3, C_TUGAS = 4, C_UTS = 5, C_UAS = 6;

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
    private Object[] mapel;

    public FormInputNilai() {
        initComponents();
        setup();
    }

    private void setup() {
        mapel = Session.mapelGuru();
        table.setAutoCreateRowSorter(false);
        table.setSurrendersFocusOnKeystroke(true);
        table.putClientProperty("terminateEditOnFocusLost", Boolean.TRUE);
        UI.statusColumns(table, C_IZIN_UTS, C_IZIN_UAS);
        UI.widths(table, 90, 230, 80, 80, 70, 70, 70, 90, 70);
        UI.loadCombo(cbKelas, null, "SELECT id_kelas, nama_kelas FROM kelas ORDER BY tingkat, id_kelas");
        lblMapel.setText(mapel == null ? "-" : mapel[1] + " (KKM " + mapel[2] + ")  |  " + Session.periode());
        btnTampil.addActionListener(e -> run(this::load));
        cbKelas.addActionListener(e -> run(this::load));
        btnSimpan.addActionListener(e -> run(this::simpan));
        if (mapel == null) {
            btnSimpan.setEnabled(false);
            UI.setAlert(lblInfo, "Anda belum memiliki mata pelajaran. Hubungi admin untuk mengatur mata pelajaran pada Data Guru.", UI.DANGER);
        } else {
            load();
        }
    }

    private void run(Runnable r) {
        UI.run(this, r);
    }

    private void load() {
        if (mapel == null || UI.id(cbKelas) == null) {
            return;
        }
        List<Object[]> rows = new ArrayList<>();
        for (Object[] r : DB.rows("SELECT s.nis, s.nama, n.nilai_tugas, n.nilai_uts, n.nilai_uas, n.nilai_akhir, n.predikat "
                + "FROM siswa s LEFT JOIN nilai n ON n.nis = s.nis AND n.kode_mapel = ? AND n.tahun_ajaran = ? AND n.semester = ? "
                + "WHERE s.id_kelas = ? ORDER BY s.no_absen, s.nama", mapel[0], Session.tahunAjaran, Session.semester, UI.id(cbKelas))) {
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
                    + "predikat, nip_guru) VALUES (?,?,?,?,?,?,?,?,?,?)"
                    + " ON CONFLICT(nis, kode_mapel, tahun_ajaran, semester) DO UPDATE SET nilai_tugas = excluded.nilai_tugas, "
                    + "nilai_uts = excluded.nilai_uts, nilai_uas = excluded.nilai_uas, nilai_akhir = excluded.nilai_akhir, "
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

    /**
     * This method is called from within the constructor to initialize the form.
     * WARNING: Do NOT modify this code. The content of this method is always
     * regenerated by the Form Editor.
     */
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {
        setBackground(new java.awt.Color(243, 245, 252));
        setBorder(javax.swing.BorderFactory.createEmptyBorder(18, 22, 18, 22));
        setLayout(new java.awt.BorderLayout(0, 14));

        jPanel1 = new javax.swing.JPanel();
        jPanel1.setOpaque(false);
        jPanel1.setBorder(javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createMatteBorder(0, 5, 0, 0, new java.awt.Color(229, 38, 127)), javax.swing.BorderFactory.createEmptyBorder(0, 12, 0, 0)));
        jPanel1.setLayout(new java.awt.BorderLayout(0, 2));
        lblInputNilai = new javax.swing.JLabel();
        lblInputNilai.setText("Input Nilai");
        lblInputNilai.setFont(new java.awt.Font("Segoe UI", 1, 22));
        lblInputNilai.setForeground(new java.awt.Color(43, 33, 131));
        jPanel1.add(lblInputNilai, java.awt.BorderLayout.NORTH);

        lblNilaiAkhir30 = new javax.swing.JLabel();
        lblNilaiAkhir30.setText("Nilai Akhir = 30% Tugas + 30% UTS + 40% UAS");
        lblNilaiAkhir30.setForeground(new java.awt.Color(91, 100, 128));
        jPanel1.add(lblNilaiAkhir30, java.awt.BorderLayout.CENTER);

        add(jPanel1, java.awt.BorderLayout.NORTH);

        jPanel2 = new javax.swing.JPanel();
        jPanel2.setOpaque(false);
        jPanel2.setLayout(new java.awt.BorderLayout(14, 14));
        jPanel3 = new javax.swing.JPanel();
        jPanel3.setBorder(javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(221, 225, 240), 1, true), javax.swing.BorderFactory.createEmptyBorder(12, 14, 12, 14)));
        jPanel3.setLayout(new java.awt.BorderLayout(0, 10));
        lblPilihKelas = new javax.swing.JLabel();
        lblPilihKelas.setText("Pilih Kelas");
        lblPilihKelas.setFont(new java.awt.Font("Segoe UI", 1, 15));
        lblPilihKelas.setForeground(new java.awt.Color(43, 33, 131));
        jPanel3.add(lblPilihKelas, java.awt.BorderLayout.NORTH);

        jPanel4 = new javax.swing.JPanel();
        jPanel4.setOpaque(false);
        jPanel4.setLayout(new java.awt.BorderLayout(0, 8));
        jPanel5 = new javax.swing.JPanel();
        jPanel5.setOpaque(false);
        jPanel5.setLayout(new java.awt.FlowLayout(0, 8, 4));
        lblMataPelajaran = new javax.swing.JLabel();
        lblMataPelajaran.setText("Mata Pelajaran: ");
        jPanel5.add(lblMataPelajaran);

        lblMapel = new javax.swing.JLabel();
        lblMapel.setText("Mata Pelajaran");
        lblMapel.setFont(new java.awt.Font("Segoe UI", 1, 13));
        jPanel5.add(lblMapel);

        lblKelas = new javax.swing.JLabel();
        lblKelas.setText("   Kelas:");
        jPanel5.add(lblKelas);

        cbKelas = UI.combo();
        jPanel5.add(cbKelas);

        btnTampil = new akademik.util.FlatButton();
        btnTampil.setText("Tampilkan");
        btnTampil.setColor(new java.awt.Color(3, 105, 161));
        jPanel5.add(btnTampil);

        btnSimpan = new akademik.util.FlatButton();
        btnSimpan.setText("Simpan Nilai");
        btnSimpan.setColor(new java.awt.Color(21, 128, 61));
        jPanel5.add(btnSimpan);

        jPanel4.add(jPanel5, java.awt.BorderLayout.NORTH);

        lblInfo = new javax.swing.JLabel();
        lblInfo.setText("<html>Kolom <b>UTS/UAS terkunci</b> untuk siswa yang SPP-nya belum lunas, karena siswa tersebut <b>tidak dapat mengikuti ujian</b>. Klik dua kali pada sel untuk mengisi nilai (0 - 100).</html>");
        lblInfo.setForeground(new java.awt.Color(2, 73, 112));
        lblInfo.setBackground(new java.awt.Color(224, 237, 243));
        lblInfo.setOpaque(true);
        lblInfo.setBorder(javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createMatteBorder(0, 5, 0, 0, new java.awt.Color(3, 105, 161)), javax.swing.BorderFactory.createEmptyBorder(10, 12, 10, 12)));
        jPanel4.add(lblInfo, java.awt.BorderLayout.CENTER);

        jPanel3.add(jPanel4, java.awt.BorderLayout.CENTER);

        jPanel2.add(jPanel3, java.awt.BorderLayout.NORTH);

        jPanel6 = new javax.swing.JPanel();
        jPanel6.setBorder(javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(221, 225, 240), 1, true), javax.swing.BorderFactory.createEmptyBorder(12, 14, 12, 14)));
        jPanel6.setLayout(new java.awt.BorderLayout(0, 10));
        lblDaftarNilaiSiswa = new javax.swing.JLabel();
        lblDaftarNilaiSiswa.setText("Daftar Nilai Siswa");
        lblDaftarNilaiSiswa.setFont(new java.awt.Font("Segoe UI", 1, 15));
        lblDaftarNilaiSiswa.setForeground(new java.awt.Color(43, 33, 131));
        jPanel6.add(lblDaftarNilaiSiswa, java.awt.BorderLayout.NORTH);

        jScrollPane1 = new javax.swing.JScrollPane();
        jScrollPane1.setOpaque(false);
        jScrollPane1.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(221, 225, 240), 1, false));
        table = UI.table(model);
        jScrollPane1.setViewportView(table);

        jPanel6.add(jScrollPane1, java.awt.BorderLayout.CENTER);

        jPanel2.add(jPanel6, java.awt.BorderLayout.CENTER);

        add(jPanel2, java.awt.BorderLayout.CENTER);

    }// </editor-fold>//GEN-END:initComponents

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private akademik.util.FlatButton btnSimpan;
    private akademik.util.FlatButton btnTampil;
    private javax.swing.JComboBox<akademik.util.UI.Item> cbKelas;
    private javax.swing.JPanel jPanel1;
    private javax.swing.JPanel jPanel2;
    private javax.swing.JPanel jPanel3;
    private javax.swing.JPanel jPanel4;
    private javax.swing.JPanel jPanel5;
    private javax.swing.JPanel jPanel6;
    private javax.swing.JScrollPane jScrollPane1;
    private javax.swing.JLabel lblDaftarNilaiSiswa;
    private javax.swing.JLabel lblInfo;
    private javax.swing.JLabel lblInputNilai;
    private javax.swing.JLabel lblKelas;
    private javax.swing.JLabel lblMapel;
    private javax.swing.JLabel lblMataPelajaran;
    private javax.swing.JLabel lblNilaiAkhir30;
    private javax.swing.JLabel lblPilihKelas;
    private javax.swing.JTable table;
    // End of variables declaration//GEN-END:variables
}

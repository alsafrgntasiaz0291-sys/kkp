package akademik.view.akademik;

import akademik.config.DB;
import akademik.config.Session;
import akademik.util.Report;
import akademik.util.UI;
import akademik.util.UI.Item;
import akademik.view.BasePanel;
import java.awt.BorderLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;

/**
 * FORM ABSENSI SISWA.
 *  - Siswa       : absen mandiri (Hadir / Izin / Sakit) untuk hari ini dan melihat riwayat.
 *  - Guru/Admin  : memantau & mengoreksi absensi siswa per kelas per tanggal.
 */
public class FormAbsensiSiswa extends BasePanel {

    public static final LocalTime BATAS_MASUK = LocalTime.of(7, 0);

    private final JComboBox<Item> cbStatus = UI.comboOf("Hadir", "Hadir", "Izin", "Izin", "Sakit", "Sakit", "Alpha", "Alpha");
    private final JTextField txtKet = UI.field();
    private final DefaultTableModel model;
    private final JTable table;
    // mode siswa
    private final JLabel lblStatus = UI.alert();
    private final JLabel lblRekap = new JLabel();
    private JButton bAbsen;
    // mode guru/admin
    private final JComboBox<Item> cbKelas = UI.combo();
    private final JSpinner spTanggal = UI.dateSpinner();

    public FormAbsensiSiswa() {
        super(Session.isSiswa() ? "Absensi" : "Absensi Siswa",
                Session.isSiswa() ? "Lakukan absensi setiap hari sekolah" : "Pantau kehadiran siswa per kelas dan koreksi status");
        if (Session.isSiswa()) {
            model = UI.model("Hari, Tanggal", "Jam", "Status", "Keterangan");
            table = UI.table(model);
            UI.statusColumns(table, 2);
            buildSiswa();
            loadSiswa();
        } else {
            model = UI.model("NIS", "Nama Siswa", "Jam", "Status", "Keterangan");
            table = UI.table(model);
            UI.statusColumns(table, 3);
            buildMonitor();
            loadMonitor();
        }
    }

    // ================================================================ MODE SISWA
    private void buildSiswa() {
        cbStatus.removeItemAt(3);
        JLabel jam = new JLabel();
        jam.setFont(new Font("Segoe UI", Font.BOLD, 34));
        jam.setForeground(UI.PRIMARY_DARK);
        UI.clock(jam);
        JLabel tgl = new JLabel(UI.hariTgl(LocalDate.now()));
        tgl.setForeground(UI.GRAY);
        bAbsen = UI.button("Kirim Absensi", UI.SUCCESS);
        bAbsen.addActionListener(e -> run(this::absen));

        JPanel left = new JPanel(new BorderLayout(0, 4));
        left.add(jam, BorderLayout.NORTH);
        left.add(tgl, BorderLayout.CENTER);
        JPanel right = new JPanel(new BorderLayout(0, 6));
        right.add(UI.form(2, "Status", cbStatus, "Keterangan", txtKet), BorderLayout.NORTH);
        right.add(UI.row(bAbsen), BorderLayout.CENTER);
        right.add(lblStatus, BorderLayout.SOUTH);
        JPanel top = new JPanel(new GridLayout(1, 2, 20, 0));
        top.setOpaque(false);
        top.add(UI.card(null, left));
        top.add(UI.card(null, right));
        body.add(top, BorderLayout.NORTH);

        JPanel list = new JPanel(new BorderLayout(0, 8));
        list.add(lblRekap, BorderLayout.NORTH);
        list.add(UI.scroll(table), BorderLayout.CENTER);
        body.add(UI.card("Riwayat Absensi Saya", list), BorderLayout.CENTER);
    }

    private void loadSiswa() {
        Object[] today = DB.row("SELECT status, jam FROM absensi_siswa WHERE nis = ? AND tanggal = CURDATE()", Session.refId);
        if (today == null) {
            UI.setAlert(lblStatus, "Anda <b>belum absen</b> hari ini.", UI.DANGER);
            bAbsen.setEnabled(true);
        } else {
            UI.setAlert(lblStatus, "Absensi hari ini sudah tercatat: <b>" + today[0] + "</b> pukul "
                    + UI.jam(DB.toTime(today[1])), UI.SUCCESS);
            bAbsen.setEnabled(false);
        }
        List<Object[]> rows = new ArrayList<>();
        for (Object[] r : DB.rows("SELECT DATE_FORMAT(tanggal,'%W, %d %M %Y'), jam, status, keterangan FROM absensi_siswa "
                + "WHERE nis = ? ORDER BY tanggal DESC LIMIT 90", Session.refId)) {
            r[1] = UI.jam(DB.toTime(r[1]));
            rows.add(r);
        }
        UI.fill(model, rows);
        LocalDate[] sem = Session.rentangSemester(Session.tahunAjaran, Session.semester);
        Object[] rk = DB.row("SELECT SUM(status='Hadir'), SUM(status='Izin'), SUM(status='Sakit'), SUM(status='Alpha') "
                + "FROM absensi_siswa WHERE nis = ? AND tanggal BETWEEN ? AND ?", Session.refId, sem[0], sem[1]);
        lblRekap.setText("Rekap semester ini  -  Hadir: " + DB.toInt(rk[0]) + "   Izin: " + DB.toInt(rk[1])
                + "   Sakit: " + DB.toInt(rk[2]) + "   Alpha: " + DB.toInt(rk[3]));
    }

    private void absen() {
        String st = UI.id(cbStatus);
        String ket = txtKet.getText().trim();
        if (!"Hadir".equals(st) && ket.isEmpty()) {
            throw new IllegalArgumentException("Keterangan wajib diisi untuk status " + st + ".");
        }
        LocalTime now = LocalTime.now().withNano(0);
        if ("Hadir".equals(st) && now.isAfter(BATAS_MASUK) && ket.isEmpty()) {
            ket = "Terlambat";
        }
        if (DB.toInt(DB.value("SELECT COUNT(*) FROM absensi_siswa WHERE nis = ? AND tanggal = CURDATE()", Session.refId)) > 0) {
            throw new IllegalArgumentException("Anda sudah melakukan absensi hari ini.");
        }
        DB.exec("INSERT INTO absensi_siswa (nis, tanggal, jam, status, keterangan) VALUES (?, CURDATE(), ?, ?, ?)",
                Session.refId, now, st, ket.isEmpty() ? null : ket);
        UI.info(this, "Absensi berhasil dicatat pukul " + UI.jam(now) + ".");
        txtKet.setText("");
        loadSiswa();
    }

    // ================================================================ MODE GURU / ADMIN
    private void buildMonitor() {
        UI.loadCombo(cbKelas, null, "SELECT id_kelas, nama_kelas FROM kelas ORDER BY tingkat, id_kelas");
        JButton bTampil = UI.button("Tampilkan", UI.INFO);
        JButton bSimpan = UI.button("Simpan Status", UI.PRIMARY);
        JButton bAlpha = UI.button("Tandai Alpha (Belum Absen)", UI.DANGER);
        JButton bCetak = UI.button("Cetak", UI.PURPLE);
        bTampil.addActionListener(e -> run(this::loadMonitor));
        cbKelas.addActionListener(e -> run(this::loadMonitor));
        bSimpan.addActionListener(e -> run(this::simpanStatus));
        bAlpha.addActionListener(e -> run(this::tandaiAlpha));
        bCetak.addActionListener(e -> run(this::cetakHarian));

        JPanel top = new JPanel(new BorderLayout(0, 6));
        top.add(UI.row(new JLabel("Kelas:"), cbKelas, new JLabel("Tanggal:"), spTanggal, bTampil, bCetak), BorderLayout.NORTH);
        top.add(UI.row(new JLabel("Ubah status siswa terpilih:"), cbStatus, new JLabel("Keterangan:"), txtKet, bSimpan, bAlpha),
                BorderLayout.CENTER);
        body.add(UI.card("Filter & Koreksi", top), BorderLayout.NORTH);
        body.add(UI.card("Kehadiran Siswa", UI.scroll(table)), BorderLayout.CENTER);
        UI.widths(table, 90, 240, 80, 110, 260);
    }

    private List<Object[]> dataHarian(String kelas, LocalDate tgl) {
        List<Object[]> rows = new ArrayList<>();
        for (Object[] r : DB.rows("SELECT s.nis, s.nama, a.jam, IFNULL(a.status,'Belum Absen'), a.keterangan FROM siswa s "
                + "LEFT JOIN absensi_siswa a ON a.nis = s.nis AND a.tanggal = ? WHERE s.id_kelas = ? ORDER BY s.nama", tgl, kelas)) {
            r[2] = UI.jam(DB.toTime(r[2]));
            rows.add(r);
        }
        return rows;
    }

    private void loadMonitor() {
        if (UI.id(cbKelas) != null) {
            UI.fill(model, dataHarian(UI.id(cbKelas), UI.getDate(spTanggal)));
        }
    }

    private void simpanStatus() {
        String nis = UI.selected(table, 0);
        if (nis == null) {
            throw new IllegalArgumentException("Pilih siswa pada tabel terlebih dahulu.");
        }
        String ket = txtKet.getText().trim();
        DB.exec("INSERT INTO absensi_siswa (nis, tanggal, status, keterangan) VALUES (?,?,?,?) "
                + "ON CONFLICT(nis, tanggal) DO UPDATE SET status = excluded.status, keterangan = excluded.keterangan",
                nis, UI.getDate(spTanggal), UI.id(cbStatus), ket.isEmpty() ? null : ket);
        txtKet.setText("");
        loadMonitor();
    }

    private void tandaiAlpha() {
        LocalDate tgl = UI.getDate(spTanggal);
        String kelas = UI.id(cbKelas);
        if (kelas == null || !UI.confirm(this, "Tandai semua siswa kelas ini yang belum absen pada " + UI.tgl(tgl) + " sebagai Alpha?")) {
            return;
        }
        int n = DB.exec("INSERT INTO absensi_siswa (nis, tanggal, status, keterangan) SELECT s.nis, ?, 'Alpha', 'Tanpa keterangan' "
                + "FROM siswa s WHERE s.id_kelas = ? AND NOT EXISTS "
                + "(SELECT 1 FROM absensi_siswa a WHERE a.nis = s.nis AND a.tanggal = ?)", tgl, kelas, tgl);
        UI.info(this, n + " siswa ditandai Alpha.");
        loadMonitor();
    }

    private void cetakHarian() {
        String kelas = UI.id(cbKelas);
        if (kelas == null) {
            return;
        }
        LocalDate tgl = UI.getDate(spTanggal);
        Report r = new Report("Daftar Hadir Siswa", "Kelas " + cbKelas.getSelectedItem() + " - " + UI.hariTgl(tgl));
        r.table(new String[]{"NIS", "Nama Siswa", "Jam", "Status", "Keterangan"}, dataHarian(kelas, tgl));
        Object[] wali = DB.row("SELECT g.nama, g.nip FROM kelas k JOIN guru g ON g.nip = k.nip_wali WHERE k.id_kelas = ?", kelas);
        r.ttd(new String[]{"Wali Kelas", wali == null ? "(.......................)" : DB.str(wali[0]),
            wali == null ? "" : "NIP. " + wali[1]});
        r.show(this);
    }
}

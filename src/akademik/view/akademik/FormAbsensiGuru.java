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
 * FORM ABSENSI GURU.
 *  - Guru  : absen masuk / pulang untuk hari ini dan melihat riwayat.
 *  - Admin : memantau & mengoreksi absensi seluruh guru per tanggal.
 */
public class FormAbsensiGuru extends BasePanel {

    /** Batas jam masuk; lewat dari jam ini dicatat "Terlambat". */
    public static final LocalTime BATAS_MASUK = LocalTime.of(7, 15);

    private final JComboBox<Item> cbStatus = UI.comboOf("Hadir", "Hadir", "Izin", "Izin", "Sakit", "Sakit", "Alpha", "Alpha");
    private final JTextField txtKet = UI.field();
    private final DefaultTableModel model;
    private final JTable table;
    // mode guru
    private final JLabel lblStatus = UI.alert();
    private final JLabel lblRekap = new JLabel();
    private JButton bMasuk;
    private JButton bPulang;
    // mode admin
    private final JSpinner spTanggal = UI.dateSpinner();

    public FormAbsensiGuru() {
        super(Session.isGuru() ? "Absensi Guru" : "Absensi Guru (Monitoring)",
                Session.isGuru() ? "Lakukan absen masuk saat datang dan absen pulang saat selesai mengajar"
                        : "Pantau kehadiran guru per tanggal dan koreksi status bila diperlukan");
        if (Session.isGuru()) {
            model = UI.model("Tanggal", "Jam Masuk", "Jam Pulang", "Status", "Keterangan");
            table = UI.table(model);
            UI.statusColumns(table, 3);
            buildGuru();
            loadGuru();
        } else {
            model = UI.model("NIP", "Nama Guru", "Mata Pelajaran", "Jam Masuk", "Jam Pulang", "Status", "Keterangan");
            table = UI.table(model);
            UI.statusColumns(table, 5);
            buildAdmin();
            loadAdmin();
        }
    }

    // ================================================================ MODE GURU
    private void buildGuru() {
        cbStatus.removeItemAt(3); // guru tidak dapat memilih Alpha untuk dirinya sendiri
        JLabel jam = new JLabel();
        jam.setFont(new Font("Segoe UI", Font.BOLD, 34));
        jam.setForeground(UI.PRIMARY_DARK);
        UI.clock(jam);
        JLabel tgl = new JLabel(UI.hariTgl(LocalDate.now()));
        tgl.setForeground(UI.GRAY);

        bMasuk = UI.button("Absen Masuk", UI.SUCCESS);
        bPulang = UI.button("Absen Pulang", UI.WARNING);
        bMasuk.addActionListener(e -> run(this::absenMasuk));
        bPulang.addActionListener(e -> run(this::absenPulang));

        JPanel left = new JPanel(new BorderLayout(0, 4));
        left.add(jam, BorderLayout.NORTH);
        left.add(tgl, BorderLayout.CENTER);
        JPanel right = new JPanel(new BorderLayout(0, 6));
        right.add(UI.form(2, "Status", cbStatus, "Keterangan", txtKet), BorderLayout.NORTH);
        right.add(UI.row(bMasuk, bPulang), BorderLayout.CENTER);
        right.add(lblStatus, BorderLayout.SOUTH);
        JPanel top = new JPanel(new GridLayout(1, 2, 20, 0));
        top.add(UI.card(null, left));
        top.add(UI.card(null, right));
        top.setOpaque(false);
        body.add(top, BorderLayout.NORTH);

        JPanel list = new JPanel(new BorderLayout(0, 8));
        list.add(lblRekap, BorderLayout.NORTH);
        list.add(UI.scroll(table), BorderLayout.CENTER);
        body.add(UI.card("Riwayat Absensi Saya", list), BorderLayout.CENTER);
    }

    private void loadGuru() {
        Object[] today = DB.row("SELECT status, jam_masuk, jam_pulang FROM absensi_guru WHERE nip = ? AND tanggal = CURDATE()",
                Session.refId);
        if (today == null) {
            UI.setAlert(lblStatus, "Anda <b>belum absen</b> hari ini.", UI.DANGER);
            bMasuk.setEnabled(true);
            bPulang.setEnabled(false);
        } else {
            String st = DB.str(today[0]);
            boolean sudahPulang = today[2] != null;
            UI.setAlert(lblStatus, "Status hari ini: <b>" + st + "</b>, masuk " + UI.jam(DB.toTime(today[1]))
                    + (sudahPulang ? ", pulang " + UI.jam(DB.toTime(today[2])) : ""), UI.SUCCESS);
            bMasuk.setEnabled(false);
            bPulang.setEnabled("Hadir".equals(st) && !sudahPulang);
        }
        List<Object[]> rows = new ArrayList<>();
        for (Object[] r : DB.rows("SELECT DATE_FORMAT(tanggal,'%W, %d %M %Y'), jam_masuk, jam_pulang, status, keterangan "
                + "FROM absensi_guru WHERE nip = ? ORDER BY tanggal DESC LIMIT 60", Session.refId)) {
            r[1] = UI.jam(DB.toTime(r[1]));
            r[2] = UI.jam(DB.toTime(r[2]));
            rows.add(r);
        }
        UI.fill(model, rows);
        Object[] rk = DB.row("SELECT SUM(status='Hadir'), SUM(status='Izin'), SUM(status='Sakit'), SUM(status='Alpha') "
                + "FROM absensi_guru WHERE nip = ? AND YEAR(tanggal) = YEAR(CURDATE()) AND MONTH(tanggal) = MONTH(CURDATE())",
                Session.refId);
        lblRekap.setText("Rekap bulan ini  -  Hadir: " + DB.toInt(rk[0]) + "   Izin: " + DB.toInt(rk[1])
                + "   Sakit: " + DB.toInt(rk[2]) + "   Alpha: " + DB.toInt(rk[3]));
    }

    private void absenMasuk() {
        String st = UI.id(cbStatus);
        String ket = txtKet.getText().trim();
        if (!"Hadir".equals(st) && ket.isEmpty()) {
            throw new IllegalArgumentException("Keterangan wajib diisi untuk status " + st + ".");
        }
        LocalTime now = LocalTime.now().withNano(0);
        if ("Hadir".equals(st) && now.isAfter(BATAS_MASUK) && ket.isEmpty()) {
            ket = "Terlambat";
        }
        if (DB.toInt(DB.value("SELECT COUNT(*) FROM absensi_guru WHERE nip = ? AND tanggal = CURDATE()", Session.refId)) > 0) {
            throw new IllegalArgumentException("Anda sudah melakukan absensi hari ini.");
        }
        DB.exec("INSERT INTO absensi_guru (nip, tanggal, jam_masuk, status, keterangan) VALUES (?, CURDATE(), ?, ?, ?)",
                Session.refId, now, st, ket.isEmpty() ? null : ket);
        UI.info(this, "Absensi berhasil dicatat pukul " + UI.jam(now) + ".");
        txtKet.setText("");
        loadGuru();
    }

    private void absenPulang() {
        LocalTime now = LocalTime.now().withNano(0);
        DB.exec("UPDATE absensi_guru SET jam_pulang = ? WHERE nip = ? AND tanggal = CURDATE() AND jam_pulang IS NULL",
                now, Session.refId);
        UI.info(this, "Absen pulang berhasil dicatat pukul " + UI.jam(now) + ".");
        loadGuru();
    }

    // ================================================================ MODE ADMIN
    private void buildAdmin() {
        JButton bTampil = UI.button("Tampilkan", UI.INFO);
        JButton bSimpan = UI.button("Simpan Status", UI.PRIMARY);
        JButton bAlpha = UI.button("Tandai Alpha (Belum Absen)", UI.DANGER);
        JButton bCetak = UI.button("Cetak", UI.PURPLE);
        bTampil.addActionListener(e -> run(this::loadAdmin));
        bSimpan.addActionListener(e -> run(this::simpanStatus));
        bAlpha.addActionListener(e -> run(this::tandaiAlpha));
        bCetak.addActionListener(e -> run(this::cetakHarian));

        JPanel top = new JPanel(new BorderLayout(0, 6));
        top.add(UI.row(new JLabel("Tanggal:"), spTanggal, bTampil, bCetak), BorderLayout.NORTH);
        top.add(UI.row(new JLabel("Ubah status guru terpilih:"), cbStatus, new JLabel("Keterangan:"), txtKet, bSimpan, bAlpha),
                BorderLayout.CENTER);
        body.add(UI.card("Filter & Koreksi", top), BorderLayout.NORTH);
        body.add(UI.card("Kehadiran Guru", UI.scroll(table)), BorderLayout.CENTER);
        UI.widths(table, 80, 200, 170, 80, 80, 100, 200);
    }

    private List<Object[]> dataHarian(LocalDate tgl) {
        List<Object[]> rows = new ArrayList<>();
        for (Object[] r : DB.rows("SELECT g.nip, g.nama, IFNULL(m.nama_mapel,'-'), a.jam_masuk, a.jam_pulang, "
                + "IFNULL(a.status,'Belum Absen'), a.keterangan FROM guru g LEFT JOIN mapel m ON m.kode_mapel = g.kode_mapel "
                + "LEFT JOIN absensi_guru a ON a.nip = g.nip AND a.tanggal = ? ORDER BY g.nama", tgl)) {
            r[3] = UI.jam(DB.toTime(r[3]));
            r[4] = UI.jam(DB.toTime(r[4]));
            rows.add(r);
        }
        return rows;
    }

    private void loadAdmin() {
        UI.fill(model, dataHarian(UI.getDate(spTanggal)));
    }

    private void simpanStatus() {
        String nip = UI.selected(table, 0);
        if (nip == null) {
            throw new IllegalArgumentException("Pilih guru pada tabel terlebih dahulu.");
        }
        String ket = txtKet.getText().trim();
        DB.exec("INSERT INTO absensi_guru (nip, tanggal, status, keterangan) VALUES (?,?,?,?) "
                + "ON CONFLICT(nip, tanggal) DO UPDATE SET status = excluded.status, keterangan = excluded.keterangan",
                nip, UI.getDate(spTanggal), UI.id(cbStatus), ket.isEmpty() ? null : ket);
        txtKet.setText("");
        loadAdmin();
    }

    private void tandaiAlpha() {
        LocalDate tgl = UI.getDate(spTanggal);
        if (!UI.confirm(this, "Tandai semua guru yang belum absen pada " + UI.tgl(tgl) + " sebagai Alpha?")) {
            return;
        }
        int n = DB.exec("INSERT INTO absensi_guru (nip, tanggal, status, keterangan) SELECT g.nip, ?, 'Alpha', 'Tidak absen' "
                + "FROM guru g WHERE NOT EXISTS (SELECT 1 FROM absensi_guru a WHERE a.nip = g.nip AND a.tanggal = ?)", tgl, tgl);
        UI.info(this, n + " guru ditandai Alpha.");
        loadAdmin();
    }

    private void cetakHarian() {
        LocalDate tgl = UI.getDate(spTanggal);
        Report r = new Report("Daftar Hadir Guru", UI.hariTgl(tgl));
        r.table(new String[]{"NIP", "Nama Guru", "Mata Pelajaran", "Masuk", "Pulang", "Status", "Keterangan"}, dataHarian(tgl));
        r.ttd(new String[]{"Kepala Sekolah", Session.kepalaSekolah, "NIP. " + Session.nipKepsek});
        r.show(this);
    }
}

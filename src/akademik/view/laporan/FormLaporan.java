package akademik.view.laporan;

import akademik.config.DB;
import akademik.config.Session;
import akademik.util.Report;
import akademik.util.SppService;
import akademik.util.UI;
import akademik.util.UI.Item;
import akademik.view.BasePanel;
import akademik.view.siswa.FormRaport;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.ListSelectionModel;
import javax.swing.border.EmptyBorder;

/**
 * FORM LAPORAN - pusat semua laporan (report).
 *  Admin : 8 laporan.   Guru : laporan akademik (absensi siswa, kelayakan ujian, nilai, raport).
 */
public class FormLaporan extends BasePanel {

    private static final String R_SISWA = "Laporan Data Siswa";
    private static final String R_GURU = "Laporan Data Guru";
    private static final String R_ABS_SISWA = "Rekap Absensi Siswa";
    private static final String R_ABS_GURU = "Rekap Absensi Guru";
    private static final String R_SPP = "Laporan Pembayaran SPP";
    private static final String R_TUNGGAKAN = "Laporan Tunggakan SPP & Kelayakan Ujian";
    private static final String R_NILAI = "Laporan Nilai Siswa";
    private static final String R_RAPORT = "Raport Siswa";

    /** laporan -> {deskripsi, parameter yang dipakai} */
    private final Map<String, String[]> reports = new LinkedHashMap<>();
    private final JList<String> list;
    private final JLabel lblDesc = new JLabel();

    private final JComboBox<Item> cbKelas = UI.combo();
    private final JComboBox<Item> cbMapel = UI.combo();
    private final JComboBox<Item> cbSiswa = UI.combo();
    private final JComboBox<Item> cbStatus = UI.comboOf(null, "Semua Status", "Lunas", "Lunas",
            "Menunggu Verifikasi", "Menunggu Verifikasi", "Ditolak", "Ditolak");
    private final JComboBox<Item> cbJenis = UI.comboOf("UTS", "UTS", "UAS", "UAS");
    private final JSpinner spDari = UI.dateSpinner();
    private final JSpinner spSampai = UI.dateSpinner();
    private final Map<String, JComponent[]> params = new LinkedHashMap<>();

    public FormLaporan() {
        super("Laporan", "Pilih jenis laporan, atur parameter, lalu klik Tampilkan. Laporan dapat dicetak atau diunduh.");
        if (Session.isAdmin()) {
            reports.put(R_SISWA, new String[]{"Daftar seluruh siswa per kelas.", "kelas"});
            reports.put(R_GURU, new String[]{"Daftar guru beserta mata pelajaran dan perwalian.", ""});
            reports.put(R_ABS_SISWA, new String[]{"Rekap kehadiran siswa (H/I/S/A) dalam periode tertentu.", "kelas,dari,sampai"});
            reports.put(R_ABS_GURU, new String[]{"Rekap kehadiran guru dalam periode tertentu.", "dari,sampai"});
            reports.put(R_SPP, new String[]{"Daftar transaksi pembayaran SPP dan total pemasukan.", "dari,sampai,status"});
        } else {
            reports.put(R_ABS_SISWA, new String[]{"Rekap kehadiran siswa (H/I/S/A) dalam periode tertentu.", "kelas,dari,sampai"});
        }
        reports.put(R_TUNGGAKAN, new String[]{"Siswa yang belum melunasi SPP tidak dapat mengikuti ujian. "
            + "Laporan ini menjadi daftar peserta ujian.", "kelas,jenis"});
        reports.put(R_NILAI, new String[]{"Nilai tugas, UTS, UAS dan nilai akhir siswa pada semester aktif.", "kelas,mapel"});
        reports.put(R_RAPORT, new String[]{"Raport siswa pada semester aktif.", "siswa"});

        String sqlKelas = "SELECT id_kelas, nama_kelas FROM kelas ORDER BY tingkat, id_kelas";
        UI.loadCombo(cbKelas, "Semua Kelas", sqlKelas);
        if (Session.isGuru()) {
            Object[] m = Session.mapelGuru();
            cbMapel.removeAllItems();
            if (m != null) {
                cbMapel.addItem(new Item(DB.str(m[0]), DB.str(m[1])));
            }
        } else {
            UI.loadCombo(cbMapel, "Semua Mapel", "SELECT kode_mapel, nama_mapel FROM mapel ORDER BY no_urut");
        }
        UI.loadCombo(cbSiswa, null, "SELECT s.nis, CONCAT(s.nis, ' - ', s.nama, ' (', IFNULL(k.nama_kelas,'-'), ')') "
                + "FROM siswa s LEFT JOIN kelas k ON k.id_kelas = s.id_kelas ORDER BY k.tingkat, s.id_kelas, s.nama");
        LocalDate[] sem = Session.rentangSemester(Session.tahunAjaran, Session.semester);
        UI.setDate(spDari, sem[0]);
        UI.setDate(spSampai, LocalDate.now().isBefore(sem[1]) ? LocalDate.now() : sem[1]);

        list = new JList<>(reports.keySet().toArray(new String[0]));
        list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        list.setFixedCellHeight(38);
        list.setCellRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> l, Object v, int i, boolean s, boolean f) {
                super.getListCellRendererComponent(l, v, i, s, false);
                setBorder(new EmptyBorder(0, 12, 0, 12));
                setFont(s ? UI.BOLD : UI.FONT);
                return this;
            }
        });
        list.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                updateParams();
            }
        });
        JPanel left = UI.card("Jenis Laporan", UI.scroll(list));
        left.setPreferredSize(new Dimension(340, 10));
        body.add(left, BorderLayout.WEST);

        // panel parameter
        JPanel form = new JPanel(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(5, 4, 5, 12);
        c.anchor = GridBagConstraints.WEST;
        addParam(form, c, "kelas", "Kelas", cbKelas);
        addParam(form, c, "mapel", "Mata Pelajaran", cbMapel);
        addParam(form, c, "siswa", "Siswa", cbSiswa);
        addParam(form, c, "jenis", "Jenis Ujian", cbJenis);
        addParam(form, c, "dari", "Dari Tanggal", spDari);
        addParam(form, c, "sampai", "Sampai Tanggal", spSampai);
        addParam(form, c, "status", "Status Pembayaran", cbStatus);

        JButton bTampil = UI.button("Tampilkan Laporan", UI.PRIMARY);
        bTampil.addActionListener(e -> run(this::tampil));
        lblDesc.setForeground(UI.GRAY);
        JPanel right = new JPanel(new BorderLayout(0, 12));
        right.add(lblDesc, BorderLayout.NORTH);
        right.add(form, BorderLayout.CENTER);
        right.add(UI.row(bTampil), BorderLayout.SOUTH);
        JPanel rightWrap = new JPanel(new BorderLayout());
        rightWrap.setOpaque(false);
        rightWrap.add(UI.card("Parameter Laporan", right), BorderLayout.NORTH);
        body.add(rightWrap, BorderLayout.CENTER);
        list.setSelectedIndex(0);
    }

    private void addParam(JPanel form, GridBagConstraints c, String key, String label, JComponent comp) {
        JLabel l = new JLabel(label);
        c.gridy = params.size();
        c.gridx = 0;
        c.weightx = 0;
        c.fill = GridBagConstraints.NONE;
        form.add(l, c);
        c.gridx = 1;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        comp.setPreferredSize(new Dimension(320, comp.getPreferredSize().height));
        form.add(comp, c);
        params.put(key, new JComponent[]{l, comp});
    }

    private void updateParams() {
        String name = list.getSelectedValue();
        if (name == null) {
            return;
        }
        String[] info = reports.get(name);
        lblDesc.setText("<html><b>" + name + "</b><br>" + info[0] + "</html>");
        List<String> used = Arrays.asList(info[1].split(","));
        for (Map.Entry<String, JComponent[]> e : params.entrySet()) {
            for (JComponent comp : e.getValue()) {
                comp.setVisible(used.contains(e.getKey()));
            }
        }
        revalidate();
        repaint();
    }

    private void tampil() {
        String name = list.getSelectedValue();
        if (name == null) {
            return;
        }
        LocalDate dari = UI.getDate(spDari);
        LocalDate sampai = UI.getDate(spSampai);
        if (dari.isAfter(sampai)) {
            throw new IllegalArgumentException("Tanggal awal tidak boleh melebihi tanggal akhir.");
        }
        Report r;
        switch (name) {
            case R_SISWA:
                r = laporanSiswa(UI.id(cbKelas));
                break;
            case R_GURU:
                r = laporanGuru();
                break;
            case R_ABS_SISWA:
                r = rekapAbsensiSiswa(UI.id(cbKelas), dari, sampai);
                break;
            case R_ABS_GURU:
                r = rekapAbsensiGuru(dari, sampai);
                break;
            case R_SPP:
                r = laporanSpp(dari, sampai, UI.id(cbStatus));
                break;
            case R_TUNGGAKAN:
                r = laporanTunggakan(UI.id(cbKelas), UI.id(cbJenis));
                break;
            case R_NILAI:
                if (Session.isGuru() && UI.id(cbMapel) == null) {
                    throw new IllegalArgumentException("Anda belum memiliki mata pelajaran.");
                }
                r = laporanNilai(UI.id(cbKelas), UI.id(cbMapel));
                break;
            default:
                if (UI.id(cbSiswa) == null) {
                    throw new IllegalArgumentException("Pilih siswa terlebih dahulu.");
                }
                r = FormRaport.build(UI.id(cbSiswa), Session.tahunAjaran, Session.semester);
        }
        r.show(this);
    }

    private String namaKelas(String id) {
        return id == null ? "Semua Kelas" : "Kelas " + DB.str(DB.value("SELECT nama_kelas FROM kelas WHERE id_kelas = ?", id));
    }

    private String periode(LocalDate a, LocalDate b) {
        return "Periode " + UI.tgl(a) + " s.d. " + UI.tgl(b);
    }

    private String[] ttdKepsek() {
        return new String[]{"Kepala Sekolah", Session.kepalaSekolah, "NIP. " + Session.nipKepsek};
    }

    // ================================================================ 1. DATA SISWA
    private Report laporanSiswa(String kelas) {
        Report r = new Report(R_SISWA, namaKelas(kelas) + " - " + Session.periode());
        List<Object[]> rows = new ArrayList<>();
        for (Object[] x : DB.rows("SELECT k.nama_kelas, s.no_absen, s.nis, s.nama, s.tanggal_lahir, s.jenis_kelamin, "
                + "s.berat_badan, s.tinggi_badan FROM siswa s LEFT JOIN kelas k ON k.id_kelas = s.id_kelas "
                + "WHERE (? IS NULL OR s.id_kelas = ?) ORDER BY k.tingkat, s.id_kelas, s.no_absen, s.nama", kelas, kelas)) {
            x[4] = UI.tgl(DB.toDate(x[4]));
            x[6] = UI.angka(x[6]);
            x[7] = UI.angka(x[7]);
            rows.add(x);
        }
        r.table(new String[]{"Kelas", "No Absen", "NIS", "Nama Lengkap", "Tanggal Lahir", "Jenis Kelamin", "BB (kg)", "TB (cm)"},
                rows, null, false);
        r.para("Jumlah siswa: " + rows.size() + " orang.");
        return r.ttd(ttdKepsek());
    }

    // ================================================================ 2. DATA GURU
    private Report laporanGuru() {
        Report r = new Report(R_GURU, Session.periode());
        List<Object[]> rows = DB.rows("SELECT g.nip, g.nama, IF(g.jenis_kelamin='L','Laki-laki','Perempuan'), "
                + "IFNULL(m.nama_mapel,'-'), IFNULL((SELECT GROUP_CONCAT(k.nama_kelas) FROM kelas k WHERE k.nip_wali = g.nip),'-'), "
                + "g.no_hp FROM guru g LEFT JOIN mapel m ON m.kode_mapel = g.kode_mapel ORDER BY g.nama");
        r.table(new String[]{"NIP / ID", "Nama Guru", "Jenis Kelamin", "Mata Pelajaran", "Wali Kelas", "No. HP"}, rows);
        r.para("Jumlah guru: " + rows.size() + " orang.");
        return r.ttd(ttdKepsek());
    }

    // ================================================================ 3. REKAP ABSENSI SISWA
    private Report rekapAbsensiSiswa(String kelas, LocalDate dari, LocalDate sampai) {
        Report r = new Report(R_ABS_SISWA, namaKelas(kelas) + " - " + periode(dari, sampai));
        List<Object[]> rows = new ArrayList<>();
        for (Object[] x : DB.rows("SELECT s.nis, s.nama, k.nama_kelas, SUM(a.status='Hadir'), SUM(a.status='Izin'), "
                + "SUM(a.status='Sakit'), SUM(a.status='Alpha'), COUNT(a.id_absensi) FROM siswa s "
                + "LEFT JOIN kelas k ON k.id_kelas = s.id_kelas "
                + "LEFT JOIN absensi_siswa a ON a.nis = s.nis AND a.tanggal BETWEEN ? AND ? "
                + "WHERE (? IS NULL OR s.id_kelas = ?) GROUP BY s.nis, s.nama, k.nama_kelas, k.tingkat "
                + "ORDER BY k.tingkat, k.nama_kelas, s.nama", dari, sampai, kelas, kelas)) {
            int h = DB.toInt(x[3]);
            int total = DB.toInt(x[7]);
            rows.add(new Object[]{x[0], x[1], x[2], h, DB.toInt(x[4]), DB.toInt(x[5]), DB.toInt(x[6]),
                total == 0 ? "-" : UI.angka(h * 100.0 / total) + "%"});
        }
        r.table(new String[]{"NIS", "Nama Siswa", "Kelas", "Hadir", "Izin", "Sakit", "Alpha", "% Kehadiran"}, rows);
        return r.ttd(ttdKepsek());
    }

    // ================================================================ 4. REKAP ABSENSI GURU
    private Report rekapAbsensiGuru(LocalDate dari, LocalDate sampai) {
        Report r = new Report(R_ABS_GURU, periode(dari, sampai));
        List<Object[]> rows = new ArrayList<>();
        for (Object[] x : DB.rows("SELECT g.nip, g.nama, IFNULL(m.nama_mapel,'-'), SUM(a.status='Hadir'), SUM(a.status='Izin'), "
                + "SUM(a.status='Sakit'), SUM(a.status='Alpha'), SUM(a.keterangan='Terlambat'), COUNT(a.id_absensi) FROM guru g "
                + "LEFT JOIN mapel m ON m.kode_mapel = g.kode_mapel "
                + "LEFT JOIN absensi_guru a ON a.nip = g.nip AND a.tanggal BETWEEN ? AND ? "
                + "GROUP BY g.nip, g.nama, m.nama_mapel ORDER BY g.nama", dari, sampai)) {
            int h = DB.toInt(x[3]);
            int total = DB.toInt(x[8]);
            rows.add(new Object[]{x[0], x[1], x[2], h, DB.toInt(x[4]), DB.toInt(x[5]), DB.toInt(x[6]), DB.toInt(x[7]),
                total == 0 ? "-" : UI.angka(h * 100.0 / total) + "%"});
        }
        r.table(new String[]{"NIP", "Nama Guru", "Mata Pelajaran", "Hadir", "Izin", "Sakit", "Alpha", "Terlambat", "% Kehadiran"}, rows);
        return r.ttd(ttdKepsek());
    }

    // ================================================================ 5. PEMBAYARAN SPP
    private Report laporanSpp(LocalDate dari, LocalDate sampai, String status) {
        Report r = new Report(R_SPP, periode(dari, sampai) + (status == null ? "" : " - Status " + status));
        List<Object[]> rows = new ArrayList<>();
        long totalLunas = 0;
        for (Object[] x : DB.rows("SELECT p.no_transaksi, DATE_FORMAT(p.tanggal,'%d-%m-%Y'), s.nis, s.nama, IFNULL(k.nama_kelas,'-'), "
                + "(SELECT " + DB.groupConcat("d.bulan", ", ") + " FROM detail_pembayaran_spp d "
                + "WHERE d.no_transaksi = p.no_transaksi), p.metode, p.status, p.total FROM pembayaran_spp p "
                + "JOIN siswa s ON s.nis = p.nis LEFT JOIN kelas k ON k.id_kelas = s.id_kelas "
                + "WHERE DATE(p.tanggal) BETWEEN ? AND ? AND (? IS NULL OR p.status = ?) ORDER BY p.tanggal",
                dari, sampai, status, status)) {
            long t = DB.toLong(x[8]);
            if ("Lunas".equals(x[7])) {
                totalLunas += t;
            }
            x[8] = UI.rupiah(t);
            rows.add(x);
        }
        r.table(new String[]{"No. Transaksi", "Tanggal", "NIS", "Nama Siswa", "Kelas", "Bulan", "Metode", "Status", "Jumlah"}, rows,
                new Object[]{"TOTAL PEMASUKAN (LUNAS)", "", "", "", "", "", "", "", UI.rupiah(totalLunas)}, true);
        r.para("Terbilang: " + UI.terbilang(totalLunas));
        return r.ttd(new String[]{"Bendahara", Session.nama, ""});
    }

    // ================================================================ 6. TUNGGAKAN SPP & KELAYAKAN UJIAN
    private Report laporanTunggakan(String kelas, String jenis) {
        Report r = new Report("Daftar Peserta & Kelayakan " + SppService.namaUjian(jenis), namaKelas(kelas) + " - " + Session.periode());
        List<Object[]> rows = new ArrayList<>();
        int boleh = 0;
        for (Object[] x : DB.rows("SELECT s.nis, s.nama, k.nama_kelas FROM siswa s LEFT JOIN kelas k ON k.id_kelas = s.id_kelas "
                + "WHERE (? IS NULL OR s.id_kelas = ?) ORDER BY k.tingkat, s.id_kelas, s.nama", kelas, kelas)) {
            List<String> t = SppService.tunggakan(DB.str(x[0]), jenis);
            if (t.isEmpty()) {
                boleh++;
            }
            rows.add(new Object[]{x[0], x[1], x[2], t.isEmpty() ? "Lunas" : String.join(", ", t),
                t.isEmpty() ? "-" : UI.rupiah((long) t.size() * Session.nominalSpp),
                t.isEmpty() ? "BOLEH IKUT UJIAN" : "TIDAK BOLEH IKUT UJIAN"});
        }
        r.para("Syarat " + jenis + ": SPP bulan " + String.join(", ", labels(jenis)) + " harus sudah LUNAS.");
        r.table(new String[]{"NIS", "Nama Siswa", "Kelas", "Bulan Belum Lunas", "Tunggakan", "Status Ujian"}, rows);
        r.para("Boleh mengikuti ujian: " + boleh + " siswa.  Tidak boleh mengikuti ujian: " + (rows.size() - boleh) + " siswa.");
        return r.ttd(ttdKepsek());
    }

    private List<String> labels(String jenis) {
        List<String> out = new ArrayList<>();
        for (int b : SppService.bulanWajib(Session.semester, jenis)) {
            out.add(SppService.labelBulan(b, Session.tahunAjaran));
        }
        return out;
    }

    // ================================================================ 7. NILAI SISWA
    private Report laporanNilai(String kelas, String mapel) {
        String judulMapel = mapel == null ? "Semua Mata Pelajaran"
                : DB.str(DB.value("SELECT nama_mapel FROM mapel WHERE kode_mapel = ?", mapel));
        Report r = new Report(R_NILAI, judulMapel + " - " + namaKelas(kelas) + " - " + Session.periode());
        List<Object[]> rows = new ArrayList<>();
        for (Object[] x : DB.rows("SELECT s.nis, s.nama, k.nama_kelas, m.nama_mapel, n.nilai_tugas, n.nilai_uts, n.nilai_uas, "
                + "n.nilai_akhir, n.predikat, m.kkm FROM nilai n JOIN siswa s ON s.nis = n.nis "
                + "JOIN mapel m ON m.kode_mapel = n.kode_mapel LEFT JOIN kelas k ON k.id_kelas = s.id_kelas "
                + "WHERE n.tahun_ajaran = ? AND n.semester = ? AND (? IS NULL OR s.id_kelas = ?) AND (? IS NULL OR n.kode_mapel = ?) "
                + "ORDER BY k.tingkat, s.id_kelas, s.nama, m.no_urut",
                Session.tahunAjaran, Session.semester, kelas, kelas, mapel, mapel)) {
            Double akhir = DB.toDouble(x[7]);
            rows.add(new Object[]{x[0], x[1], x[2], x[3], UI.angka(x[4]), UI.angka(x[5]), UI.angka(x[6]), UI.angka(x[7]),
                x[8] == null ? "-" : x[8], akhir == null ? "-" : akhir >= DB.toInt(x[9]) ? "Tuntas" : "Belum Tuntas"});
        }
        r.table(new String[]{"NIS", "Nama Siswa", "Kelas", "Mata Pelajaran", "Tugas", "UTS", "UAS", "Akhir", "Predikat", "Ket."}, rows);
        r.para("Nilai Akhir = 30% Tugas + 30% UTS + 40% UAS. Predikat: A >= 90, B >= 80, C >= 70, D < 70.");
        if (Session.isGuru()) {
            return r.ttd(new String[]{"Guru Mata Pelajaran", Session.nama, "NIP. " + Session.refId});
        }
        return r.ttd(ttdKepsek());
    }
}

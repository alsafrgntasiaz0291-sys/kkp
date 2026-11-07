package akademik.view.akademik;

import akademik.config.DB;
import akademik.config.Session;
import akademik.util.Report;
import akademik.util.SppService;
import akademik.util.UI;
import akademik.util.UI.Item;
import akademik.view.BasePanel;
import java.awt.BorderLayout;
import java.time.LocalDate;
import java.time.LocalTime;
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
 * FORM JADWAL UJIAN - Admin: kelola jadwal UTS/UAS. Guru: hanya melihat & mencetak.
 */
public class FormJadwalUjian extends BasePanel {

    static final String SQL_HARI = "DATE_FORMAT(j.tanggal,'%W, %d %M %Y')";
    static final String SQL_JAM = "CONCAT(TIME_FORMAT(j.jam_mulai,'%H:%i'),' - ',TIME_FORMAT(j.jam_selesai,'%H:%i'))";

    private final boolean editable;
    private final JComboBox<Item> cbJenis = UI.comboOf("UTS", "UTS - Ujian Tengah Semester", "UAS", "UAS - Ujian Akhir Semester");
    private final JComboBox<Item> cbKelas = UI.combo();
    private final JComboBox<Item> cbMapel = UI.combo();
    private final JSpinner spTanggal = UI.dateSpinner();
    private final JSpinner spMulai = UI.timeSpinner();
    private final JSpinner spSelesai = UI.timeSpinner();
    private final JTextField txtRuang = UI.field();
    private final JComboBox<Item> cbFJenis = UI.comboOf(null, "Semua Ujian", "UTS", "UTS", "UAS", "UAS");
    private final JComboBox<Item> cbFKelas = UI.combo();
    private final DefaultTableModel model = UI.model("ID", "Jenis", "Hari, Tanggal", "Jam", "Kelas", "Mata Pelajaran", "Ruang");
    private final JTable table = UI.table(model);
    private Integer selectedId;

    public FormJadwalUjian(boolean editable) {
        super("Jadwal Ujian", Session.periode() + (editable ? "" : "  (hanya lihat)"));
        this.editable = editable;
        String sqlKelas = "SELECT id_kelas, nama_kelas FROM kelas ORDER BY tingkat, id_kelas";
        UI.loadCombo(cbKelas, null, sqlKelas);
        UI.loadCombo(cbFKelas, "Semua Kelas", sqlKelas);
        UI.loadCombo(cbMapel, null, "SELECT kode_mapel, nama_mapel FROM mapel ORDER BY no_urut");
        UI.setTime(spMulai, LocalTime.of(7, 30));
        UI.setTime(spSelesai, LocalTime.of(9, 0));

        if (editable) {
            JPanel form = UI.form(4, "Jenis Ujian", cbJenis, "Kelas", cbKelas, "Mata Pelajaran", cbMapel, "Tanggal", spTanggal,
                    "Jam Mulai", spMulai, "Jam Selesai", spSelesai, "Ruang", txtRuang);
            JButton bTambah = UI.button("Tambah", UI.SUCCESS);
            JButton bUbah = UI.button("Ubah", UI.PRIMARY);
            JButton bHapus = UI.button("Hapus", UI.DANGER);
            JButton bBersih = UI.button("Bersihkan", UI.GRAY);
            bTambah.addActionListener(e -> run(this::tambah));
            bUbah.addActionListener(e -> run(this::ubah));
            bHapus.addActionListener(e -> run(this::hapus));
            bBersih.addActionListener(e -> bersih());
            JPanel top = new JPanel(new BorderLayout());
            top.add(form, BorderLayout.CENTER);
            top.add(UI.row(bTambah, bUbah, bHapus, bBersih), BorderLayout.SOUTH);
            body.add(UI.card("Form Jadwal Ujian", top), BorderLayout.NORTH);
            table.getSelectionModel().addListSelectionListener(e -> {
                if (!e.getValueIsAdjusting()) {
                    run(this::pilih);
                }
            });
        }

        JButton bCetak = UI.button("Cetak Jadwal", UI.PURPLE);
        bCetak.addActionListener(e -> run(() -> laporan(UI.id(cbFJenis), UI.id(cbFKelas)).show(this)));
        JPanel list = new JPanel(new BorderLayout(0, 8));
        list.add(UI.row(new JLabel("Jenis:"), cbFJenis, new JLabel("Kelas:"), cbFKelas, bCetak), BorderLayout.NORTH);
        list.add(UI.scroll(table), BorderLayout.CENTER);
        body.add(UI.card("Daftar Jadwal Ujian", list), BorderLayout.CENTER);
        UI.widths(table, 40, 60, 220, 110, 90, 220, 100);

        cbFJenis.addActionListener(e -> run(this::load));
        cbFKelas.addActionListener(e -> run(this::load));
        load();
    }

    private void load() {
        String jenis = UI.id(cbFJenis);
        String kelas = UI.id(cbFKelas);
        UI.fill(model, DB.rows("SELECT j.id_jadwal, j.jenis_ujian, " + SQL_HARI + ", " + SQL_JAM + ", k.nama_kelas, m.nama_mapel, j.ruang "
                + "FROM jadwal_ujian j JOIN kelas k ON k.id_kelas = j.id_kelas JOIN mapel m ON m.kode_mapel = j.kode_mapel "
                + "WHERE j.tahun_ajaran = ? AND j.semester = ? AND (? IS NULL OR j.jenis_ujian = ?) AND (? IS NULL OR j.id_kelas = ?) "
                + "ORDER BY j.jenis_ujian DESC, j.tanggal, j.jam_mulai, k.tingkat, k.id_kelas",
                Session.tahunAjaran, Session.semester, jenis, jenis, kelas, kelas));
    }

    private void pilih() {
        String id = UI.selected(table, 0);
        if (id == null) {
            return;
        }
        Object[] r = DB.row("SELECT jenis_ujian, id_kelas, kode_mapel, tanggal, jam_mulai, jam_selesai, ruang "
                + "FROM jadwal_ujian WHERE id_jadwal = ?", Integer.valueOf(id));
        if (r == null) {
            return;
        }
        selectedId = Integer.valueOf(id);
        UI.select(cbJenis, DB.str(r[0]));
        UI.select(cbKelas, DB.str(r[1]));
        UI.select(cbMapel, DB.str(r[2]));
        UI.setDate(spTanggal, DB.toDate(r[3]));
        UI.setTime(spMulai, DB.toTime(r[4]));
        UI.setTime(spSelesai, DB.toTime(r[5]));
        txtRuang.setText(DB.str(r[6]));
    }

    private void validasi(int excludeId) {
        if (UI.id(cbKelas) == null || UI.id(cbMapel) == null) {
            throw new IllegalArgumentException("Kelas dan mata pelajaran wajib dipilih.");
        }
        LocalTime mulai = UI.getTime(spMulai);
        LocalTime selesai = UI.getTime(spSelesai);
        if (!selesai.isAfter(mulai)) {
            throw new IllegalArgumentException("Jam selesai harus lebih besar dari jam mulai.");
        }
        int dobel = DB.toInt(DB.value("SELECT COUNT(*) FROM jadwal_ujian WHERE tahun_ajaran = ? AND semester = ? "
                + "AND jenis_ujian = ? AND id_kelas = ? AND kode_mapel = ? AND id_jadwal <> ?",
                Session.tahunAjaran, Session.semester, UI.id(cbJenis), UI.id(cbKelas), UI.id(cbMapel), excludeId));
        if (dobel > 0) {
            throw new IllegalArgumentException("Mata pelajaran ini sudah dijadwalkan untuk kelas & jenis ujian yang sama.");
        }
        int bentrok = DB.toInt(DB.value("SELECT COUNT(*) FROM jadwal_ujian WHERE id_kelas = ? AND tanggal = ? "
                + "AND id_jadwal <> ? AND jam_mulai < ? AND jam_selesai > ?",
                UI.id(cbKelas), UI.getDate(spTanggal), excludeId, selesai, mulai));
        if (bentrok > 0) {
            throw new IllegalArgumentException("Jadwal bentrok dengan ujian lain di kelas yang sama pada jam tersebut.");
        }
    }

    private void tambah() {
        validasi(0);
        DB.exec("INSERT INTO jadwal_ujian (tahun_ajaran, semester, jenis_ujian, id_kelas, kode_mapel, tanggal, jam_mulai, "
                + "jam_selesai, ruang) VALUES (?,?,?,?,?,?,?,?,?)", Session.tahunAjaran, Session.semester, UI.id(cbJenis),
                UI.id(cbKelas), UI.id(cbMapel), UI.getDate(spTanggal), UI.getTime(spMulai), UI.getTime(spSelesai),
                txtRuang.getText().trim());
        UI.info(this, "Jadwal ujian berhasil ditambahkan.");
        bersih();
        load();
    }

    private void ubah() {
        if (selectedId == null) {
            throw new IllegalArgumentException("Pilih jadwal pada tabel terlebih dahulu.");
        }
        validasi(selectedId);
        DB.exec("UPDATE jadwal_ujian SET jenis_ujian = ?, id_kelas = ?, kode_mapel = ?, tanggal = ?, jam_mulai = ?, "
                + "jam_selesai = ?, ruang = ? WHERE id_jadwal = ?", UI.id(cbJenis), UI.id(cbKelas), UI.id(cbMapel),
                UI.getDate(spTanggal), UI.getTime(spMulai), UI.getTime(spSelesai), txtRuang.getText().trim(), selectedId);
        UI.info(this, "Jadwal ujian berhasil diubah.");
        bersih();
        load();
    }

    private void hapus() {
        if (selectedId == null) {
            throw new IllegalArgumentException("Pilih jadwal pada tabel terlebih dahulu.");
        }
        if (UI.confirm(this, "Hapus jadwal ujian yang dipilih?")) {
            DB.exec("DELETE FROM jadwal_ujian WHERE id_jadwal = ?", selectedId);
            bersih();
            load();
        }
    }

    private void bersih() {
        selectedId = null;
        txtRuang.setText("");
        UI.setDate(spTanggal, LocalDate.now());
        table.clearSelection();
    }

    /** Laporan jadwal ujian (dipakai juga oleh siswa untuk "unduh jadwal ujian"). */
    public static Report laporan(String jenis, String idKelas) {
        Report r = new Report("Jadwal " + (jenis == null ? "Ujian" : SppService.namaUjian(jenis)), Session.periode());
        if (idKelas != null) {
            Object nama = DB.value("SELECT nama_kelas FROM kelas WHERE id_kelas = ?", idKelas);
            r.info("Kelas", DB.str(nama), "Tahun Ajaran", Session.tahunAjaran);
        }
        List<Object[]> rows = DB.rows("SELECT j.jenis_ujian, " + SQL_HARI + ", " + SQL_JAM + ", k.nama_kelas, m.nama_mapel, j.ruang "
                + "FROM jadwal_ujian j JOIN kelas k ON k.id_kelas = j.id_kelas JOIN mapel m ON m.kode_mapel = j.kode_mapel "
                + "WHERE j.tahun_ajaran = ? AND j.semester = ? AND (? IS NULL OR j.jenis_ujian = ?) AND (? IS NULL OR j.id_kelas = ?) "
                + "ORDER BY j.jenis_ujian DESC, j.tanggal, j.jam_mulai, k.tingkat, k.id_kelas",
                Session.tahunAjaran, Session.semester, jenis, jenis, idKelas, idKelas);
        r.table(new String[]{"Ujian", "Hari, Tanggal", "Jam", "Kelas", "Mata Pelajaran", "Ruang"}, rows);
        r.para("Catatan: hanya siswa yang telah melunasi SPP yang dapat mencetak kartu ujian dan mengikuti ujian.");
        r.ttd(new String[]{"Kepala Sekolah", Session.kepalaSekolah, "NIP. " + Session.nipKepsek});
        return r;
    }
}

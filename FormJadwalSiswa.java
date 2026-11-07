package akademik.view.siswa;

import akademik.config.DB;
import akademik.config.Session;
import akademik.util.Report;
import akademik.util.SppService;
import akademik.util.UI;
import akademik.util.UI.Item;
import akademik.view.BasePanel;
import akademik.view.akademik.FormJadwalUjian;
import java.awt.BorderLayout;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;

/**
 * FORM JADWAL & KARTU UJIAN (Siswa)
 *  - lihat & unduh jadwal ujian kelasnya
 *  - cetak kartu ujian -> DITOLAK bila SPP belum lunas (siswa tidak dapat mengikuti ujian)
 */
public class FormJadwalSiswa extends BasePanel {

    private final JComboBox<Item> cbJenis = UI.comboOf("UTS", "UTS - Ujian Tengah Semester", "UAS", "UAS - Ujian Akhir Semester");
    private final JLabel lblStatus = UI.alert();
    private final DefaultTableModel model = UI.model("Hari, Tanggal", "Jam", "Mata Pelajaran", "Ruang");
    private final JTable table = UI.table(model);
    private final JButton bKartu = UI.button("Cetak Kartu Ujian", UI.PRIMARY);
    private final String idKelas;
    private final String namaKelas;

    public FormJadwalSiswa() {
        super("Jadwal & Kartu Ujian", Session.periode());
        Object[] s = Session.infoSiswa(Session.refId);
        idKelas = s == null ? null : DB.str(s[2]);
        namaKelas = s == null ? "-" : DB.str(s[3]);

        JButton bUnduh = UI.button("Unduh Jadwal Ujian", UI.SUCCESS);
        JButton bLihat = UI.button("Lihat / Cetak Jadwal", UI.INFO);
        bUnduh.addActionListener(e -> run(() -> FormJadwalUjian.laporan(UI.id(cbJenis), idKelas).save(this)));
        bLihat.addActionListener(e -> run(() -> FormJadwalUjian.laporan(UI.id(cbJenis), idKelas).show(this)));
        bKartu.addActionListener(e -> run(this::cetakKartu));
        cbJenis.addActionListener(e -> run(this::load));

        JPanel top = new JPanel(new BorderLayout(0, 8));
        top.add(UI.row(new JLabel("Jenis Ujian:"), cbJenis, new JLabel("  Kelas: " + namaKelas + "   "), bLihat, bUnduh, bKartu),
                BorderLayout.NORTH);
        top.add(lblStatus, BorderLayout.CENTER);
        body.add(UI.card(null, top), BorderLayout.NORTH);
        body.add(UI.card("Jadwal Ujian Kelas " + namaKelas, UI.scroll(table)), BorderLayout.CENTER);
        UI.widths(table, 240, 120, 260, 120);
        load();
    }

    private void load() {
        String jenis = UI.id(cbJenis);
        UI.fill(model, DB.rows("SELECT DATE_FORMAT(j.tanggal,'%W, %d %M %Y'), "
                + "CONCAT(TIME_FORMAT(j.jam_mulai,'%H:%i'),' - ',TIME_FORMAT(j.jam_selesai,'%H:%i')), m.nama_mapel, j.ruang "
                + "FROM jadwal_ujian j JOIN mapel m ON m.kode_mapel = j.kode_mapel WHERE j.id_kelas = ? AND j.tahun_ajaran = ? "
                + "AND j.semester = ? AND j.jenis_ujian = ? ORDER BY j.tanggal, j.jam_mulai",
                idKelas, Session.tahunAjaran, Session.semester, jenis));
        List<String> t = SppService.tunggakan(Session.refId, jenis);
        bKartu.setEnabled(t.isEmpty()); // kartu ujian tidak bisa dicetak bila SPP belum lunas
        bKartu.setToolTipText(t.isEmpty() ? null : "Lunasi SPP terlebih dahulu untuk mencetak kartu ujian");
        if (t.isEmpty()) {
            UI.setAlert(lblStatus, "<b>SPP LUNAS.</b> Anda dapat mencetak kartu ujian dan mengikuti " + SppService.namaUjian(jenis) + ".",
                    UI.SUCCESS);
        } else {
            UI.setAlert(lblStatus, "<b>SPP BELUM LUNAS</b> untuk bulan: " + String.join(", ", t) + ".<br>"
                    + "Anda <b>tidak dapat mencetak kartu ujian</b> dan <b>tidak dapat mengikuti ujian</b> sebelum melunasi SPP "
                    + "(menu Pembayaran SPP).", UI.DANGER);
        }
    }

    private void cetakKartu() {
        String jenis = UI.id(cbJenis);
        List<String> t = SppService.tunggakan(Session.refId, jenis);
        if (!t.isEmpty()) {
            UI.error(this, "Kartu ujian tidak dapat dicetak.\n\nAnda belum melunasi SPP bulan:\n- " + String.join("\n- ", t)
                    + "\n\nSiswa yang belum melunasi SPP tidak dapat mengikuti ujian.\n"
                    + "Silakan lakukan pembayaran pada menu Pembayaran SPP.\n"
                    + "(Pembayaran transfer harus diverifikasi admin terlebih dahulu.)");
            return;
        }
        if (model.getRowCount() == 0) {
            throw new IllegalArgumentException("Jadwal " + jenis + " untuk kelas Anda belum tersedia.");
        }
        kartu(Session.refId, jenis).show(this);
    }

    /** Kartu peserta ujian. */
    public static Report kartu(String nis, String jenis) {
        Object[] s = Session.infoSiswa(nis);
        String noPeserta = jenis + "-" + Session.tahunAjaran.replace("/", "") + "-" + ("Ganjil".equals(Session.semester) ? "1" : "2")
                + "-" + nis;
        List<Object[]> jadwal = DB.rows("SELECT DATE_FORMAT(j.tanggal,'%W, %d %M %Y'), "
                + "CONCAT(TIME_FORMAT(j.jam_mulai,'%H:%i'),' - ',TIME_FORMAT(j.jam_selesai,'%H:%i')), m.nama_mapel, j.ruang, '' "
                + "FROM jadwal_ujian j JOIN mapel m ON m.kode_mapel = j.kode_mapel WHERE j.id_kelas = ? AND j.tahun_ajaran = ? "
                + "AND j.semester = ? AND j.jenis_ujian = ? ORDER BY j.tanggal, j.jam_mulai",
                s[2], Session.tahunAjaran, Session.semester, jenis);
        Report r = new Report("Kartu Peserta " + SppService.namaUjian(jenis), Session.periode());
        r.info("No. Peserta", noPeserta, "Kelas", DB.str(s[3]),
                "Nama Siswa", DB.str(s[1]), "NIS", nis,
                "Status SPP", "LUNAS (terverifikasi)", "Wali Kelas", s[4] == null ? "-" : DB.str(s[4]));
        r.table(new String[]{"Hari, Tanggal", "Jam", "Mata Pelajaran", "Ruang", "Paraf Pengawas"}, jadwal);
        r.html("<p><b>Ketentuan:</b><br>1. Kartu ini wajib dibawa dan ditunjukkan kepada pengawas setiap mengikuti ujian.<br>"
                + "2. Peserta hadir 15 menit sebelum ujian dimulai.<br>3. Kartu tidak boleh dipinjamkan kepada orang lain.</p>");
        r.ttd(new String[]{"Kepala Sekolah", Session.kepalaSekolah, "NIP. " + Session.nipKepsek});
        return r;
    }
}

package akademik.view;

import akademik.config.DB;
import akademik.config.Session;
import akademik.util.SppService;
import akademik.util.UI;
import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.util.List;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;

/**
 * DASHBOARD - ringkasan informasi sesuai aktor yang login.
 */
public class PanelDashboard extends BasePanel {

    private static final String SQL_JADWAL = "SELECT j.jenis_ujian, DATE_FORMAT(j.tanggal,'%W, %d %M %Y'), "
            + "CONCAT(TIME_FORMAT(j.jam_mulai,'%H:%i'),' - ',TIME_FORMAT(j.jam_selesai,'%H:%i')), "
            + "k.nama_kelas, m.nama_mapel, j.ruang FROM jadwal_ujian j "
            + "JOIN kelas k ON k.id_kelas = j.id_kelas JOIN mapel m ON m.kode_mapel = j.kode_mapel "
            + "WHERE j.tahun_ajaran = ? AND j.semester = ? ";

    public PanelDashboard() {
        super("Dashboard", "Selamat datang, " + Session.nama + "  -  " + UI.hariTgl(LocalDate.now()));
        if (Session.isAdmin()) {
            admin();
        } else if (Session.isGuru()) {
            guru();
        } else {
            siswa();
        }
    }

    private int count(String sql, Object... p) {
        return DB.toInt(DB.value(sql, p));
    }

    private void admin() {
        int siswa = count("SELECT COUNT(*) FROM siswa");
        int guru = count("SELECT COUNT(*) FROM guru");
        int hadirSiswa = count("SELECT COUNT(*) FROM absensi_siswa WHERE tanggal = CURDATE() AND status = 'Hadir'");
        int hadirGuru = count("SELECT COUNT(*) FROM absensi_guru WHERE tanggal = CURDATE() AND status = 'Hadir'");
        int menunggu = count("SELECT COUNT(*) FROM pembayaran_spp WHERE status = 'Menunggu Verifikasi'");
        long masuk = DB.toLong(DB.value("SELECT SUM(total) FROM pembayaran_spp WHERE status = 'Lunas' "
                + "AND YEAR(tanggal) = YEAR(CURDATE()) AND MONTH(tanggal) = MONTH(CURDATE())"));

        JPanel cards = new JPanel(new GridLayout(2, 4, 14, 14));
        cards.setOpaque(false);
        cards.add(UI.statCard("Jumlah Siswa", String.valueOf(siswa), "siswa aktif", UI.PRIMARY));
        cards.add(UI.statCard("Jumlah Guru", String.valueOf(guru), "tenaga pendidik", UI.INFO));
        cards.add(UI.statCard("Jumlah Kelas", String.valueOf(count("SELECT COUNT(*) FROM kelas")), "rombongan belajar", UI.PURPLE));
        cards.add(UI.statCard("Mata Pelajaran", String.valueOf(count("SELECT COUNT(*) FROM mapel")), "mapel", UI.GRAY));
        cards.add(UI.statCard("Siswa Hadir Hari Ini", hadirSiswa + " / " + siswa, "absensi siswa", UI.SUCCESS));
        cards.add(UI.statCard("Guru Hadir Hari Ini", hadirGuru + " / " + guru, "absensi guru", UI.SUCCESS));
        cards.add(UI.statCard("SPP Menunggu Verifikasi", String.valueOf(menunggu),
                menunggu > 0 ? "perlu diverifikasi di menu Transaksi SPP" : "tidak ada", UI.WARNING));
        cards.add(UI.statCard("Pemasukan SPP Bulan Ini", UI.rupiah(masuk), "status lunas", UI.SUCCESS));
        body.add(cards, BorderLayout.NORTH);

        DefaultTableModel mTrx = UI.model("No. Transaksi", "Tanggal", "Nama Siswa", "Total", "Status");
        for (Object[] r : DB.rows("SELECT p.no_transaksi, DATE_FORMAT(p.tanggal,'%d-%m-%Y'), s.nama, p.total, p.status "
                + "FROM pembayaran_spp p JOIN siswa s ON s.nis = p.nis ORDER BY p.tanggal DESC LIMIT 10")) {
            r[3] = UI.rupiah(DB.toLong(r[3]));
            mTrx.addRow(r);
        }
        JTable tTrx = UI.table(mTrx);
        UI.statusColumns(tTrx, 4);
        UI.widths(tTrx, 125, 80, 140, 80, 135);

        DefaultTableModel mJdw = UI.model("Ujian", "Tanggal", "Jam", "Kelas", "Mata Pelajaran");
        UI.fill(mJdw, DB.rows("SELECT j.jenis_ujian, DATE_FORMAT(j.tanggal,'%d-%m-%Y'), "
                + "CONCAT(TIME_FORMAT(j.jam_mulai,'%H:%i'),'-',TIME_FORMAT(j.jam_selesai,'%H:%i')), k.nama_kelas, m.nama_mapel "
                + "FROM jadwal_ujian j JOIN kelas k ON k.id_kelas = j.id_kelas JOIN mapel m ON m.kode_mapel = j.kode_mapel "
                + "WHERE j.tahun_ajaran = ? AND j.semester = ? AND j.tanggal >= CURDATE() "
                + "ORDER BY j.tanggal, j.jam_mulai, k.tingkat LIMIT 15", Session.tahunAjaran, Session.semester));
        JTable tJdw = UI.table(mJdw);
        UI.widths(tJdw, 50, 85, 90, 60, 200);

        JPanel bottom = new JPanel(new GridLayout(1, 2, 14, 14));
        bottom.setOpaque(false);
        bottom.add(UI.card("Transaksi SPP Terbaru", UI.scroll(tTrx)));
        bottom.add(UI.card("Jadwal Ujian Mendatang", UI.scroll(tJdw)));
        body.add(bottom, BorderLayout.CENTER);
    }

    private void guru() {
        Object[] mapel = Session.mapelGuru();
        Object[] absen = DB.row("SELECT status, jam_masuk, jam_pulang FROM absensi_guru WHERE nip = ? AND tanggal = CURDATE()",
                Session.refId);
        Object wali = DB.value("SELECT nama_kelas FROM kelas WHERE nip_wali = ?", Session.refId);
        int nilai = mapel == null ? 0 : count("SELECT COUNT(*) FROM nilai WHERE kode_mapel = ? AND tahun_ajaran = ? AND semester = ?",
                mapel[0], Session.tahunAjaran, Session.semester);

        JPanel cards = new JPanel(new GridLayout(1, 4, 14, 14));
        cards.setOpaque(false);
        cards.add(UI.statCard("Mata Pelajaran", mapel == null ? "-" : DB.str(mapel[1]),
                mapel == null ? "belum diatur admin" : "KKM " + mapel[2], UI.PRIMARY));
        cards.add(UI.statCard("Absensi Hari Ini", absen == null ? "Belum Absen" : DB.str(absen[0]),
                absen == null ? "silakan absen di menu Absensi Guru" : "masuk " + UI.jam(DB.toTime(absen[1]))
                + ", pulang " + UI.jam(DB.toTime(absen[2])), absen == null ? UI.DANGER : UI.SUCCESS));
        cards.add(UI.statCard("Wali Kelas", wali == null ? "-" : wali.toString(), "kelas perwalian", UI.PURPLE));
        cards.add(UI.statCard("Data Nilai Terinput", String.valueOf(nilai), "siswa - semester aktif", UI.INFO));
        body.add(cards, BorderLayout.NORTH);

        DefaultTableModel m = UI.model("Jenis", "Hari, Tanggal", "Jam", "Kelas", "Mata Pelajaran", "Ruang");
        if (mapel != null) {
            UI.fill(m, DB.rows(SQL_JADWAL + "AND j.kode_mapel = ? ORDER BY j.tanggal, j.jam_mulai",
                    Session.tahunAjaran, Session.semester, mapel[0]));
        }
        body.add(UI.card("Jadwal Ujian Mata Pelajaran Saya", UI.scroll(UI.table(m))), BorderLayout.CENTER);
    }

    private void siswa() {
        Object[] info = Session.infoSiswa(Session.refId);
        int lunas = SppService.jumlahLunasSemester(Session.refId);
        int hadir = count("SELECT COUNT(*) FROM absensi_siswa WHERE nis = ? AND status = 'Hadir' "
                + "AND YEAR(tanggal) = YEAR(CURDATE()) AND MONTH(tanggal) = MONTH(CURDATE())", Session.refId);
        Object avg = DB.value("SELECT AVG(nilai_akhir) FROM nilai WHERE nis = ? AND tahun_ajaran = ? AND semester = ?",
                Session.refId, Session.tahunAjaran, Session.semester);
        Object absenHariIni = DB.value("SELECT status FROM absensi_siswa WHERE nis = ? AND tanggal = CURDATE()", Session.refId);

        JPanel cards = new JPanel(new GridLayout(1, 4, 14, 14));
        cards.setOpaque(false);
        cards.add(UI.statCard("Kelas", info == null ? "-" : DB.str(info[3]),
                "Wali: " + (info == null || info[4] == null ? "-" : info[4]), UI.PRIMARY));
        cards.add(UI.statCard("SPP Semester Ini", lunas + " / 6 bulan", lunas == 6 ? "lunas" : "belum lunas",
                lunas == 6 ? UI.SUCCESS : UI.DANGER));
        cards.add(UI.statCard("Kehadiran Bulan Ini", hadir + " hari",
                absenHariIni == null ? "hari ini belum absen" : "hari ini: " + absenHariIni, UI.INFO));
        cards.add(UI.statCard("Rata-rata Nilai Akhir", avg == null ? "-" : UI.angka(DB.toDouble(avg)),
                "semester aktif", UI.PURPLE));

        // status kelayakan ujian
        JPanel alerts = new JPanel(new GridLayout(1, 2, 14, 14));
        alerts.setOpaque(false);
        for (String jenis : new String[]{"UTS", "UAS"}) {
            List<String> t = SppService.tunggakan(Session.refId, jenis);
            JLabel a = UI.alert();
            if (t.isEmpty()) {
                UI.setAlert(a, "<b>" + jenis + ":</b> SPP lunas. Anda dapat mencetak kartu ujian dan mengikuti ujian.", UI.SUCCESS);
            } else {
                UI.setAlert(a, "<b>" + jenis + ":</b> SPP belum lunas (" + String.join(", ", t)
                        + "). Anda belum dapat mencetak kartu ujian &amp; mengikuti ujian.", UI.DANGER);
            }
            alerts.add(a);
        }
        JPanel north = new JPanel(new BorderLayout(0, 14));
        north.setOpaque(false);
        north.add(cards, BorderLayout.NORTH);
        north.add(alerts, BorderLayout.CENTER);
        body.add(north, BorderLayout.NORTH);

        DefaultTableModel m = UI.model("Jenis", "Hari, Tanggal", "Jam", "Kelas", "Mata Pelajaran", "Ruang");
        if (info != null) {
            UI.fill(m, DB.rows(SQL_JADWAL + "AND j.id_kelas = ? ORDER BY j.tanggal, j.jam_mulai",
                    Session.tahunAjaran, Session.semester, info[2]));
        }
        body.add(UI.card("Jadwal Ujian Kelas Saya", UI.scroll(UI.table(m))), BorderLayout.CENTER);
    }
}

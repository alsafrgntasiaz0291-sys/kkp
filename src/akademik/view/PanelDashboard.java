package akademik.view;

import akademik.config.DB;
import akademik.config.Session;
import akademik.util.SppService;
import akademik.util.StatCard;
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
 * Desain berisi 8 kartu statistik, 2 kotak status, dan 2 tabel; isinya diatur per aktor.
 */
public class PanelDashboard extends javax.swing.JPanel {

    private static final String SQL_JADWAL = "SELECT j.jenis_ujian, DATE_FORMAT(j.tanggal,'%W, %d %M %Y'), "
            + "CONCAT(TIME_FORMAT(j.jam_mulai,'%H:%i'),' - ',TIME_FORMAT(j.jam_selesai,'%H:%i')), "
            + "k.nama_kelas, m.nama_mapel, j.ruang FROM jadwal_ujian j "
            + "JOIN kelas k ON k.id_kelas = j.id_kelas JOIN mapel m ON m.kode_mapel = j.kode_mapel "
            + "WHERE j.tahun_ajaran = ? AND j.semester = ? ";

    private final DefaultTableModel model1 = UI.model("Kolom");
    private final DefaultTableModel model2 = UI.model("Kolom");

    public PanelDashboard() {
        initComponents();
        setup();
    }

    private void setup() {
        lblSubjudul.setText("Selamat datang, " + Session.nama + "  -  " + UI.hariTgl(LocalDate.now()));
        if (Session.isAdmin()) {
            admin();
        } else {
            // guru & siswa: 4 kartu dan 1 tabel (GridLayout tetap menghitung komponen
            // yang disembunyikan, jadi komponen yang tidak dipakai harus dilepas)
            pnlCards.setLayout(new GridLayout(1, 4, 14, 14));
            for (StatCard c : new StatCard[]{card5, card6, card7, card8}) {
                pnlCards.remove(c);
            }
            pnlBottom.setLayout(new GridLayout(1, 1, 14, 14));
            pnlBottom.remove(pnlTabel2);
            pnlAlerts.setLayout(new GridLayout(2, 1, 8, 8)); // status UTS & UAS bertumpuk agar teksnya tidak terpotong
            if (Session.isGuru()) {
                guru();
            } else {
                siswa();
            }
        }
        if (!Session.isSiswa()) {
            pnlAlerts.setVisible(false);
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
        card1.setData("Jumlah Siswa", String.valueOf(siswa), "siswa aktif", UI.PRIMARY);
        card2.setData("Guru & Staf", String.valueOf(guru), "pendidik & kependidikan", UI.INFO);
        card3.setData("Jumlah Kelas", String.valueOf(count("SELECT COUNT(*) FROM kelas")), "rombongan belajar", UI.PURPLE);
        card4.setData("Mata Pelajaran", String.valueOf(count("SELECT COUNT(*) FROM mapel")), "mapel", UI.GRAY);
        card5.setData("Siswa Hadir Hari Ini", hadirSiswa + " / " + siswa, "absensi siswa", UI.SUCCESS);
        card6.setData("Guru Hadir Hari Ini", hadirGuru + " / " + guru, "absensi guru", UI.SUCCESS);
        card7.setData("SPP Menunggu Verifikasi", String.valueOf(menunggu),
                menunggu > 0 ? "perlu diverifikasi di menu Transaksi SPP" : "tidak ada", UI.WARNING);
        card8.setData("Pemasukan SPP Bulan Ini", UI.rupiah(masuk), "status lunas", UI.SUCCESS);

        lblJudulTabel1.setText("Transaksi SPP Terbaru");
        model1.setColumnIdentifiers(new Object[]{"No. Transaksi", "Tanggal", "Nama Siswa", "Total", "Status"});
        for (Object[] r : DB.rows("SELECT p.no_transaksi, DATE_FORMAT(p.tanggal,'%d-%m-%Y'), s.nama, p.total, p.status "
                + "FROM pembayaran_spp p JOIN siswa s ON s.nis = p.nis ORDER BY p.tanggal DESC LIMIT 10")) {
            r[3] = UI.rupiah(DB.toLong(r[3]));
            model1.addRow(r);
        }
        UI.statusColumns(tabel1, 4);
        UI.widths(tabel1, 125, 80, 140, 80, 135);

        lblJudulTabel2.setText("Jadwal Ujian Mendatang");
        model2.setColumnIdentifiers(new Object[]{"Ujian", "Tanggal", "Jam", "Kelas", "Mata Pelajaran"});
        UI.fill(model2, DB.rows("SELECT j.jenis_ujian, DATE_FORMAT(j.tanggal,'%d-%m-%Y'), "
                + "CONCAT(TIME_FORMAT(j.jam_mulai,'%H:%i'),'-',TIME_FORMAT(j.jam_selesai,'%H:%i')), k.nama_kelas, m.nama_mapel "
                + "FROM jadwal_ujian j JOIN kelas k ON k.id_kelas = j.id_kelas JOIN mapel m ON m.kode_mapel = j.kode_mapel "
                + "WHERE j.tahun_ajaran = ? AND j.semester = ? AND j.tanggal >= CURDATE() "
                + "ORDER BY j.tanggal, j.jam_mulai, k.tingkat LIMIT 15", Session.tahunAjaran, Session.semester));
        UI.widths(tabel2, 50, 85, 90, 60, 200);
    }

    private void guru() {
        Object[] mapel = Session.mapelGuru();
        Object[] absen = DB.row("SELECT status, jam_masuk, jam_pulang FROM absensi_guru WHERE nip = ? AND tanggal = CURDATE()",
                Session.refId);
        Object wali = DB.value("SELECT nama_kelas FROM kelas WHERE nip_wali = ?", Session.refId);
        int nilai = mapel == null ? 0 : count("SELECT COUNT(*) FROM nilai WHERE kode_mapel = ? AND tahun_ajaran = ? AND semester = ?",
                mapel[0], Session.tahunAjaran, Session.semester);
        card1.setData("Mata Pelajaran", mapel == null ? "-" : DB.str(mapel[1]),
                mapel == null ? "belum diatur admin" : "KKM " + mapel[2], UI.PRIMARY);
        card2.setData("Absensi Hari Ini", absen == null ? "Belum Absen" : DB.str(absen[0]),
                absen == null ? "silakan absen di menu Absensi Guru" : "masuk " + UI.jam(DB.toTime(absen[1]))
                + ", pulang " + UI.jam(DB.toTime(absen[2])), absen == null ? UI.DANGER : UI.SUCCESS);
        card3.setData("Wali Kelas", wali == null ? "-" : wali.toString(), "kelas perwalian", UI.PURPLE);
        card4.setData("Data Nilai Terinput", String.valueOf(nilai), "siswa - semester aktif", UI.INFO);

        lblJudulTabel1.setText("Jadwal Ujian Mata Pelajaran Saya");
        model1.setColumnIdentifiers(new Object[]{"Jenis", "Hari, Tanggal", "Jam", "Kelas", "Mata Pelajaran", "Ruang"});
        if (mapel != null) {
            UI.fill(model1, DB.rows(SQL_JADWAL + "AND j.kode_mapel = ? ORDER BY j.tanggal, j.jam_mulai",
                    Session.tahunAjaran, Session.semester, mapel[0]));
        }
    }

    private void siswa() {
        Object[] info = Session.infoSiswa(Session.refId);
        int lunas = SppService.jumlahLunasSemester(Session.refId);
        int hadir = count("SELECT COUNT(*) FROM absensi_siswa WHERE nis = ? AND status = 'Hadir' "
                + "AND YEAR(tanggal) = YEAR(CURDATE()) AND MONTH(tanggal) = MONTH(CURDATE())", Session.refId);
        Object avg = DB.value("SELECT AVG(nilai_akhir) FROM nilai WHERE nis = ? AND tahun_ajaran = ? AND semester = ?",
                Session.refId, Session.tahunAjaran, Session.semester);
        Object absenHariIni = DB.value("SELECT status FROM absensi_siswa WHERE nis = ? AND tanggal = CURDATE()", Session.refId);
        card1.setData("Kelas", info == null ? "-" : DB.str(info[3]),
                "Wali: " + (info == null || info[4] == null ? "-" : info[4]), UI.PRIMARY);
        card2.setData("SPP Semester Ini", lunas + " / 6 bulan", lunas == 6 ? "lunas" : "belum lunas",
                lunas == 6 ? UI.SUCCESS : UI.DANGER);
        card3.setData("Kehadiran Bulan Ini", hadir + " hari",
                absenHariIni == null ? "hari ini belum absen" : "hari ini: " + absenHariIni, UI.INFO);
        card4.setData("Rata-rata Nilai Akhir", avg == null ? "-" : UI.angka(DB.toDouble(avg)), "semester aktif", UI.PURPLE);

        JLabel[] alerts = {lblAlert1, lblAlert2};
        String[] jenis = {"UTS", "UAS"};
        for (int i = 0; i < 2; i++) {
            List<String> t = SppService.tunggakan(Session.refId, jenis[i]);
            if (t.isEmpty()) {
                UI.setAlert(alerts[i], "<b>" + jenis[i] + ":</b> SPP lunas. Anda dapat mencetak kartu ujian dan mengikuti ujian.", UI.SUCCESS);
            } else {
                UI.setAlert(alerts[i], "<b>" + jenis[i] + ":</b> SPP belum lunas (" + String.join(", ", t)
                        + "). Anda belum dapat mencetak kartu ujian &amp; mengikuti ujian.", UI.DANGER);
            }
        }

        lblJudulTabel1.setText("Jadwal Ujian Kelas Saya");
        model1.setColumnIdentifiers(new Object[]{"Jenis", "Hari, Tanggal", "Jam", "Kelas", "Mata Pelajaran", "Ruang"});
        if (info != null) {
            UI.fill(model1, DB.rows(SQL_JADWAL + "AND j.id_kelas = ? ORDER BY j.tanggal, j.jam_mulai",
                    Session.tahunAjaran, Session.semester, info[2]));
        }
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
        lblDashboard = new javax.swing.JLabel();
        lblDashboard.setText("Dashboard");
        lblDashboard.setFont(new java.awt.Font("Segoe UI", 1, 22));
        lblDashboard.setForeground(new java.awt.Color(43, 33, 131));
        jPanel1.add(lblDashboard, java.awt.BorderLayout.NORTH);

        lblSubjudul = new javax.swing.JLabel();
        lblSubjudul.setText("Selamat datang");
        lblSubjudul.setForeground(new java.awt.Color(91, 100, 128));
        jPanel1.add(lblSubjudul, java.awt.BorderLayout.CENTER);

        add(jPanel1, java.awt.BorderLayout.NORTH);

        jPanel2 = new javax.swing.JPanel();
        jPanel2.setOpaque(false);
        jPanel2.setLayout(new java.awt.BorderLayout(14, 14));
        jPanel3 = new javax.swing.JPanel();
        jPanel3.setOpaque(false);
        jPanel3.setLayout(new java.awt.BorderLayout(0, 14));
        pnlCards = new javax.swing.JPanel();
        pnlCards.setOpaque(false);
        pnlCards.setLayout(new java.awt.GridLayout(2, 4, 14, 14));
        card1 = new akademik.util.StatCard();
        pnlCards.add(card1);

        card2 = new akademik.util.StatCard();
        pnlCards.add(card2);

        card3 = new akademik.util.StatCard();
        pnlCards.add(card3);

        card4 = new akademik.util.StatCard();
        pnlCards.add(card4);

        card5 = new akademik.util.StatCard();
        pnlCards.add(card5);

        card6 = new akademik.util.StatCard();
        pnlCards.add(card6);

        card7 = new akademik.util.StatCard();
        pnlCards.add(card7);

        card8 = new akademik.util.StatCard();
        pnlCards.add(card8);

        jPanel3.add(pnlCards, java.awt.BorderLayout.NORTH);

        pnlAlerts = new javax.swing.JPanel();
        pnlAlerts.setOpaque(false);
        pnlAlerts.setLayout(new java.awt.GridLayout(1, 2, 14, 14));
        lblAlert1 = new javax.swing.JLabel();
        lblAlert1.setOpaque(true);
        pnlAlerts.add(lblAlert1);

        lblAlert2 = new javax.swing.JLabel();
        lblAlert2.setOpaque(true);
        pnlAlerts.add(lblAlert2);

        jPanel3.add(pnlAlerts, java.awt.BorderLayout.CENTER);

        jPanel2.add(jPanel3, java.awt.BorderLayout.NORTH);

        pnlBottom = new javax.swing.JPanel();
        pnlBottom.setOpaque(false);
        pnlBottom.setLayout(new java.awt.GridLayout(1, 2, 14, 14));
        jPanel4 = new javax.swing.JPanel();
        jPanel4.setBorder(javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(221, 225, 240), 1, true), javax.swing.BorderFactory.createEmptyBorder(12, 14, 12, 14)));
        jPanel4.setLayout(new java.awt.BorderLayout(0, 10));
        jScrollPane1 = new javax.swing.JScrollPane();
        jScrollPane1.setOpaque(false);
        jScrollPane1.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(221, 225, 240), 1, false));
        tabel1 = UI.table(model1);
        jScrollPane1.setViewportView(tabel1);

        jPanel4.add(jScrollPane1, java.awt.BorderLayout.CENTER);

        lblJudulTabel1 = new javax.swing.JLabel();
        lblJudulTabel1.setText("Tabel 1");
        lblJudulTabel1.setFont(new java.awt.Font("Segoe UI", 1, 15));
        lblJudulTabel1.setForeground(new java.awt.Color(43, 33, 131));
        jPanel4.add(lblJudulTabel1, java.awt.BorderLayout.NORTH);

        pnlBottom.add(jPanel4);

        pnlTabel2 = new javax.swing.JPanel();
        pnlTabel2.setBorder(javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(221, 225, 240), 1, true), javax.swing.BorderFactory.createEmptyBorder(12, 14, 12, 14)));
        pnlTabel2.setLayout(new java.awt.BorderLayout(0, 10));
        jScrollPane2 = new javax.swing.JScrollPane();
        jScrollPane2.setOpaque(false);
        jScrollPane2.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(221, 225, 240), 1, false));
        tabel2 = UI.table(model2);
        jScrollPane2.setViewportView(tabel2);

        pnlTabel2.add(jScrollPane2, java.awt.BorderLayout.CENTER);

        lblJudulTabel2 = new javax.swing.JLabel();
        lblJudulTabel2.setText("Tabel 2");
        lblJudulTabel2.setFont(new java.awt.Font("Segoe UI", 1, 15));
        lblJudulTabel2.setForeground(new java.awt.Color(43, 33, 131));
        pnlTabel2.add(lblJudulTabel2, java.awt.BorderLayout.NORTH);

        pnlBottom.add(pnlTabel2);

        jPanel2.add(pnlBottom, java.awt.BorderLayout.CENTER);

        add(jPanel2, java.awt.BorderLayout.CENTER);

    }// </editor-fold>//GEN-END:initComponents

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private akademik.util.StatCard card1;
    private akademik.util.StatCard card2;
    private akademik.util.StatCard card3;
    private akademik.util.StatCard card4;
    private akademik.util.StatCard card5;
    private akademik.util.StatCard card6;
    private akademik.util.StatCard card7;
    private akademik.util.StatCard card8;
    private javax.swing.JPanel jPanel1;
    private javax.swing.JPanel jPanel2;
    private javax.swing.JPanel jPanel3;
    private javax.swing.JPanel jPanel4;
    private javax.swing.JScrollPane jScrollPane1;
    private javax.swing.JScrollPane jScrollPane2;
    private javax.swing.JLabel lblAlert1;
    private javax.swing.JLabel lblAlert2;
    private javax.swing.JLabel lblDashboard;
    private javax.swing.JLabel lblJudulTabel1;
    private javax.swing.JLabel lblJudulTabel2;
    private javax.swing.JLabel lblSubjudul;
    private javax.swing.JPanel pnlAlerts;
    private javax.swing.JPanel pnlBottom;
    private javax.swing.JPanel pnlCards;
    private javax.swing.JPanel pnlTabel2;
    private javax.swing.JTable tabel1;
    private javax.swing.JTable tabel2;
    // End of variables declaration//GEN-END:variables
}

package akademik.view;

import akademik.config.Session;
import akademik.util.Avatar;
import akademik.util.Logo;
import akademik.util.UI;
import akademik.util.UI.SideButton;
import akademik.view.akademik.FormAbsensiGuru;
import akademik.view.akademik.FormAbsensiSiswa;
import akademik.view.akademik.FormInputNilai;
import akademik.view.akademik.FormJadwalUjian;
import akademik.view.akademik.FormMonitorAbsensiGuru;
import akademik.view.akademik.FormMonitorAbsensiSiswa;
import akademik.view.keuangan.FormBayarSpp;
import akademik.view.keuangan.FormTransaksiSpp;
import akademik.view.laporan.FormLaporan;
import akademik.view.master.FormGuru;
import akademik.view.master.FormKelas;
import akademik.view.master.FormMapel;
import akademik.view.master.FormPengaturan;
import akademik.view.master.FormSiswa;
import akademik.view.siswa.FormJadwalSiswa;
import akademik.view.siswa.FormNilaiSiswa;
import akademik.view.siswa.FormRaport;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.border.EmptyBorder;
import javax.swing.border.MatteBorder;

/**
 * MENU UTAMA - berisi sidebar menu sesuai hak akses aktor dan area konten.
 */
public class MenuUtama extends javax.swing.JFrame {
    private final List<SideButton> buttons = new ArrayList<>();

    public MenuUtama() {
        initComponents();
        setup();
    }

    private void setup() {
        setTitle("Sistem Informasi Akademik - " + Session.namaSekolah);
        setIconImage(Logo.gambar());
        setSize(1280, 760);
        setMinimumSize(new Dimension(1100, 650));
        setLocationRelativeTo(null);
        setExtendedState(MAXIMIZED_BOTH);
        lblAplikasi.setText(Session.namaSekolah + "  |  Sistem Informasi Akademik");
        lblPeriode.setText(Session.periode() + "   |   " + UI.hariTgl(LocalDate.now()));
        avatar.setInitial(Session.nama);
        lblPengguna.setText("<html><b>" + Session.nama + "</b><br><font color='#C7CCF7'>"
                + Session.roleLabel() + (Session.refId != null ? " - " + Session.refId : "") + "</font></html>");
        scrollMenu.getViewport().setOpaque(false);
        scrollMenu.getVerticalScrollBar().setUnitIncrement(16);
        UI.darkScrollBar(scrollMenu.getVerticalScrollBar());
        buildMenu();
    }

    /** Menu disusun berdasarkan hak akses masing-masing aktor. */
    private void buildMenu() {
        if (Session.isAdmin()) {
            section("UTAMA");
            item("Dashboard", PanelDashboard::new);
            section("MASTER DATA");
            item("Data Siswa", FormSiswa::new);
            item("Data Guru", FormGuru::new);
            item("Data Kelas", FormKelas::new);
            item("Data Mata Pelajaran", FormMapel::new);
            section("AKADEMIK");
            item("Jadwal Ujian", () -> new FormJadwalUjian(true));
            item("Absensi Guru", FormMonitorAbsensiGuru::new);
            item("Absensi Siswa", FormMonitorAbsensiSiswa::new);
            section("KEUANGAN");
            item("Transaksi SPP", FormTransaksiSpp::new);
            section("LAPORAN");
            item("Laporan", FormLaporan::new);
            section("SISTEM");
            item("Pengaturan Sekolah", FormPengaturan::new);
        } else if (Session.isGuru()) {
            section("UTAMA");
            item("Dashboard", PanelDashboard::new);
            section("AKADEMIK");
            item("Absensi Guru (Saya)", FormAbsensiGuru::new);
            item("Absensi Siswa", FormMonitorAbsensiSiswa::new);
            item("Input Nilai", FormInputNilai::new);
            item("Jadwal Ujian", () -> new FormJadwalUjian(false));
            section("LAPORAN");
            item("Laporan", FormLaporan::new);
        } else {
            section("UTAMA");
            item("Dashboard", PanelDashboard::new);
            section("MENU SISWA");
            item("Pembayaran SPP", FormBayarSpp::new);
            item("Absensi", FormAbsensiSiswa::new);
            item("Nilai Ujian", FormNilaiSiswa::new);
            item("Raport", FormRaport::new);
            item("Jadwal & Kartu Ujian", FormJadwalSiswa::new);
        }
        section("AKUN");
        SideButton pass = new SideButton("Ganti Password");
        pass.addActionListener(e -> new DialogGantiPassword(this).setVisible(true));
        pnlMenu.add(pass);
        SideButton out = new SideButton("Logout");
        out.addActionListener(e -> logout());
        pnlMenu.add(out);
        pnlMenu.add(Box.createVerticalStrut(16));
        if (!buttons.isEmpty()) {
            buttons.get(0).doClick();
        }
    }

    private void section(String text) {
        JLabel l = new JLabel(text);
        l.setFont(UI.SMALL.deriveFont(Font.BOLD, 11f));
        l.setForeground(new Color(0xA9AEEA));
        l.setBorder(new EmptyBorder(14, 24, 4, 10));
        l.setAlignmentX(Component.LEFT_ALIGNMENT);
        pnlMenu.add(l);
    }

    private void item(String text, Supplier<JComponent> factory) {
        SideButton b = new SideButton(text);
        b.addActionListener(e -> open(b, factory));
        pnlMenu.add(b);
        buttons.add(b);
    }

    private void open(SideButton b, Supplier<JComponent> factory) {
        setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
        try {
            JComponent c = factory.get();
            pnlContent.removeAll();
            pnlContent.add(c, BorderLayout.CENTER);
            pnlContent.revalidate();
            pnlContent.repaint();
            for (SideButton x : buttons) {
                x.setActive(x == b);
            }
        } catch (Exception ex) {
            UI.error(this, ex);
        } finally {
            setCursor(Cursor.getDefaultCursor());
        }
    }

    private void logout() {
        if (UI.confirm(this, "Yakin ingin keluar (logout)?")) {
            Session.logout();
            dispose();
            new FormLogin().setVisible(true);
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
        setDefaultCloseOperation(3);
        getContentPane().setLayout(new java.awt.BorderLayout(0, 0));

        jPanel1 = new javax.swing.JPanel();
        jPanel1.setBorder(javax.swing.BorderFactory.createMatteBorder(0, 0, 3, 0, new java.awt.Color(229, 38, 127)));
        jPanel1.setLayout(new java.awt.BorderLayout(0, 0));
        jPanel2 = new javax.swing.JPanel();
        jPanel2.setOpaque(false);
        jPanel2.setLayout(new java.awt.FlowLayout(0, 8, 4));
        logoKecil = new akademik.util.Logo();
        logoKecil.setPreferredSize(new java.awt.Dimension(42, 42));
        jPanel2.add(logoKecil);

        lblAplikasi = new javax.swing.JLabel();
        lblAplikasi.setText("SMP Dharma Pertiwi  |  Sistem Informasi Akademik");
        lblAplikasi.setFont(new java.awt.Font("Segoe UI", 1, 15));
        lblAplikasi.setForeground(new java.awt.Color(43, 33, 131));
        jPanel2.add(lblAplikasi);

        jPanel1.add(jPanel2, java.awt.BorderLayout.WEST);

        lblPeriode = new javax.swing.JLabel();
        lblPeriode.setText("Tahun Ajaran");
        lblPeriode.setForeground(new java.awt.Color(91, 100, 128));
        lblPeriode.setBorder(javax.swing.BorderFactory.createEmptyBorder(12, 20, 12, 20));
        jPanel1.add(lblPeriode, java.awt.BorderLayout.EAST);

        getContentPane().add(jPanel1, java.awt.BorderLayout.NORTH);

        jPanel3 = new javax.swing.JPanel();
        jPanel3.setBackground(new java.awt.Color(36, 28, 112));
        jPanel3.setPreferredSize(new java.awt.Dimension(240, 10));
        jPanel3.setLayout(new java.awt.BorderLayout(0, 0));
        jPanel4 = new javax.swing.JPanel();
        jPanel4.setOpaque(false);
        jPanel4.setBorder(javax.swing.BorderFactory.createEmptyBorder(18, 18, 14, 14));
        jPanel4.setLayout(new java.awt.BorderLayout(10, 0));
        avatar = new akademik.util.Avatar();
        jPanel4.add(avatar, java.awt.BorderLayout.WEST);

        lblPengguna = new javax.swing.JLabel();
        lblPengguna.setText("Nama Pengguna");
        lblPengguna.setForeground(new java.awt.Color(255, 255, 255));
        jPanel4.add(lblPengguna, java.awt.BorderLayout.CENTER);

        jPanel3.add(jPanel4, java.awt.BorderLayout.NORTH);

        scrollMenu = new javax.swing.JScrollPane();
        scrollMenu.setOpaque(false);
        scrollMenu.setBorder(javax.swing.BorderFactory.createEmptyBorder(0, 0, 0, 0));
        pnlMenu = new javax.swing.JPanel();
        pnlMenu.setOpaque(false);
        pnlMenu.setAlignmentX(0.0F);
        pnlMenu.setLayout(new javax.swing.BoxLayout(pnlMenu, 1));
        scrollMenu.setViewportView(pnlMenu);

        jPanel3.add(scrollMenu, java.awt.BorderLayout.CENTER);

        getContentPane().add(jPanel3, java.awt.BorderLayout.WEST);

        pnlContent = new javax.swing.JPanel();
        pnlContent.setBackground(new java.awt.Color(243, 245, 252));
        pnlContent.setLayout(new java.awt.BorderLayout(0, 0));
        getContentPane().add(pnlContent, java.awt.BorderLayout.CENTER);

        pack();
    }// </editor-fold>//GEN-END:initComponents

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private akademik.util.Avatar avatar;
    private javax.swing.JPanel jPanel1;
    private javax.swing.JPanel jPanel2;
    private javax.swing.JPanel jPanel3;
    private javax.swing.JPanel jPanel4;
    private javax.swing.JLabel lblAplikasi;
    private javax.swing.JLabel lblPengguna;
    private javax.swing.JLabel lblPeriode;
    private akademik.util.Logo logoKecil;
    private javax.swing.JPanel pnlContent;
    private javax.swing.JPanel pnlMenu;
    private javax.swing.JScrollPane scrollMenu;
    // End of variables declaration//GEN-END:variables
}

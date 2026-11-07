package akademik.view;

import akademik.config.Session;
import akademik.util.UI;
import akademik.util.UI.SideButton;
import akademik.view.akademik.FormAbsensiGuru;
import akademik.view.akademik.FormAbsensiSiswa;
import akademik.view.akademik.FormInputNilai;
import akademik.view.akademik.FormJadwalUjian;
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
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.border.EmptyBorder;
import javax.swing.border.MatteBorder;

/**
 * MENU UTAMA - berisi sidebar menu sesuai hak akses aktor dan area konten.
 */
public class MenuUtama extends JFrame {

    private final JPanel content = new JPanel(new BorderLayout());
    private final JPanel menu = new JPanel();
    private final List<SideButton> buttons = new ArrayList<>();

    public MenuUtama() {
        setTitle("Sistem Informasi Akademik - " + Session.namaSekolah);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1280, 760);
        setMinimumSize(new Dimension(1100, 650));
        setLocationRelativeTo(null);
        setExtendedState(MAXIMIZED_BOTH);

        JPanel root = new JPanel(new BorderLayout());
        root.add(topBar(), BorderLayout.NORTH);
        root.add(sidebar(), BorderLayout.WEST);
        content.setBackground(UI.BG);
        root.add(content, BorderLayout.CENTER);
        setContentPane(root);
        buildMenu();
    }

    private JPanel topBar() {
        JPanel p = new JPanel(new BorderLayout());
        p.setBackground(Color.WHITE);
        p.setBorder(new MatteBorder(0, 0, 1, 0, UI.BORDER));
        JLabel left = new JLabel(Session.namaSekolah + "  |  Sistem Informasi Akademik");
        left.setFont(UI.BOLD.deriveFont(15f));
        left.setForeground(UI.PRIMARY_DARK);
        left.setBorder(new EmptyBorder(12, 20, 12, 20));
        JLabel right = new JLabel(Session.periode() + "   |   " + UI.hariTgl(LocalDate.now()));
        right.setForeground(UI.GRAY);
        right.setBorder(new EmptyBorder(12, 20, 12, 20));
        p.add(left, BorderLayout.WEST);
        p.add(right, BorderLayout.EAST);
        return p;
    }

    private JComponent sidebar() {
        JPanel side = new JPanel(new BorderLayout());
        side.setBackground(UI.SIDEBAR);
        side.setPreferredSize(new Dimension(240, 10));

        // profil pengguna
        JPanel prof = new JPanel(new BorderLayout(10, 0));
        prof.setOpaque(false);
        prof.setBorder(new EmptyBorder(18, 18, 14, 14));
        String initial = Session.nama == null || Session.nama.isEmpty() ? "?" : Session.nama.substring(0, 1).toUpperCase();
        JComponent avatar = new JComponent() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(0x3B82F6));
                g2.fillOval(0, 0, 42, 42);
                g2.setColor(Color.WHITE);
                g2.setFont(new Font("Segoe UI", Font.BOLD, 18));
                int w = g2.getFontMetrics().stringWidth(initial);
                g2.drawString(initial, 21 - w / 2, 28);
                g2.dispose();
            }
        };
        avatar.setPreferredSize(new Dimension(42, 42));
        JLabel nm = new JLabel("<html><b>" + Session.nama + "</b><br><font color='#93C5FD'>"
                + Session.roleLabel() + (Session.refId != null ? " - " + Session.refId : "") + "</font></html>");
        nm.setForeground(Color.WHITE);
        prof.add(avatar, BorderLayout.WEST);
        prof.add(nm, BorderLayout.CENTER);
        side.add(prof, BorderLayout.NORTH);

        menu.setLayout(new BoxLayout(menu, BoxLayout.Y_AXIS));
        menu.setOpaque(false);
        JScrollPane sp = new JScrollPane(menu);
        sp.setBorder(BorderFactory.createEmptyBorder());
        sp.setOpaque(false);
        sp.getViewport().setOpaque(false);
        sp.getVerticalScrollBar().setUnitIncrement(16);
        UI.darkScrollBar(sp.getVerticalScrollBar());
        side.add(sp, BorderLayout.CENTER);
        return side;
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
            item("Absensi Guru", FormAbsensiGuru::new);
            item("Absensi Siswa", FormAbsensiSiswa::new);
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
            item("Absensi Siswa", FormAbsensiSiswa::new);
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
        menu.add(pass);
        SideButton out = new SideButton("Logout");
        out.addActionListener(e -> logout());
        menu.add(out);
        menu.add(Box.createVerticalStrut(16));

        if (!buttons.isEmpty()) {
            buttons.get(0).doClick();
        }
    }

    private void section(String text) {
        JLabel l = new JLabel(text);
        l.setFont(UI.SMALL.deriveFont(Font.BOLD, 11f));
        l.setForeground(new Color(0x7F93B5));
        l.setBorder(new EmptyBorder(14, 24, 4, 10));
        l.setAlignmentX(Component.LEFT_ALIGNMENT);
        menu.add(l);
    }

    private void item(String text, Supplier<JComponent> factory) {
        SideButton b = new SideButton(text);
        b.addActionListener(e -> open(b, factory));
        menu.add(b);
        buttons.add(b);
    }

    private void open(SideButton b, Supplier<JComponent> factory) {
        setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
        try {
            JComponent c = factory.get();
            content.removeAll();
            content.add(c, BorderLayout.CENTER);
            content.revalidate();
            content.repaint();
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
}

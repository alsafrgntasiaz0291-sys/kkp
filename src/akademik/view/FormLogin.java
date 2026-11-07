package akademik.view;

import akademik.config.DB;
import akademik.config.Session;
import akademik.util.UI;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Image;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.net.URL;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;

/**
 * FORM LOGIN - pengguna memilih aktor (Admin / Guru / Siswa) lalu memasukkan username & password.
 */
public class FormLogin extends JFrame {

    private final JComboBox<String> cbRole = new JComboBox<>(new String[]{"Admin", "Guru", "Siswa"});
    private final JLabel lblUser = new JLabel("Username");
    private final JTextField txtUser = new JTextField(20);
    private final JPasswordField txtPass = new JPasswordField(20);
    private final JLabel lblInfo = new JLabel(" ");

    public FormLogin() {
        setTitle("Login - Sistem Informasi Akademik");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(860, 500);
        setResizable(false);
        setLocationRelativeTo(null);

        // memuat nama sekolah & tahun ajaran (sekaligus mengecek koneksi database)
        String periode = "";
        try {
            Session.loadPengaturan();
            periode = Session.periode();
        } catch (Exception ex) {
            lblInfo.setText("<html>Database belum terhubung: " + String.valueOf(ex.getMessage()).replace("\n", "<br>") + "</html>");
        }

        JPanel root = new JPanel(new GridLayout(1, 2));
        root.add(brandPanel(periode));
        root.add(formPanel());
        setContentPane(root);
        getRootPane().setDefaultButton(null);
    }

    private JPanel brandPanel(String periode) {
        JPanel p = new JPanel(new GridBagLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g;
                g2.setPaint(new GradientPaint(0, 0, UI.PRIMARY_DARK, getWidth(), getHeight(), UI.PRIMARY));
                g2.fillRect(0, 0, getWidth(), getHeight());
            }
        };
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.insets = new Insets(6, 30, 6, 30);
        p.add(logo(), c);
        p.add(label("SISTEM INFORMASI AKADEMIK", 15, Font.BOLD, new Color(0xBFDBFE)), c);
        p.add(label(Session.namaSekolah.toUpperCase(), 26, Font.BOLD, Color.WHITE), c);
        p.add(label(periode, 13, Font.PLAIN, new Color(0xDBEAFE)), c);
        c.insets = new Insets(26, 30, 6, 30);
        p.add(label("<html><center>Absensi &bull; Nilai &bull; Raport &bull; Jadwal Ujian &bull; Pembayaran SPP</center></html>",
                12, Font.PLAIN, new Color(0xBFDBFE)), c);
        return p;
    }

    /** Logo sekolah: letakkan file logo.png di src/akademik/img/ untuk mengganti logo default. */
    private JComponent logo() {
        URL url = getClass().getResource("/akademik/img/logo.png");
        if (url != null) {
            Image img = new ImageIcon(url).getImage().getScaledInstance(110, 110, Image.SCALE_SMOOTH);
            return new JLabel(new ImageIcon(img));
        }
        JComponent c = new JComponent() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                g2.setColor(Color.WHITE);
                g2.fillOval(0, 0, 100, 100);
                g2.setColor(new Color(0xFACC15));
                g2.fillOval(6, 6, 88, 88);
                g2.setColor(UI.PRIMARY_DARK);
                g2.fillOval(12, 12, 76, 76);
                g2.setColor(Color.WHITE);
                g2.setFont(new Font("Segoe UI", Font.BOLD, 30));
                String s = "DP";
                int w = g2.getFontMetrics().stringWidth(s);
                g2.drawString(s, 50 - w / 2, 61);
                g2.dispose();
            }
        };
        c.setPreferredSize(new Dimension(100, 100));
        return c;
    }

    private JLabel label(String text, int size, int style, Color color) {
        JLabel l = new JLabel(text, SwingConstants.CENTER);
        l.setFont(new Font("Segoe UI", style, size));
        l.setForeground(color);
        return l;
    }

    private JPanel formPanel() {
        JPanel p = new JPanel(new GridBagLayout());
        p.setBackground(Color.WHITE);
        p.setBorder(new EmptyBorder(30, 46, 30, 46));
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.weightx = 1;
        c.insets = new Insets(3, 0, 3, 0);

        JLabel title = new JLabel("Selamat Datang");
        title.setFont(new Font("Segoe UI", Font.BOLD, 26));
        title.setForeground(UI.PRIMARY_DARK);
        JLabel sub = new JLabel("Silakan masuk sesuai peran Anda");
        sub.setForeground(UI.GRAY);
        p.add(title, c);
        c.insets = new Insets(0, 0, 18, 0);
        p.add(sub, c);
        c.insets = new Insets(3, 0, 3, 0);

        p.add(new JLabel("Masuk sebagai"), c);
        p.add(cbRole, c);
        c.insets = new Insets(10, 0, 3, 0);
        p.add(lblUser, c);
        c.insets = new Insets(3, 0, 3, 0);
        p.add(txtUser, c);
        c.insets = new Insets(10, 0, 3, 0);
        p.add(new JLabel("Password"), c);
        c.insets = new Insets(3, 0, 3, 0);
        p.add(txtPass, c);

        JCheckBox show = new JCheckBox("Tampilkan password");
        show.setOpaque(false);
        show.addActionListener(e -> txtPass.setEchoChar(show.isSelected() ? (char) 0 : '•'));
        p.add(show, c);

        JButton btn = UI.button("MASUK", UI.PRIMARY);
        btn.setPreferredSize(new Dimension(10, 40));
        c.insets = new Insets(14, 0, 6, 0);
        p.add(btn, c);
        lblInfo.setForeground(UI.DANGER);
        lblInfo.setFont(UI.SMALL);
        c.insets = new Insets(4, 0, 0, 0);
        p.add(lblInfo, c);

        for (JComponent comp : new JComponent[]{cbRole, txtUser, txtPass}) {
            comp.setPreferredSize(new Dimension(10, 32));
        }
        cbRole.addActionListener(e -> {
            String r = String.valueOf(cbRole.getSelectedItem());
            lblUser.setText("Guru".equals(r) ? "NIP / ID Guru" : "Siswa".equals(r) ? "NIS" : "Username");
        });
        btn.addActionListener(e -> login());
        txtUser.addActionListener(e -> txtPass.requestFocus());
        txtPass.addActionListener(e -> login());

        JPanel wrap = new JPanel(new BorderLayout());
        wrap.add(p);
        return wrap;
    }

    private void login() {
        String role = String.valueOf(cbRole.getSelectedItem()).toLowerCase();
        String user = txtUser.getText().trim();
        String pass = new String(txtPass.getPassword());
        if (user.isEmpty() || pass.isEmpty()) {
            UI.warn(this, "Username dan password wajib diisi.");
            return;
        }
        try {
            Object[] r = DB.row("SELECT id_user, username, nama, role, ref_id FROM users "
                    + "WHERE username = ? AND password = ? AND role = ?", user, Session.hash(pass), role);
            if (r == null) {
                UI.error(this, "Login gagal.\nUsername/password salah atau peran (aktor) yang dipilih tidak sesuai.");
                txtPass.setText("");
                return;
            }
            Session.login(r);
            Session.loadPengaturan();
            new MenuUtama().setVisible(true);
            dispose();
        } catch (Exception ex) {
            UI.error(this, ex);
        }
    }
}

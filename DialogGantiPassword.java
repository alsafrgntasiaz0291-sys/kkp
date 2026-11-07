package akademik.view;

import akademik.config.DB;
import akademik.config.Session;
import akademik.util.UI;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Frame;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.border.EmptyBorder;

/** Dialog ganti password untuk semua aktor. */
public class DialogGantiPassword extends JDialog {

    private final JPasswordField txtLama = new JPasswordField(18);
    private final JPasswordField txtBaru = new JPasswordField(18);
    private final JPasswordField txtUlang = new JPasswordField(18);

    public DialogGantiPassword(Frame owner) {
        super(owner, "Ganti Password", true);
        JPanel p = new JPanel(new BorderLayout(0, 12));
        p.setBackground(Color.WHITE);
        p.setBorder(new EmptyBorder(18, 20, 14, 20));
        p.add(UI.header("Ganti Password", "Akun: " + Session.username), BorderLayout.NORTH);
        p.add(UI.form(1, "Password Lama", txtLama, "Password Baru", txtBaru, "Ulangi Password Baru", txtUlang),
                BorderLayout.CENTER);
        JButton simpan = UI.button("Simpan", UI.PRIMARY);
        JButton batal = UI.button("Batal", UI.GRAY);
        simpan.addActionListener(e -> simpan());
        batal.addActionListener(e -> dispose());
        p.add(UI.rowRight(batal, simpan), BorderLayout.SOUTH);
        setContentPane(p);
        pack();
        setResizable(false);
        setLocationRelativeTo(owner);
    }

    private void simpan() {
        String lama = new String(txtLama.getPassword());
        String baru = new String(txtBaru.getPassword());
        String ulang = new String(txtUlang.getPassword());
        try {
            Object ok = DB.value("SELECT COUNT(*) FROM users WHERE id_user = ? AND password = ?",
                    Session.idUser, Session.hash(lama));
            if (DB.toInt(ok) == 0) {
                UI.error(this, "Password lama salah.");
            } else if (baru.length() < 6) {
                UI.warn(this, "Password baru minimal 6 karakter.");
            } else if (!baru.equals(ulang)) {
                UI.warn(this, "Konfirmasi password baru tidak sama.");
            } else {
                DB.exec("UPDATE users SET password = ? WHERE id_user = ?", Session.hash(baru), Session.idUser);
                UI.info(this, "Password berhasil diubah.");
                dispose();
            }
        } catch (Exception ex) {
            UI.error(this, ex);
        }
    }
}

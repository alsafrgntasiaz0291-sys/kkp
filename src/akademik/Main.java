package akademik;

import akademik.util.UI;
import akademik.view.FormLogin;
import javax.swing.SwingUtilities;

/**
 * Sistem Informasi Akademik SMP Dharma Pertiwi.
 * Kelas utama: program selalu dimulai dari halaman Login.
 */
public class Main {

    public static void main(String[] args) {
        UI.initLookAndFeel();
        SwingUtilities.invokeLater(() -> new FormLogin().setVisible(true));
    }
}

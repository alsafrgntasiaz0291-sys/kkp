package akademik;

import akademik.util.UI;
import akademik.view.FormLogin;
import javax.swing.SwingUtilities;

/**
 * Sistem Informasi Akademik Berbasis Desktop - SMP Dharma Pertiwi.
 * Kelas utama (main class) aplikasi.
 */
public class Main {

    public static void main(String[] args) {
        UI.initLookAndFeel();
        SwingUtilities.invokeLater(() -> new FormLogin().setVisible(true));
    }
}

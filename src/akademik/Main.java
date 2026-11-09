package akademik;

import akademik.util.UI;
import akademik.view.FormLogin;
import javax.swing.SwingUtilities;

/**
 * Sistem Informasi Akademik Berbasis Desktop - SMP Dharma Pertiwi.
 * Kelas utama (main class) aplikasi. Program selalu dimulai dari halaman Login.
 *
 * DATABASE: file SQLite database/db_akademik_smp.db, jadi tidak perlu XAMPP.
 * Untuk memakai MySQL: ubah PAKAI_SQLITE = false di config/Koneksi.java, lalu
 * import database/db_akademik_smp.sql lewat phpMyAdmin.
 */
public class Main {

    // ======== PENGATURAN MYSQL (hanya dipakai bila PAKAI_SQLITE = false) =========
    /** Nama database di MySQL (sama dengan nama file database/db_akademik_smp.sql). */
    public static final String DB_NAME = "db_akademik_smp";
    /** Alamat server MySQL. */
    public static final String DB_HOST = "localhost";
    /** Port MySQL (default XAMPP = 3306). */
    public static final String DB_PORT = "3306";
    /** User MySQL (default XAMPP = root). */
    public static final String DB_USER = "root";
    /** Password MySQL (default XAMPP = kosong). */
    public static final String DB_PASSWORD = "";
    // =============================================================================

    public static void main(String[] args) {
        UI.initLookAndFeel();
        SwingUtilities.invokeLater(() -> new FormLogin().setVisible(true));
    }
}

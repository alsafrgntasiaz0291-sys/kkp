package akademik.config;

import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Membuka koneksi ke database SQLite (satu file, tanpa XAMPP).
 */
public final class Koneksi {

    private static final String FILE_DATABASE = "database/db_akademik_smp.db";
    private static Connection conn;

    private Koneksi() {
    }

    public static synchronized Connection get() throws SQLException {
        if (conn == null || conn.isClosed()) {
            File db = new File(FILE_DATABASE);
            if (!db.exists()) {
                throw new SQLException("File database tidak ditemukan: " + db.getAbsolutePath());
            }
            conn = DriverManager.getConnection("jdbc:sqlite:" + db.getPath());
            try (Statement st = conn.createStatement()) {
                st.execute("PRAGMA foreign_keys = ON"); // mengaktifkan relasi antartabel
            }
            SqliteFunctions.register(conn);
        }
        return conn;
    }
}

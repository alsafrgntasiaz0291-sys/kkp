package akademik.config;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Properties;

/**
 * Mengatur koneksi ke database SQLite (file .db).
 * Lokasi file dibaca dari db.properties (kunci db.file), default: database/db_akademik_smp.db
 */
public final class Koneksi {

    private static final String FILE;
    private static Connection conn;

    static {
        Properties p = new Properties();
        File f = new File("db.properties");
        if (f.exists()) {
            try (InputStream in = new FileInputStream(f)) {
                p.load(in);
            } catch (IOException ignored) {
            }
        }
        FILE = p.getProperty("db.file", "database/db_akademik_smp.db");
    }

    private Koneksi() {
    }

    public static synchronized Connection get() throws SQLException {
        if (conn == null || conn.isClosed()) {
            File db = new File(FILE);
            if (!db.exists()) {
                // cegah SQLite membuat file kosong baru secara diam-diam
                throw new SQLException("File database tidak ditemukan: " + db.getAbsolutePath()
                        + "\nPastikan file db_akademik_smp.db ada di folder database proyek.", "NOFILE");
            }
            try {
                Class.forName("org.sqlite.JDBC");
            } catch (ClassNotFoundException e) {
                throw new SQLException("Driver SQLite tidak ditemukan. Tambahkan file sqlite-jdbc (folder lib) ke Libraries proyek.");
            }
            conn = DriverManager.getConnection("jdbc:sqlite:" + db.getPath());
            try (Statement st = conn.createStatement()) {
                st.execute("PRAGMA foreign_keys = ON"); // aktifkan relasi (ON DELETE CASCADE, dsb.)
            }
            SqliteFunctions.register(conn);
        }
        return conn;
    }
}

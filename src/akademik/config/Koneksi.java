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
 * Mengatur koneksi ke database MySQL/MariaDB.
 * Konfigurasi dibaca dari file db.properties (jika ada) di folder proyek.
 */
public final class Koneksi {

    private static final String URL;
    private static final String USER;
    private static final String PASS;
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
        String host = p.getProperty("db.host", "localhost");
        String port = p.getProperty("db.port", "3306");
        String name = p.getProperty("db.name", "db_akademik_smp");
        USER = p.getProperty("db.user", "root");
        PASS = p.getProperty("db.password", "");
        URL = "jdbc:mysql://" + host + ":" + port + "/" + name
                + "?useSSL=false&useUnicode=true&characterEncoding=UTF-8";
    }

    private Koneksi() {
    }

    public static synchronized Connection get() throws SQLException {
        if (conn == null || conn.isClosed() || !conn.isValid(3)) {
            loadDriver();
            conn = DriverManager.getConnection(URL, USER, PASS);
            try (Statement st = conn.createStatement()) {
                // agar DATE_FORMAT menghasilkan nama hari & bulan berbahasa Indonesia
                st.execute("SET lc_time_names = 'id_ID'");
            } catch (SQLException ignored) {
            }
        }
        return conn;
    }

    private static void loadDriver() throws SQLException {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            try {
                Class.forName("com.mysql.jdbc.Driver");
            } catch (ClassNotFoundException e2) {
                throw new SQLException("Driver MySQL tidak ditemukan. Tambahkan file mysql-connector (folder lib) ke Libraries proyek.");
            }
        }
    }
}

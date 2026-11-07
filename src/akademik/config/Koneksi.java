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
 * Mengatur koneksi database. Jenis database dipilih di db.properties:
 *   db.type=mysql   -> MySQL/MariaDB (XAMPP), database db_akademik_smp
 *   db.type=sqlite  -> file SQLite (db.file)
 */
public final class Koneksi {

    /** true bila memakai MySQL/MariaDB, false bila SQLite. */
    public static final boolean MYSQL;
    private static final Properties P = new Properties();
    private static Connection conn;

    static {
        File f = new File("db.properties");
        if (f.exists()) {
            try (InputStream in = new FileInputStream(f)) {
                P.load(in);
            } catch (IOException ignored) {
            }
        }
        MYSQL = !"sqlite".equalsIgnoreCase(P.getProperty("db.type", "mysql").trim());
    }

    private Koneksi() {
    }

    public static synchronized Connection get() throws SQLException {
        if (conn == null || conn.isClosed()) {
            conn = MYSQL ? mysql() : sqlite();
        }
        return conn;
    }

    private static Connection mysql() throws SQLException {
        load("com.mysql.cj.jdbc.Driver", "com.mysql.jdbc.Driver", "mysql-connector");
        String url = "jdbc:mysql://" + P.getProperty("db.host", "localhost") + ":" + P.getProperty("db.port", "3306") + "/"
                + P.getProperty("db.name", "db_akademik_smp") + "?useSSL=false&useUnicode=true&characterEncoding=UTF-8";
        Connection c = DriverManager.getConnection(url, P.getProperty("db.user", "root"), P.getProperty("db.password", ""));
        try (Statement st = c.createStatement()) {
            st.execute("SET lc_time_names = 'id_ID'"); // nama hari & bulan berbahasa Indonesia
        } catch (SQLException ignored) {
        }
        return c;
    }

    private static Connection sqlite() throws SQLException {
        File db = new File(P.getProperty("db.file", "database/db_akademik_smp.db"));
        if (!db.exists()) {
            // cegah SQLite membuat file kosong baru secara diam-diam
            throw new SQLException("File database tidak ditemukan: " + db.getAbsolutePath()
                    + "\nPastikan file db_akademik_smp.db ada di folder database proyek.", "NOFILE");
        }
        load("org.sqlite.JDBC", null, "sqlite-jdbc");
        Connection c = DriverManager.getConnection("jdbc:sqlite:" + db.getPath());
        try (Statement st = c.createStatement()) {
            st.execute("PRAGMA foreign_keys = ON"); // aktifkan relasi (ON DELETE CASCADE, dsb.)
        }
        SqliteFunctions.register(c);
        return c;
    }

    private static void load(String driver, String alt, String jar) throws SQLException {
        try {
            Class.forName(driver);
        } catch (ClassNotFoundException e) {
            try {
                if (alt == null) {
                    throw e;
                }
                Class.forName(alt);
            } catch (ClassNotFoundException e2) {
                throw new SQLException("Driver database tidak ditemukan. Tambahkan file " + jar
                        + " (folder lib) ke Libraries proyek.", "NODRIVER");
            }
        }
    }
}

package akademik.config;

import akademik.Main;
import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Mengatur koneksi database. Default memakai file SQLite database/db_akademik_smp.db (tanpa XAMPP).
 *
 * Untuk memakai MySQL XAMPP: ubah PAKAI_SQLITE menjadi false, lalu Clean and Build.
 * Pengaturan MySQL (DB_NAME, DB_HOST, ...) ada di kelas akademik.Main.
 */
public final class Koneksi {

    /** true = file SQLite (default), false = MySQL XAMPP. */
    public static final boolean PAKAI_SQLITE = true;
    /** Lokasi file SQLite (hanya dipakai bila PAKAI_SQLITE = true). */
    public static final String FILE_SQLITE = "database/db_akademik_smp.db";
    /** true bila memakai MySQL. */
    public static final boolean MYSQL = !PAKAI_SQLITE;

    private static Connection conn;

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
        String url = "jdbc:mysql://" + Main.DB_HOST + ":" + Main.DB_PORT + "/" + Main.DB_NAME
                + "?useSSL=false&useUnicode=true&characterEncoding=UTF-8";
        Connection c = DriverManager.getConnection(url, Main.DB_USER, Main.DB_PASSWORD);
        try (Statement st = c.createStatement()) {
            st.execute("SET lc_time_names = 'id_ID'"); // nama hari & bulan berbahasa Indonesia
        } catch (SQLException ignored) {
        }
        return c;
    }

    private static Connection sqlite() throws SQLException {
        File db = new File(FILE_SQLITE);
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

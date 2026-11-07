package akademik.config;

import java.sql.SQLException;

/** Exception database dengan pesan yang mudah dipahami pengguna. */
public class DBException extends RuntimeException {

    public DBException(SQLException e) {
        super(pesan(e), e);
    }

    private static String pesan(SQLException e) {
        String m = e.getMessage() == null ? "" : e.getMessage();
        if ("NOFILE".equals(e.getSQLState()) || m.startsWith("Driver SQLite")) {
            return m;
        }
        if (m.contains("UNIQUE constraint failed") || m.contains("PRIMARY KEY")) {
            return "Data sudah ada (kode/ID tidak boleh sama).";
        }
        if (m.contains("FOREIGN KEY constraint failed")) {
            return "Data tidak dapat dihapus/diubah karena masih digunakan oleh data lain.";
        }
        if (m.contains("no such table")) {
            return "Tabel database tidak ditemukan. Pastikan file database/db_akademik_smp.db adalah database aplikasi ini.";
        }
        if (m.contains("database is locked")) {
            return "Database sedang dipakai program lain (misalnya DB Browser for SQLite).\n"
                    + "Tutup program tersebut atau klik \"Write Changes\" lalu coba lagi.";
        }
        return "Kesalahan database: " + m;
    }
}

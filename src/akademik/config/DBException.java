package akademik.config;

import java.sql.SQLException;

/** Mengubah error database menjadi pesan yang mudah dipahami pengguna. */
public class DBException extends RuntimeException {

    public DBException(SQLException e) {
        super(pesan(e), e);
    }

    private static String pesan(SQLException e) {
        String m = e.getMessage() == null ? "" : e.getMessage();
        if (m.contains("UNIQUE constraint failed")) {
            return "Data sudah ada (kode/ID tidak boleh sama).";
        }
        if (m.contains("FOREIGN KEY constraint failed")) {
            return "Data tidak dapat dihapus/diubah karena masih digunakan oleh data lain.";
        }
        if (m.contains("database is locked")) {
            return "Database sedang dipakai program lain. Tutup DB Browser for SQLite lalu coba lagi.";
        }
        if (m.contains("No suitable driver")) {
            return "Driver SQLite tidak ditemukan. Tambahkan file sqlite-jdbc (folder lib) ke Libraries proyek.";
        }
        return m;
    }
}

package akademik.config;

import java.sql.SQLException;

/** Exception database (MySQL maupun SQLite) dengan pesan yang mudah dipahami pengguna. */
public class DBException extends RuntimeException {

    public DBException(SQLException e) {
        super(pesan(e), e);
    }

    private static String pesan(SQLException e) {
        String m = e.getMessage() == null ? "" : e.getMessage();
        String state = e.getSQLState() == null ? "" : e.getSQLState();
        if ("NOFILE".equals(state) || "NODRIVER".equals(state)) {
            return m;
        }
        // ---- MySQL / MariaDB
        switch (e.getErrorCode()) {
            case 1062:
                return "Data sudah ada (kode/ID tidak boleh sama).";
            case 1451:
                return "Data tidak dapat dihapus/diubah karena masih digunakan oleh data lain.";
            case 1452:
                return "Data referensi tidak ditemukan.";
            case 1049:
                return "Database '" + akademik.Main.DB_NAME + "' belum ada di MySQL.\n"
                        + "Buka phpMyAdmin > Import > pilih file database/db_akademik_smp.sql > Go.";
            case 1146:
                return "Tabel database tidak ditemukan.\nImport ulang file database/db_akademik_smp.sql lewat phpMyAdmin.";
            case 1045:
                return "Akses ke MySQL ditolak.\nPeriksa DB_USER dan DB_PASSWORD di file Main.java.";
            default:
                break;
        }
        if (state.startsWith("08")) {
            return "Tidak dapat terhubung ke server MySQL.\n"
                    + "Buka XAMPP Control Panel lalu klik tombol Start pada baris MySQL.";
        }
        // ---- SQLite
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

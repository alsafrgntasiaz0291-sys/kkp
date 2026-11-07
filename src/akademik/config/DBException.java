package akademik.config;

import java.sql.SQLException;

/** Exception database dengan pesan yang mudah dipahami pengguna. */
public class DBException extends RuntimeException {

    public DBException(SQLException e) {
        super(pesan(e), e);
    }

    private static String pesan(SQLException e) {
        switch (e.getErrorCode()) {
            case 1062:
                return "Data sudah ada (kode/ID tidak boleh sama).";
            case 1451:
                return "Data tidak dapat dihapus/diubah karena masih digunakan oleh data lain.";
            case 1452:
                return "Data referensi tidak ditemukan.";
            case 1049:
                return "Database 'db_akademik_smp' belum ada.\nImport file database/db_akademik_smp.sql melalui phpMyAdmin terlebih dahulu.";
            case 1045:
                return "Akses ke MySQL ditolak. Periksa user/password di file db.properties.";
            default:
                break;
        }
        String state = e.getSQLState();
        if (state != null && state.startsWith("08")) {
            return "Tidak dapat terhubung ke server MySQL.\nPastikan MySQL di XAMPP Control Panel sudah di-Start.";
        }
        return "Kesalahan database: " + e.getMessage();
    }
}

package akademik.config;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import org.sqlite.Function;

/**
 * Fungsi tambahan untuk SQLite agar query bisa memakai fungsi bergaya MySQL:
 * DATE_FORMAT, TIME_FORMAT, CONCAT, IF, CURDATE, YEAR, MONTH.
 * Nama hari & bulan dibuat dalam Bahasa Indonesia.
 */
final class SqliteFunctions {

    private static final String[] HARI = {"Senin", "Selasa", "Rabu", "Kamis", "Jumat", "Sabtu", "Minggu"};
    private static final String[] BULAN = {"Januari", "Februari", "Maret", "April", "Mei", "Juni",
        "Juli", "Agustus", "September", "Oktober", "November", "Desember"};

    private SqliteFunctions() {
    }

    static void register(Connection c) throws SQLException {
        // DATE_FORMAT(tanggal, '%W, %d %M %Y') ; mendukung %W %d %M %m %Y %H %i %s
        Function.create(c, "DATE_FORMAT", new Function() {
            @Override
            protected void xFunc() throws SQLException {
                String v = value_text(0);
                if (v == null || v.length() < 10) {
                    result();
                } else {
                    result(format(v, value_text(1)));
                }
            }
        });
        // TIME_FORMAT(jam, '%H:%i')
        Function.create(c, "TIME_FORMAT", new Function() {
            @Override
            protected void xFunc() throws SQLException {
                String v = value_text(0);
                if (v == null) {
                    result();
                } else {
                    result(format("2000-01-01 " + v, value_text(1)));
                }
            }
        });
        // CONCAT(a, b, ...) -> NULL bila salah satu argumen NULL (sama seperti MySQL)
        Function.create(c, "CONCAT", new Function() {
            @Override
            protected void xFunc() throws SQLException {
                StringBuilder sb = new StringBuilder();
                for (int i = 0; i < args(); i++) {
                    String s = value_text(i);
                    if (s == null) {
                        result();
                        return;
                    }
                    sb.append(s);
                }
                result(sb.toString());
            }
        });
        // IF(kondisi, nilai_benar, nilai_salah)
        Function.create(c, "IF", new Function() {
            @Override
            protected void xFunc() throws SQLException {
                String v = value_text(value_int(0) != 0 ? 1 : 2);
                if (v == null) {
                    result();
                } else {
                    result(v);
                }
            }
        });
        Function.create(c, "CURDATE", new Function() {
            @Override
            protected void xFunc() throws SQLException {
                result(LocalDate.now().toString());
            }
        });
        Function.create(c, "YEAR", new Function() {
            @Override
            protected void xFunc() throws SQLException {
                String v = value_text(0);
                if (v == null || v.length() < 4) {
                    result();
                } else {
                    result(Integer.parseInt(v.substring(0, 4)));
                }
            }
        });
        Function.create(c, "MONTH", new Function() {
            @Override
            protected void xFunc() throws SQLException {
                String v = value_text(0);
                if (v == null || v.length() < 7) {
                    result();
                } else {
                    result(Integer.parseInt(v.substring(5, 7)));
                }
            }
        });
    }

    /** Format teks tanggal "yyyy-MM-dd[ HH:mm:ss]" dengan pola gaya MySQL. */
    static String format(String v, String pattern) {
        LocalDate d = LocalDate.parse(v.substring(0, 10));
        String time = v.length() >= 19 ? v.substring(11, 19) : v.length() >= 16 ? v.substring(11, 16) + ":00" : "00:00:00";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < pattern.length(); i++) {
            char ch = pattern.charAt(i);
            if (ch != '%' || i + 1 >= pattern.length()) {
                sb.append(ch);
                continue;
            }
            char t = pattern.charAt(++i);
            switch (t) {
                case 'W':
                    sb.append(HARI[d.getDayOfWeek().getValue() - 1]);
                    break;
                case 'd':
                    sb.append(String.format("%02d", d.getDayOfMonth()));
                    break;
                case 'M':
                    sb.append(BULAN[d.getMonthValue() - 1]);
                    break;
                case 'm':
                    sb.append(String.format("%02d", d.getMonthValue()));
                    break;
                case 'Y':
                    sb.append(d.getYear());
                    break;
                case 'H':
                    sb.append(time, 0, 2);
                    break;
                case 'i':
                    sb.append(time, 3, 5);
                    break;
                case 's':
                    sb.append(time, 6, 8);
                    break;
                default:
                    sb.append(t);
            }
        }
        return sb.toString();
    }
}

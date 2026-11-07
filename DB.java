package akademik.config;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Time;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Helper akses database (query, insert, update, delete, transaksi).
 * Semua query memakai PreparedStatement agar aman dari SQL Injection.
 */
public final class DB {

    private DB() {
    }

    /** Menjalankan SELECT dan mengembalikan seluruh baris. */
    public static List<Object[]> rows(String sql, Object... params) {
        try (PreparedStatement ps = prepare(sql, params); ResultSet rs = ps.executeQuery()) {
            int n = rs.getMetaData().getColumnCount();
            List<Object[]> out = new ArrayList<>();
            while (rs.next()) {
                Object[] r = new Object[n];
                for (int i = 0; i < n; i++) {
                    Object v = rs.getObject(i + 1);
                    r[i] = v instanceof byte[] ? new String((byte[]) v, StandardCharsets.UTF_8) : v;
                }
                out.add(r);
            }
            return out;
        } catch (SQLException e) {
            throw new DBException(e);
        }
    }

    /** Baris pertama hasil SELECT atau null jika tidak ada. */
    public static Object[] row(String sql, Object... params) {
        List<Object[]> r = rows(sql, params);
        return r.isEmpty() ? null : r.get(0);
    }

    /** Nilai kolom pertama dari baris pertama (misal COUNT/SUM). */
    public static Object value(String sql, Object... params) {
        Object[] r = row(sql, params);
        return r == null ? null : r[0];
    }

    /** Menjalankan INSERT / UPDATE / DELETE. */
    public static int exec(String sql, Object... params) {
        try (PreparedStatement ps = prepare(sql, params)) {
            return ps.executeUpdate();
        } catch (SQLException e) {
            throw new DBException(e);
        }
    }

    /** Menjalankan beberapa perintah dalam satu transaksi (commit / rollback). */
    public static void tx(Runnable r) {
        try {
            Koneksi.get().setAutoCommit(false);
        } catch (SQLException e) {
            throw new DBException(e);
        }
        try {
            r.run();
            Koneksi.get().commit();
        } catch (SQLException e) {
            rollback();
            throw new DBException(e);
        } catch (RuntimeException e) {
            rollback();
            throw e;
        } finally {
            try {
                Koneksi.get().setAutoCommit(true);
            } catch (SQLException ignored) {
            }
        }
    }

    private static void rollback() {
        try {
            Koneksi.get().rollback();
        } catch (SQLException ignored) {
        }
    }

    private static PreparedStatement prepare(String sql, Object[] params) throws SQLException {
        PreparedStatement ps = Koneksi.get().prepareStatement(sql);
        for (int i = 0; i < params.length; i++) {
            Object v = params[i];
            if (v instanceof LocalDate) {
                v = java.sql.Date.valueOf((LocalDate) v);
            } else if (v instanceof LocalTime) {
                v = Time.valueOf((LocalTime) v);
            } else if (v instanceof LocalDateTime) {
                v = Timestamp.valueOf((LocalDateTime) v);
            }
            if (v == null) {
                ps.setNull(i + 1, Types.VARCHAR);
            } else {
                ps.setObject(i + 1, v);
            }
        }
        return ps;
    }

    // ------------------------------------------------------------------ konversi

    public static String str(Object o) {
        return o == null ? "" : o.toString();
    }

    public static int toInt(Object o) {
        if (o == null) {
            return 0;
        }
        if (o instanceof Number) {
            return ((Number) o).intValue();
        }
        return Integer.parseInt(o.toString().trim());
    }

    public static long toLong(Object o) {
        if (o == null) {
            return 0;
        }
        if (o instanceof Number) {
            return ((Number) o).longValue();
        }
        return new BigDecimal(o.toString().trim()).longValue();
    }

    public static Double toDouble(Object o) {
        if (o == null) {
            return null;
        }
        if (o instanceof Number) {
            return ((Number) o).doubleValue();
        }
        return Double.valueOf(o.toString());
    }

    public static LocalDate toDate(Object o) {
        if (o == null) {
            return null;
        }
        if (o instanceof java.sql.Date) {
            return ((java.sql.Date) o).toLocalDate();
        }
        if (o instanceof Timestamp) {
            return ((Timestamp) o).toLocalDateTime().toLocalDate();
        }
        return LocalDate.parse(o.toString().substring(0, 10));
    }

    public static LocalTime toTime(Object o) {
        if (o == null) {
            return null;
        }
        if (o instanceof Time) {
            return ((Time) o).toLocalTime();
        }
        return LocalTime.parse(o.toString());
    }
}

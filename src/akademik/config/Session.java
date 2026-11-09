package akademik.config;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDate;

/**
 * Menyimpan data pengguna yang sedang login dan pengaturan sekolah yang aktif.
 */
public final class Session {

    // data user login
    public static int idUser;
    public static String username;
    public static String nama;
    public static String role;   // admin | guru | siswa
    public static String refId;  // NIP (guru) / NIS (siswa)

    // pengaturan sekolah
    public static String namaSekolah = "SMP Dharma Pertiwi";
    public static String alamatSekolah = "";
    public static String kota = "";
    public static String kepalaSekolah = "";
    public static String nipKepsek = "";
    public static String tahunAjaran = "";
    public static String semester = "";
    public static String rekening = "";
    public static int nominalSpp;

    private Session() {
    }

    public static void login(Object[] r) {
        idUser = DB.toInt(r[0]);
        username = DB.str(r[1]);
        nama = DB.str(r[2]);
        role = DB.str(r[3]);
        refId = r[4] == null ? null : r[4].toString();
    }

    public static void logout() {
        idUser = 0;
        username = null;
        nama = null;
        role = null;
        refId = null;
    }

    public static boolean isAdmin() {
        return "admin".equals(role);
    }

    public static boolean isGuru() {
        return "guru".equals(role);
    }

    public static boolean isSiswa() {
        return "siswa".equals(role);
    }

    /** Kepala sekolah memakai aktor guru dengan username khusus. */
    public static boolean isKepsek() {
        return isGuru() && "kepsek".equals(username);
    }

    /** Wakil kepala sekolah memakai aktor guru dengan username khusus. */
    public static boolean isWakasek() {
        return isGuru() && "wakasek".equals(username);
    }

    /** Kepala sekolah dan wakilnya memakai menu yang sama (tanpa menu mengajar). */
    public static boolean isPimpinan() {
        return isKepsek() || isWakasek();
    }

    public static String roleLabel() {
        if (isAdmin()) {
            return "Administrator";
        }
        if (isKepsek()) {
            return "Kepala Sekolah";
        }
        if (isWakasek()) {
            return "Wakil Kepala Sekolah";
        }
        return isGuru() ? "Guru" : "Siswa";
    }

    public static void loadPengaturan() {
        Object[] r = DB.row("SELECT nama_sekolah, alamat_sekolah, kota, kepala_sekolah, nip_kepsek, "
                + "tahun_ajaran, semester, nominal_spp, rekening_sekolah FROM pengaturan WHERE id = 1");
        if (r != null) {
            namaSekolah = DB.str(r[0]);
            alamatSekolah = DB.str(r[1]);
            kota = DB.str(r[2]);
            kepalaSekolah = DB.str(r[3]);
            nipKepsek = DB.str(r[4]);
            tahunAjaran = DB.str(r[5]);
            semester = DB.str(r[6]);
            nominalSpp = DB.toInt(r[7]);
            rekening = DB.str(r[8]);
        }
    }

    public static String periode() {
        return "Tahun Ajaran " + tahunAjaran + " - Semester " + semester;
    }

    /** Rentang tanggal sebuah semester. Ganjil: Juli-Desember, Genap: Januari-Juni. */
    public static LocalDate[] rentangSemester(String ta, String sem) {
        int y1 = Integer.parseInt(ta.substring(0, 4));
        if ("Ganjil".equals(sem)) {
            return new LocalDate[]{LocalDate.of(y1, 7, 1), LocalDate.of(y1, 12, 31)};
        }
        return new LocalDate[]{LocalDate.of(y1 + 1, 1, 1), LocalDate.of(y1 + 1, 6, 30)};
    }

    /** Info siswa: nis, nama, id_kelas, nama_kelas, nama wali kelas, (nama ortu - tidak disimpan), nip wali. */
    public static Object[] infoSiswa(String nis) {
        return DB.row("SELECT s.nis, s.nama, s.id_kelas, k.nama_kelas, g.nama, NULL, g.nip "
                + "FROM siswa s LEFT JOIN kelas k ON k.id_kelas = s.id_kelas "
                + "LEFT JOIN guru g ON g.nip = k.nip_wali WHERE s.nis = ?", nis);
    }

    /** Mapel yang diampu guru login: kode, nama, kkm (null jika belum diatur). */
    public static Object[] mapelGuru() {
        return DB.row("SELECT m.kode_mapel, m.nama_mapel, m.kkm FROM guru g "
                + "JOIN mapel m ON m.kode_mapel = g.kode_mapel WHERE g.nip = ?", refId);
    }

    /** Hash SHA-256 (sama dengan fungsi SHA2(x,256) di MySQL). */
    public static String hash(String text) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            StringBuilder sb = new StringBuilder();
            for (byte b : md.digest(text.getBytes(StandardCharsets.UTF_8))) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}

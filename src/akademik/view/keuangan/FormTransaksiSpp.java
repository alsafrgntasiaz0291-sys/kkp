package akademik.view.keuangan;

import akademik.config.DB;
import akademik.config.Session;
import akademik.util.SppService;
import akademik.util.UI;
import akademik.util.UI.Item;
import akademik.view.BasePanel;
import java.awt.BorderLayout;
import java.awt.Font;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;

/**
 * FORM TRANSAKSI PEMBAYARAN SPP (Admin / TU)  <-- FORM TRANSAKSI
 *  Tab 1: input pembayaran tunai di loket TU (master-detail: 1 transaksi bisa beberapa bulan).
 *  Tab 2: daftar transaksi + verifikasi pembayaran transfer yang dikirim siswa.
 */
public class FormTransaksiSpp extends BasePanel {

    // tab input
    private final JLabel lblNo = new JLabel();
    private final JComboBox<Item> cbSiswa = UI.combo();
    private final PanelBulanSpp panelBulan = new PanelBulanSpp();
    private final JLabel lblTotal = new JLabel();
    private final JComboBox<Item> cbMetode = UI.comboOf("Tunai", "Tunai", "Transfer Bank", "Transfer Bank");
    private final JTextField txtRef = UI.field();
    private final JTextField txtKet = UI.field();
    // tab daftar
    private final JComboBox<Item> cbStatus = UI.comboOf(null, "Semua Status", "Menunggu Verifikasi", "Menunggu Verifikasi",
            "Lunas", "Lunas", "Ditolak", "Ditolak");
    private final JTextField txtCari = UI.field();
    private final DefaultTableModel model = UI.model("No. Transaksi", "Tanggal", "NIS", "Nama Siswa", "Kelas", "Bulan",
            "Total", "Metode", "No. Ref", "Status", "Petugas");
    private final JTable table = UI.table(model);

    public FormTransaksiSpp() {
        super("Transaksi Pembayaran SPP", Session.periode() + "  |  SPP " + UI.rupiah(Session.nominalSpp) + " / bulan");
        JTabbedPane tabs = new JTabbedPane();
        tabs.setFont(UI.BOLD);
        tabs.addTab("  Input Pembayaran  ", tabInput());
        tabs.addTab("  Daftar Transaksi & Verifikasi  ", tabDaftar());
        body.add(tabs, BorderLayout.CENTER);

        int menunggu = DB.toInt(DB.value("SELECT COUNT(*) FROM pembayaran_spp WHERE status = 'Menunggu Verifikasi'"));
        if (menunggu > 0) {
            tabs.setSelectedIndex(1);
            UI.select(cbStatus, "Menunggu Verifikasi");
        }
        loadDaftar();
    }

    // ================================================================ TAB INPUT
    private JPanel tabInput() {
        UI.loadCombo(cbSiswa, "- Pilih Siswa -", "SELECT s.nis, CONCAT(s.nis, ' - ', s.nama, ' (', IFNULL(k.nama_kelas,'-'), ')') "
                + "FROM siswa s LEFT JOIN kelas k ON k.id_kelas = s.id_kelas ORDER BY k.tingkat, s.id_kelas, s.nama");
        lblNo.setFont(UI.BOLD);
        lblTotal.setFont(new Font("Segoe UI", Font.BOLD, 22));
        lblTotal.setForeground(UI.PRIMARY_DARK);
        panelBulan.setOnChange(this::hitungTotal);
        cbSiswa.addActionListener(e -> run(() -> panelBulan.load(UI.id(cbSiswa))));

        JPanel head = UI.form(3, "No. Transaksi", lblNo, "Tanggal", new JLabel(UI.tgl(LocalDate.now())),
                "Siswa", cbSiswa);
        JPanel bayar = UI.form(3, "Metode", cbMetode, "No. Referensi", txtRef, "Keterangan", txtKet);
        JButton bSimpan = UI.button("Simpan Transaksi", UI.SUCCESS);
        JButton bBatal = UI.button("Bersihkan", UI.GRAY);
        bSimpan.addActionListener(e -> run(this::simpan));
        bBatal.addActionListener(e -> run(this::bersih));

        JPanel center = new JPanel(new BorderLayout(0, 10));
        JLabel pilih = new JLabel("Pilih bulan yang dibayar (tahun ajaran " + Session.tahunAjaran + "):");
        pilih.setFont(UI.BOLD);
        center.add(pilih, BorderLayout.NORTH);
        center.add(panelBulan, BorderLayout.CENTER);

        JPanel south = new JPanel(new BorderLayout(0, 8));
        south.add(bayar, BorderLayout.NORTH);
        south.add(UI.row(new JLabel("TOTAL BAYAR:"), lblTotal), BorderLayout.CENTER);
        south.add(UI.row(bSimpan, bBatal), BorderLayout.SOUTH);

        JPanel p = new JPanel(new BorderLayout(0, 14));
        p.add(head, BorderLayout.NORTH);
        p.add(center, BorderLayout.CENTER);
        p.add(south, BorderLayout.SOUTH);
        JPanel wrap = new JPanel(new BorderLayout());
        wrap.setBackground(UI.BG);
        wrap.add(UI.card(null, p), BorderLayout.NORTH);
        bersih();
        return wrap;
    }

    private void hitungTotal() {
        int n = panelBulan.getSelected().size();
        lblTotal.setText(UI.rupiah((long) n * Session.nominalSpp) + "   (" + n + " bulan x " + UI.rupiah(Session.nominalSpp) + ")");
    }

    private void simpan() {
        String nis = UI.id(cbSiswa);
        List<Integer> bulan = panelBulan.getSelected();
        if (nis == null) {
            throw new IllegalArgumentException("Pilih siswa terlebih dahulu.");
        }
        if (bulan.isEmpty()) {
            throw new IllegalArgumentException("Pilih minimal satu bulan yang dibayar.");
        }
        long total = (long) bulan.size() * Session.nominalSpp;
        if (!UI.confirm(this, "Simpan pembayaran SPP " + bulan.size() + " bulan sebesar " + UI.rupiah(total) + "?")) {
            return;
        }
        String ref = txtRef.getText().trim();
        String ket = txtKet.getText().trim();
        String no = SppService.simpan(nis, bulan, UI.id(cbMetode), ref.isEmpty() ? null : ref, "Lunas", Session.idUser,
                ket.isEmpty() ? null : ket);
        if (UI.confirm(this, "Transaksi " + no + " berhasil disimpan (LUNAS).\nCetak kwitansi sekarang?")) {
            SppService.kwitansi(no).show(this);
        }
        bersih();
        loadDaftar();
    }

    private void bersih() {
        lblNo.setText(SppService.noTransaksiBaru() + "  (otomatis)");
        cbSiswa.setSelectedIndex(0);
        panelBulan.load(null);
        txtRef.setText("");
        txtKet.setText("");
    }

    // ================================================================ TAB DAFTAR
    private JPanel tabDaftar() {
        JButton bCari = UI.button("Tampilkan", UI.INFO);
        JButton bVerif = UI.button("Verifikasi (Lunas)", UI.SUCCESS);
        JButton bTolak = UI.button("Tolak", UI.DANGER);
        JButton bKwitansi = UI.button("Cetak Kwitansi", UI.PURPLE);
        JButton bHapus = UI.button("Hapus", UI.GRAY);
        bCari.addActionListener(e -> run(this::loadDaftar));
        txtCari.addActionListener(e -> run(this::loadDaftar));
        cbStatus.addActionListener(e -> run(this::loadDaftar));
        bVerif.addActionListener(e -> run(this::verifikasi));
        bTolak.addActionListener(e -> run(this::tolak));
        bKwitansi.addActionListener(e -> run(this::kwitansi));
        bHapus.addActionListener(e -> run(this::hapus));
        UI.statusColumns(table, 9);
        UI.widths(table, 130, 120, 75, 160, 70, 220, 95, 100, 85, 140, 120);

        JPanel p = new JPanel(new BorderLayout(0, 8));
        JPanel tools = new JPanel(new BorderLayout());
        tools.add(UI.row(new JLabel("Status:"), cbStatus, new JLabel("Cari NIS / Nama:"), txtCari, bCari), BorderLayout.WEST);
        tools.add(UI.rowRight(bVerif, bTolak, bKwitansi, bHapus), BorderLayout.EAST);
        p.add(tools, BorderLayout.NORTH);
        p.add(UI.scroll(table), BorderLayout.CENTER);
        JPanel wrap = new JPanel(new BorderLayout());
        wrap.setBackground(UI.BG);
        wrap.add(UI.card(null, p), BorderLayout.CENTER);
        return wrap;
    }

    private void loadDaftar() {
        String status = UI.id(cbStatus);
        String q = "%" + txtCari.getText().trim() + "%";
        List<Object[]> rows = new ArrayList<>();
        for (Object[] r : DB.rows("SELECT p.no_transaksi, DATE_FORMAT(p.tanggal,'%d-%m-%Y %H:%i'), s.nis, s.nama, "
                + "IFNULL(k.nama_kelas,'-'), (SELECT GROUP_CONCAT(d.bulan ORDER BY d.urutan SEPARATOR ', ') "
                + "FROM detail_pembayaran_spp d WHERE d.no_transaksi = p.no_transaksi), p.total, p.metode, "
                + "IFNULL(p.no_referensi,'-'), p.status, IFNULL(u.nama,'-') FROM pembayaran_spp p "
                + "JOIN siswa s ON s.nis = p.nis LEFT JOIN kelas k ON k.id_kelas = s.id_kelas "
                + "LEFT JOIN users u ON u.id_user = p.id_petugas "
                + "WHERE (? IS NULL OR p.status = ?) AND (s.nis LIKE ? OR s.nama LIKE ?) ORDER BY p.tanggal DESC",
                status, status, q, q)) {
            r[6] = UI.rupiah(DB.toLong(r[6]));
            rows.add(r);
        }
        UI.fill(model, rows);
    }

    private String selectedNo() {
        String no = UI.selected(table, 0);
        if (no == null) {
            throw new IllegalArgumentException("Pilih transaksi pada tabel terlebih dahulu.");
        }
        return no;
    }

    private void verifikasi() {
        String no = selectedNo();
        if (!"Menunggu Verifikasi".equals(UI.selected(table, 9))) {
            throw new IllegalArgumentException("Hanya transaksi berstatus 'Menunggu Verifikasi' yang dapat diverifikasi.");
        }
        if (UI.confirm(this, "Verifikasi transaksi " + no + " sebagai LUNAS?\nPastikan dana sudah masuk ke rekening sekolah.")) {
            DB.exec("UPDATE pembayaran_spp SET status = 'Lunas', id_petugas = ? WHERE no_transaksi = ?", Session.idUser, no);
            UI.info(this, "Transaksi " + no + " telah diverifikasi (LUNAS).");
            loadDaftar();
        }
    }

    private void tolak() {
        String no = selectedNo();
        if (!"Menunggu Verifikasi".equals(UI.selected(table, 9))) {
            throw new IllegalArgumentException("Hanya transaksi berstatus 'Menunggu Verifikasi' yang dapat ditolak.");
        }
        String alasan = JOptionPane.showInputDialog(this, "Alasan penolakan:", "Tolak Pembayaran", JOptionPane.QUESTION_MESSAGE);
        if (alasan == null) {
            return;
        }
        DB.exec("UPDATE pembayaran_spp SET status = 'Ditolak', id_petugas = ?, keterangan = ? WHERE no_transaksi = ?",
                Session.idUser, alasan.trim().isEmpty() ? "Ditolak petugas" : alasan.trim(), no);
        loadDaftar();
    }

    private void kwitansi() {
        SppService.kwitansi(selectedNo()).show(this);
    }

    private void hapus() {
        String no = selectedNo();
        if (UI.confirm(this, "Hapus transaksi " + no + "?\nBulan pada transaksi ini akan kembali berstatus belum dibayar.")) {
            DB.exec("DELETE FROM pembayaran_spp WHERE no_transaksi = ?", no);
            loadDaftar();
            panelBulan.load(UI.id(cbSiswa));
        }
    }
}

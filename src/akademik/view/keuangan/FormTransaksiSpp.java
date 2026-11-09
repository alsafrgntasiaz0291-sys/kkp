package akademik.view.keuangan;

import akademik.config.DB;
import akademik.config.Session;
import akademik.util.FlatButton;
import akademik.util.SppService;
import akademik.util.UI;
import akademik.util.UI.Item;
import java.awt.BorderLayout;
import java.awt.Font;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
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
public class FormTransaksiSpp extends javax.swing.JPanel {

    private final DefaultTableModel model = UI.model("No. Transaksi", "Tanggal", "NIS", "Nama Siswa", "Kelas", "Bulan",
            "Total", "Metode", "No. Ref", "Status", "Petugas");
    // tab input
    // tab daftar

    public FormTransaksiSpp() {
        initComponents();
        setup();
    }

    private void setup() {
        lblSubjudul.setText(Session.periode() + "  |  SPP " + UI.rupiah(Session.nominalSpp) + " / bulan");
        lblTanggal.setText(UI.tgl(LocalDate.now()));
        lblPilihBulan.setText("Pilih bulan yang dibayar (tahun ajaran " + Session.tahunAjaran + "):");
        UI.loadCombo(cbSiswa, "- Pilih Siswa -", "SELECT s.nis, CONCAT(s.nis, ' - ', s.nama, ' (', IFNULL(k.nama_kelas,'-'), ')') "
                + "FROM siswa s LEFT JOIN kelas k ON k.id_kelas = s.id_kelas ORDER BY k.tingkat, s.id_kelas, s.no_absen, s.nama");
        panelBulan.setOnChange(this::hitungTotal);
        cbSiswa.addActionListener(e -> run(() -> panelBulan.load(UI.id(cbSiswa))));
        btnSimpan.addActionListener(e -> run(this::simpan));
        btnBersih.addActionListener(e -> run(this::bersih));

        UI.statusColumns(table, 9);
        UI.widths(table, 130, 120, 75, 160, 70, 220, 95, 100, 85, 140, 120);
        btnTampil.addActionListener(e -> run(this::loadDaftar));
        txtCari.addActionListener(e -> run(this::loadDaftar));
        cbStatus.addActionListener(e -> run(this::loadDaftar));
        btnVerifikasi.addActionListener(e -> run(this::verifikasi));
        btnTolak.addActionListener(e -> run(this::tolak));
        btnKwitansi.addActionListener(e -> run(this::kwitansi));
        btnHapus.addActionListener(e -> run(this::hapus));

        bersih();
        int menunggu = DB.toInt(DB.value("SELECT COUNT(*) FROM pembayaran_spp WHERE status = 'Menunggu Verifikasi'"));
        if (menunggu > 0) {
            tabs.setSelectedIndex(1);
            UI.select(cbStatus, "Menunggu Verifikasi");
        }
        loadDaftar();
    }

    private void run(Runnable r) {
        UI.run(this, r);
    }

    // ================================================================ TAB INPUT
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
        if (cbSiswa.getItemCount() > 0) {
            cbSiswa.setSelectedIndex(0);
        }
        panelBulan.load(null);
        txtRef.setText("");
        txtKet.setText("");
    }

    // ================================================================ TAB DAFTAR
    private void loadDaftar() {
        String status = UI.id(cbStatus);
        String q = "%" + txtCari.getText().trim() + "%";
        List<Object[]> rows = new ArrayList<>();
        for (Object[] r : DB.rows("SELECT p.no_transaksi, DATE_FORMAT(p.tanggal,'%d-%m-%Y %H:%i'), s.nis, s.nama, "
                + "IFNULL(k.nama_kelas,'-'), (SELECT " + DB.groupConcat("d.bulan", ", ") + " "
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

    /**
     * This method is called from within the constructor to initialize the form.
     * WARNING: Do NOT modify this code. The content of this method is always
     * regenerated by the Form Editor.
     */
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {
        java.awt.GridBagConstraints gridBagConstraints;

        setBackground(new java.awt.Color(243, 245, 252));
        setBorder(javax.swing.BorderFactory.createEmptyBorder(18, 22, 18, 22));
        setLayout(new java.awt.BorderLayout(0, 14));

        jPanel1 = new javax.swing.JPanel();
        jPanel1.setOpaque(false);
        jPanel1.setBorder(javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createMatteBorder(0, 5, 0, 0, new java.awt.Color(229, 38, 127)), javax.swing.BorderFactory.createEmptyBorder(0, 12, 0, 0)));
        jPanel1.setLayout(new java.awt.BorderLayout(0, 2));
        lblTransaksiPembayaranSpp = new javax.swing.JLabel();
        lblTransaksiPembayaranSpp.setText("Transaksi Pembayaran SPP");
        lblTransaksiPembayaranSpp.setFont(new java.awt.Font("Segoe UI", 1, 22));
        lblTransaksiPembayaranSpp.setForeground(new java.awt.Color(43, 33, 131));
        jPanel1.add(lblTransaksiPembayaranSpp, java.awt.BorderLayout.NORTH);

        lblSubjudul = new javax.swing.JLabel();
        lblSubjudul.setText("Tahun Ajaran");
        lblSubjudul.setForeground(new java.awt.Color(91, 100, 128));
        jPanel1.add(lblSubjudul, java.awt.BorderLayout.CENTER);

        add(jPanel1, java.awt.BorderLayout.NORTH);

        jPanel2 = new javax.swing.JPanel();
        jPanel2.setOpaque(false);
        jPanel2.setLayout(new java.awt.BorderLayout(14, 14));
        tabs = new javax.swing.JTabbedPane();
        tabs.setFont(new java.awt.Font("Segoe UI", 1, 13));
        jPanel3 = new javax.swing.JPanel();
        jPanel3.setBackground(new java.awt.Color(243, 245, 252));
        jPanel3.setLayout(new java.awt.BorderLayout(0, 0));
        jPanel4 = new javax.swing.JPanel();
        jPanel4.setBorder(javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(221, 225, 240), 1, true), javax.swing.BorderFactory.createEmptyBorder(12, 14, 12, 14)));
        jPanel4.setLayout(new java.awt.BorderLayout(0, 10));
        jPanel5 = new javax.swing.JPanel();
        jPanel5.setOpaque(false);
        jPanel5.setLayout(new java.awt.BorderLayout(0, 14));
        jPanel6 = new javax.swing.JPanel();
        jPanel6.setOpaque(false);
        jPanel6.setLayout(new java.awt.GridBagLayout());
        lblNoTransaksi = new javax.swing.JLabel();
        lblNoTransaksi.setText("No. Transaksi");
        lblNoTransaksi.setForeground(new java.awt.Color(27, 27, 58));
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.anchor = 17;
        gridBagConstraints.insets = new java.awt.Insets(4, 4, 4, 12);
        jPanel6.add(lblNoTransaksi, gridBagConstraints);

        lblNo = new javax.swing.JLabel();
        lblNo.setText("SPP...");
        lblNo.setFont(new java.awt.Font("Segoe UI", 1, 13));
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.fill = 2;
        gridBagConstraints.anchor = 17;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(4, 4, 4, 12);
        jPanel6.add(lblNo, gridBagConstraints);

        lblTanggal2 = new javax.swing.JLabel();
        lblTanggal2.setText("Tanggal");
        lblTanggal2.setForeground(new java.awt.Color(27, 27, 58));
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 2;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.anchor = 17;
        gridBagConstraints.insets = new java.awt.Insets(4, 4, 4, 12);
        jPanel6.add(lblTanggal2, gridBagConstraints);

        lblTanggal = new javax.swing.JLabel();
        lblTanggal.setText("Tanggal");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 3;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.fill = 2;
        gridBagConstraints.anchor = 17;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(4, 4, 4, 12);
        jPanel6.add(lblTanggal, gridBagConstraints);

        lblSiswa = new javax.swing.JLabel();
        lblSiswa.setText("Siswa");
        lblSiswa.setForeground(new java.awt.Color(27, 27, 58));
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 4;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.anchor = 17;
        gridBagConstraints.insets = new java.awt.Insets(4, 4, 4, 12);
        jPanel6.add(lblSiswa, gridBagConstraints);

        cbSiswa = UI.combo();
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 5;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.fill = 2;
        gridBagConstraints.anchor = 17;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(4, 4, 4, 12);
        jPanel6.add(cbSiswa, gridBagConstraints);

        jPanel5.add(jPanel6, java.awt.BorderLayout.NORTH);

        jPanel7 = new javax.swing.JPanel();
        jPanel7.setLayout(new java.awt.BorderLayout(0, 10));
        lblPilihBulan = new javax.swing.JLabel();
        lblPilihBulan.setText("Pilih bulan yang dibayar:");
        lblPilihBulan.setFont(new java.awt.Font("Segoe UI", 1, 13));
        jPanel7.add(lblPilihBulan, java.awt.BorderLayout.NORTH);

        panelBulan = new akademik.view.keuangan.PanelBulanSpp();
        jPanel7.add(panelBulan, java.awt.BorderLayout.CENTER);

        jPanel5.add(jPanel7, java.awt.BorderLayout.CENTER);

        jPanel8 = new javax.swing.JPanel();
        jPanel8.setLayout(new java.awt.BorderLayout(0, 8));
        jPanel9 = new javax.swing.JPanel();
        jPanel9.setOpaque(false);
        jPanel9.setLayout(new java.awt.GridBagLayout());
        lblMetode = new javax.swing.JLabel();
        lblMetode.setText("Metode");
        lblMetode.setForeground(new java.awt.Color(27, 27, 58));
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 0;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.anchor = 17;
        gridBagConstraints.insets = new java.awt.Insets(4, 4, 4, 12);
        jPanel9.add(lblMetode, gridBagConstraints);

        cbMetode = UI.comboOf("Tunai", "Tunai", "Transfer Bank", "Transfer Bank");
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 1;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.fill = 2;
        gridBagConstraints.anchor = 17;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(4, 4, 4, 12);
        jPanel9.add(cbMetode, gridBagConstraints);

        lblNoReferensi = new javax.swing.JLabel();
        lblNoReferensi.setText("No. Referensi");
        lblNoReferensi.setForeground(new java.awt.Color(27, 27, 58));
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 2;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.anchor = 17;
        gridBagConstraints.insets = new java.awt.Insets(4, 4, 4, 12);
        jPanel9.add(lblNoReferensi, gridBagConstraints);

        txtRef = new javax.swing.JTextField();
        txtRef.setColumns(16);
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 3;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.fill = 2;
        gridBagConstraints.anchor = 17;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(4, 4, 4, 12);
        jPanel9.add(txtRef, gridBagConstraints);

        lblKeterangan = new javax.swing.JLabel();
        lblKeterangan.setText("Keterangan");
        lblKeterangan.setForeground(new java.awt.Color(27, 27, 58));
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 4;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.anchor = 17;
        gridBagConstraints.insets = new java.awt.Insets(4, 4, 4, 12);
        jPanel9.add(lblKeterangan, gridBagConstraints);

        txtKet = new javax.swing.JTextField();
        txtKet.setColumns(16);
        gridBagConstraints = new java.awt.GridBagConstraints();
        gridBagConstraints.gridx = 5;
        gridBagConstraints.gridy = 0;
        gridBagConstraints.fill = 2;
        gridBagConstraints.anchor = 17;
        gridBagConstraints.weightx = 1.0;
        gridBagConstraints.insets = new java.awt.Insets(4, 4, 4, 12);
        jPanel9.add(txtKet, gridBagConstraints);

        jPanel8.add(jPanel9, java.awt.BorderLayout.NORTH);

        jPanel10 = new javax.swing.JPanel();
        jPanel10.setOpaque(false);
        jPanel10.setLayout(new java.awt.FlowLayout(0, 8, 4));
        lblTotalBayar = new javax.swing.JLabel();
        lblTotalBayar.setText("TOTAL BAYAR:");
        jPanel10.add(lblTotalBayar);

        lblTotal = new javax.swing.JLabel();
        lblTotal.setText("Rp 0");
        lblTotal.setFont(new java.awt.Font("Segoe UI", 1, 22));
        lblTotal.setForeground(new java.awt.Color(43, 33, 131));
        jPanel10.add(lblTotal);

        jPanel8.add(jPanel10, java.awt.BorderLayout.CENTER);

        jPanel11 = new javax.swing.JPanel();
        jPanel11.setOpaque(false);
        jPanel11.setLayout(new java.awt.FlowLayout(0, 8, 4));
        btnSimpan = new akademik.util.FlatButton();
        btnSimpan.setText("Simpan Transaksi");
        btnSimpan.setColor(new java.awt.Color(21, 128, 61));
        jPanel11.add(btnSimpan);

        btnBersih = new akademik.util.FlatButton();
        btnBersih.setText("Bersihkan");
        btnBersih.setColor(new java.awt.Color(91, 100, 128));
        jPanel11.add(btnBersih);

        jPanel8.add(jPanel11, java.awt.BorderLayout.SOUTH);

        jPanel5.add(jPanel8, java.awt.BorderLayout.SOUTH);

        jPanel4.add(jPanel5, java.awt.BorderLayout.CENTER);

        jPanel3.add(jPanel4, java.awt.BorderLayout.NORTH);

        tabs.addTab("  Input Pembayaran  ", jPanel3);

        jPanel12 = new javax.swing.JPanel();
        jPanel12.setBackground(new java.awt.Color(243, 245, 252));
        jPanel12.setLayout(new java.awt.BorderLayout(0, 0));
        jPanel13 = new javax.swing.JPanel();
        jPanel13.setBorder(javax.swing.BorderFactory.createCompoundBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(221, 225, 240), 1, true), javax.swing.BorderFactory.createEmptyBorder(12, 14, 12, 14)));
        jPanel13.setLayout(new java.awt.BorderLayout(0, 10));
        jPanel14 = new javax.swing.JPanel();
        jPanel14.setOpaque(false);
        jPanel14.setLayout(new java.awt.BorderLayout(0, 8));
        jPanel15 = new javax.swing.JPanel();
        jPanel15.setLayout(new java.awt.BorderLayout(0, 0));
        jPanel16 = new javax.swing.JPanel();
        jPanel16.setOpaque(false);
        jPanel16.setLayout(new java.awt.FlowLayout(0, 8, 4));
        lblStatus = new javax.swing.JLabel();
        lblStatus.setText("Status:");
        jPanel16.add(lblStatus);

        cbStatus = UI.comboOf(null, "Semua Status", "Menunggu Verifikasi", "Menunggu Verifikasi", "Lunas", "Lunas", "Ditolak", "Ditolak");
        jPanel16.add(cbStatus);

        lblCariNisNama = new javax.swing.JLabel();
        lblCariNisNama.setText("Cari NIS / Nama:");
        jPanel16.add(lblCariNisNama);

        txtCari = new javax.swing.JTextField();
        txtCari.setColumns(16);
        jPanel16.add(txtCari);

        btnTampil = new akademik.util.FlatButton();
        btnTampil.setText("Tampilkan");
        btnTampil.setColor(new java.awt.Color(3, 105, 161));
        jPanel16.add(btnTampil);

        jPanel15.add(jPanel16, java.awt.BorderLayout.WEST);

        jPanel17 = new javax.swing.JPanel();
        jPanel17.setOpaque(false);
        jPanel17.setLayout(new java.awt.FlowLayout(2, 8, 4));
        btnVerifikasi = new akademik.util.FlatButton();
        btnVerifikasi.setText("Verifikasi (Lunas)");
        btnVerifikasi.setColor(new java.awt.Color(21, 128, 61));
        jPanel17.add(btnVerifikasi);

        btnTolak = new akademik.util.FlatButton();
        btnTolak.setText("Tolak");
        btnTolak.setColor(new java.awt.Color(185, 28, 28));
        jPanel17.add(btnTolak);

        btnKwitansi = new akademik.util.FlatButton();
        btnKwitansi.setText("Cetak Kwitansi");
        btnKwitansi.setColor(new java.awt.Color(181, 23, 106));
        jPanel17.add(btnKwitansi);

        btnHapus = new akademik.util.FlatButton();
        btnHapus.setText("Hapus");
        btnHapus.setColor(new java.awt.Color(91, 100, 128));
        jPanel17.add(btnHapus);

        jPanel15.add(jPanel17, java.awt.BorderLayout.EAST);

        jPanel14.add(jPanel15, java.awt.BorderLayout.NORTH);

        jScrollPane1 = new javax.swing.JScrollPane();
        jScrollPane1.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(221, 225, 240), 1, false));
        table = UI.table(model);
        jScrollPane1.setViewportView(table);

        jPanel14.add(jScrollPane1, java.awt.BorderLayout.CENTER);

        jPanel13.add(jPanel14, java.awt.BorderLayout.CENTER);

        jPanel12.add(jPanel13, java.awt.BorderLayout.CENTER);

        tabs.addTab("  Daftar Transaksi & Verifikasi  ", jPanel12);

        jPanel2.add(tabs, java.awt.BorderLayout.CENTER);

        add(jPanel2, java.awt.BorderLayout.CENTER);

    }// </editor-fold>//GEN-END:initComponents

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private akademik.util.FlatButton btnBersih;
    private akademik.util.FlatButton btnHapus;
    private akademik.util.FlatButton btnKwitansi;
    private akademik.util.FlatButton btnSimpan;
    private akademik.util.FlatButton btnTampil;
    private akademik.util.FlatButton btnTolak;
    private akademik.util.FlatButton btnVerifikasi;
    private javax.swing.JComboBox<akademik.util.UI.Item> cbMetode;
    private javax.swing.JComboBox<akademik.util.UI.Item> cbSiswa;
    private javax.swing.JComboBox<akademik.util.UI.Item> cbStatus;
    private javax.swing.JPanel jPanel1;
    private javax.swing.JPanel jPanel10;
    private javax.swing.JPanel jPanel11;
    private javax.swing.JPanel jPanel12;
    private javax.swing.JPanel jPanel13;
    private javax.swing.JPanel jPanel14;
    private javax.swing.JPanel jPanel15;
    private javax.swing.JPanel jPanel16;
    private javax.swing.JPanel jPanel17;
    private javax.swing.JPanel jPanel2;
    private javax.swing.JPanel jPanel3;
    private javax.swing.JPanel jPanel4;
    private javax.swing.JPanel jPanel5;
    private javax.swing.JPanel jPanel6;
    private javax.swing.JPanel jPanel7;
    private javax.swing.JPanel jPanel8;
    private javax.swing.JPanel jPanel9;
    private javax.swing.JScrollPane jScrollPane1;
    private javax.swing.JLabel lblCariNisNama;
    private javax.swing.JLabel lblKeterangan;
    private javax.swing.JLabel lblMetode;
    private javax.swing.JLabel lblNo;
    private javax.swing.JLabel lblNoReferensi;
    private javax.swing.JLabel lblNoTransaksi;
    private javax.swing.JLabel lblPilihBulan;
    private javax.swing.JLabel lblSiswa;
    private javax.swing.JLabel lblStatus;
    private javax.swing.JLabel lblSubjudul;
    private javax.swing.JLabel lblTanggal;
    private javax.swing.JLabel lblTanggal2;
    private javax.swing.JLabel lblTotal;
    private javax.swing.JLabel lblTotalBayar;
    private javax.swing.JLabel lblTransaksiPembayaranSpp;
    private akademik.view.keuangan.PanelBulanSpp panelBulan;
    private javax.swing.JTable table;
    private javax.swing.JTabbedPane tabs;
    private javax.swing.JTextField txtCari;
    private javax.swing.JTextField txtKet;
    private javax.swing.JTextField txtRef;
    // End of variables declaration//GEN-END:variables
}

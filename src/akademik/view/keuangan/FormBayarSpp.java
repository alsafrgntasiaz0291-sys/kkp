package akademik.view.keuangan;

import akademik.config.DB;
import akademik.config.Session;
import akademik.util.SppService;
import akademik.util.UI;
import akademik.util.UI.Item;
import akademik.view.BasePanel;
import java.awt.BorderLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;

/**
 * FORM PEMBAYARAN SPP (Siswa) - siswa memilih bulan lalu membayar melalui transfer.
 * Pembayaran berstatus "Menunggu Verifikasi" sampai dikonfirmasi admin/TU.
 */
public class FormBayarSpp extends BasePanel {

    private final PanelBulanSpp panelBulan = new PanelBulanSpp();
    private final JLabel lblTotal = new JLabel();
    private final JLabel lblUts = UI.alert();
    private final JLabel lblUas = UI.alert();
    private final JComboBox<Item> cbMetode = UI.comboOf("Transfer Bank", "Transfer Bank", "Virtual Account", "Virtual Account");
    private final JTextField txtRef = UI.field();
    private final DefaultTableModel model = UI.model("No. Transaksi", "Tanggal", "Bulan", "Total", "Metode", "Status", "Keterangan");
    private final JTable table = UI.table(model);

    public FormBayarSpp() {
        super("Pembayaran SPP", Session.periode() + "  |  SPP " + UI.rupiah(Session.nominalSpp) + " / bulan");
        Object[] s = Session.infoSiswa(Session.refId);

        JLabel identitas = new JLabel("<html><b>" + Session.nama + "</b> &nbsp; NIS " + Session.refId + " &nbsp; Kelas "
                + (s == null ? "-" : s[3]) + "<br>Transfer ke: <b>" + Session.rekening + "</b></html>");
        lblTotal.setFont(new Font("Segoe UI", Font.BOLD, 20));
        lblTotal.setForeground(UI.PRIMARY_DARK);
        panelBulan.setOnChange(this::hitungTotal);
        JButton bBayar = UI.button("Bayar Sekarang", UI.SUCCESS);
        bBayar.addActionListener(e -> run(this::bayar));

        JPanel status = new JPanel(new GridLayout(1, 2, 10, 0));
        status.add(lblUts);
        status.add(lblUas);

        JPanel form = new JPanel(new BorderLayout(0, 10));
        form.add(identitas, BorderLayout.NORTH);
        form.add(panelBulan, BorderLayout.CENTER);
        JPanel bawah = new JPanel(new BorderLayout(0, 6));
        bawah.add(UI.row(new JLabel("Metode:"), cbMetode, new JLabel("No. Referensi / Bukti Transfer:"), txtRef,
                new JLabel("   Total:"), lblTotal, bBayar), BorderLayout.NORTH);
        bawah.add(status, BorderLayout.CENTER);
        form.add(bawah, BorderLayout.SOUTH);
        body.add(UI.card("Pilih Bulan yang Akan Dibayar", form), BorderLayout.NORTH);

        JButton bKwitansi = UI.button("Cetak Kwitansi", UI.PURPLE);
        bKwitansi.addActionListener(e -> run(this::kwitansi));
        JPanel list = new JPanel(new BorderLayout(0, 8));
        list.add(UI.row(bKwitansi, new JLabel("Kwitansi resmi dapat dicetak setelah pembayaran diverifikasi (Lunas).")),
                BorderLayout.NORTH);
        list.add(UI.scroll(table), BorderLayout.CENTER);
        body.add(UI.card("Riwayat Pembayaran", list), BorderLayout.CENTER);
        UI.statusColumns(table, 5);
        UI.widths(table, 130, 120, 260, 100, 110, 140, 180);
        load();
    }

    private void load() {
        panelBulan.load(Session.refId);
        for (String jenis : new String[]{"UTS", "UAS"}) {
            List<String> t = SppService.tunggakan(Session.refId, jenis);
            JLabel l = "UTS".equals(jenis) ? lblUts : lblUas;
            if (t.isEmpty()) {
                UI.setAlert(l, "<b>" + jenis + "</b>: lunas - boleh cetak kartu &amp; ikut ujian", UI.SUCCESS);
            } else {
                UI.setAlert(l, "<b>" + jenis + "</b>: belum lunas (" + String.join(", ", t) + ")", UI.DANGER);
            }
        }
        List<Object[]> rows = new ArrayList<>();
        for (Object[] r : DB.rows("SELECT p.no_transaksi, DATE_FORMAT(p.tanggal,'%d-%m-%Y %H:%i'), "
                + "(SELECT GROUP_CONCAT(d.bulan ORDER BY d.urutan SEPARATOR ', ') FROM detail_pembayaran_spp d "
                + "WHERE d.no_transaksi = p.no_transaksi), p.total, p.metode, p.status, p.keterangan "
                + "FROM pembayaran_spp p WHERE p.nis = ? ORDER BY p.tanggal DESC", Session.refId)) {
            r[3] = UI.rupiah(DB.toLong(r[3]));
            rows.add(r);
        }
        UI.fill(model, rows);
    }

    private void hitungTotal() {
        int n = panelBulan.getSelected().size();
        lblTotal.setText(UI.rupiah((long) n * Session.nominalSpp));
    }

    private void bayar() {
        List<Integer> bulan = panelBulan.getSelected();
        if (bulan.isEmpty()) {
            throw new IllegalArgumentException("Pilih minimal satu bulan yang akan dibayar.");
        }
        String ref = txtRef.getText().trim();
        if (ref.isEmpty()) {
            throw new IllegalArgumentException("Isi nomor referensi / bukti transfer.");
        }
        long total = (long) bulan.size() * Session.nominalSpp;
        if (!UI.confirm(this, "Bayar SPP " + bulan.size() + " bulan sebesar " + UI.rupiah(total) + " via " + UI.id(cbMetode) + "?")) {
            return;
        }
        String no = SppService.simpan(Session.refId, bulan, UI.id(cbMetode), ref, "Menunggu Verifikasi", null, null);
        UI.info(this, "Pembayaran berhasil dikirim dengan nomor " + no + ".\n"
                + "Status: MENUNGGU VERIFIKASI oleh admin/TU.\n"
                + "Kartu ujian dapat dicetak setelah pembayaran diverifikasi (Lunas).");
        txtRef.setText("");
        load();
    }

    private void kwitansi() {
        String no = UI.selected(table, 0);
        if (no == null) {
            throw new IllegalArgumentException("Pilih transaksi pada tabel terlebih dahulu.");
        }
        if (!"Lunas".equals(UI.selected(table, 5))) {
            throw new IllegalArgumentException("Kwitansi hanya dapat dicetak untuk pembayaran yang sudah Lunas.");
        }
        SppService.kwitansi(no).show(this);
    }
}

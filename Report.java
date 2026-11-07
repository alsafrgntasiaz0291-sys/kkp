package akademik.util;

import akademik.config.Session;
import java.awt.Component;
import java.awt.Desktop;
import java.awt.Dialog;
import java.awt.Window;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.LocalDate;
import java.util.List;
import javax.swing.JDialog;
import javax.swing.JFileChooser;
import javax.swing.SwingUtilities;
import javax.swing.filechooser.FileNameExtensionFilter;

/**
 * Pembuat laporan berbasis HTML (tanpa library tambahan).
 * Laporan bisa dilihat, dicetak (termasuk ke PDF lewat "Microsoft Print to PDF"),
 * atau diunduh sebagai file .html.
 */
public class Report {

    private final StringBuilder sb = new StringBuilder();
    private final String title;

    public Report(String title) {
        this(title, null);
    }

    public Report(String title, String subtitle) {
        this.title = title;
        sb.append("<html><head><title>").append(esc(title)).append("</title></head>")
                .append("<body style='font-family:Arial; font-size:10pt; margin:16px'>");
        // kop surat
        sb.append("<table width='100%' cellpadding='2' cellspacing='0'><tr><td align='center'>")
                .append("<b><font size='5'>").append(esc(Session.namaSekolah.toUpperCase())).append("</font></b><br>")
                .append(esc(Session.alamatSekolah)).append(Session.kota.isEmpty() ? "" : " - " + esc(Session.kota))
                .append("</td></tr></table><hr noshade size='2'>");
        sb.append("<p align='center'><b><font size='4'>").append(esc(title.toUpperCase())).append("</font></b>");
        if (subtitle != null) {
            sb.append("<br>").append(esc(subtitle));
        }
        sb.append("</p>");
    }

    public String getTitle() {
        return title;
    }

    /** Info berpasangan: label, nilai, label, nilai, ... (2 pasang per baris). */
    public Report info(String... kv) {
        sb.append("<table width='100%' cellpadding='2' cellspacing='0'>");
        for (int i = 0; i + 1 < kv.length; i += 4) {
            sb.append("<tr>");
            kv(kv[i], kv[i + 1]);
            if (i + 3 < kv.length) {
                kv(kv[i + 2], kv[i + 3]);
            } else {
                sb.append("<td></td><td></td><td></td>");
            }
            sb.append("</tr>");
        }
        sb.append("</table><br>");
        return this;
    }

    private void kv(String k, String v) {
        sb.append("<td width='16%'>").append(esc(k)).append("</td><td width='2%'>:</td><td width='32%'><b>")
                .append(esc(v)).append("</b></td>");
    }

    public Report table(String[] head, List<Object[]> rows) {
        return table(head, rows, null, true);
    }

    /**
     * Tabel laporan.
     * @param footer baris total (panjang = jumlah kolom head), boleh null
     * @param numbered tambahkan kolom nomor urut
     */
    public Report table(String[] head, List<Object[]> rows, Object[] footer, boolean numbered) {
        sb.append("<table border='1' cellpadding='4' cellspacing='0' width='100%'>");
        sb.append("<tr bgcolor='#D9E2F3'>");
        if (numbered) {
            sb.append("<th width='4%'>No</th>");
        }
        for (String h : head) {
            sb.append("<th>").append(esc(h)).append("</th>");
        }
        sb.append("</tr>");
        if (rows.isEmpty()) {
            sb.append("<tr><td align='center' colspan='").append(head.length + (numbered ? 1 : 0))
                    .append("'><i>Tidak ada data</i></td></tr>");
        }
        int no = 1;
        for (Object[] r : rows) {
            sb.append("<tr>");
            if (numbered) {
                sb.append("<td align='center'>").append(no++).append("</td>");
            }
            for (Object v : r) {
                sb.append("<td>").append(v == null ? "-" : esc(v)).append("</td>");
            }
            sb.append("</tr>");
        }
        if (footer != null) {
            sb.append("<tr bgcolor='#F2F2F2'>");
            for (int i = 0; i < footer.length; i++) {
                sb.append(i == 0 && numbered ? "<td colspan='2'>" : "<td>")
                        .append("<b>").append(footer[i] == null ? "" : esc(footer[i])).append("</b></td>");
            }
            sb.append("</tr>");
        }
        sb.append("</table>");
        return this;
    }

    /** Sub judul bagian, contoh "A. Nilai Akademik". */
    public Report section(String text) {
        sb.append("<p><b>").append(esc(text)).append("</b></p>");
        return this;
    }

    public Report para(String text) {
        sb.append("<p>").append(esc(text)).append("</p>");
        return this;
    }

    /** HTML mentah (gunakan seperlunya). */
    public Report html(String raw) {
        sb.append(raw);
        return this;
    }

    /**
     * Blok tanda tangan. Setiap argumen: {jabatan, nama, keterangan NIP (boleh kosong)}.
     * Kota & tanggal ditulis di atas tanda tangan paling kanan.
     */
    public Report ttd(String[]... sigs) {
        String tanggal = Session.kota + ", " + UI.tgl(LocalDate.now());
        sb.append("<br><table width='100%' cellpadding='2' cellspacing='0'><tr>");
        if (sigs.length == 1) {
            sb.append("<td width='60%'></td>");
        }
        for (int i = 0; i < sigs.length; i++) {
            String[] s = sigs[i];
            sb.append("<td align='center' valign='top'>")
                    .append(i == sigs.length - 1 ? esc(tanggal) : "&nbsp;").append("<br>")
                    .append(esc(s[0])).append("<br><br><br><br><br>")
                    .append("<b><u>").append(esc(s[1])).append("</u></b>");
            if (s.length > 2 && s[2] != null && !s[2].isEmpty()) {
                sb.append("<br>").append(esc(s[2]));
            }
            sb.append("</td>");
        }
        sb.append("</tr></table>");
        return this;
    }

    /** Tanda tangan di tengah (misal "Mengetahui, Kepala Sekolah"). */
    public Report ttdTengah(String jabatan, String nama, String nip) {
        sb.append("<table width='100%' cellpadding='2' cellspacing='0'><tr><td align='center'>")
                .append(esc(jabatan)).append("<br><br><br><br><br><b><u>").append(esc(nama)).append("</u></b>");
        if (nip != null && !nip.isEmpty()) {
            sb.append("<br>").append(esc(nip));
        }
        sb.append("</td></tr></table>");
        return this;
    }

    public String html() {
        return sb + "</body></html>";
    }

    // ------------------------------------------------------------------ tampil & simpan
    public void show(Component parent) {
        Window w = parent instanceof Window ? (Window) parent
                : parent == null ? null : SwingUtilities.getWindowAncestor(parent);
        JDialog d = new JDialog(w, title, Dialog.ModalityType.APPLICATION_MODAL);
        d.setContentPane(new ReportPanel(this));
        d.setSize(940, 680);
        d.setLocationRelativeTo(w);
        d.setVisible(true);
    }

    /** Menyimpan (mengunduh) laporan sebagai file HTML. */
    public void save(Component parent) {
        JFileChooser fc = new JFileChooser();
        fc.setDialogTitle("Simpan " + title);
        fc.setFileFilter(new FileNameExtensionFilter("Dokumen HTML (*.html)", "html"));
        fc.setSelectedFile(new File(title.replaceAll("[^A-Za-z0-9 _-]", "").trim().replace(' ', '_') + ".html"));
        if (fc.showSaveDialog(parent) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File f = fc.getSelectedFile();
        if (!f.getName().toLowerCase().endsWith(".html")) {
            f = new File(f.getParentFile(), f.getName() + ".html");
        }
        try {
            String content = html().replaceFirst("<head>",
                    "<head><meta http-equiv='Content-Type' content='text/html; charset=UTF-8'>");
            Files.write(f.toPath(), content.getBytes(StandardCharsets.UTF_8));
            if (UI.confirm(parent, "File berhasil disimpan:\n" + f.getAbsolutePath() + "\n\nBuka file sekarang?")
                    && Desktop.isDesktopSupported()) {
                Desktop.getDesktop().open(f);
            }
        } catch (IOException ex) {
            UI.error(parent, ex);
        }
    }

    public static String esc(Object o) {
        if (o == null) {
            return "";
        }
        return o.toString().replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }
}

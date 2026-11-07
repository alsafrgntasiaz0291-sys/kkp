package akademik.util;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.print.PrinterException;
import java.text.MessageFormat;
import javax.swing.JButton;
import javax.swing.JEditorPane;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.border.EmptyBorder;

/**
 * Penampil laporan (preview) dengan tombol Cetak dan Unduh.
 */
public class ReportPanel extends JPanel {

    private final JEditorPane editor = new JEditorPane();
    private final JButton btnCetak = UI.button("Cetak / Simpan PDF", UI.PRIMARY);
    private final JButton btnUnduh = UI.button("Unduh (HTML)", UI.SUCCESS);
    private Report report;

    /** Konstruktor kosong (dipakai GUI Builder NetBeans). */
    public ReportPanel() {
        this(null);
    }

    public ReportPanel(Report r) {
        super(new BorderLayout());
        setBackground(Color.WHITE);
        editor.setContentType("text/html");
        editor.setEditable(false);
        btnCetak.addActionListener(e -> cetak());
        btnUnduh.addActionListener(e -> {
            if (report != null) {
                report.save(this);
            }
        });
        JLabel hint = new JLabel("Tips: pilih printer \"Microsoft Print to PDF\" untuk menyimpan sebagai PDF.");
        hint.setForeground(UI.GRAY);
        JPanel bar = UI.row(btnCetak, btnUnduh, hint);
        bar.setOpaque(true);
        bar.setBackground(UI.BG);
        bar.setBorder(new EmptyBorder(4, 4, 4, 4));
        add(bar, BorderLayout.NORTH);
        JScrollPane sp = new JScrollPane(editor);
        sp.setBorder(null);
        add(sp, BorderLayout.CENTER);
        setReport(r);
    }

    public final void setReport(Report r) {
        report = r;
        btnCetak.setEnabled(r != null);
        btnUnduh.setEnabled(r != null);
        editor.setText(r == null ? "<html><body></body></html>" : r.html());
        editor.setCaretPosition(0);
    }

    private void cetak() {
        try {
            editor.print(null, new MessageFormat("Halaman {0}"), true, null, null, true);
        } catch (PrinterException ex) {
            UI.error(this, ex);
        }
    }
}

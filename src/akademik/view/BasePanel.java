package akademik.view;

import akademik.util.UI;
import java.awt.BorderLayout;
import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;

/**
 * Induk semua form/halaman di dalam Menu Utama (judul + area isi).
 */
public abstract class BasePanel extends JPanel {

    protected final JPanel body = new JPanel(new BorderLayout(14, 14));

    protected BasePanel(String title, String subtitle) {
        super(new BorderLayout(0, 14));
        setBackground(UI.BG);
        setBorder(new EmptyBorder(18, 22, 18, 22));
        add(UI.header(title, subtitle), BorderLayout.NORTH);
        body.setOpaque(false);
        add(body, BorderLayout.CENTER);
    }

    /** Menjalankan aksi dan menampilkan pesan bila terjadi kesalahan. */
    protected void run(Runnable r) {
        try {
            r.run();
        } catch (IllegalArgumentException ex) {
            UI.warn(this, ex.getMessage());
        } catch (Exception ex) {
            UI.error(this, ex);
        }
    }
}

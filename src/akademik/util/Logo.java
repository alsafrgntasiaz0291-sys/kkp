package akademik.util;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.net.URL;
import javax.swing.ImageIcon;
import javax.swing.JComponent;

/**
 * Logo sekolah (file src/akademik/img/logo.png).
 * Untuk mengganti logo, cukup timpa file logo.png tersebut lalu Clean and Build.
 * Ukuran logo diatur lewat properti preferredSize.
 */
public class Logo extends JComponent {

    private static Image image;

    public Logo() {
        setPreferredSize(new Dimension(120, 120));
    }

    /** Gambar logo (juga dipakai sebagai ikon jendela aplikasi), atau null bila file tidak ada. */
    public static Image gambar() {
        if (image == null) {
            URL url = Logo.class.getResource("/akademik/img/logo.png");
            if (url != null) {
                image = new ImageIcon(url).getImage();
            }
        }
        return image;
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        Image img = gambar();
        if (img != null && img.getWidth(this) > 0) {
            // perbandingan lebar : tinggi gambar dipertahankan
            double skala = Math.min(getWidth() / (double) img.getWidth(this), getHeight() / (double) img.getHeight(this));
            int w = (int) Math.round(img.getWidth(this) * skala);
            int h = (int) Math.round(img.getHeight(this) * skala);
            g2.drawImage(img, (getWidth() - w) / 2, (getHeight() - h) / 2, w, h, this);
        } else {
            int s = Math.min(getWidth(), getHeight());
            g2.setColor(UI.PRIMARY);
            g2.fillOval(0, 0, s, s);
            g2.setColor(Color.WHITE);
            g2.setFont(new Font("Segoe UI", Font.BOLD, s * 30 / 100));
            int w = g2.getFontMetrics().stringWidth("DP");
            g2.drawString("DP", s / 2 - w / 2, s * 61 / 100);
        }
        g2.dispose();
    }
}

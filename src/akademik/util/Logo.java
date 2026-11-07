package akademik.util;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import java.net.URL;
import javax.swing.ImageIcon;
import javax.swing.JComponent;

/**
 * Logo sekolah (file src/akademik/img/logo.png).
 * Untuk mengganti logo, cukup timpa file logo.png tersebut lalu Clean and Build.
 * Bila file tidak ada, digambar lingkaran bertuliskan "DP".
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
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        int s = Math.min(getWidth(), getHeight());
        int x = (getWidth() - s) / 2;
        int y = (getHeight() - s) / 2;
        Image img = gambar();
        if (img != null) {
            // bingkai putih + logo dengan sudut membulat
            int arc = s / 4;
            g2.setColor(Color.WHITE);
            g2.fillRoundRect(x, y, s, s, arc, arc);
            int b = Math.max(3, s / 30);
            g2.setClip(new RoundRectangle2D.Float(x + b, y + b, s - 2 * b, s - 2 * b, arc - b, arc - b));
            g2.drawImage(img, x + b, y + b, s - 2 * b, s - 2 * b, this);
        } else {
            g2.setColor(Color.WHITE);
            g2.fillOval(x, y, s, s);
            g2.setColor(new Color(0xFACC15));
            g2.fillOval(x + s * 6 / 100, y + s * 6 / 100, s * 88 / 100, s * 88 / 100);
            g2.setColor(UI.PRIMARY_DARK);
            g2.fillOval(x + s * 12 / 100, y + s * 12 / 100, s * 76 / 100, s * 76 / 100);
            g2.setColor(Color.WHITE);
            g2.setFont(new Font("Segoe UI", Font.BOLD, s * 30 / 100));
            int w = g2.getFontMetrics().stringWidth("DP");
            g2.drawString("DP", x + s / 2 - w / 2, y + s * 61 / 100);
        }
        g2.dispose();
    }
}

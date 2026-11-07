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
 * Logo sekolah. Bila ada file src/akademik/img/logo.png maka gambar itu yang ditampilkan,
 * jika tidak digambar lingkaran bertuliskan "DP".
 */
public class Logo extends JComponent {

    private Image image;

    public Logo() {
        setPreferredSize(new Dimension(100, 100));
        URL url = Logo.class.getResource("/akademik/img/logo.png");
        if (url != null) {
            image = new ImageIcon(url).getImage();
        }
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        int s = Math.min(getWidth(), getHeight());
        if (image != null) {
            g2.drawImage(image, 0, 0, s, s, this);
        } else {
            g2.setColor(Color.WHITE);
            g2.fillOval(0, 0, s, s);
            g2.setColor(new Color(0xFACC15));
            g2.fillOval(s * 6 / 100, s * 6 / 100, s * 88 / 100, s * 88 / 100);
            g2.setColor(UI.PRIMARY_DARK);
            g2.fillOval(s * 12 / 100, s * 12 / 100, s * 76 / 100, s * 76 / 100);
            g2.setColor(Color.WHITE);
            g2.setFont(new Font("Segoe UI", Font.BOLD, s * 30 / 100));
            int w = g2.getFontMetrics().stringWidth("DP");
            g2.drawString("DP", s / 2 - w / 2, s * 61 / 100);
        }
        g2.dispose();
    }
}

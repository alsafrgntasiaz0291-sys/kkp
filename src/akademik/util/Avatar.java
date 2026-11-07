package akademik.util;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.swing.JComponent;

/** Lingkaran berisi huruf awal nama pengguna (di sidebar menu utama). */
public class Avatar extends JComponent {

    private String initial = "A";

    public Avatar() {
        setPreferredSize(new Dimension(42, 42));
    }

    public String getInitial() {
        return initial;
    }

    public void setInitial(String initial) {
        this.initial = initial == null || initial.isEmpty() ? "?" : initial.substring(0, 1).toUpperCase();
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int s = Math.min(getWidth(), getHeight());
        g2.setColor(new Color(0x3B82F6));
        g2.fillOval(0, 0, s, s);
        g2.setColor(Color.WHITE);
        g2.setFont(new Font("Segoe UI", Font.BOLD, s * 43 / 100));
        int w = g2.getFontMetrics().stringWidth(initial);
        g2.drawString(initial, s / 2 - w / 2, s * 66 / 100);
        g2.dispose();
    }
}

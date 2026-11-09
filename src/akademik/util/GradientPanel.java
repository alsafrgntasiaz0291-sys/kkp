package akademik.util;

import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.swing.JPanel;

/** Panel berlatar gradasi warna logo dengan hiasan lingkaran (halaman login). */
public class GradientPanel extends JPanel {

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int w = getWidth();
        int h = getHeight();
        g2.setPaint(new GradientPaint(0, 0, UI.PRIMARY_DARK, w, h, UI.PRIMARY));
        g2.fillRect(0, 0, w, h);
        g2.setColor(new Color(255, 255, 255, 20));
        g2.fillOval(-130, -130, 380, 380);
        g2.fillOval(w - 230, h - 230, 400, 400);
        g2.setColor(new Color(229, 38, 127, 90));
        g2.fillOval(w - 150, -90, 260, 260);
        g2.fillOval(-90, h - 130, 220, 220);
        g2.dispose();
    }
}

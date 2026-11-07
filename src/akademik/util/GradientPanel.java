package akademik.util;

import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import javax.swing.JPanel;

/** Panel berlatar gradasi biru (dipakai di halaman login). */
public class GradientPanel extends JPanel {

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g;
        g2.setPaint(new GradientPaint(0, 0, UI.PRIMARY_DARK, getWidth(), getHeight(), UI.PRIMARY));
        g2.fillRect(0, 0, getWidth(), getHeight());
    }
}

package akademik.util;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.swing.JPanel;

/** Panel putih bersudut bulat dengan bayangan halus (kartu login). */
public class RoundPanel extends JPanel {

    private static final int RADIUS = 28;
    private static final int SHADOW = 8;

    public RoundPanel() {
        setOpaque(false);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        for (int i = SHADOW; i > 0; i--) {
            g2.setColor(new Color(15, 10, 70, 10));
            g2.fillRoundRect(SHADOW - i, SHADOW - i + 3, getWidth() - 2 * (SHADOW - i), getHeight() - 2 * (SHADOW - i) - 3,
                    RADIUS + i, RADIUS + i);
        }
        g2.setColor(Color.WHITE);
        g2.fillRoundRect(SHADOW, SHADOW, getWidth() - 2 * SHADOW, getHeight() - 2 * SHADOW, RADIUS, RADIUS);
        g2.dispose();
    }
}

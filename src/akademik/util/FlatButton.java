package akademik.util;

import java.awt.Color;
import java.awt.Cursor;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.swing.JButton;
import javax.swing.border.EmptyBorder;

/**
 * Tombol datar berwarna. Bisa dipakai dari palette GUI Builder NetBeans:
 * ubah teks lewat properti "text" dan warna tombol lewat properti "color".
 */
public class FlatButton extends JButton {

    private Color color = UI.PRIMARY;

    public FlatButton() {
        this("", UI.PRIMARY);
    }

    public FlatButton(String text, Color color) {
        super(text);
        this.color = color;
        setForeground(Color.WHITE);
        setFont(UI.BOLD);
        setFocusPainted(false);
        setBorderPainted(false);
        setContentAreaFilled(false);
        setOpaque(false);
        setRolloverEnabled(true);
        setBorder(new EmptyBorder(7, 16, 7, 16));
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
    }

    public Color getColor() {
        return color;
    }

    public void setColor(Color color) {
        this.color = color;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        Color c = color;
        if (!isEnabled()) {
            c = new Color(0xCBD5E1);
        } else if (getModel().isPressed()) {
            c = color.darker();
        } else if (getModel().isRollover()) {
            c = UI.mix(color, Color.WHITE, 0.15);
        }
        g2.setColor(c);
        g2.fillRoundRect(0, 0, getWidth(), getHeight(), 8, 8);
        g2.dispose();
        super.paintComponent(g);
    }
}

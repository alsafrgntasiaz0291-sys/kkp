package akademik.util;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.MatteBorder;

/** Kartu statistik di dashboard: judul, nilai besar, dan keterangan. */
public class StatCard extends JPanel {

    private final JLabel lblTitle = new JLabel("JUDUL");
    private final JLabel lblValue = new JLabel("0");
    private final JLabel lblNote = new JLabel(" ");

    public StatCard() {
        super(new BorderLayout(0, 4));
        setBackground(Color.WHITE);
        lblTitle.setFont(UI.SMALL.deriveFont(Font.BOLD));
        lblTitle.setForeground(UI.GRAY);
        lblValue.setFont(new Font("Segoe UI", Font.BOLD, 24));
        lblValue.setForeground(UI.PRIMARY_DARK);
        lblNote.setFont(UI.SMALL);
        add(lblTitle, BorderLayout.NORTH);
        add(lblValue, BorderLayout.CENTER);
        add(lblNote, BorderLayout.SOUTH);
        setData("Judul", "0", " ", UI.PRIMARY);
    }

    public final void setData(String title, String value, String note, Color accent) {
        lblTitle.setText(title.toUpperCase());
        lblValue.setText(value);
        lblNote.setText(note == null || note.isEmpty() ? " " : note);
        lblNote.setForeground(accent);
        setBorder(new CompoundBorder(new MatteBorder(4, 0, 0, 0, accent),
                new CompoundBorder(new MatteBorder(0, 1, 1, 1, UI.BORDER), new EmptyBorder(12, 16, 12, 16))));
    }
}

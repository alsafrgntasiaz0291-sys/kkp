package akademik.view.keuangan;

import akademik.config.Session;
import akademik.util.SppService;
import akademik.util.UI;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;

/**
 * Komponen pilihan bulan SPP (12 bulan dalam satu tahun ajaran) beserta status pembayarannya.
 * Bulan yang sudah lunas / menunggu verifikasi tidak dapat dipilih lagi.
 */
public class PanelBulanSpp extends JPanel {

    private final JCheckBox[] cb = new JCheckBox[12];
    private final JLabel[] st = new JLabel[12];
    private Runnable onChange = () -> {
    };

    public PanelBulanSpp() {
        super(new GridLayout(2, 6, 8, 8));
        setOpaque(false);
        for (int i = 0; i < 12; i++) {
            JPanel cell = new JPanel(new BorderLayout(0, 2));
            cell.setBackground(Color.WHITE);
            cell.setBorder(new CompoundBorder(new LineBorder(UI.BORDER), new EmptyBorder(6, 8, 6, 8)));
            cb[i] = new JCheckBox(SppService.BULAN[i]);
            cb[i].setOpaque(false);
            cb[i].setFont(UI.BOLD);
            cb[i].addActionListener(e -> onChange.run());
            st[i] = new JLabel("-");
            st[i].setFont(UI.SMALL);
            cell.add(cb[i], BorderLayout.NORTH);
            cell.add(st[i], BorderLayout.CENTER);
            add(cell);
        }
    }

    public void setOnChange(Runnable r) {
        onChange = r;
    }

    /** Memuat status bulan untuk siswa (null = kosongkan). */
    public void load(String nis) {
        Map<Integer, String> m = nis == null ? Collections.<Integer, String>emptyMap()
                : SppService.statusBulan(nis, Session.tahunAjaran);
        for (int i = 0; i < 12; i++) {
            String s = m.get(i + 1);
            cb[i].setText(SppService.labelBulan(i + 1, Session.tahunAjaran));
            cb[i].setSelected(false);
            cb[i].setEnabled(nis != null && s == null);
            st[i].setText(s == null ? "Belum dibayar" : s);
            st[i].setForeground(s == null ? UI.DANGER : "Lunas".equals(s) ? UI.SUCCESS : UI.WARNING);
        }
        onChange.run();
    }

    public List<Integer> getSelected() {
        List<Integer> out = new ArrayList<>();
        for (int i = 0; i < 12; i++) {
            if (cb[i].isSelected()) {
                out.add(i + 1);
            }
        }
        return out;
    }
}

package akademik.util;

import akademik.config.DB;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.event.HierarchyEvent;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SpinnerDateModel;
import javax.swing.SwingConstants;
import javax.swing.Timer;
import javax.swing.UIManager;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.border.MatteBorder;
import javax.swing.plaf.FontUIResource;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableModel;

/**
 * Kumpulan komponen & helper tampilan agar semua form konsisten.
 */
public final class UI {

    private UI() {
    }

    // ------------------------------------------------------------------ warna & font
    // tema mengikuti warna logo yayasan: biru, ungu tua, dan pink
    public static final Color PRIMARY = new Color(0x0E76BC);
    public static final Color PRIMARY_DARK = new Color(0x2B2183);
    public static final Color SIDEBAR = new Color(0x241C70);
    public static final Color ACCENT = new Color(0xE5267F);
    public static final Color SUCCESS = new Color(0x15803D);
    public static final Color DANGER = new Color(0xB91C1C);
    public static final Color WARNING = new Color(0xC2410C);
    public static final Color INFO = new Color(0x0369A1);
    public static final Color PURPLE = new Color(0xB5176A);
    public static final Color GRAY = new Color(0x5B6480);
    public static final Color BG = new Color(0xF3F5FC);
    public static final Color BORDER = new Color(0xDDE1F0);
    public static final Color TEXT = new Color(0x1B1B3A);

    public static final Font FONT = new Font("Segoe UI", Font.PLAIN, 13);
    public static final Font BOLD = FONT.deriveFont(Font.BOLD);
    public static final Font SMALL = FONT.deriveFont(12f);
    public static final Font TITLE = new Font("Segoe UI", Font.BOLD, 22);

    public static final String[] NAMA_BULAN = {"Januari", "Februari", "Maret", "April", "Mei", "Juni",
        "Juli", "Agustus", "September", "Oktober", "November", "Desember"};
    public static final String[] NAMA_HARI = {"Senin", "Selasa", "Rabu", "Kamis", "Jumat", "Sabtu", "Minggu"};

    public static void initLookAndFeel() {
        boolean ok = false;
        try { // FlatLaf dipakai otomatis jika jar-nya ditambahkan ke Libraries (opsional)
            UIManager.setLookAndFeel("com.formdev.flatlaf.FlatLightLaf");
            ok = true;
        } catch (Exception ignored) {
        }
        if (!ok) {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {
            }
        }
        for (Object key : Collections.list(UIManager.getDefaults().keys())) {
            if (UIManager.get(key) instanceof FontUIResource) {
                UIManager.put(key, new FontUIResource(FONT));
            }
        }
        UIManager.put("Panel.background", Color.WHITE);
        UIManager.put("OptionPane.background", Color.WHITE);
    }

    /** Scrollbar tipis berwarna gelap untuk sidebar. */
    public static void darkScrollBar(javax.swing.JScrollBar sb) {
        sb.setPreferredSize(new Dimension(8, 10));
        sb.setUI(new javax.swing.plaf.basic.BasicScrollBarUI() {
            @Override
            protected void configureScrollBarColors() {
                thumbColor = new Color(0x4A42A8);
                trackColor = SIDEBAR;
            }

            @Override
            protected JButton createDecreaseButton(int o) {
                return zeroButton();
            }

            @Override
            protected JButton createIncreaseButton(int o) {
                return zeroButton();
            }

            private JButton zeroButton() {
                JButton b = new JButton();
                b.setPreferredSize(new Dimension(0, 0));
                return b;
            }
        });
    }

    // ------------------------------------------------------------------ dukungan GUI Builder
    /** Dipakai alat pembuat file .form: bila true, setup() form tidak dijalankan. */
    public static boolean CAPTURE = false;

    /** Menjalankan aksi; IllegalArgumentException tampil sebagai peringatan, lainnya sebagai error. */
    public static void run(Component parent, Runnable r) {
        try {
            r.run();
        } catch (IllegalArgumentException ex) {
            warn(parent, ex.getMessage());
        } catch (Exception ex) {
            error(parent, ex);
        }
    }

    /**
     * Kerangka halaman: latar, padding, judul + subjudul di atas.
     * @return panel isi (BorderLayout) untuk konten halaman
     */
    public static JPanel page(JPanel self, String title, JLabel subtitle) {
        self.setBackground(BG);
        self.setBorder(new EmptyBorder(18, 22, 18, 22));
        self.setLayout(new BorderLayout(0, 14));
        self.add(header(title, subtitle), BorderLayout.NORTH);
        JPanel body = new JPanel(new BorderLayout(14, 14));
        body.setOpaque(false);
        self.add(body, BorderLayout.CENTER);
        return body;
    }

    /** Label subjudul halaman (teksnya bisa diubah dari kode). */
    public static JLabel subtitle(JLabel l, String text) {
        l.setText(text);
        l.setFont(FONT);
        l.setForeground(GRAY);
        return l;
    }

    public static JPanel header(String title, JLabel subtitle) {
        JPanel p = new JPanel(new BorderLayout(0, 2));
        p.setOpaque(false);
        p.setBorder(new CompoundBorder(new MatteBorder(0, 5, 0, 0, ACCENT), new EmptyBorder(0, 12, 0, 0)));
        JLabel t = new JLabel(title);
        t.setFont(TITLE);
        t.setForeground(PRIMARY_DARK);
        p.add(t, BorderLayout.NORTH);
        if (subtitle != null) {
            p.add(subtitle, BorderLayout.CENTER);
        }
        return p;
    }

    /** Label judul kartu (teksnya bisa diubah dari kode). */
    public static JLabel cardTitle(JLabel l, String text) {
        l.setText(text);
        l.setFont(BOLD.deriveFont(15f));
        l.setForeground(PRIMARY_DARK);
        return l;
    }

    /** Kartu dengan label judul yang disediakan pemanggil. */
    public static JPanel card(JLabel title, JComponent content) {
        JPanel p = card((String) null, content);
        p.add(title, BorderLayout.NORTH);
        return p;
    }

    /** Tombol menu di sidebar. */
    public static class SideButton extends JButton {

        private boolean active;

        public SideButton(String text) {
            super(text);
            setHorizontalAlignment(SwingConstants.LEFT);
            setForeground(new Color(0xD9DCF7));
            setFont(FONT);
            setFocusPainted(false);
            setBorderPainted(false);
            setContentAreaFilled(false);
            setOpaque(false);
            setRolloverEnabled(true);
            setBorder(new EmptyBorder(9, 24, 9, 12));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setAlignmentX(Component.LEFT_ALIGNMENT);
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        }

        public void setActive(boolean a) {
            active = a;
            setForeground(a ? Color.WHITE : new Color(0xD9DCF7));
            setFont(a ? BOLD : FONT);
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            if (active || getModel().isRollover()) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(active ? PRIMARY : new Color(255, 255, 255, 28));
                g2.fillRoundRect(10, 2, getWidth() - 20, getHeight() - 4, 10, 10);
                if (active) {
                    g2.setColor(ACCENT);
                    g2.fillRoundRect(10, 9, 4, getHeight() - 18, 4, 4);
                }
                g2.dispose();
            }
            super.paintComponent(g);
        }
    }

    public static FlatButton button(String text) {
        return new FlatButton(text, PRIMARY);
    }

    public static FlatButton button(String text, Color color) {
        return new FlatButton(text, color);
    }

    // ------------------------------------------------------------------ layout
    public static JPanel row(Component... cs) {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        p.setOpaque(false);
        for (Component c : cs) {
            p.add(c);
        }
        return p;
    }

    public static JPanel rowRight(Component... cs) {
        JPanel p = row(cs);
        ((FlowLayout) p.getLayout()).setAlignment(FlowLayout.RIGHT);
        return p;
    }

    /** Judul halaman. */
    public static JPanel header(String title, String subtitle) {
        JPanel p = new JPanel(new BorderLayout(0, 2));
        p.setOpaque(false);
        JLabel t = new JLabel(title);
        t.setFont(TITLE);
        t.setForeground(PRIMARY_DARK);
        p.add(t, BorderLayout.NORTH);
        if (subtitle != null) {
            JLabel s = new JLabel(subtitle);
            s.setFont(FONT);
            s.setForeground(GRAY);
            p.add(s, BorderLayout.CENTER);
        }
        return p;
    }

    /** Panel putih ber-border (kartu) dengan judul. */
    public static JPanel card(String title, JComponent content) {
        JPanel p = new JPanel(new BorderLayout(0, 10));
        p.setBackground(Color.WHITE);
        p.setBorder(new CompoundBorder(new LineBorder(BORDER, 1, true), new EmptyBorder(12, 14, 12, 14)));
        if (title != null) {
            p.add(cardTitle(new JLabel(), title), BorderLayout.NORTH);
        }
        content.setOpaque(false);
        p.add(content, BorderLayout.CENTER);
        return p;
    }

    /**
     * Form label-komponen berbentuk grid.
     * @param columns jumlah pasangan label-komponen per baris
     * @param items   "Label", komponen, "Label", komponen, ...
     */
    public static JPanel form(int columns, Object... items) {
        JPanel p = new JPanel(new GridBagLayout());
        p.setOpaque(false);
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(4, 4, 4, 12);
        for (int i = 0; i < items.length / 2; i++) {
            c.gridy = i / columns;
            c.gridx = (i % columns) * 2;
            c.weightx = 0;
            c.fill = GridBagConstraints.NONE;
            c.anchor = GridBagConstraints.WEST;
            JLabel l = new JLabel(String.valueOf(items[i * 2]));
            l.setForeground(TEXT);
            p.add(l, c);
            c.gridx++;
            c.weightx = 1;
            c.fill = GridBagConstraints.HORIZONTAL;
            p.add((Component) items[i * 2 + 1], c);
        }
        return p;
    }

    public static JTextField field() {
        JTextField t = new JTextField(16);
        t.setFont(FONT);
        return t;
    }

    public static JTextArea area(int rows) {
        JTextArea a = new JTextArea(rows, 16);
        a.setLineWrap(true);
        a.setWrapStyleWord(true);
        a.setFont(FONT);
        return a;
    }

    public static JScrollPane scroll(Component c) {
        JScrollPane s = new JScrollPane(c);
        s.setBorder(new LineBorder(BORDER));
        s.getViewport().setBackground(Color.WHITE);
        return s;
    }

    // ------------------------------------------------------------------ tabel
    public static DefaultTableModel model(String... cols) {
        return new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }

    public static JTable table(TableModel m) {
        JTable t = new JTable(m);
        t.setRowHeight(28);
        t.setFont(FONT);
        t.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        t.setAutoCreateRowSorter(true);
        t.setFillsViewportHeight(true);
        t.setShowVerticalLines(false);
        t.setGridColor(new Color(0xE9ECF7));
        t.setSelectionBackground(PRIMARY);
        t.setSelectionForeground(Color.WHITE);
        t.setDefaultRenderer(Object.class, new CellRenderer());
        JTableHeader h = t.getTableHeader();
        h.setReorderingAllowed(false);
        h.setPreferredSize(new Dimension(10, 32));
        h.setDefaultRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable tb, Object v, boolean s, boolean f, int r, int col) {
                super.getTableCellRendererComponent(tb, v, false, false, r, col);
                setFont(BOLD);
                setBackground(PRIMARY_DARK);
                setForeground(Color.WHITE);
                setBorder(new CompoundBorder(new MatteBorder(0, 0, 0, 1, new Color(0x4A42A8)), new EmptyBorder(0, 8, 0, 8)));
                return this;
            }
        });
        return t;
    }

    /** Kolom yang isinya status (Lunas, Hadir, Alpha, ...) akan diberi warna. */
    public static void statusColumns(JTable t, Integer... modelCols) {
        t.putClientProperty("statusCols", new HashSet<>(Arrays.asList(modelCols)));
    }

    public static void widths(JTable t, int... w) {
        for (int i = 0; i < w.length && i < t.getColumnCount(); i++) {
            if (w[i] > 0) {
                t.getColumnModel().getColumn(i).setPreferredWidth(w[i]);
            }
        }
    }

    public static void fill(DefaultTableModel m, List<Object[]> rows) {
        m.setRowCount(0);
        for (Object[] r : rows) {
            m.addRow(r);
        }
    }

    /** Nilai kolom (indeks model) dari baris yang dipilih, atau null. */
    public static String selected(JTable t, int modelCol) {
        int v = t.getSelectedRow();
        if (v < 0) {
            return null;
        }
        Object o = t.getModel().getValueAt(t.convertRowIndexToModel(v), modelCol);
        return o == null ? null : o.toString();
    }

    public static Color statusColor(String s) {
        switch (s) {
            case "Lunas":
            case "Hadir":
            case "Boleh":
            case "Tuntas":
            case "Boleh Ikut Ujian":
                return SUCCESS;
            case "Menunggu Verifikasi":
            case "Izin":
            case "Sakit":
            case "Sebagian":
                return WARNING;
            case "Ditolak":
            case "Alpha":
            case "Belum Absen":
            case "Diblokir":
            case "Belum Tuntas":
            case "Tidak Boleh Ikut Ujian":
            case "Belum Lunas":
                return DANGER;
            default:
                return null;
        }
    }

    private static class CellRenderer extends DefaultTableCellRenderer {

        @Override
        public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean foc, int row, int col) {
            super.getTableCellRendererComponent(t, v, sel, false, row, col);
            setBorder(new EmptyBorder(0, 8, 0, 8));
            setFont(t.getFont());
            if (!sel) {
                setBackground(row % 2 == 0 ? Color.WHITE : new Color(0xF7F8FE));
                setForeground(TEXT);
            }
            Object sc = t.getClientProperty("statusCols");
            if (v != null && sc instanceof Set && ((Set<?>) sc).contains(t.convertColumnIndexToModel(col))) {
                Color c = statusColor(v.toString());
                if (c != null) {
                    setFont(BOLD);
                    if (!sel) {
                        setForeground(c);
                    }
                }
            }
            return this;
        }
    }

    // ------------------------------------------------------------------ kartu statistik & alert
    public static JPanel statCard(String title, String value, String note, Color accent) {
        JPanel p = new JPanel(new BorderLayout(0, 4));
        p.setBackground(Color.WHITE);
        p.setBorder(new CompoundBorder(new MatteBorder(0, 5, 0, 0, accent),
                new CompoundBorder(new MatteBorder(1, 0, 1, 1, BORDER), new EmptyBorder(12, 14, 12, 14))));
        JLabel t = new JLabel(title.toUpperCase());
        t.setFont(SMALL.deriveFont(Font.BOLD));
        t.setForeground(GRAY);
        JLabel v = new JLabel(value);
        v.setFont(new Font("Segoe UI", Font.BOLD, 24));
        v.setForeground(TEXT);
        JLabel n = new JLabel(note == null ? " " : note);
        n.setFont(SMALL);
        n.setForeground(accent);
        p.add(t, BorderLayout.NORTH);
        p.add(v, BorderLayout.CENTER);
        p.add(n, BorderLayout.SOUTH);
        return p;
    }

    public static JLabel alert() {
        JLabel l = new JLabel();
        l.setOpaque(true);
        l.setFont(FONT);
        return l;
    }

    public static void setAlert(JLabel l, String html, Color c) {
        l.setText("<html>" + html + "</html>");
        l.setForeground(c.darker());
        l.setBackground(mix(c, Color.WHITE, 0.88));
        l.setBorder(new CompoundBorder(new MatteBorder(0, 5, 0, 0, c), new EmptyBorder(10, 12, 10, 12)));
    }

    public static Color mix(Color a, Color b, double t) {
        return new Color((int) (a.getRed() + (b.getRed() - a.getRed()) * t),
                (int) (a.getGreen() + (b.getGreen() - a.getGreen()) * t),
                (int) (a.getBlue() + (b.getBlue() - a.getBlue()) * t));
    }

    // ------------------------------------------------------------------ pesan
    public static void info(Component p, String msg) {
        JOptionPane.showMessageDialog(p, msg, "Informasi", JOptionPane.INFORMATION_MESSAGE);
    }

    public static void warn(Component p, String msg) {
        JOptionPane.showMessageDialog(p, msg, "Peringatan", JOptionPane.WARNING_MESSAGE);
    }

    public static void error(Component p, String msg) {
        JOptionPane.showMessageDialog(p, msg, "Kesalahan", JOptionPane.ERROR_MESSAGE);
    }

    public static void error(Component p, Throwable t) {
        t.printStackTrace();
        error(p, t.getMessage() != null ? t.getMessage() : t.toString());
    }

    public static boolean confirm(Component p, String msg) {
        return JOptionPane.showConfirmDialog(p, msg, "Konfirmasi", JOptionPane.YES_NO_OPTION,
                JOptionPane.QUESTION_MESSAGE) == JOptionPane.YES_OPTION;
    }

    // ------------------------------------------------------------------ combo box
    /** Item combo box yang menyimpan id (disimpan ke DB) dan label (ditampilkan). */
    public static class Item {

        public final String id;
        public final String label;

        public Item(String id, String label) {
            this.id = id;
            this.label = label;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    public static JComboBox<Item> combo() {
        return new JComboBox<>();
    }

    /** Combo statis: id, label, id, label, ... */
    public static JComboBox<Item> comboOf(String... idLabel) {
        JComboBox<Item> cb = new JComboBox<>();
        for (int i = 0; i + 1 < idLabel.length; i += 2) {
            cb.addItem(new Item(idLabel[i], idLabel[i + 1]));
        }
        return cb;
    }

    /** Mengisi combo dari query yang menghasilkan kolom (id, label). */
    public static void loadCombo(JComboBox<Item> cb, String allLabel, String sql, Object... params) {
        String old = id(cb);
        cb.removeAllItems();
        if (allLabel != null) {
            cb.addItem(new Item(null, allLabel));
        }
        for (Object[] r : DB.rows(sql, params)) {
            cb.addItem(new Item(DB.str(r[0]), DB.str(r[1])));
        }
        if (old != null) {
            select(cb, old);
        }
    }

    public static String id(JComboBox<Item> cb) {
        Object o = cb.getSelectedItem();
        return o instanceof Item ? ((Item) o).id : null;
    }

    public static void select(JComboBox<Item> cb, String id) {
        for (int i = 0; i < cb.getItemCount(); i++) {
            if (Objects.equals(cb.getItemAt(i).id, id)) {
                cb.setSelectedIndex(i);
                return;
            }
        }
    }

    // ------------------------------------------------------------------ tanggal & jam
    public static JSpinner dateSpinner() {
        JSpinner s = new JSpinner(new SpinnerDateModel());
        s.setEditor(new JSpinner.DateEditor(s, "dd-MM-yyyy"));
        return s;
    }

    public static JSpinner timeSpinner() {
        JSpinner s = new JSpinner(new SpinnerDateModel());
        s.setEditor(new JSpinner.DateEditor(s, "HH:mm"));
        return s;
    }

    public static LocalDate getDate(JSpinner s) {
        return ((Date) s.getValue()).toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
    }

    public static void setDate(JSpinner s, LocalDate d) {
        s.setValue(Date.from(d.atStartOfDay(ZoneId.systemDefault()).toInstant()));
    }

    public static LocalTime getTime(JSpinner s) {
        return ((Date) s.getValue()).toInstant().atZone(ZoneId.systemDefault()).toLocalTime().withSecond(0).withNano(0);
    }

    public static void setTime(JSpinner s, LocalTime t) {
        s.setValue(Date.from(LocalDateTime.of(LocalDate.now(), t).atZone(ZoneId.systemDefault()).toInstant()));
    }

    /** Jam digital yang berhenti otomatis saat panel ditutup. */
    public static void clock(JLabel l) {
        DateTimeFormatter f = DateTimeFormatter.ofPattern("HH:mm:ss");
        Timer tm = new Timer(1000, e -> l.setText(LocalTime.now().format(f)));
        tm.setInitialDelay(0);
        l.setText(LocalTime.now().format(f));
        l.addHierarchyListener(e -> {
            if ((e.getChangeFlags() & HierarchyEvent.DISPLAYABILITY_CHANGED) != 0) {
                if (l.isDisplayable()) {
                    tm.start();
                } else {
                    tm.stop();
                }
            }
        });
    }

    // ------------------------------------------------------------------ format
    public static String tgl(LocalDate d) {
        return d == null ? "-" : d.getDayOfMonth() + " " + NAMA_BULAN[d.getMonthValue() - 1] + " " + d.getYear();
    }

    public static String hariTgl(LocalDate d) {
        return d == null ? "-" : NAMA_HARI[d.getDayOfWeek().getValue() - 1] + ", " + tgl(d);
    }

    public static String jam(LocalTime t) {
        return t == null ? "-" : t.format(DateTimeFormatter.ofPattern("HH:mm"));
    }

    public static String rupiah(long v) {
        return "Rp " + String.format(Locale.US, "%,d", v).replace(',', '.');
    }

    /** Format nilai: 85 / 85.5 / "-" bila kosong. */
    public static String angka(Object o) {
        if (o == null) {
            return "-";
        }
        double d = ((Number) o).doubleValue();
        if (d == Math.rint(d)) {
            return String.valueOf((long) d);
        }
        return String.format(Locale.US, "%.2f", d);
    }

    /** Angka ke kalimat, contoh 450000 -> "Empat ratus lima puluh ribu rupiah". */
    public static String terbilang(long n) {
        String s = eja(n).trim().replaceAll("\\s+", " ");
        if (s.isEmpty()) {
            s = "nol";
        }
        return Character.toUpperCase(s.charAt(0)) + s.substring(1) + " rupiah";
    }

    private static String eja(long n) {
        String[] a = {"", "satu", "dua", "tiga", "empat", "lima", "enam", "tujuh", "delapan", "sembilan", "sepuluh", "sebelas"};
        if (n < 12) {
            return a[(int) n];
        }
        if (n < 20) {
            return eja(n - 10) + " belas";
        }
        if (n < 100) {
            return eja(n / 10) + " puluh " + eja(n % 10);
        }
        if (n < 200) {
            return "seratus " + eja(n - 100);
        }
        if (n < 1000) {
            return eja(n / 100) + " ratus " + eja(n % 100);
        }
        if (n < 2000) {
            return "seribu " + eja(n - 1000);
        }
        if (n < 1000000) {
            return eja(n / 1000) + " ribu " + eja(n % 1000);
        }
        if (n < 1000000000) {
            return eja(n / 1000000) + " juta " + eja(n % 1000000);
        }
        return eja(n / 1000000000) + " miliar " + eja(n % 1000000000);
    }
}

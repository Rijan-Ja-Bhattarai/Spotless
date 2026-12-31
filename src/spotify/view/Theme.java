package spotify.view;

import java.awt.*;
import javax.swing.*;
import javax.swing.border.Border;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.TableModel;

/** Shared visual defaults. No global look and feel changes. */
final class Theme {
    static final Color CANVAS = new Color(0x101114), PANEL = new Color(0x191C21),
            HOVER = new Color(0x2A3038), TEXT = new Color(0xF6F7FB),
            MUTED = new Color(0xBBC3CE), MINT = new Color(0x62E3BD),
            ERROR = new Color(0xFF9696);
    static final Color[] PALETTE = { MINT, new Color(0xC2A8FF), new Color(0xFFAD83),
            new Color(0x89CAFF), new Color(0xFFD873) };
    static final int SMALL = 8, GAP = 16, PAD = 24;
    static final Font BODY = UIManager.getFont("Label.font").deriveFont(Font.PLAIN, 14f);
    static final Font BOLD = BODY.deriveFont(Font.BOLD);
    static final Font HEAD = BOLD.deriveFont(24f), TITLE = BOLD.deriveFont(18f);

    private Theme() {}

    static Border pad(int size) {
        return BorderFactory.createEmptyBorder(size, size, size, size);
    }

    static JPanel panel(LayoutManager layout) {
        JPanel panel = new JPanel(layout);
        panel.setOpaque(false);
        return panel;
    }

    static JPanel box() {
        return panel(new BorderLayout(GAP, GAP));
    }

    static JPanel row(Component... components) {
        JPanel row = panel(new GridLayout(1, 0, SMALL, 0));
        for (Component c : components) row.add(c);
        return row;
    }

    static JPanel line(Component center, Component right) {
        JPanel bar = box();
        bar.add(center, BorderLayout.CENTER);
        bar.add(right, BorderLayout.EAST);
        return bar;
    }

    static JPanel page() {
        JPanel panel = box();
        panel.setBorder(pad(PAD));
        return panel;
    }

    static JLabel label(String text, Font font, Color color) {
        JLabel label = new JLabel();
        label.putClientProperty("html.disable", true);
        label.setText(text);
        label.setForeground(color);
        label.setFont(font);
        label.setMinimumSize(new Dimension(0, label.getPreferredSize().height));
        return label;
    }

    static JLabel caption(String text) {
        return label(text, BODY, MUTED);
    }

    static JTextField field(String name) {
        return styleField(new JTextField(), name);
    }

    static <T extends JTextField> T styleField(T field, String name) {
        field.getAccessibleContext().setAccessibleName(name);
        field.setBackground(PANEL);
        field.setForeground(TEXT);
        field.setCaretColor(MINT);
        field.setFont(BODY);
        field.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(HOVER), pad(SMALL)));
        return field;
    }

    static JButton button(String name, Runnable action) {
        JButton button = new RoundedButton(name);
        button.addActionListener(e -> action.run());
        return button;
    }

    static JButton primary(String name, Runnable action) {
        JButton b = button(name, action);
        accent(b, true);
        return b;
    }

    static void accent(JButton b, boolean active) {
        b.setBackground(active ? MINT : HOVER);
        b.setForeground(active ? CANVAS : TEXT);
    }

    static String time(long seconds) {
        return "%d:%02d".formatted(seconds / 60, seconds % 60);
    }

    static JTable table(TableModel model, String name) {
        JTable table = new JTable(model);
        table.getAccessibleContext().setAccessibleName(name);
        table.setFont(BODY);
        table.setBackground(PANEL);
        table.setForeground(TEXT);
        table.setRowHeight(42);
        table.setShowGrid(false);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setSelectionBackground(MINT);
        table.setSelectionForeground(CANVAS);
        table.setFocusTraversalKeys(KeyboardFocusManager.FORWARD_TRAVERSAL_KEYS, null);
        table.setFocusTraversalKeys(KeyboardFocusManager.BACKWARD_TRAVERSAL_KEYS, null);
        table.getTableHeader().setReorderingAllowed(false);
        table.getTableHeader().setDefaultRenderer(renderer(true));
        table.setDefaultRenderer(Object.class, renderer(false));
        return table;
    }

    private static DefaultTableCellRenderer renderer(boolean heading) {
        return new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable t, Object value,
                    boolean selected, boolean focus, int row, int column) {
                putClientProperty("html.disable", true);
                super.getTableCellRendererComponent(t, value, selected, focus, row, column);
                setBorder(pad(SMALL));
                setFont(heading ? BOLD : BODY);
                setBackground(selected ? MINT : heading ? HOVER : PANEL);
                setForeground(selected ? CANVAS : heading ? MUTED : TEXT);
                return this;
            }
        };
    }

    static JScrollPane scroll(Component c) {
        JScrollPane scroll = new JScrollPane(c);
        scroll.getViewport().setBackground(PANEL);
        scroll.setBorder(pad(0));
        scroll.getVerticalScrollBar().setUnitIncrement(GAP);
        return scroll;
    }

    private static final class RoundedButton extends JButton {
        RoundedButton(String name) {
            super(name);
            setContentAreaFilled(false);
            setFocusPainted(false);
            setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setFont(BOLD);
            accent(this, false);
        }

        @Override protected void paintComponent(Graphics g) {
            Graphics2D copy = (Graphics2D) g.create();
            try {
                copy.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                Color fill = isEnabled() ? getBackground() : HOVER;
                if (getModel().isPressed()) fill = fill.darker();
                else if (getModel().isRollover() && isEnabled()) fill = fill.brighter();
                copy.setColor(fill);
                copy.fillRoundRect(0, 0, getWidth(), getHeight(), GAP, GAP);
                if (hasFocus()) {
                    copy.setColor(getForeground());
                    copy.setStroke(new BasicStroke(2));
                    copy.drawRoundRect(2, 2, getWidth() - 5, getHeight() - 5, GAP, GAP);
                }
            } finally {
                copy.dispose();
            }
            super.paintComponent(g);
        }
    }
}

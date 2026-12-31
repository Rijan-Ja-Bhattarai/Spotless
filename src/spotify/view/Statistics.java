package spotify.view;

import java.awt.*;
import javax.swing.*;
import spotify.model.Dashboard;
import static spotify.view.Theme.*;

final class Statistics extends JPanel {
    private final JLabel[] values = new JLabel[4];

    Statistics() {
        super(new GridLayout(1, 4, GAP, 0));
        setOpaque(false);
        String[] names = {"Songs", "Total time", "This week", "This month"};
        for (int i = 0; i < names.length; i++) {
            JPanel card = new JPanel(new BorderLayout(0, SMALL));
            card.setBackground(PANEL);
            card.setBorder(pad(GAP));
            values[i] = label("—", HEAD, PALETTE[i]);
            card.add(values[i], BorderLayout.CENTER);
            card.add(caption(names[i]), BorderLayout.SOUTH);
            add(card);
        }
    }

    void showData(Dashboard data) {
        values[0].setText(String.valueOf(data.songs().size()));
        values[1].setText(time(data.totalSeconds()));
        values[2].setText(String.valueOf(data.weekly()));
        values[3].setText(String.valueOf(data.monthly()));
    }
}

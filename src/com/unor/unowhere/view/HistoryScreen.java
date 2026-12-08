package com.unor.unowhere.view;

import com.unor.unowhere.controller.NavigationController;
import com.unor.unowhere.model.RouteResult;
import com.unor.unowhere.model.SearchHistoryEntry;
import com.unor.unowhere.util.Formatting;

import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Cursor;
import java.awt.GridLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

/**
 * Search History screen - "Search History -> System: Pop Recent Searches ->
 * Result: Display Search History" in the Section 4.4 user flow (FR-06).
 *
 * The controller pops the history stack to list the searches newest first.
 * Tapping an entry retrieves it by running the same route again, with the
 * same route preference.
 */
public class HistoryScreen extends JPanel {

    private static final long serialVersionUID = 1L;
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("h:mm a",Locale.ENGLISH);

    private final NavigationController controller;
    private final MainFrame frame;
    private final JPanel list = new JPanel(new GridLayout(0, 1, 0, 6));
    private final JLabel status = Ui.label(" ", Ui.SMALL, Ui.ERROR);

    public HistoryScreen(NavigationController controller, MainFrame frame) {
        super(new BorderLayout());
        this.controller = controller;
        this.frame = frame;
        setBackground(Ui.BACKGROUND);

        JPanel stack = MainFrame.verticalStack();
        MainFrame.addRow(stack, Ui.label(" Most recent first \u00B7 kept until the app is closed",
                Ui.SMALL, Ui.MUTED), 8);
        list.setOpaque(false);
        list.setAlignmentX(LEFT_ALIGNMENT);
        stack.add(list);
        MainFrame.addRow(stack, status, 0);
        add(MainFrame.scroller(stack), BorderLayout.CENTER);

        JPanel footer = new JPanel(new BorderLayout());
        footer.setBackground(Ui.BACKGROUND);
        footer.setBorder(BorderFactory.createEmptyBorder(6, 12, 10, 12));
        Ui.PillButton clear = Ui.secondaryButton("Clear history");
        clear.addActionListener(event -> {
            controller.clearHistory();
            refresh();
        });
        footer.add(clear, BorderLayout.CENTER);
        add(footer, BorderLayout.SOUTH);
    }

    /** Rebuilds the list by popping the history stack (newest first). */
    public void refresh() {
        List<SearchHistoryEntry> entries = controller.getRecentSearches();
        list.removeAll();
        if (entries.isEmpty()) {
            Ui.RoundedPanel empty = Ui.card(new BorderLayout());
            empty.add(Ui.label("<html><b>No recent searches yet.</b><br>Routes you search for will "
                    + "appear here.</html>", Ui.SMALL, Ui.MUTED), BorderLayout.CENTER);
            list.add(empty);
        }
        for (SearchHistoryEntry entry : entries) {
            list.add(row(entry));
        }
        status.setText(" ");
        revalidate();
        repaint();
    }

    private JComponent row(SearchHistoryEntry entry) {
        Ui.RoundedPanel row = Ui.card(new BorderLayout(10, 0));
        row.setBorder(BorderFactory.createEmptyBorder(9, 12, 9, 12));
        row.add(Ui.label("<html><b>" + Ui.escape(entry.fromName()) + " \u2192 " + Ui.escape(entry.toName())
                + "</b><br><font color='#5B6B7F'>" + Formatting.preciseDistance(entry.distanceMeters())
                + " \u00B7 " + Ui.escape(entry.preference().label())
                + " \u00B7 searched " + entry.searchedAt().format(TIME) + "</font></html>",
                Ui.SMALL, Ui.TEXT), BorderLayout.CENTER);
        row.add(Ui.label("\u203A", Ui.TITLE, Ui.MUTED), BorderLayout.EAST);
        row.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        row.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent event) {
                RouteResult result = controller.replay(entry);
                if (result.isSuccess()) {
                    // keep the Routes screen switches in step with the replayed search
                    frame.getRouteScreen().setPreference(entry.preference());
                    frame.showResult(result);
                } else {
                    status.setText(Ui.wrap(result.getMessage(), 295));
                }
            }
        });
        return row;
    }
}

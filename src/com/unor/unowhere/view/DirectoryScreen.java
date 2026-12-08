package com.unor.unowhere.view;

import com.unor.unowhere.controller.NavigationController;
import com.unor.unowhere.controller.SearchEntry;
import com.unor.unowhere.model.Building;

import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.BorderLayout;
import java.awt.Cursor;
import java.awt.GridLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;

/**
 * Campus Directory screen - "View Directory -> System: Merge Sort Nodes ->
 * Result: Display Sorted Directory" in the Section 4.4 user flow
 * (FR-02 and FR-03).
 *
 * The list is the Merge-Sorted directory. Typing in the search box narrows it
 * with Binary Search over the sorted names. Selecting a building lets the user
 * route from it or to it.
 */
public class DirectoryScreen extends JPanel {

    private static final long serialVersionUID = 1L;

    private final NavigationController controller;
    private final MainFrame frame;
    private final JTextField search = Ui.placeholderField("Type the start of a building name");
    private final JLabel count = Ui.label(" ", Ui.SMALL, Ui.MUTED);
    private final JPanel list = new JPanel(new GridLayout(0, 1, 0, 6));
    private final JPanel detail = new JPanel(new BorderLayout());
    private Building selected;

    public DirectoryScreen(NavigationController controller, MainFrame frame) {
        super(new BorderLayout());
        this.controller = controller;
        this.frame = frame;
        setBackground(Ui.BACKGROUND);

        JPanel stack = MainFrame.verticalStack();
        MainFrame.addRow(stack, buildSearchBox(), 6);
        MainFrame.addRow(stack, count, 6);
        list.setOpaque(false);
        list.setAlignmentX(LEFT_ALIGNMENT);
        stack.add(list);
        add(MainFrame.scroller(stack), BorderLayout.CENTER);

        detail.setBackground(Ui.BACKGROUND);
        detail.setBorder(BorderFactory.createEmptyBorder(0, 12, 10, 12));
        add(detail, BorderLayout.SOUTH);

        search.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent event) {
                refresh();
            }

            @Override
            public void removeUpdate(DocumentEvent event) {
                refresh();
            }

            @Override
            public void changedUpdate(DocumentEvent event) {
                refresh();
            }
        });
        refresh();
    }

    private JComponent buildSearchBox() {
        Ui.RoundedPanel box = new Ui.RoundedPanel(new BorderLayout(8, 0), 14, Ui.CARD,Ui.BORDER);
        box.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
        box.add(Ui.label("\u2315", Ui.HEADING, Ui.MUTED), BorderLayout.WEST);
        search.setBorder(BorderFactory.createEmptyBorder());
        search.setFont(Ui.BODY);
        search.setOpaque(false);
        search.setToolTipText("Type the beginning of a building name");
        box.add(search, BorderLayout.CENTER);
        return box;
    }

    /** Rebuilds the list from the sorted directory, filtered by the typed prefix. */
    public void refresh() {
        String prefix = search.getText();
        List<Building> buildings = controller.searchDirectory(prefix);
        list.removeAll();
        for (Building building : buildings) {
            list.add(row(building));
        }
        if (buildings.isEmpty()) {
            list.add(Ui.label("<html>No building name starts with \"" + Ui.escape(prefix.trim())
                    + "\".</html>", Ui.BODY, Ui.MUTED));
        }
        count.setText(prefix.isBlank()
                ? " " + buildings.size() + " buildings, sorted A to Z (merge sort)"
                : " " + buildings.size() + " match(es) for \"" + prefix.trim() + "\" (binary search)");
        showDetail(selected);
        revalidate();
        repaint();
    }

    private JComponent row(Building building) {
        Ui.RoundedPanel row = Ui.card(new BorderLayout(10, 0));
        row.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
        if (selected != null && selected.id() == building.id()) {
            row.setColors(Ui.AMBER_SOFT, Ui.AMBER);
        }
        JLabel dot = Ui.label("\u25CF", Ui.HEADING, MapCanvas.colourFor(building.type()));
        row.add(dot, BorderLayout.WEST);
        row.add(Ui.label("<html><b>" + Ui.escape(building.name()) + "</b><br><font color='#5B6B7F'>"
                + building.type().getLabel() + "</font></html>", Ui.SMALL, Ui.TEXT),BorderLayout.CENTER);
        row.add(Ui.label(building.code(), Ui.SMALL_BOLD, Ui.MUTED), BorderLayout.EAST);
        row.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        row.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent event) {
                selected = building;
                refresh();
            }
        });
        return row;
    }

    private void showDetail(Building building) {
        detail.removeAll();
        if (building != null) {
            SearchEntry entry = controller.entryForBuilding(building);
            Ui.RoundedPanel card = Ui.card(new BorderLayout(0, 8));
            card.add(Ui.label("<html><b>" + Ui.escape(building.name()) + "</b> \u00B7 code "
                    + building.code() + "</html>", Ui.BODY, Ui.TEXT), BorderLayout.NORTH);
            JPanel buttons = new JPanel(new GridLayout(1, 2, 8, 0));
            buttons.setOpaque(false);
            Ui.PillButton from = Ui.secondaryButton("Start here");
            from.addActionListener(event -> frame.useAsStart(entry));
            Ui.PillButton to = Ui.primaryButton("Route here");
            to.setFont(Ui.BODY_BOLD);
            to.addActionListener(event -> frame.useAsDestination(entry));
            buttons.add(from);
            buttons.add(to);
            card.add(buttons, BorderLayout.CENTER);
            detail.add(card, BorderLayout.CENTER);
        }
        detail.revalidate();
    }

    /** Used by the screenshot tool. */
    public void setSearchText(String text) {
        search.setText(text);
    }

    public void select(Building building) {
        selected = building;
        refresh();
    }
}

package com.unor.unowhere.view;

import com.unor.unowhere.config.AppConfig;
import com.unor.unowhere.controller.NavigationController;
import com.unor.unowhere.controller.SearchEntry;
import com.unor.unowhere.model.RoutePreference;
import com.unor.unowhere.model.RouteResult;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.GridLayout;

/**
 * Routes screen - "User: Input Origin and Destination" in the Section 4.4
 * user flow and the second screen of the GUI requirements (FR-04).
 *
 * Both fields are autocomplete fields backed by the Trie. The Covered Walkway
 * and Avoid Stairs switches choose the route preference (Objective 3).
 * "Find Best Route" hands the input and the preference to the controller;
 * invalid input is explained in the status line instead of being sent to
 * Dijkstra's algorithm.
 */
public class RouteScreen extends JPanel {

    private static final long serialVersionUID = 1L;

    private final NavigationController controller;
    private final MainFrame frame;
    private final AutocompleteField fromField;
    private final AutocompleteField toField;
    private final JLabel status = Ui.label(" ", Ui.SMALL, Ui.ERROR);
    private final Ui.ToggleSwitch coveredSwitch = new Ui.ToggleSwitch("Covered Walkway");
    private final Ui.ToggleSwitch stairsSwitch = new Ui.ToggleSwitch("Avoid Stairs");
    private final JLabel modeBadge = Ui.badge("Shortest", Ui.AMBER_SOFT, Ui.NAVY);
    private final JLabel footerNote = Ui.label(" ", Ui.SMALL, Ui.MUTED);

    public RouteScreen(NavigationController controller, MainFrame frame) {
        super(new BorderLayout());
        this.controller = controller;
        this.frame = frame;
        setBackground(Ui.BACKGROUND);
        fromField = new AutocompleteField(controller, "Where are you now?");
        toField = new AutocompleteField(controller, "Where do you want to go?");

        JPanel stack = MainFrame.verticalStack();
        MainFrame.addRow(stack, buildRoutingCard(), 12);
        MainFrame.addRow(stack, buildAccessibilityCard(), 12);
        MainFrame.addRow(stack, buildQuickPicks(), 0);
        add(MainFrame.scroller(stack), BorderLayout.CENTER);

        JPanel footer = new JPanel(new BorderLayout());
        footer.setBackground(Ui.BACKGROUND);
        footer.setBorder(BorderFactory.createEmptyBorder(6, 12, 10, 12));
        Ui.PillButton find = Ui.primaryButton("Find Best Route \u2192");
        find.addActionListener(event -> findRoute());
        status.setBorder(BorderFactory.createEmptyBorder(0, 2, 6, 2));
        footer.add(status, BorderLayout.NORTH);
        footer.add(find, BorderLayout.CENTER);
        footer.add(footerNote, BorderLayout.SOUTH);
        updatePreferenceLabels();
        add(footer, BorderLayout.SOUTH);

        fromField.setSelectionListener(() -> toField.getTextField().requestFocusInWindow());
        toField.setSelectionListener(this::findRoute);
        fromField.getTextField().addActionListener(event -> toField.getTextField().requestFocusInWindow());
        toField.getTextField().addActionListener(event -> findRoute());
    }

    // ----------------------------------------------------------------- layout
    private JComponent buildRoutingCard() {
        Ui.RoundedPanel card = Ui.card(new BorderLayout(0, 10));
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.add(Ui.label("\u2691 Campus Routing", Ui.BODY_BOLD, Ui.TEXT), BorderLayout.WEST);
        header.add(Ui.label("Bacolod Main Campus", Ui.SMALL, Ui.MUTED), BorderLayout.EAST);
        card.add(header, BorderLayout.NORTH);

        JPanel fields = new JPanel(new GridLayout(2, 1, 0, 8));
        fields.setOpaque(false);
        fields.add(fieldBox("STARTING FROM", fromField, Ui.NAVY));
        fields.add(fieldBox("DESTINATION", toField, Ui.AMBER));
        card.add(fields, BorderLayout.CENTER);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        actions.setOpaque(false);
        Ui.PillButton swap = Ui.chip("\u21C5 Swap");
        swap.addActionListener(event -> swap());
        Ui.PillButton clear = Ui.chip("Clear");
        clear.addActionListener(event -> clear());
        actions.add(swap);
        actions.add(clear);
        card.add(actions, BorderLayout.SOUTH);
        return card;
    }

    private JComponent fieldBox(String caption, AutocompleteField field, Color dot) {
        Ui.RoundedPanel box = new Ui.RoundedPanel(new BorderLayout(10, 0), 14, Ui.FIELD,Ui.BORDER);
        box.setBorder(BorderFactory.createEmptyBorder(7, 10, 7, 10));
        JLabel marker = Ui.label("\u25C9", Ui.HEADING, dot);
        box.add(marker, BorderLayout.WEST);
        JPanel text = new JPanel();
        text.setOpaque(false);
        text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
        JLabel captionLabel = Ui.caption(caption);
        captionLabel.setAlignmentX(LEFT_ALIGNMENT);
        field.setAlignmentX(LEFT_ALIGNMENT);
        text.add(captionLabel);
        text.add(field);
        box.add(text, BorderLayout.CENTER);
        return box;
    }

    /**
     * The accessibility filters of the GUI requirements. The two switches are
     * independent; together they select one of the four route preferences.
     */
    private JComponent buildAccessibilityCard() {
        Ui.RoundedPanel card = Ui.card(new BorderLayout(0, 8));
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.add(Ui.label("ACCESSIBILITY FILTERS", Ui.SMALL_BOLD, Ui.TEXT), BorderLayout.WEST);
        header.add(modeBadge, BorderLayout.EAST);
        card.add(header, BorderLayout.NORTH);
        JPanel rows = new JPanel(new GridLayout(2, 1, 0, 6));
        rows.setOpaque(false);
        rows.add(toggleRow("Covered Walkway", "Rain and intense sun protected", coveredSwitch,
                "Prefer walkways under a roof; if none connect, use the least exposed route"));
        rows.add(toggleRow("Avoid Stairs", "No stair climbing required", stairsSwitch,
                "Never use a walkway with stairs"));
        card.add(rows, BorderLayout.CENTER);
        coveredSwitch.addItemListener(event -> preferenceChanged());
        stairsSwitch.addItemListener(event -> preferenceChanged());
        return card;
    }

    private JComponent toggleRow(String title, String detail, Ui.ToggleSwitch toggle, String tip) {
        JPanel row = new JPanel(new BorderLayout(8, 0));
        row.setOpaque(false);
        JLabel text = Ui.label("<html><b>" + title + "</b><br><font color='#5B6B7F'>" + detail
                + "</font></html>", Ui.SMALL, Ui.TEXT);
        text.setLabelFor(toggle);
        row.add(text, BorderLayout.CENTER);
        toggle.setToolTipText(tip);
        JPanel holder = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        holder.setOpaque(false);
        holder.add(toggle);
        row.add(holder, BorderLayout.EAST);
        return row;
    }

    /** The preference selected by the two switches. */
    public RoutePreference getPreference() {
        return RoutePreference.of(stairsSwitch.isSelected(), coveredSwitch.isSelected());
    }

    /** Sets both switches, e.g. when a recent search is replayed or for screenshots. */
    public void setPreference(RoutePreference preference) {
        RoutePreference rule = preference == null ? RoutePreference.SHORTEST : preference;
        coveredSwitch.setSelected(rule.coveredOnly());
        stairsSwitch.setSelected(rule.avoidStairs());
        updatePreferenceLabels();
    }

    private void preferenceChanged() {
        updatePreferenceLabels();
        showStatus("Route preference: " + getPreference().label() + ".", false);
    }

    private void updatePreferenceLabels() {
        RoutePreference rule = getPreference();
        modeBadge.setText(rule.label());
        String note = rule == RoutePreference.SHORTEST
                ? " Shortest path by Dijkstra's algorithm \u00B7 runs offline"
                : " " + rule.label() + " route by Dijkstra's algorithm with edge filtering \u00B7 offline";
        footerNote.setText(note);
        revalidate();
        repaint();
    }

    private JComponent buildQuickPicks() {
        Ui.RoundedPanel card = Ui.card(new BorderLayout(0, 8));
        card.add(Ui.label("\u27A4 SUGGESTED CAMPUS PICKS", Ui.SMALL_BOLD, Ui.TEXT),BorderLayout.NORTH);
        JPanel chips = new JPanel(new GridLayout(0, 2, 6, 6));
        chips.setOpaque(false);
        for (String code : AppConfig.QUICK_PICK_CODES) {
            SearchEntry entry = controller.entryForCode(code);
            if (entry == null) {
                continue; // a configured code that is not in the data is skipped
            }
            Ui.PillButton chip = Ui.chip(MapCanvas.shortLabel(entry.name(), 24));
            chip.setToolTipText("Set " + entry.name() + " as the destination");
            chip.addActionListener(event -> {
                toField.setSelectedEntry(entry);
                if (fromField.getSelectedEntry() != null || !fromField.getText().isBlank()) {
                    findRoute();
                } else {
                    showStatus("Destination set to " + entry.name() + ". Now choose a starting point.", false);
                    fromField.getTextField().requestFocusInWindow();
                }
            });
            chips.add(chip);
        }
        card.add(chips, BorderLayout.CENTER);
        card.add(Ui.label("Tap a pick to set it as your destination.", Ui.SMALL, Ui.MUTED),BorderLayout.SOUTH);
        return card;
    }

    // ---------------------------------------------------------------- actions
    /** Runs the search and moves to the result screen, or explains the problem. */
    public void findRoute() {
        fromField.hideSuggestions();
        toField.hideSuggestions();
        try {
            SearchEntry from = fromField.getSelectedEntry();
            SearchEntry to = toField.getSelectedEntry();
            RoutePreference preference = getPreference();
            RouteResult result = (from != null && to != null)
                    ? controller.planRouteBetween(from, to, preference)
                    : controller.planRoute(fromField.getText(), toField.getText(), preference);
            if (!result.isSuccess()) {
                showStatus(result.getMessage(), true);
                return;
            }
            showStatus(" ", false);
            frame.showResult(result);
        } catch (RuntimeException unexpected) {
            showStatus("Something went wrong while calculating the route: " + unexpected.getMessage(), true);
        }
    }

    private void swap() {
        SearchEntry from = fromField.getSelectedEntry();
        SearchEntry to = toField.getSelectedEntry();
        String fromText = fromField.getText();
        String toText = toField.getText();
        if (to != null) {
            fromField.setSelectedEntry(to);
        } else {
            fromField.setText(toText);
        }
        if (from != null) {
            toField.setSelectedEntry(from);
        } else {
            toField.setText(fromText);
        }
        fromField.hideSuggestions();
        toField.hideSuggestions();
        showStatus("Start and destination swapped.", false);
    }

    private void clear() {
        fromField.clear();
        toField.clear();
        showStatus(" ", false);
    }

    private void showStatus(String message, boolean error) {
        status.setForeground(error ? Ui.ERROR : Ui.MUTED);
        status.setText(Ui.wrap(message, 295));
        revalidate();
    }

    public void setStart(SearchEntry entry) {
        fromField.setSelectedEntry(entry);
        showStatus(entry == null ? " " : "Starting point set to " + entry.name() + ".", false);
    }

    public void setDestination(SearchEntry entry) {
        toField.setSelectedEntry(entry);
        showStatus(entry == null ? " " : "Destination set to " + entry.name() + ".", false);
    }

    void focusFirstEmptyField() {
        AutocompleteField target = fromField.getText().isBlank() ? fromField : toField;
        target.getTextField().requestFocusInWindow();
    }

    /** Used by the screenshot tool to show typed input. */
    public AutocompleteField getFromField() {
        return fromField;
    }

    public AutocompleteField getToField() {
        return toField;
    }
}

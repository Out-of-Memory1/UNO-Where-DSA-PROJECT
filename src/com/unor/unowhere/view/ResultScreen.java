package com.unor.unowhere.view;

import com.unor.unowhere.controller.NavigationController;
import com.unor.unowhere.model.Route;
import com.unor.unowhere.model.RoutePreference;
import com.unor.unowhere.model.RouteResult;
import com.unor.unowhere.model.RouteStep;
import com.unor.unowhere.util.Formatting;

import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.time.LocalTime;

/**
 * Route result screen - "Result: Display Shortest Path and Total Distance" in
 * the Section 4.4 user flow and the fourth screen of the GUI requirements
 * (FR-05, Objectives 4 and 5).
 *
 * Shows the route summary (total distance, estimated walking time and
 * arrival clock time), the route highlighted on the campus map and the
 * numbered turn-by-turn directions.
 */
public class ResultScreen extends JPanel {

    private static final long serialVersionUID = 1L;

    private final MapCanvas map;
    private final JLabel title = Ui.label(" ", Ui.HEADING, Ui.TEXT);
    private final JLabel arrival = Ui.label(" ", Ui.BODY, Ui.TEXT);
    private final JLabel etaBadge = Ui.badge(" ", Ui.AMBER, Ui.NAVY);
    private final JLabel heading = Ui.label("\u2714 SHORTEST CAMPUS ROUTE", Ui.SMALL_BOLD, Ui.SUCCESS);
    private final JLabel notice = Ui.label(" ", Ui.SMALL, Ui.MUTED);
    private final JPanel facts = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
    private final JPanel stepsPanel = new JPanel(new GridLayout(0, 1, 0, 6));

    private final javax.swing.JScrollPane scroll;

    public ResultScreen(NavigationController controller, MainFrame frame) {
        super(new BorderLayout());
        setBackground(Ui.BACKGROUND);
        map = new MapCanvas(controller.getGraph(), controller.getMapShapes());
        map.setFocusOnRoute(true);

        JPanel stack = MainFrame.verticalStack();
        MainFrame.addRow(stack, buildSummary(), 10);

        Ui.RoundedPanel mapCard = new Ui.RoundedPanel(new BorderLayout(), 18, Ui.MAP_OUTSIDE,Ui.BORDER);
        mapCard.setBorder(BorderFactory.createEmptyBorder(4, 4, 4, 4));
        mapCard.add(map, BorderLayout.CENTER);
        mapCard.setPreferredSize(new Dimension(340, 330));
        MainFrame.addRow(stack, mapCard, 10);

        MainFrame.addRow(stack, Ui.label(" TURN-BY-TURN DIRECTIONS", Ui.SMALL_BOLD, Ui.TEXT),6);
        stepsPanel.setOpaque(false);
        stack.add(stepsPanel);
        stepsPanel.setAlignmentX(LEFT_ALIGNMENT);

        scroll = MainFrame.scroller(stack);
        add(scroll, BorderLayout.CENTER);

        JPanel footer = new JPanel(new GridLayout(1, 2, 8, 0));
        footer.setBackground(Ui.BACKGROUND);
        footer.setBorder(BorderFactory.createEmptyBorder(6, 12, 10, 12));
        Ui.PillButton edit = Ui.secondaryButton("\u2190 Edit route");
        edit.addActionListener(event -> frame.showRoutes());
        Ui.PillButton history = Ui.secondaryButton("Recent searches");
        history.addActionListener(event -> frame.showHistory());
        footer.add(edit);
        footer.add(history);
        add(footer, BorderLayout.SOUTH);
    }

    private JComponent buildSummary() {
        Ui.RoundedPanel card = Ui.card(new BorderLayout(0, 6));
        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(heading, BorderLayout.WEST);
        top.add(etaBadge, BorderLayout.EAST);
        card.add(top, BorderLayout.NORTH);

        JPanel middle = new JPanel(new GridLayout(2, 1));
        middle.setOpaque(false);
        middle.add(title);
        middle.add(arrival);
        card.add(middle, BorderLayout.CENTER);

        facts.setOpaque(false);
        JPanel bottom = new JPanel(new BorderLayout(0, 6));
        bottom.setOpaque(false);
        bottom.add(facts, BorderLayout.NORTH);
        bottom.add(notice, BorderLayout.SOUTH);
        card.add(bottom, BorderLayout.SOUTH);
        return card;
    }

    /** Fills every part of the screen from a successful result. */
    public void display(RouteResult result) {
        if (result == null || !result.isSuccess()) {
            return;
        }
        Route route = result.getRoute();
        // every new result opens at the top, even if the previous one was scrolled
        javax.swing.SwingUtilities.invokeLater(() -> scroll.getVerticalScrollBar().setValue(0));
        map.setRoute(route);
        title.setText(Ui.wrap(route.getStart().name() + " \u2192 " + route.getDestination().name(), 320));
        arrival.setText("<html>Arrive <b>" + Formatting.arrivalTime(LocalTime.now(),route.getEtaSeconds())
                + "</b> (" + Formatting.preciseDistance(route.getTotalDistanceMeters()) + ")</html>");
        etaBadge.setText("\u23F1 " + Formatting.duration(route.getEtaSeconds()));

        RoutePreference preference = result.getPreference();
        heading.setText("\u2714 " + headingFor(preference, result.usedFallback()));
        heading.setForeground(result.usedFallback() ? new Color(0x8A, 0x5A, 0x00) : Ui.SUCCESS);
        notice.setText(result.getMessage().isBlank() ? " " : Ui.wrap(result.getMessage(), 270));

        facts.removeAll();
        facts.setLayout(new java.awt.GridLayout(0, 2, 6, 6));
        facts.add(Ui.badge(route.getSegments().size() + " walkway(s)", Ui.FIELD, Ui.TEXT));
        facts.add(Ui.badge(route.getIntermediateStopCount() + " building(s) passed", Ui.FIELD,Ui.TEXT));
        facts.add(Ui.badge(route.isStairFree() ? "No stairs"
                : route.getStairSegmentCount() + " stair walkway(s)",
                route.isStairFree() ? new Color(0xE6, 0xF4, 0xEA) : Ui.AMBER_SOFT,
                route.isStairFree() ? Ui.SUCCESS : new Color(0x8A, 0x5A, 0x00)));
        facts.add(Ui.badge(Formatting.distance(route.getCoveredMeters()) + " covered", Ui.FIELD, Ui.TEXT));

        stepsPanel.removeAll();
        for (RouteStep step : result.getSteps()) {
            stepsPanel.add(stepRow(step));
        }
        revalidate();
        repaint();
    }

    /** Summary heading for the preference the route was planned with. */
    static String headingFor(RoutePreference preference, boolean fallback) {
        if (fallback) {
            return "LEAST EXPOSED ROUTE";
        }
        switch (preference) {
            case AVOID_STAIRS:
                return "STAIR-FREE ROUTE";
            case COVERED:
                return "COVERED-WALKWAY ROUTE";
            case COVERED_AVOID_STAIRS:
                return "STAIR-FREE COVERED ROUTE";
            case SHORTEST:
            default:
                return "SHORTEST CAMPUS ROUTE";
        }
    }

    private static JComponent stepRow(RouteStep step) {
        Ui.RoundedPanel row = Ui.card(new BorderLayout(10, 0));
        row.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));
        JLabel number = Ui.badge(String.valueOf(step.number()), Ui.NAVY, Color.WHITE);
        number.setVerticalAlignment(SwingConstants.TOP);
        JPanel numberHolder = new JPanel(new BorderLayout());
        numberHolder.setOpaque(false);
        numberHolder.add(number, BorderLayout.NORTH);
        row.add(numberHolder, BorderLayout.WEST);

        String meta = step.segmentMeters() > 0
                ? "<br><font color='#5B6B7F'>" + Formatting.preciseDistance(step.segmentMeters())
                + " \u00B7 " + Formatting.preciseDistance(step.cumulativeMeters()) + " so far</font>"
                : "";
        row.add(Ui.label("<html><body style='width:235px'>" + Ui.escape(step.instruction()) + meta
                + "</body></html>", Ui.SMALL, Ui.TEXT), BorderLayout.CENTER);
        return row;
    }
}

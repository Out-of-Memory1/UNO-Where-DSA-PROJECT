package com.unor.unowhere.view;

import com.unor.unowhere.config.AppConfig;
import com.unor.unowhere.controller.NavigationController;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.GridLayout;

/**
 * Explore (home) screen - the "Main Menu" of the Section 4.4 user flow and
 * the first screen of the GUI requirements: app identity, the Get Routes
 * button, shortcuts to the Directory and the Map Overview, and a short list of
 * campus features.
 */
public class HomeScreen extends JPanel {

    private static final long serialVersionUID = 1L;

    public HomeScreen(NavigationController controller, MainFrame frame) {
        super(new BorderLayout());
        setBackground(Ui.BACKGROUND);

        JPanel stack = MainFrame.verticalStack();
        MainFrame.addRow(stack, buildIdentity(controller), 14);

        Ui.PillButton getRoutes = Ui.primaryButton("Get Routes \u2192");
        getRoutes.addActionListener(event -> frame.showRoutes());
        MainFrame.addRow(stack, getRoutes, 8);

        JPanel shortcuts = new JPanel(new GridLayout(1, 2, 8, 0));
        shortcuts.setOpaque(false);
        Ui.PillButton directory = Ui.secondaryButton("Directory");
        directory.addActionListener(event -> frame.showDirectory());
        Ui.PillButton mapOverview = Ui.secondaryButton("Map Overview");
        mapOverview.addActionListener(event -> frame.showMapOverview());
        shortcuts.add(directory);
        shortcuts.add(mapOverview);
        MainFrame.addRow(stack, shortcuts, 16);

        JLabel featuresCaption = Ui.label("\u25CF Smart Campus Features", Ui.BODY_BOLD,Ui.TEXT);
        MainFrame.addRow(stack, featuresCaption, 8);
        MainFrame.addRow(stack, feature("Building-to-building routes",
                "Shortest walking path between any two campus buildings, with exact distances."),8);
        MainFrame.addRow(stack, feature("Turn-by-turn directions",
                "Step-by-step walking instructions with landmark buildings, fully offline."), 8);
        MainFrame.addRow(stack, feature("Accessibility filters",
                "Stair-free and covered-walkway routes: turn them on in Get Routes."), 0);

        add(MainFrame.scroller(stack), BorderLayout.CENTER);
    }

    private JComponent buildIdentity(NavigationController controller) {
        Ui.RoundedPanel card = Ui.card(null);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(BorderFactory.createEmptyBorder(18, 14, 18, 14));

        JComponent mark = Ui.appMark(64);
        mark.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(mark);
        card.add(Box.createVerticalStrut(8));
        card.add(centred(Ui.badge("EST. 1941", Ui.AMBER, Ui.NAVY)));
        card.add(Box.createVerticalStrut(6));
        card.add(centred(Ui.badge("\u25C9 " + AppConfig.CAMPUS_CITY, new Color(0xE8, 0xF0, 0xFA),Ui.NAVY)));
        card.add(Box.createVerticalStrut(10));
        card.add(centred(Ui.label(AppConfig.APP_NAME, Ui.TITLE, Ui.NAVY)));
        card.add(centred(Ui.label(AppConfig.CAMPUS_NAME, Ui.SMALL_BOLD, Ui.TEXT)));
        card.add(Box.createVerticalStrut(4));
        JLabel blurb = Ui.label("<html><div style='text-align:center;width:250px'>Navigate halls, "
                + "offices and campus facilities with ease - building to building.</div></html>",
                Ui.SMALL, Ui.MUTED);
        card.add(centred(blurb));
        card.add(Box.createVerticalStrut(10));
        String stats = controller.getGraph().getBuildingCount() + " buildings \u00B7 "
                + controller.getGraph().getEdgeCount() + " walkways \u00B7 loaded offline";
        card.add(centred(Ui.label(stats, Ui.SMALL_BOLD, Ui.NAVY_LIGHT)));
        return card;
    }

    private static JComponent centred(JComponent component) {
        JPanel row = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
        row.setOpaque(false);
        row.add(component);
        row.setAlignmentX(Component.CENTER_ALIGNMENT);
        row.setMaximumSize(new java.awt.Dimension(Integer.MAX_VALUE,component.getPreferredSize().height));
        if (component instanceof JLabel) {
            ((JLabel) component).setHorizontalAlignment(SwingConstants.CENTER);
        }
        return row;
    }

    private static JComponent feature(String title, String detail) {
        Ui.RoundedPanel card = Ui.card(new BorderLayout(10, 2));
        JLabel dot = Ui.badge("\u2713", Ui.AMBER_SOFT, Ui.NAVY);
        card.add(dot, BorderLayout.WEST);
        card.add(Ui.label("<html><body style='width:250px'><b style='font-size:11px'>" + Ui.escape(title)
                + "</b><br><font color='#5B6B7F'>" + Ui.escape(detail) + "</font></body></html>",
                Ui.BODY, Ui.TEXT), BorderLayout.CENTER);
        return card;
    }
}

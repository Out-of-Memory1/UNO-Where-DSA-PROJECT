package com.unor.unowhere.view;

import com.unor.unowhere.controller.NavigationController;
import com.unor.unowhere.controller.SearchEntry;
import com.unor.unowhere.model.Building;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;

/**
 * Map Overview screen: the whole UNO-R campus with a node on every building.
 * Tapping a node shows the building and lets the user route from it or to
 * it. The mouse wheel zooms and dragging pans the map.
 */
public class MapOverviewScreen extends JPanel {

    private static final long serialVersionUID = 1L;

    private final NavigationController controller;
    private final MainFrame frame;
    private final MapCanvas map;
    private final JPanel info = new JPanel(new BorderLayout());

    public MapOverviewScreen(NavigationController controller, MainFrame frame) {
        super(new BorderLayout());
        this.controller = controller;
        this.frame = frame;
        setBackground(Ui.BACKGROUND);
        map = new MapCanvas(controller.getGraph(), controller.getMapShapes());
        map.setBuildingClickListener(this::select);

        Ui.RoundedPanel mapCard = new Ui.RoundedPanel(new BorderLayout(), 18, Ui.MAP_OUTSIDE,Ui.BORDER);
        mapCard.setBorder(BorderFactory.createEmptyBorder(4, 4, 4, 4));
        mapCard.add(map, BorderLayout.CENTER);

        JPanel zoom = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 4));
        zoom.setOpaque(false);
        Ui.PillButton zoomIn = Ui.chip("+");
        zoomIn.addActionListener(event -> map.zoomBy(1.3));
        Ui.PillButton zoomOut = Ui.chip("\u2212");
        zoomOut.addActionListener(event -> map.zoomBy(1 / 1.3));
        Ui.PillButton reset = Ui.chip("Fit");
        reset.addActionListener(event -> map.resetView());
        zoom.add(Ui.label("Tap a building node ", Ui.SMALL, Ui.MUTED));
        zoom.add(zoomOut);
        zoom.add(zoomIn);
        zoom.add(reset);

        JPanel centre = new JPanel(new BorderLayout(0, 4));
        centre.setBackground(Ui.BACKGROUND);
        centre.setBorder(BorderFactory.createEmptyBorder(8, 10, 4, 10));
        centre.add(zoom, BorderLayout.NORTH);
        centre.add(mapCard, BorderLayout.CENTER);
        add(centre, BorderLayout.CENTER);

        info.setBackground(Ui.BACKGROUND);
        info.setBorder(BorderFactory.createEmptyBorder(0, 10, 10, 10));
        add(info, BorderLayout.SOUTH);
        select(null);
    }

    /** Shows the tapped building with Start here / Route here buttons. */
    public void select(Building building) {
        map.setSelectedBuilding(building);
        info.removeAll();
        Ui.RoundedPanel card = Ui.card(new BorderLayout(0, 8));
        if (building == null) {
            card.add(Ui.label("<html>Every dot is a campus building. A dashed ring marks a position "
                    + "estimated from the walking directions.</html>", Ui.SMALL, Ui.MUTED),BorderLayout.CENTER);
        } else {
            SearchEntry entry = controller.entryForBuilding(building);
            JLabel name = Ui.label("<html><b>" + Ui.escape(building.name()) + "</b><br><font color='#5B6B7F'>"
                    + building.type().getLabel() + " \u00B7 code " + building.code()
                    + (building.estimatedPosition() ? " \u00B7 position estimated" : "")
                    + "</font></html>", Ui.SMALL, Ui.TEXT);
            card.add(name, BorderLayout.NORTH);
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
        }
        info.add(card, BorderLayout.CENTER);
        info.revalidate();
        info.repaint();
    }

    public MapCanvas getMap() {
        return map;
    }
}

package com.unor.unowhere.view;

import com.unor.unowhere.model.Building;
import com.unor.unowhere.model.BuildingType;
import com.unor.unowhere.model.Edge;
import com.unor.unowhere.model.MapShape;
import com.unor.unowhere.model.Route;
import com.unor.unowhere.structures.CampusGraph;

import javax.swing.JPanel;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseWheelEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Consumer;

/**
 * The UNO-R campus map.
 *
 * Background shapes (campus outline, river, fields and building footprints)
 * come from map_layout.csv, which was traced from the UNO-R Locator Map. On
 * top of them the canvas draws every walkway of the graph and a clear node on
 * every building, coloured by building type. A computed route is highlighted
 * with start (A) and destination (B) markers.
 *
 * World coordinates are converted to pixels with one uniform scale, so the
 * map is never stretched. The mouse wheel zooms and dragging pans; clicking a
 * node reports the building to the listener.
 */
public class MapCanvas extends JPanel {

    private static final long serialVersionUID = 1L;
    private static final int PADDING = 18;
    private static final int CLICK_TOLERANCE = 14;
    private static final int NODE_RADIUS = 6;

    private final CampusGraph graph;
    private final List<MapShape> shapes;

    private Route route;
    private int selectedId = -1;
    private int hoveredId = -1;
    private boolean focusOnRoute = false;
    private Consumer<Building> clickListener;

    // view state: user zoom factor and pan offset in pixels
    private double userZoom = 1.0;
    private double panX = 0;
    private double panY = 0;
    private Point2D.Double dragStart;

    // world-to-screen transform, recomputed before painting and picking
    private double scale = 1;
    private double offsetX = 0;
    private double offsetY = 0;

    public MapCanvas(CampusGraph graph, List<MapShape> shapes) {
        if (graph == null) {
            throw new IllegalArgumentException("The map needs a campus graph");
        }
        this.graph = graph;
        this.shapes = shapes == null ? List.of() : shapes;
        setBackground(Ui.MAP_OUTSIDE);
        setPreferredSize(new Dimension(360, 420));
        setToolTipText("");
        installMouseHandling();
    }

    // ---------------------------------------------------------------- public API
    public void setRoute(Route newRoute) {
        this.route = newRoute;
        resetView();
    }

    /** When true the view frames the current route instead of the whole campus. */
    public void setFocusOnRoute(boolean focus) {
        this.focusOnRoute = focus;
        resetView();
    }

    public void setSelectedBuilding(Building building) {
        selectedId = building == null ? -1 : building.id();
        repaint();
    }

    public void setBuildingClickListener(Consumer<Building> listener) {
        this.clickListener = listener;
    }

    public void resetView() {
        userZoom = 1.0;
        panX = 0;
        panY = 0;
        repaint();
    }

    public void zoomBy(double factor) {
        userZoom = Math.max(0.6, Math.min(6.0, userZoom * factor));
        repaint();
    }

    @Override
    public String getToolTipText(MouseEvent event) {
        Building building = buildingNear(event.getX(), event.getY());
        if (building == null) {
            return null;
        }
        return "<html><b>" + Ui.escape(building.name()) + "</b><br>" + building.type().getLabel()
                + " - code " + building.code()
                + (building.estimatedPosition() ? "<br><i>Position estimated on the map</i>" : "")
                + "</html>";
    }

    // ----------------------------------------------------------------- mouse
    private void installMouseHandling() {
        MouseAdapter mouse = new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent event) {
                Building building = buildingNear(event.getX(), event.getY());
                if (building != null && clickListener != null) {
                    clickListener.accept(building);
                }
            }

            @Override
            public void mousePressed(MouseEvent event) {
                dragStart = new Point2D.Double(event.getX() - panX, event.getY() - panY);
            }

            @Override
            public void mouseDragged(MouseEvent event) {
                if (dragStart != null) {
                    panX = event.getX() - dragStart.x;
                    panY = event.getY() - dragStart.y;
                    repaint();
                }
            }

            @Override
            public void mouseMoved(MouseEvent event) {
                Building building = buildingNear(event.getX(), event.getY());
                int id = building == null ? -1 : building.id();
                if (id != hoveredId) {
                    hoveredId = id;
                    repaint();
                }
            }

            @Override
            public void mouseWheelMoved(MouseWheelEvent event) {
                zoomBy(event.getWheelRotation() < 0 ? 1.2 : 1 / 1.2);
            }
        };
        addMouseListener(mouse);
        addMouseMotionListener(mouse);
        addMouseWheelListener(mouse);
    }

    // -------------------------------------------------------------- transform
    /** The part of the world to fit on screen: the route, or the whole campus. */
    private Rectangle2D worldBounds() {
        Rectangle2D.Double box = null;
        if (focusOnRoute && route != null && route.getStops().size() > 1) {
            for (Building stop : route.getStops()) {
                box = include(box, stop.x(), stop.y());
            }
            double margin = 70;
            box.setRect(box.x - margin, box.y - margin, box.width + 2 * margin, box.height + 2 * margin);
            return box;
        }
        for (MapShape shape : shapes) {
            if (shape.kind().equals("BOUNDARY")) {
                List<Double> p = shape.points();
                for (int i = 0; i + 1 < p.size(); i += 2) {
                    box = include(box, p.get(i), p.get(i + 1));
                }
            }
        }
        for (Building building : graph.getAllBuildings()) {
            box = include(box, building.x(), building.y());
        }
        return box == null ? new Rectangle2D.Double(0, 0, 1, 1) : box;
    }

    private static Rectangle2D.Double include(Rectangle2D.Double box, double x, double y) {
        if (box == null) {
            return new Rectangle2D.Double(x, y, 0, 0);
        }
        box.add(x, y);
        return box;
    }

    private void updateTransform() {
        Rectangle2D world = worldBounds();
        double worldWidth = Math.max(world.getWidth(), 1);
        double worldHeight = Math.max(world.getHeight(), 1);
        double usableWidth = Math.max(getWidth() - 2.0 * PADDING, 10);
        double usableHeight = Math.max(getHeight() - 2.0 * PADDING, 10);
        double baseScale = Math.min(usableWidth / worldWidth, usableHeight / worldHeight);
        scale = baseScale * userZoom;
        // centre the world rectangle, then apply the user's zoom around the centre and pan
        double centreX = world.getCenterX();
        double centreY = world.getCenterY();
        offsetX = getWidth() / 2.0 - centreX * scale + panX;
        offsetY = getHeight() / 2.0 - centreY * scale + panY;
    }

    private double sx(double worldX) {
        return worldX * scale + offsetX;
    }

    private double sy(double worldY) {
        return worldY * scale + offsetY;
    }

    // ----------------------------------------------------------------- paint
    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        Graphics2D g = (Graphics2D) graphics.create();
        try {
            Ui.smooth(g);
            if (graph.isEmpty()) {
                g.setColor(Ui.MUTED);
                g.drawString("No campus data to display", 20, getHeight() / 2);
                return;
            }
            updateTransform();
            drawShapes(g);
            drawWalkways(g);
            drawRoute(g);
            drawNodes(g);
            drawLabels(g);
            if (!focusOnRoute) {
                drawLegend(g);
            }
        } finally {
            g.dispose();
        }
    }

    private void drawShapes(Graphics2D g) {
        String[] order = {"WATER", "BOUNDARY", "GREEN", "FIELD", "TRACK", "CONTEXT", "BUILDING"};
        for (String kind : order) {
            for (MapShape shape : shapes) {
                if (shape.kind().equals(kind)) {
                    drawShape(g, shape);
                }
            }
        }
    }

    private void drawShape(Graphics2D g, MapShape shape) {
        List<Double> p = shape.points();
        switch (shape.shape()) {
            case "POLYGON":
            case "POLYLINE": {
                Path2D path = new Path2D.Double();
                path.moveTo(sx(p.get(0)), sy(p.get(1)));
                for (int i = 2; i + 1 < p.size(); i += 2) {
                    path.lineTo(sx(p.get(i)), sy(p.get(i + 1)));
                }
                if (shape.shape().equals("POLYGON")) {
                    path.closePath();
                    g.setColor(fillFor(shape.kind()));
                    g.fill(path);
                    if (shape.kind().equals("BOUNDARY")) {
                        g.setColor(new Color(0x55, 0x55, 0x55));
                        g.setStroke(new BasicStroke(1.4f));
                        g.draw(path);
                    }
                } else {
                    g.setColor(fillFor(shape.kind()));
                    float width = (float) Math.max(3, 34 * scale);
                    g.setStroke(new BasicStroke(width, BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));
                    g.draw(path);
                }
                break;
            }
            case "RECT":
            case "OVAL": {
                double x = sx(p.get(0));
                double y = sy(p.get(1));
                double w = p.get(2) * scale;
                double h = p.get(3) * scale;
                g.setColor(fillFor(shape.kind()));
                if (shape.shape().equals("OVAL")) {
                    g.fill(new Ellipse2D.Double(x, y, w, h));
                } else {
                    g.fill(new java.awt.geom.RoundRectangle2D.Double(x, y, w, h, 4, 4));
                }
                if (shape.kind().equals("BUILDING")) {
                    g.setColor(new Color(0xB4, 0xBE, 0xCB));
                    g.setStroke(new BasicStroke(1f));
                    if (shape.shape().equals("OVAL")) {
                        g.draw(new Ellipse2D.Double(x, y, w, h));
                    } else {
                        g.draw(new java.awt.geom.RoundRectangle2D.Double(x, y, w, h, 4, 4));
                    }
                }
                break;
            }
            default:
                break;
        }
    }

    private static Color fillFor(String kind) {
        switch (kind) {
            case "BOUNDARY":
                return Ui.MAP_LAND;
            case "WATER":
                return Ui.MAP_WATER;
            case "GREEN":
                return Ui.MAP_GREEN;
            case "FIELD":
                return Ui.MAP_FIELD;
            case "TRACK":
                return Ui.MAP_TRACK;
            case "CONTEXT":
                return Ui.MAP_CONTEXT;
            default:
                return Ui.MAP_BUILDING;
        }
    }

    /**
     * Walkway styles follow the attributes of Objective 1: a covered walkway is
     * a solid line, an open walkway is dashed, and a walkway with stairs is
     * drawn in orange. Two walkways between the same buildings are drawn
     * slightly apart so both stay visible.
     */
    private void drawWalkways(Graphics2D g) {
        for (Edge edge : graph.getAllEdges()) {
            Building a = graph.getBuilding(edge.fromId());
            Building b = graph.getBuilding(edge.toId());
            double offset = parallelOffset(edge);
            double dx = sx(b.x()) - sx(a.x());
            double dy = sy(b.y()) - sy(a.y());
            double length = Math.max(1e-9, Math.hypot(dx, dy));
            double ox = -dy / length * offset;
            double oy = dx / length * offset;
            g.setColor(edge.hasStairs() ? STAIRS : Ui.MAP_WALKWAY);
            g.setStroke(walkwayStroke(edge.isCovered()));
            g.draw(new java.awt.geom.Line2D.Double(sx(a.x()) + ox, sy(a.y()) + oy,
                    sx(b.x()) + ox, sy(b.y()) + oy));
        }
    }

    private static final Color STAIRS = new Color(0xE0, 0x7B, 0x00);

    private static java.awt.Stroke walkwayStroke(boolean covered) {
        if (covered) {
            return new BasicStroke(3.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);
        }
        return new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND,
                10f, new float[] {6f, 5f}, 0f);
    }

    /** 0 for a single walkway; +-4 px when two walkways join the same pair. */
    private double parallelOffset(Edge edge) {
        int index = 0;
        int count = 0;
        for (Edge other : graph.getNeighbors(edge.fromId())) {
            if (other.connects(edge.fromId(), edge.toId())) {
                if (other == edge) {
                    index = count;
                }
                count++;
            }
        }
        return count < 2 ? 0 : (index - (count - 1) / 2.0) * 8.0;
    }

    private void drawRoute(Graphics2D g) {
        if (route == null || route.getStops().size() < 2) {
            return;
        }
        Path2D path = new Path2D.Double();
        List<Building> stops = route.getStops();
        path.moveTo(sx(stops.get(0).x()), sy(stops.get(0).y()));
        for (int i = 1; i < stops.size(); i++) {
            path.lineTo(sx(stops.get(i).x()), sy(stops.get(i).y()));
        }
        g.setColor(Ui.ROUTE_GLOW);
        g.setStroke(new BasicStroke(10f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(path);
        g.setColor(Ui.ROUTE);
        g.setStroke(new BasicStroke(4.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(path);
    }

    private void drawNodes(Graphics2D g) {
        for (Building building : graph.getAllBuildings()) {
            double x = sx(building.x());
            double y = sy(building.y());
            boolean emphasised = building.id() == selectedId || building.id() == hoveredId;
            double r = emphasised ? NODE_RADIUS + 2 : NODE_RADIUS;
            g.setColor(Color.WHITE);
            g.fill(new Ellipse2D.Double(x - r - 2, y - r - 2, 2 * r + 4, 2 * r + 4));
            g.setColor(colourFor(building.type()));
            g.fill(new Ellipse2D.Double(x - r, y - r, 2 * r, 2 * r));
            if (building.estimatedPosition()) {
                // dashed ring = position estimated, not labelled on the reference map
                g.setColor(colourFor(building.type()));
                g.setStroke(new BasicStroke(1.3f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND,
                        10f, new float[] {2.5f, 2.5f}, 0f));
                g.draw(new Ellipse2D.Double(x - r - 4, y - r - 4, 2 * r + 8, 2 * r + 8));
            }
            if (building.id() == selectedId) {
                g.setColor(Ui.AMBER);
                g.setStroke(new BasicStroke(2.5f));
                g.draw(new Ellipse2D.Double(x - r - 5, y - r - 5, 2 * r + 10, 2 * r + 10));
            }
        }
        if (route != null && route.getStops().size() > 1) {
            drawMarker(g, route.getStart(), Ui.SUCCESS, "A");
            drawMarker(g, route.getDestination(), Ui.ERROR, "B");
        }
    }

    private void drawMarker(Graphics2D g, Building building, Color colour, String letter) {
        double x = sx(building.x());
        double y = sy(building.y());
        int r = 11;
        g.setColor(Color.WHITE);
        g.fill(new Ellipse2D.Double(x - r - 2, y - r - 2, 2 * r + 4, 2 * r + 4));
        g.setColor(colour);
        g.fill(new Ellipse2D.Double(x - r, y - r, 2 * r, 2 * r));
        g.setColor(Color.WHITE);
        g.setFont(Ui.SMALL_BOLD);
        int w = g.getFontMetrics().stringWidth(letter);
        g.drawString(letter, (float) (x - w / 2.0), (float) (y + 4));
    }

    /** Labels are placed in priority order and skipped when they would overlap. */
    private void drawLabels(Graphics2D g) {
        List<Building> ordered = new ArrayList<>(graph.getAllBuildings());
        ordered.sort(Comparator.comparingInt(this::labelPriority));
        List<Rectangle> occupied = new ArrayList<>();
        for (Building building : ordered) {
            int priority = labelPriority(building);
            if (focusOnRoute && route != null && priority > 1) {
                continue; // on the result map only the route and selection are labelled
            }
            boolean strong = priority <= 1;
            g.setFont(strong ? Ui.SMALL_BOLD : Ui.SMALL);
            String text = shortLabel(building.name(), userZoom > 1.6 ? 40 : 22);
            int width = g.getFontMetrics().stringWidth(text);
            double x = sx(building.x());
            double y = sy(building.y());
            int[] baselines = {(int) (y - NODE_RADIUS - 7), (int) (y + NODE_RADIUS + 15)};
            for (int baseline : baselines) {
                // keep the label inside the canvas, sliding it left or right if needed
                int left = (int) x - width / 2 - 3;
                left = Math.max(2, Math.min(left, getWidth() - width - 8));
                Rectangle box = new Rectangle(left, baseline - 11, width + 6, 14);
                if (!overlaps(box, occupied) && baseline > 12 && baseline < getHeight() - 2) {
                    g.setColor(new Color(255, 255, 255, 225));
                    g.fillRoundRect(box.x, box.y, box.width, box.height, 6, 6);
                    g.setColor(strong ? Ui.NAVY : Ui.TEXT);
                    g.drawString(text, box.x + 3, baseline);
                    occupied.add(box);
                    break;
                }
            }
        }
    }

    private int labelPriority(Building building) {
        if (building.id() == selectedId || building.id() == hoveredId) {
            return 0;
        }
        if (route != null) {
            for (Building stop : route.getStops()) {
                if (stop.id() == building.id()) {
                    return 1;
                }
            }
        }
        return building.type() == BuildingType.GATE ? 2 : 3;
    }

    private static boolean overlaps(Rectangle candidate, List<Rectangle> occupied) {
        for (Rectangle box : occupied) {
            if (box.intersects(candidate)) {
                return true;
            }
        }
        return false;
    }

    static String shortLabel(String name, int maxLength) {
        if (name.length() <= maxLength) {
            return name;
        }
        return name.substring(0, maxLength - 1).trim() + "\u2026";
    }

    private void drawLegend(Graphics2D g) {
        int x = 10;
        int width = 176;
        int height = 56;
        int y = getHeight() - height - 8;
        g.setColor(new Color(255, 255, 255, 230));
        g.fillRoundRect(x, y, width, height, 10, 10);
        g.setColor(Ui.BORDER);
        g.drawRoundRect(x, y, width, height, 10, 10);
        g.setFont(Ui.SMALL);
        g.setColor(Ui.NAVY);
        g.fill(new Ellipse2D.Double(x + 8, y + 8, 10, 10));
        g.setColor(Ui.MUTED);
        g.drawString("Building", x + 22, y + 17);
        g.setColor(Ui.NAVY);
        g.fill(new Ellipse2D.Double(x + 80, y + 8, 10, 10));
        g.setStroke(new BasicStroke(1.2f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND,
                10f, new float[] {2.5f, 2.5f}, 0f));
        g.draw(new Ellipse2D.Double(x + 77, y + 5, 16, 16));
        g.setColor(Ui.MUTED);
        g.drawString("Est. position", x + 98, y + 17);
        // walkway styles
        int row2 = y + 33;
        int row3 = y + 48;
        g.setColor(Ui.MAP_WALKWAY);
        g.setStroke(walkwayStroke(true));
        g.drawLine(x + 8, row2 - 4, x + 26, row2 - 4);
        g.setColor(Ui.MUTED);
        g.drawString("Covered", x + 30, row2);
        g.setColor(Ui.MAP_WALKWAY);
        g.setStroke(walkwayStroke(false));
        g.drawLine(x + 88, row2 - 4, x + 106, row2 - 4);
        g.setColor(Ui.MUTED);
        g.drawString("Open", x + 110, row2);
        g.setColor(STAIRS);
        g.setStroke(walkwayStroke(false));
        g.drawLine(x + 8, row3 - 4, x + 26, row3 - 4);
        g.setColor(Ui.MUTED);
        g.drawString("Has stairs", x + 30, row3);
    }

    static Color colourFor(BuildingType type) {
        switch (type) {
            case GATE:
                return new Color(0x2E, 0x7D, 0x32);
            case ADMINISTRATIVE:
                return new Color(0x6A, 0x1B, 0x9A);
            case RELIGIOUS:
                return new Color(0x8D, 0x4E, 0x2A);
            case SPORTS:
                return new Color(0x00, 0x83, 0x8F);
            case EVENT_VENUE:
                return new Color(0xE0, 0x6C, 0x00);
            case OPEN_SPACE:
                return new Color(0x55, 0x8B, 0x2F);
            case SERVICE:
                return new Color(0xC2, 0x18, 0x5B);
            case ACADEMIC:
            default:
                return Ui.NAVY;
        }
    }

    // ------------------------------------------------------------------ picking
    /** Nearest building to a pixel within the click tolerance, or null. */
    public Building buildingNear(int pixelX, int pixelY) {
        if (graph.isEmpty() || getWidth() == 0) {
            return null;
        }
        updateTransform();
        Building best = null;
        double bestDistance = CLICK_TOLERANCE;
        for (Building building : graph.getAllBuildings()) {
            double distance = Math.hypot(sx(building.x()) - pixelX, sy(building.y()) - pixelY);
            if (distance < bestDistance) {
                bestDistance = distance;
                best = building;
            }
        }
        return best;
    }
}

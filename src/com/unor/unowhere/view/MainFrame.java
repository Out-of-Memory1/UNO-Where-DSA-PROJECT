package com.unor.unowhere.view;

import com.unor.unowhere.config.AppConfig;
import com.unor.unowhere.controller.NavigationController;
import com.unor.unowhere.controller.SearchEntry;
import com.unor.unowhere.model.RouteResult;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * The application window (VIEW of the Model-View-Controller architecture).
 *
 * It is a phone-sized portrait window, matching the screens in the
 * Graphical User Interface Requirements: an app bar on top, one screen in
 * the middle and a bottom navigation bar (Explore, Routes, Directory,
 * History). Screens are swapped with a CardLayout. The window holds no
 * routing logic; every action is forwarded to the NavigationController.
 */
public class MainFrame extends JFrame {

    private static final long serialVersionUID = 1L;

    public static final String HOME = "Explore";
    public static final String ROUTES = "Routes";
    public static final String RESULT = "Result";
    public static final String DIRECTORY = "Directory";
    public static final String HISTORY = "History";
    public static final String MAP = "Map";

    private final NavigationController controller;
    private final CardLayout cards = new CardLayout();
    private final JPanel screens = new JPanel(cards);
    private final JLabel subtitle = Ui.label("", Ui.TINY_CAPS, Ui.MUTED);
    private final Map<String, NavItem> navItems = new LinkedHashMap<>();

    private final HomeScreen homeScreen;
    private final RouteScreen routeScreen;
    private final ResultScreen resultScreen;
    private final DirectoryScreen directoryScreen;
    private final HistoryScreen historyScreen;
    private final MapOverviewScreen mapScreen;

    public MainFrame(NavigationController controller) {
        if (controller == null) {
            throw new IllegalArgumentException("The window needs a navigation controller");
        }
        this.controller = controller;
        setTitle(AppConfig.APP_NAME + " - " + AppConfig.CAMPUS_NAME);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        homeScreen = new HomeScreen(controller, this);
        routeScreen = new RouteScreen(controller, this);
        resultScreen = new ResultScreen(controller, this);
        directoryScreen = new DirectoryScreen(controller, this);
        historyScreen = new HistoryScreen(controller, this);
        mapScreen = new MapOverviewScreen(controller, this);

        screens.add(homeScreen, HOME);
        screens.add(routeScreen, ROUTES);
        screens.add(resultScreen, RESULT);
        screens.add(directoryScreen, DIRECTORY);
        screens.add(historyScreen, HISTORY);
        screens.add(mapScreen, MAP);
        screens.setBackground(Ui.BACKGROUND);

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(Ui.BACKGROUND);
        root.add(buildAppBar(), BorderLayout.NORTH);
        root.add(screens, BorderLayout.CENTER);
        root.add(buildBottomNav(), BorderLayout.SOUTH);
        setContentPane(root);

        setSize(AppConfig.WINDOW_WIDTH, AppConfig.WINDOW_HEIGHT);
        setMinimumSize(new Dimension(360, 640));
        setLocationRelativeTo(null);
        showHome();
        reportDataWarnings();
    }

    // ------------------------------------------------------------- navigation
    public void showHome() {
        show(HOME, "UNO-R CAMPUS NAVIGATOR", HOME);
    }

    public void showRoutes() {
        show(ROUTES, "UNO-R CAMPUS NAVIGATOR \u00B7 SET ROUTE", ROUTES);
        routeScreen.focusFirstEmptyField();
    }

    public void showResult(RouteResult result) {
        resultScreen.display(result);
        show(RESULT, "SEARCH RESULTS \u00B7 ROUTE MAP", ROUTES);
    }

    public void showDirectory() {
        directoryScreen.refresh();
        show(DIRECTORY, "DIRECTORY \u00B7 A TO Z", DIRECTORY);
    }

    public void showHistory() {
        historyScreen.refresh();
        show(HISTORY, "RECENT SEARCHES", HISTORY);
    }

    public void showMapOverview() {
        show(MAP, "MAP OVERVIEW", HOME);
    }

    /** Fills the starting point on the Routes screen and opens it. */
    public void useAsStart(SearchEntry entry) {
        routeScreen.setStart(entry);
        showRoutes();
    }

    /** Fills the destination on the Routes screen and opens it. */
    public void useAsDestination(SearchEntry entry) {
        routeScreen.setDestination(entry);
        showRoutes();
    }

    private void show(String card, String subtitleText, String activeNav) {
        cards.show(screens, card);
        subtitle.setText(subtitleText);
        for (Map.Entry<String, NavItem> item : navItems.entrySet()) {
            item.getValue().setActive(item.getKey().equals(activeNav));
        }
    }

    /** Name of the screen currently shown; used by the screenshot tool and tests. */
    public void showScreenForDocumentation(String card) {
        switch (card) {
            case ROUTES:
                showRoutes();
                break;
            case DIRECTORY:
                showDirectory();
                break;
            case HISTORY:
                showHistory();
                break;
            case MAP:
                showMapOverview();
                break;
            default:
                showHome();
        }
    }

    public RouteScreen getRouteScreen() {
        return routeScreen;
    }

    public DirectoryScreen getDirectoryScreen() {
        return directoryScreen;
    }

    public MapOverviewScreen getMapScreen() {
        return mapScreen;
    }

    // ---------------------------------------------------------------- app bar
    private JComponent buildAppBar() {
        JPanel bar = new JPanel(new BorderLayout(10, 0));
        bar.setBackground(Ui.CARD);
        bar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, Ui.BORDER),
                BorderFactory.createEmptyBorder(10, 14, 10, 14)));

        bar.add(Ui.appMark(34), BorderLayout.WEST);
        JPanel text = new JPanel();
        text.setOpaque(false);
        text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
        text.add(Ui.label(AppConfig.APP_NAME, Ui.HEADING, Ui.NAVY));
        text.add(subtitle);
        bar.add(text, BorderLayout.CENTER);

        JLabel offline = Ui.badge("\u25CF Offline", new Color(0xE6, 0xF4, 0xEA), Ui.SUCCESS);
        offline.setToolTipText("All routing runs on this device. No internet or GPS is used.");
        JPanel right = new JPanel(new java.awt.GridBagLayout());
        right.setOpaque(false);
        right.add(offline);
        bar.add(right, BorderLayout.EAST);
        return bar;
    }

    // ------------------------------------------------------------- bottom nav
    private JComponent buildBottomNav() {
        JPanel nav = new JPanel(new GridLayout(1, 4));
        nav.setBackground(Ui.CARD);
        nav.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, Ui.BORDER));
        nav.setPreferredSize(new Dimension(100, 58));
        addNavItem(nav, HOME, "explore", this::showHome);
        addNavItem(nav, ROUTES, "routes", this::showRoutes);
        addNavItem(nav, DIRECTORY, "directory", this::showDirectory);
        addNavItem(nav, HISTORY, "history", this::showHistory);
        return nav;
    }

    private void addNavItem(JPanel nav, String name, String icon, Runnable action) {
        NavItem item = new NavItem(name, icon, action);
        navItems.put(name, item);
        nav.add(item);
    }

    /** One tab of the bottom navigation bar: an icon above a label. */
    private static final class NavItem extends JComponent {
        private static final long serialVersionUID = 1L;
        private final String name;
        private final String icon;
        private boolean active;

        NavItem(String name, String icon, Runnable action) {
            this.name = name;
            this.icon = icon;
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setToolTipText(name);
            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent event) {
                    action.run();
                }
            });
        }

        void setActive(boolean value) {
            active = value;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            Ui.smooth(g);
            Color colour = active ? Ui.NAVY : Ui.MUTED;
            int cx = getWidth() / 2;
            Ui.paintNavIcon(g, icon, cx, 20, colour);
            g.setFont(active ? Ui.SMALL_BOLD : Ui.SMALL);
            g.setColor(colour);
            int width = g.getFontMetrics().stringWidth(name);
            g.drawString(name, cx - width / 2, 46);
            if (active) {
                g.setColor(Ui.AMBER);
                g.fillRoundRect(cx - 14, 1, 28, 3, 3, 3);
            }
            g.dispose();
        }
    }

    // ------------------------------------------------------------------ helpers
    /** Data warnings are printed once at start-up rather than hidden. */
    private void reportDataWarnings() {
        for (String warning : controller.getDataWarnings()) {
            System.out.println("[campus data] " + warning);
        }
    }

    /** A vertical stack used by every screen; children stretch to the full width. */
    static JPanel verticalStack() {
        return new ScreenStack();
    }

    /** Adds a child to a vertical stack with a gap below it. */
    static void addRow(JPanel stack, JComponent child, int gapBelow) {
        child.setAlignmentX(LEFT_ALIGNMENT);
        child.setMaximumSize(new Dimension(Integer.MAX_VALUE, child.getPreferredSize().height));
        stack.add(child);
        if (gapBelow > 0) {
            stack.add(Box.createVerticalStrut(gapBelow));
        }
    }

    /** Wraps a screen's content so it scrolls vertically and never horizontally. */
    static javax.swing.JScrollPane scroller(JPanel content) {
        javax.swing.JScrollPane scroll = new javax.swing.JScrollPane(content,
                javax.swing.ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                javax.swing.ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(Ui.BACKGROUND);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        return scroll;
    }

    /** A BoxLayout column that always matches the width of its scroll viewport. */
    private static final class ScreenStack extends JPanel implements javax.swing.Scrollable {
        private static final long serialVersionUID = 1L;

        ScreenStack() {
            setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
            setBackground(Ui.BACKGROUND);
            setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        }

        @Override
        public Dimension getPreferredScrollableViewportSize() {
            return getPreferredSize();
        }

        @Override
        public int getScrollableUnitIncrement(java.awt.Rectangle visible, int orientation, int direction) {
            return 16;
        }

        @Override
        public int getScrollableBlockIncrement(java.awt.Rectangle visible, int orientation, int direction) {
            return visible.height - 32;
        }

        @Override
        public boolean getScrollableTracksViewportWidth() {
            return true;
        }

        @Override
        public boolean getScrollableTracksViewportHeight() {
            return false;
        }
    }
}

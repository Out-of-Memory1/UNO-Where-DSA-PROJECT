package com.unor.unowhere.tools;

import com.unor.unowhere.controller.NavigationController;
import com.unor.unowhere.data.CsvCampusDataLoader;
import com.unor.unowhere.model.Building;
import com.unor.unowhere.view.AutocompleteField;
import com.unor.unowhere.view.MainFrame;
import com.unor.unowhere.view.MapCanvas;

import javax.imageio.ImageIO;
import javax.swing.AbstractButton;
import javax.swing.JLabel;
import javax.swing.JLayeredPane;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.awt.Container;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Robot;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Development tool (not part of the application): repeats the walkthrough of
 * the Step-by-Step GUI Execution document on the real MainFrame with real
 * keyboard and mouse events (java.awt.Robot) and saves every panel of
 * Figures 43 and 45 to 55 at twice the window size. The whole layered pane
 * is painted, so open suggestion lists are included. After each capture the
 * panel name and the text visible on the screen are written to walkthrough_log.txt.
 * Needs a display (or Xvfb). Figure 44 (the start-up error dialog) is captured
 * separately, by starting Main on a copy of the data with an invalid distance.
 *   java -cp build com.unor.unowhere.tools.GuiWalkthroughTool <outputFolder>
 */
public final class GuiWalkthroughTool {

    private static Robot robot;
    private static MainFrame frame;
    private static File out;
    private static java.io.PrintWriter log;

    private GuiWalkthroughTool() {
    }

    public static void main(String[] args) throws Exception {
        try {
            run(args);
        } catch (Throwable e) {
            e.printStackTrace();
            System.exit(1);
        }
    }

    private static void run(String[] args) throws Exception {
        out = new File(args.length > 0 ? args[0] : "walkthrough");
        out.mkdirs();
        log = new java.io.PrintWriter(new File(out, "walkthrough_log.txt"), "UTF-8");
        NavigationController controller = new NavigationController(new CsvCampusDataLoader().load());
        SwingUtilities.invokeAndWait(() -> {
            frame = new MainFrame(controller);
            frame.setLocation(0, 0);
            frame.setVisible(true);
        });
        robot = new Robot();
        robot.setAutoDelay(40);
        pause(900);

        // Figure 43: start-up
        shot("43a");
        click(findButtonStarting("Get Routes"));
        shot("43b");

        // Figure 45: autocomplete
        AutocompleteField from = frame.getRouteScreen().getFromField();
        AutocompleteField to = frame.getRouteScreen().getToField();
        click(from.getTextField());
        type("main");
        shot("45a");
        key(KeyEvent.VK_ENTER);
        type("st");
        shot("45b");
        key(KeyEvent.VK_DOWN);
        key(KeyEvent.VK_DOWN);
        key(KeyEvent.VK_DOWN);
        shot("45c");

        // Figure 46: shortest route and directions
        key(KeyEvent.VK_ENTER);
        pause(600);
        shot("46a");
        wheelOverContent(12);
        shot("46b");

        // Figure 47: swap and reverse route
        click(findButton("← Edit route"));
        click(findButton("⇅ Swap"));
        shot("47a");
        click(findButtonStarting("Find Best Route"));
        pause(600);
        wheelOverContent(12);
        shot("47b");

        // Figures 48 and 49: validation messages
        click(findButton("← Edit route"));
        click(findButton("Clear"));
        click(findButtonStarting("Find Best Route"));
        shot("48a");
        enterBoth(from, to, "Hogwarts", "library");
        shot("48b");
        click(findButton("Clear"));
        enterBoth(from, to, "hall", "library");
        shot("49a");
        click(findButton("Clear"));
        enterBoth(from, to, "library", "108");
        shot("49b");
        click(findButton("Clear"));

        // Figure 50: directory
        click(findNav("Directory"));
        shot("50");

        // Figure 51: directory prefix search, selection, Route here
        click(findSearchBox());
        type("st");
        shot("51a");
        click(findLabel("St. Joseph Hall"));
        shot("51b");
        click(findButton("Route here"));
        shot("51c");

        // Figure 52: map overview, selection, zoom
        click(findNav("Explore"));
        click(findButton("Map Overview"));
        pause(400);
        shot("52a");
        MapCanvas map = frame.getMapScreen().getMap();
        clickBuilding(map, controller.getGraph().getBuilding(controller.getGraph().findIdByCode("127")));
        shot("52b");
        click(findButton("+"));
        click(findButton("+"));
        shot("52c");

        // Figure 53: drag, wheel, Fit
        Point centre = centreOf(map);
        robot.mouseMove(centre.x, centre.y);
        robot.mousePress(InputEvent.BUTTON1_DOWN_MASK);
        for (int i = 1; i <= 8; i++) {
            robot.mouseMove(centre.x - 9 * i, centre.y + 6 * i);
        }
        robot.mouseRelease(InputEvent.BUTTON1_DOWN_MASK);
        robot.mouseWheel(-1);
        robot.mouseWheel(-1);
        pause(300);
        shot("53a");
        click(findButton("Fit"));
        shot("53b");

        // Figure 54: history, replay, clear
        click(findNav("History"));
        shot("54a");
        click(findLabel("Main Gate → St. Joseph Hall"));
        pause(600);
        shot("54b");
        click(findNav("History"));
        click(findButton("Clear history"));
        shot("54c");

        // Figure 55: stair-free and covered-walkway routes
        click(findNav("Routes"));
        click(findButton("Clear"));
        click(findSwitch("Avoid Stairs"));
        pickBoth(from, to, "gymn", "sta. m");
        shot("55a");
        click(findButton("\u2190 Edit route"));
        click(findButton("Clear"));
        click(findSwitch("Avoid Stairs"));
        click(findSwitch("Covered Walkway"));
        pickBoth(from, to, "audit", "gymn");
        shot("55b");
        click(findButton("\u2190 Edit route"));
        click(findButton("Clear"));
        pickBoth(from, to, "gymn", "tennis");
        shot("55c");
        click(findButton("\u2190 Edit route"));
        click(findButton("Clear"));
        click(findSwitch("Covered Walkway"));
        click(findSwitch("Avoid Stairs"));
        pickBoth(from, to, "main", "fray");
        shot("55d");

        // Research paper, Figures 23, 24, and 26: an ambiguous starting point, and the history with preferences
        click(findSwitch("Avoid Stairs"));
        click(findButton("Clear"));
        click(from.getTextField());
        type("m");
        key(KeyEvent.VK_ESCAPE);
        click(to.getTextField());
        type("university and h");
        key(KeyEvent.VK_ENTER);
        pause(400);
        shot("paper23");
        click(from.getTextField());
        type("ain");
        key(KeyEvent.VK_ESCAPE);
        shot("paper24");
        click(findNav("History"));
        shot("paper26");

        log.close();
        SwingUtilities.invokeAndWait(frame::dispose);
        System.exit(0);
    }

    private static void enterBoth(AutocompleteField from, AutocompleteField to, String a, String b) throws Exception {
        click(from.getTextField());
        type(a);
        key(KeyEvent.VK_ESCAPE);
        click(to.getTextField());
        type(b);
        key(KeyEvent.VK_ESCAPE);
        click(findButtonStarting("Find Best Route"));
    }

    /** Types a prefix in each field and accepts the highlighted suggestion with Enter. */
    private static void pickBoth(AutocompleteField from, AutocompleteField to, String a, String b) throws Exception {
        click(from.getTextField());
        type(a);
        key(KeyEvent.VK_ENTER);
        type(b);
        key(KeyEvent.VK_ENTER);
        pause(600);
    }

    private static AbstractButton findSwitch(String accessibleName) {
        for (Component c : all(frame.getContentPane())) {
            if (c instanceof AbstractButton && accessibleName.equals(
                    ((AbstractButton) c).getAccessibleContext().getAccessibleName())) {
                return (AbstractButton) c;
            }
        }
        throw new IllegalStateException("No visible switch '" + accessibleName + "'");
    }

    private static void wheelOverContent(int notches) throws Exception {
        AtomicReference<Point> p = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> {
            Point origin = frame.getContentPane().getLocationOnScreen();
            p.set(new Point(origin.x + 200, origin.y + 650)); // over the directions, below the map
        });
        robot.mouseMove(p.get().x, p.get().y);
        for (int i = 0; i < notches; i++) {
            robot.mouseWheel(1);
        }
        pause(400);
    }

    private static void clickBuilding(MapCanvas map, Building target) throws Exception {
        AtomicReference<Point> hit = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> {
            long sx = 0;
            long sy = 0;
            int n = 0;
            for (int y = 0; y < map.getHeight(); y++) {
                for (int x = 0; x < map.getWidth(); x++) {
                    Building b = map.buildingNear(x, y);
                    if (b != null && b.id() == target.id()) {
                        sx += x;
                        sy += y;
                        n++;
                    }
                }
            }
            Point origin = map.getLocationOnScreen();
            hit.set(new Point(origin.x + (int) (sx / n), origin.y + (int) (sy / n)));
        });
        robot.mouseMove(hit.get().x, hit.get().y);
        robot.mousePress(InputEvent.BUTTON1_DOWN_MASK);
        robot.mouseRelease(InputEvent.BUTTON1_DOWN_MASK);
        pause(300);
    }

    // ---------------------------------------------------------------- helpers
    private static void pause(int millis) throws Exception {
        robot.waitForIdle();
        Thread.sleep(millis);
    }

    private static void click(Component component) throws Exception {
        if (component == null) {
            throw new IllegalStateException("component not found");
        }
        Point p = centreOf(component);
        robot.mouseMove(p.x, p.y);
        robot.mousePress(InputEvent.BUTTON1_DOWN_MASK);
        robot.mouseRelease(InputEvent.BUTTON1_DOWN_MASK);
        pause(250);
    }

    private static Point centreOf(Component component) throws Exception {
        AtomicReference<Point> p = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> {
            Point origin = component.getLocationOnScreen();
            p.set(new Point(origin.x + component.getWidth() / 2, origin.y + component.getHeight() / 2));
        });
        return p.get();
    }

    private static void key(int code) throws Exception {
        robot.keyPress(code);
        robot.keyRelease(code);
        pause(150);
    }

    private static void type(String text) throws Exception {
        for (char c : text.toCharArray()) {
            boolean upper = Character.isUpperCase(c);
            int code = KeyEvent.getExtendedKeyCodeForChar(c);
            if (upper) {
                robot.keyPress(KeyEvent.VK_SHIFT);
            }
            robot.keyPress(code);
            robot.keyRelease(code);
            if (upper) {
                robot.keyRelease(KeyEvent.VK_SHIFT);
            }
        }
        pause(400);
    }

    private static List<Component> all(Container root) {
        List<Component> list = new ArrayList<>();
        for (Component child : root.getComponents()) {
            if (!child.isShowing()) {
                continue;
            }
            list.add(child);
            if (child instanceof Container) {
                list.addAll(all((Container) child));
            }
        }
        return list;
    }

    private static AbstractButton findButton(String text) {
        for (Component c : all(frame.getContentPane())) {
            if (c instanceof AbstractButton && text.equals(((AbstractButton) c).getText())) {
                return (AbstractButton) c;
            }
        }
        throw new IllegalStateException("No visible button '" + text + "'");
    }

    private static AbstractButton findButtonStarting(String text) {
        for (Component c : all(frame.getContentPane())) {
            if (c instanceof AbstractButton && ((AbstractButton) c).getText() != null
                    && ((AbstractButton) c).getText().startsWith(text)) {
                return (AbstractButton) c;
            }
        }
        throw new IllegalStateException("No visible button starting '" + text + "'");
    }

    /** Bottom navigation items are custom components whose tooltip is their name. */
    private static Component findNav(String text) {
        for (Component c : all(frame.getContentPane())) {
            if (c instanceof javax.swing.JComponent && !(c instanceof AbstractButton)
                    && text.equals(((javax.swing.JComponent) c).getToolTipText())) {
                return c;
            }
        }
        throw new IllegalStateException("No navigation item '" + text + "'");
    }

    private static JLabel findLabel(String text) {
        for (Component c : all(frame.getContentPane())) {
            if (c instanceof JLabel && ((JLabel) c).getText() != null && ((JLabel) c).getText().contains(text)) {
                return (JLabel) c;
            }
        }
        throw new IllegalStateException("No visible label containing '" + text + "'");
    }

    private static Component findSearchBox() {
        for (Component c : all(frame.getContentPane())) {
            if (c instanceof javax.swing.JTextField) {
                return c;
            }
        }
        throw new IllegalStateException("No visible text field");
    }

    /** Paints the whole layered pane at 2x, so pop-up lists are included. */
    private static void shot(String name) throws Exception {
        pause(350);
        File file = new File(out, name + ".png");
        SwingUtilities.invokeAndWait(() -> {
            JLayeredPane pane = frame.getLayeredPane();
            BufferedImage image = new BufferedImage(pane.getWidth() * 2, pane.getHeight() * 2,
                    BufferedImage.TYPE_INT_RGB);
            Graphics2D g = image.createGraphics();
            g.scale(2, 2);
            pane.printAll(g);
            g.dispose();
            try {
                ImageIO.write(image, "png", file);
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        });
        StringBuilder visible = new StringBuilder();
        SwingUtilities.invokeAndWait(() -> {
            for (Component c : all(frame.getLayeredPane())) {
                String t = null;
                if (c instanceof JLabel) {
                    t = ((JLabel) c).getText();
                } else if (c instanceof javax.swing.text.JTextComponent) {
                    t = "[field] " + ((javax.swing.text.JTextComponent) c).getText();
                } else if (c instanceof javax.swing.JList) {
                    javax.swing.JList<?> list = (javax.swing.JList<?>) c;
                    t = "[list] " + list.getModel().getSize() + " item(s), selected " + list.getSelectedValue();
                }
                if (t != null && !t.isBlank()) {
                    visible.append("    ").append(t.replaceAll("<[^>]+>", " ").replaceAll("\\s+", " ").trim()).append('\n');
                }
            }
        });
        log.println("== " + name + ".png");
        log.print(visible);
        log.flush();
        System.out.println("saved " + file);
    }
}

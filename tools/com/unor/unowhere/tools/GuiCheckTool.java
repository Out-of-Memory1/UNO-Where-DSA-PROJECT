package com.unor.unowhere.tools;

import com.unor.unowhere.controller.NavigationController;
import com.unor.unowhere.data.CsvCampusDataLoader;
import com.unor.unowhere.model.RoutePreference;
import com.unor.unowhere.view.AutocompleteField;
import com.unor.unowhere.view.MainFrame;
import com.unor.unowhere.view.MapCanvas;

import javax.imageio.ImageIO;
import javax.swing.AbstractButton;
import javax.swing.JLabel;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.awt.Container;
import java.awt.Point;
import java.awt.Robot;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.io.File;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Supplier;

/**
 * Development tool (not part of the application): runs the GUI checks
 * GT-08 to GT-11 on the real MainFrame with real keyboard and mouse
 * events (java.awt.Robot), prints PASS/FAIL for every step and saves a
 * screenshot after each check. Needs a display (or Xvfb).
 * It supports, but does not replace, the manual sign-off of these checks.
 *   java -cp build com.unor.unowhere.tools.GuiCheckTool <outputFolder>
 */
public final class GuiCheckTool {

    private static Robot robot;
    private static MainFrame frame;
    private static int passed;
    private static int failed;

    private GuiCheckTool() {
    }

    public static void main(String[] args) throws Exception {
        File out = new File(args.length > 0 ? args[0] : "gui_checks");
        out.mkdirs();
        NavigationController controller = new NavigationController(new CsvCampusDataLoader().load());
        SwingUtilities.invokeAndWait(() -> {
            frame = new MainFrame(controller);
            frame.setLocation(0, 0);
            frame.setVisible(true);
        });
        robot = new Robot();
        robot.setAutoDelay(40);
        pause(800);

        // ------------------------------------------------------------ GT-08
        System.out.println("GT-08 Keyboard navigation in the autocomplete suggestions");
        onEdt(() -> frame.showRoutes());
        AutocompleteField from = frame.getRouteScreen().getFromField();
        AutocompleteField to = frame.getRouteScreen().getToField();
        click(from.getTextField());
        type("main g");
        pause(400);
        shot(frame, new File(out, "GT-08a_suggestions_open.png"));
        key(KeyEvent.VK_DOWN);
        key(KeyEvent.VK_ENTER);
        pause(300);
        check("Down + Enter picks the highlighted suggestion (Main Gate)",
                () -> from.getSelectedEntry() != null && from.getSelectedEntry().name().equals("Main Gate"));
        check("focus moves on to the Destination field", () -> to.getTextField().isFocusOwner());
        type("st");
        pause(400);
        key(KeyEvent.VK_DOWN);
        key(KeyEvent.VK_DOWN);
        key(KeyEvent.VK_UP);
        key(KeyEvent.VK_ESCAPE);
        pause(200);
        check("Escape closes the list without picking anything", () -> to.getSelectedEntry() == null);
        onEdt(() -> to.clear());
        click(to.getTextField());
        type("lib");
        pause(400);
        key(KeyEvent.VK_DOWN);
        key(KeyEvent.VK_ENTER);
        pause(600);
        check("picking the destination with Enter runs the search and opens the result",
                () -> findLabel(frame.getContentPane(), "Fray Luis de Leon Library") != null
                && controller.getRecentSearches().size() == 1);
        shot(frame, new File(out, "GT-08b_result_after_enter.png"));

        // ------------------------------------------------------------ GT-09
        System.out.println("GT-09 Map zoom, drag and fit");
        onEdt(() -> frame.showMapOverview());
        pause(400);
        MapCanvas map = frame.getMapScreen().getMap();
        Point centre = centreOf(map);
        robot.mouseMove(centre.x, centre.y);
        robot.mouseWheel(-1);
        robot.mouseWheel(-1);
        pause(300);
        check("two wheel notches up zoom in (1.2 x 1.2 = 1.44)",
                () -> Math.abs(read(map, "userZoom") - 1.44) < 1e-6);
        robot.mouseMove(centre.x, centre.y);
        robot.mousePress(InputEvent.BUTTON1_DOWN_MASK);
        for (int i = 1; i <= 6; i++) {
            robot.mouseMove(centre.x + 10 * i, centre.y + 7 * i);
        }
        robot.mouseRelease(InputEvent.BUTTON1_DOWN_MASK);
        pause(300);
        check("dragging pans the map by the mouse movement (60, 42)",
                () -> Math.abs(read(map, "panX") - 60) < 1.5 && Math.abs(read(map, "panY") - 42) < 1.5);
        shot(frame, new File(out, "GT-09a_zoomed_and_dragged.png"));
        click(findButton(frame.getContentPane(), "+"));
        pause(200);
        check("the + button zooms in further", () -> read(map, "userZoom") > 1.44 + 1e-6);
        click(findButton(frame.getContentPane(), "Fit"));
        pause(300);
        check("Fit restores zoom 1.0 and removes the pan",
                () -> read(map, "userZoom") == 1.0 && read(map, "panX") == 0 && read(map, "panY") == 0);
        shot(frame, new File(out, "GT-09b_after_fit.png"));

        // ------------------------------------------------------------ GT-11
        System.out.println("GT-11 Accessibility switches with mouse and keyboard");
        onEdt(() -> {
            frame.showRoutes();
            frame.getRouteScreen().setPreference(RoutePreference.SHORTEST);
        });
        pause(300);
        AbstractButton covered = findButtonByName(frame.getContentPane(), "Covered Walkway");
        AbstractButton stairs = findButtonByName(frame.getContentPane(), "Avoid Stairs");
        click(stairs);
        pause(200);
        check("clicking Avoid Stairs turns it On and selects the stair-free preference",
                () -> stairs.isSelected() && "On".equals(stairs.getText())
                        && frame.getRouteScreen().getPreference() == RoutePreference.AVOID_STAIRS);
        check("the badge on the card shows the preference (Stair-free)",
                () -> findLabel(frame.getContentPane(), "Stair-free") != null);
        onEdt(() -> covered.requestFocusInWindow());
        pause(200);
        key(KeyEvent.VK_SPACE);
        pause(200);
        check("Space on the focused Covered Walkway switch turns it On (both preferences)",
                () -> covered.isSelected()
                        && frame.getRouteScreen().getPreference() == RoutePreference.COVERED_AVOID_STAIRS);
        key(KeyEvent.VK_SPACE);
        pause(200);
        check("Space again turns it Off", () -> !covered.isSelected());
        shot(frame, new File(out, "GT-11_switches.png"));
        onEdt(() -> frame.getRouteScreen().setPreference(RoutePreference.SHORTEST));

        // ------------------------------------------------------------ GT-10
        System.out.println("GT-10 Replaying a recent search from the History screen");
        onEdt(() -> {
            controller.planRoute("Gymnasium", "Sta. Monica Retreat House", RoutePreference.AVOID_STAIRS);
            controller.planRoute("Main Gate", "St. Joseph Hall");
            frame.getRouteScreen().setPreference(RoutePreference.SHORTEST);
            frame.showHistory();
        });
        pause(400);
        shot(frame, new File(out, "GT-10a_history.png"));
        Component stairFreeRow = findLabelContaining(frame.getContentPane(), "Stair-free");
        check("the stair-free search is listed with its preference", () -> stairFreeRow != null);
        if (stairFreeRow != null) {
            click(stairFreeRow);
            pause(600);
        }
        check("tapping it opens the result for Gymnasium -> Sta. Monica Retreat House",
                () -> findLabelContaining(frame.getContentPane(), "Gymnasium → Sta. Monica Retreat House") != null);
        check("the replayed route is the stair-free one (heading STAIR-FREE ROUTE)",
                () -> findLabelContaining(frame.getContentPane(), "STAIR-FREE ROUTE") != null);
        check("the Routes screen switches now show Avoid Stairs on",
                () -> frame.getRouteScreen().getPreference() == RoutePreference.AVOID_STAIRS);
        shot(frame, new File(out, "GT-10b_replayed_result.png"));

        System.out.println();
        System.out.println("GUI checks passed: " + passed + " failed: " + failed);
        SwingUtilities.invokeAndWait(frame::dispose);
        System.exit(failed == 0 ? 0 : 1);
    }

    // ---------------------------------------------------------------- helpers
    private static void check(String description, Supplier<Boolean> condition) throws Exception {
        AtomicReference<Boolean> ok = new AtomicReference<>(false);
        SwingUtilities.invokeAndWait(() -> ok.set(condition.get()));
        if (ok.get()) {
            passed++;
            System.out.println("  PASS " + description);
        } else {
            failed++;
            System.out.println("  FAIL " + description);
        }
    }

    private static void onEdt(Runnable action) throws Exception {
        SwingUtilities.invokeAndWait(action);
    }

    private static void pause(int millis) throws Exception {
        robot.waitForIdle();
        Thread.sleep(millis);
    }

    private static void click(Component component) throws Exception {
        Point p = centreOf(component);
        robot.mouseMove(p.x, p.y);
        robot.mousePress(InputEvent.BUTTON1_DOWN_MASK);
        robot.mouseRelease(InputEvent.BUTTON1_DOWN_MASK);
        pause(150);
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
        pause(120);
    }

    private static void type(String text) throws Exception {
        for (char c : text.toCharArray()) {
            int code = KeyEvent.getExtendedKeyCodeForChar(c);
            robot.keyPress(code);
            robot.keyRelease(code);
        }
        pause(200);
    }

    private static double read(Object target, String fieldName) {
        try {
            Field field = target.getClass().getDeclaredField(fieldName);
            field.setAccessible(true);
            return field.getDouble(target);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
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

    private static AbstractButton findButton(Container root, String text) {
        for (Component c : all(root)) {
            if (c instanceof AbstractButton && text.equals(((AbstractButton) c).getText())) {
                return (AbstractButton) c;
            }
        }
        throw new IllegalStateException("No visible button '" + text + "'");
    }

    private static AbstractButton findButtonByName(Container root, String accessibleName) {
        for (Component c : all(root)) {
            if (c instanceof AbstractButton && accessibleName.equals(
                    ((AbstractButton) c).getAccessibleContext().getAccessibleName())) {
                return (AbstractButton) c;
            }
        }
        throw new IllegalStateException("No visible button named '" + accessibleName + "'");
    }

    private static JLabel findLabel(Container root, String text) {
        for (Component c : all(root)) {
            if (c instanceof JLabel && ((JLabel) c).getText() != null && ((JLabel) c).getText().contains(text)) {
                return (JLabel) c;
            }
        }
        return null;
    }

    private static Component findLabelContaining(Container root, String text) {
        return findLabel(root, text);
    }

    /** Real screen capture of the window, so pop-up lists are included. */
    private static void shot(MainFrame target, File file) throws Exception {
        pause(250);
        AtomicReference<java.awt.Rectangle> bounds = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> bounds.set(target.getBounds()));
        BufferedImage image = robot.createScreenCapture(bounds.get());
        ImageIO.write(image, "png", file);
    }
}

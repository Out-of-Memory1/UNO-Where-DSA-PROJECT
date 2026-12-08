package com.unor.unowhere.tools;

import com.unor.unowhere.controller.NavigationController;
import com.unor.unowhere.data.CsvCampusDataLoader;
import com.unor.unowhere.model.RoutePreference;
import com.unor.unowhere.model.RouteResult;
import com.unor.unowhere.view.MainFrame;

import javax.imageio.ImageIO;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;

/**
 * Development tool (not part of the application): opens the real MainFrame,
 * drives it through each screen and saves a PNG of the window content.
 * Used to produce the screenshots in the documentation.
 * java -cp build com.unor.unowhere.tools.ScreenshotTool <outputFolder>
 */
public final class ScreenshotTool {

    private ScreenshotTool() {
    }

    public static void main(String[] args) throws Exception {
        File out = new File(args.length > 0 ? args[0] : "screenshots");
        out.mkdirs();
        NavigationController controller = new NavigationController(new CsvCampusDataLoader().load());
        MainFrame[] holder = new MainFrame[1];
        SwingUtilities.invokeAndWait(() -> {
            holder[0] = new MainFrame(controller);
            holder[0].setVisible(true);
        });
        MainFrame frame = holder[0];
        Thread.sleep(600);

        shot(frame, new File(out, "01_home.png"), () -> frame.showHome());
        shot(frame, new File(out, "02_routes_empty.png"), () -> frame.showRoutes());
        shot(frame, new File(out, "03_routes_filled.png"), () -> {
            frame.getRouteScreen().setStart(controller.entryForCode("112"));
            frame.getRouteScreen().setDestination(controller.entryForCode("108"));
        });
        shot(frame, new File(out, "04_routes_error.png"), () -> {
            frame.getRouteScreen().getFromField().setText("Hogwarts");
            frame.getRouteScreen().getToField().setText("Library");
            frame.getRouteScreen().findRoute();
        });
        shot(frame, new File(out, "05_result_library.png"), () -> {
            RouteResult r = controller.planRoute("Main Gate", "Fray Luis de Leon Library");
            frame.showResult(r);
        });
        shot(frame, new File(out, "06_result_gym_to_sta_monica.png"), () -> {
            RouteResult r = controller.planRoute("Gymnasium", "Sta. Monica Retreat House");
            frame.showResult(r);
        });
        shot(frame, new File(out, "07_directory.png"), () -> frame.showDirectory());
        shot(frame, new File(out, "08_directory_search.png"), () -> {
            frame.getDirectoryScreen().setSearchText("st");
            frame.getDirectoryScreen().select(controller.findInDirectory("St. Joseph Hall"));
        });
        shot(frame, new File(out, "09_history.png"), () -> frame.showHistory());
        shot(frame, new File(out, "10_map_overview.png"), () -> frame.showMapOverview());
        shot(frame, new File(out, "11_map_selected.png"), () -> {
            frame.getMapScreen().select(controller.getGraph().getBuilding(
                    controller.getGraph().findIdByCode("127")));
        });
        // Route preferences (Objective 3) on the surveyed data (December 2026).
        shot(frame, new File(out, "13_routes_avoid_stairs_on.png"), () -> {
            frame.showRoutes();
            frame.getRouteScreen().setStart(controller.entryForCode("110"));
            frame.getRouteScreen().setDestination(controller.entryForCode("125"));
            frame.getRouteScreen().setPreference(RoutePreference.AVOID_STAIRS);
        });
        shot(frame, new File(out, "14_routes_both_on.png"), () ->
                frame.getRouteScreen().setPreference(RoutePreference.COVERED_AVOID_STAIRS));
        shot(frame, new File(out, "15_result_gym_sta_monica_shortest.png"), () ->
                frame.showResult(controller.planRoute("Gymnasium", "Sta. Monica Retreat House", RoutePreference.SHORTEST)));
        shot(frame, new File(out, "16_result_gym_sta_monica_stair_free.png"), () ->
                frame.showResult(controller.planRoute("Gymnasium", "Sta. Monica Retreat House", RoutePreference.AVOID_STAIRS)));
        shot(frame, new File(out, "17_result_gym_tennis_least_exposed.png"), () ->
                frame.showResult(controller.planRoute("Gymnasium", "Tennis Court", RoutePreference.COVERED)));
        shot(frame, new File(out, "18_result_auditorium_gym_fully_covered.png"), () ->
                frame.showResult(controller.planRoute("Auditorium", "Gymnasium", RoutePreference.COVERED)));
        shot(frame, new File(out, "19_routes_no_stair_free_route.png"), () -> {
            frame.showRoutes();
            frame.getRouteScreen().setStart(controller.entryForCode("112"));
            frame.getRouteScreen().setDestination(controller.entryForCode("108"));
            frame.getRouteScreen().setPreference(RoutePreference.AVOID_STAIRS);
            frame.getRouteScreen().findRoute();
        });
        shot(frame, new File(out, "20_history_with_preferences.png"), () -> frame.showHistory());
        shot(frame, new File(out, "21_map_walkway_styles.png"), () -> frame.showMapOverview());
        controller.clearHistory();
        shot(frame, new File(out, "12_history_empty.png"), () -> frame.showHistory());
        SwingUtilities.invokeAndWait(frame::dispose);
        System.exit(0);
    }

    private static void shot(MainFrame frame, File file, Runnable action) throws Exception {
        SwingUtilities.invokeAndWait(action);
        Thread.sleep(400);
        SwingUtilities.invokeAndWait(() -> {
            Component content = frame.getContentPane();
            BufferedImage image = new BufferedImage(content.getWidth() * 2, content.getHeight() * 2,
                    BufferedImage.TYPE_INT_RGB);
            Graphics2D g = image.createGraphics();
            g.scale(2, 2);
            content.printAll(g);
            g.dispose();
            try {
                ImageIO.write(image, "png", file);
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        });
        System.out.println("saved " + file);
    }
}

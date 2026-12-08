package com.unor.unowhere;

import com.unor.unowhere.config.AppConfig;
import com.unor.unowhere.controller.NavigationController;
import com.unor.unowhere.data.CampusDataException;
import com.unor.unowhere.data.CampusDataLoader;
import com.unor.unowhere.data.CampusDataSet;
import com.unor.unowhere.data.CsvCampusDataLoader;
import com.unor.unowhere.view.ConsoleView;
import com.unor.unowhere.view.MainFrame;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import java.awt.GraphicsEnvironment;

/**
 * Entry point.
 *
 * java -cp build com.unor.unowhere.Main graphical version
 * java -cp build com.unor.unowhere.Main --console text version
 *
 * Start-up follows the Section 4.4 user flow: the CSV data is loaded into
 * the adjacency list and validated first ("Data Valid?"); only then is the
 * main menu shown. Invalid data ends with one clear message ("Error: Data
 * Load Failure") instead of an empty window.
 */
public final class Main {

    private Main() {
    }

    public static void main(String[] args) {
        boolean consoleMode = hasFlag(args, "--console");

        CampusDataSet dataSet;
        try {
            CampusDataLoader loader = new CsvCampusDataLoader();
            dataSet = loader.load();
        } catch (CampusDataException problem) {
            reportFatal("Campus data could not be loaded", problem.getMessage(), consoleMode);
            return;
        } catch (RuntimeException unexpected) {
            reportFatal("Unexpected problem while starting up",String.valueOf(unexpected.getMessage()),
                    consoleMode);
            return;
        }
        NavigationController controller = new NavigationController(dataSet);

        if (consoleMode || GraphicsEnvironment.isHeadless()) {
            if (!consoleMode) {
                System.out.println("No graphical display is available - starting the console version.");
            }
            new ConsoleView(controller).run();
            return;
        }
        SwingUtilities.invokeLater(() -> new MainFrame(controller).setVisible(true));
    }

    private static boolean hasFlag(String[] args, String flag) {
        if (args == null) {
            return false;
        }
        for (String argument : args) {
            if (flag.equalsIgnoreCase(argument)) {
                return true;
            }
        }
        return false;
    }

    private static void reportFatal(String title, String detail, boolean consoleMode) {
        System.err.println();
        System.err.println(" " + AppConfig.APP_NAME + " could not start.");
        System.err.println(" " + title + ":");
        System.err.println(" " + detail);
        if (!consoleMode && !GraphicsEnvironment.isHeadless()) {
            JOptionPane.showMessageDialog(null, title + ":\n\n" + detail,
                    AppConfig.APP_NAME + " could not start", JOptionPane.ERROR_MESSAGE);
        }
        System.exit(1);
    }
}

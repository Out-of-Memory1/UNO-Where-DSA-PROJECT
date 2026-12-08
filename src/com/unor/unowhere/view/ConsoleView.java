package com.unor.unowhere.view;

import com.unor.unowhere.config.AppConfig;
import com.unor.unowhere.controller.NavigationController;
import com.unor.unowhere.controller.SearchEntry;
import com.unor.unowhere.model.Building;
import com.unor.unowhere.model.Route;
import com.unor.unowhere.model.RoutePreference;
import com.unor.unowhere.model.RouteResult;
import com.unor.unowhere.model.RouteStep;
import com.unor.unowhere.model.SearchHistoryEntry;
import com.unor.unowhere.util.Formatting;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * Text version of the same application, used with --console or when no
 * graphical display is available. It drives the same NavigationController
 * as the window, which shows that all logic lives in the controller.
 */
public class ConsoleView {

    private final NavigationController controller;
    private final BufferedReader input =
            new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8));

    public ConsoleView(NavigationController controller) {
        this.controller = controller;
    }

    public void run() {
        System.out.println();
        System.out.println("=========================================================");
        System.out.println(" " + AppConfig.APP_NAME + " - " + AppConfig.APP_TAGLINE);
        System.out.println(" " + AppConfig.CAMPUS_NAME);
        System.out.println("=========================================================");
        System.out.println(" " + controller.getGraph().getBuildingCount() + " buildings, "
                + controller.getGraph().getEdgeCount() + " walkways loaded (offline)");
        for (String warning : controller.getDataWarnings()) {
            System.out.println(" ! " + warning);
        }
        printHelp();
        while (true) {
            System.out.print("\n> ");
            String line = readLine();
            if (line == null || line.equalsIgnoreCase("quit") || line.equalsIgnoreCase("exit")) {
                System.out.println("Goodbye.");
                return;
            }
            String command = line.trim();
            String lower = command.toLowerCase();
            if (command.isEmpty()) {
                continue;
            }
            if (lower.equals("help")) {
                printHelp();
            } else if (lower.equals("route")) {
                planRouteInteractively();
            } else if (lower.equals("directory")) {
                printBuildings(controller.getSortedDirectory());
            } else if (lower.startsWith("find ")) {
                printBuildings(controller.searchDirectory(command.substring(5)));
            } else if (lower.startsWith("suggest ")) {
                printSuggestions(command.substring(8));
            } else if (lower.equals("history")) {
                printHistory();
            } else {
                System.out.println("Unknown command. Type 'help' to see the options.");
            }
        }
    }

    private void printHelp() {
        System.out.println();
        System.out.println(" route plan a route (optionally stair-free or covered)");
        System.out.println(" directory list every building A to Z (merge sort)");
        System.out.println(" find <prefix> buildings whose name starts with <prefix> (binary search)");
        System.out.println(" suggest <text> autocomplete suggestions (trie)");
        System.out.println(" history recent searches, newest first (stack)");
        System.out.println(" quit close the application");
    }

    private void planRouteInteractively() {
        System.out.print("From: ");
        String from = readLine();
        System.out.print("To: ");
        String to = readLine();
        System.out.print("Avoid stairs? (y/N): ");
        boolean avoidStairs = isYes(readLine());
        System.out.print("Covered walkways? (y/N): ");
        boolean covered = isYes(readLine());
        printResult(controller.planRoute(from, to, RoutePreference.of(avoidStairs, covered)));
    }

    private static boolean isYes(String answer) {
        return answer != null && answer.trim().toLowerCase().startsWith("y");
    }

    /** Public so a caller can print one result without the interactive loop. */
    public void printResult(RouteResult result) {
        System.out.println();
        if (!result.isSuccess()) {
            System.out.println(" " + result.getMessage());
            return;
        }
        Route route = result.getRoute();
        System.out.println(" " + route.getStart().name() + " -> " + route.getDestination().name()
                + " [" + result.getPreference().label() + (result.usedFallback() ? ", least exposed" : "") + "]");
        System.out.println(" ---------------------------------------------------");
        System.out.println(" distance : " + Formatting.preciseDistance(route.getTotalDistanceMeters()));
        System.out.println(" time : " + Formatting.duration(route.getEtaSeconds()));
        System.out.println(" walkways : " + route.getSegments().size());
        System.out.println(" stairs : " + (route.isStairFree() ? "none"
                : route.getStairSegmentCount() + " walkway(s) with stairs"));
        System.out.println(" covered : " + Formatting.preciseDistance(route.getCoveredMeters()));
        if (!result.getMessage().isBlank()) {
            System.out.println(" note : " + result.getMessage());
        }
        System.out.println(" ---------------------------------------------------");
        for (RouteStep step : result.getSteps()) {
            System.out.println(" " + step.number() + ". " + step.instruction());
        }
    }

    private void printBuildings(List<Building> buildings) {
        if (buildings.isEmpty()) {
            System.out.println(" No building name starts like that.");
            return;
        }
        for (Building building : buildings) {
            System.out.printf(" %-4s %-40s %s%n", building.code(), building.name(),building.type().getLabel());
        }
    }

    private void printSuggestions(String text) {
        List<SearchEntry> matches = controller.suggest(text);
        if (matches.isEmpty()) {
            System.out.println(" Nothing matches \"" + text.trim() + "\".");
            return;
        }
        for (SearchEntry entry : matches) {
            System.out.println(" - " + entry.name() + " (" + entry.subtitle() + ")");
        }
    }

    private void printHistory() {
        List<SearchHistoryEntry> entries = controller.getRecentSearches();
        if (entries.isEmpty()) {
            System.out.println(" No recent searches yet.");
            return;
        }
        int number = 1;
        for (SearchHistoryEntry entry : entries) {
            System.out.println(" " + number++ + ". " + entry.fromName() + " -> " + entry.toName()
                    + " (" + Formatting.preciseDistance(entry.distanceMeters()) + ", "
                    + entry.preference().label() + ")");
        }
    }

    private String readLine() {
        try {
            return input.readLine();
        } catch (IOException failure) {
            return null;
        }
    }
}

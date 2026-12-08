package com.unor.unowhere.controller;

import com.unor.unowhere.algorithm.DijkstraPathfinder;
import com.unor.unowhere.algorithm.DirectionGenerator;
import com.unor.unowhere.algorithm.PathSearchResult;
import com.unor.unowhere.data.CampusDataSet;
import com.unor.unowhere.model.Building;
import com.unor.unowhere.model.MapShape;
import com.unor.unowhere.model.Route;
import com.unor.unowhere.model.RoutePreference;
import com.unor.unowhere.model.RouteResult;
import com.unor.unowhere.model.RouteStep;
import com.unor.unowhere.model.SearchHistoryEntry;
import com.unor.unowhere.structures.CampusGraph;
import com.unor.unowhere.util.Formatting;

import java.time.LocalDateTime;
import java.util.List;

/**
 * APPLICATION LOGIC (CONTROLLER) of the Model-View-Controller architecture
 * in Section 4.3.
 *
 * The view never touches the graph or the algorithms directly: it hands the
 * user's input to this class, which validates it, invokes the correct
 * algorithm and returns a result that is always safe to display. Because all
 * logic is here, the same controller drives the graphical screens, the
 * console mode and the automated tests.
 */
public class NavigationController {

    private final CampusGraph graph;
    private final List<MapShape> mapShapes;
    private final List<String> dataWarnings;
    private final SearchIndex searchIndex;
    private final CampusDirectory directory;
    private final SearchHistory history;
    private final DijkstraPathfinder pathfinder;

    public NavigationController(CampusDataSet dataSet) {
        if (dataSet == null) {
            throw new IllegalArgumentException("The controller needs campus data");
        }
        this.graph = dataSet.graph();
        this.mapShapes = dataSet.mapShapes();
        this.dataWarnings = dataSet.warnings();
        this.searchIndex = new SearchIndex(graph);
        this.directory = new CampusDirectory(graph);
        this.history = new SearchHistory();
        this.pathfinder = new DijkstraPathfinder(graph);
    }

    // ------------------------------------------------------------ route (FR-04, FR-05)
    /** Plans the shortest route from typed text (both toggles off). */
    public RouteResult planRoute(String fromText, String toText) {
        return planRoute(fromText, toText, RoutePreference.SHORTEST);
    }

    /**
     * Plans a route from typed text under a route preference. Validation happens
     * here, in one place, before anything reaches Dijkstra's algorithm (NFR-05).
     */
    public RouteResult planRoute(String fromText, String toText, RoutePreference preference) {
        boolean fromBlank = fromText == null || fromText.isBlank();
        boolean toBlank = toText == null || toText.isBlank();
        if (fromBlank && toBlank) {
            return RouteResult.failure("Choose where you are starting from and where you are going.");
        }
        if (fromBlank) {
            return RouteResult.failure("Choose a starting point.");
        }
        if (toBlank) {
            return RouteResult.failure("Choose a destination.");
        }
        SearchEntry from = searchIndex.resolve(fromText);
        if (from == null) {
            return RouteResult.failure(describeUnknown(fromText, "starting point"));
        }
        SearchEntry to = searchIndex.resolve(toText);
        if (to == null) {
            return RouteResult.failure(describeUnknown(toText, "destination"));
        }
        return planRouteBetween(from, to, preference);
    }

    /** Plans the shortest route between two already-resolved entries (picked suggestions). */
    public RouteResult planRouteBetween(SearchEntry from, SearchEntry to) {
        return planRouteBetween(from, to, RoutePreference.SHORTEST);
    }

    /**
     * Plans a route between two already-resolved entries under a route
     * preference (Objective 3). When the preference changes the route, the
     * result carries a notice comparing it with the shortest route.
     */
    public RouteResult planRouteBetween(SearchEntry from, SearchEntry to, RoutePreference preference) {
        RoutePreference rule = preference == null ? RoutePreference.SHORTEST : preference;
        if (from == null || to == null) {
            return RouteResult.failure("Choose both a starting point and a destination.", rule);
        }
        if (from.buildingId() == to.buildingId()) {
            return RouteResult.failure("You are already at " + to.name()
                    + ". Choose a different destination.", rule);
        }
        PathSearchResult search;
        PathSearchResult shortest;
        try {
            search = pathfinder.findRoute(from.buildingId(), to.buildingId(), rule);
            shortest = rule == RoutePreference.SHORTEST
                    ? search
                    : pathfinder.findRoute(from.buildingId(), to.buildingId(), RoutePreference.SHORTEST);
        } catch (RuntimeException failure) {
            // Should never happen for valid input; the user still gets a sentence.
            return RouteResult.failure("The route could not be calculated ("
                    + failure.getMessage() + ").", rule);
        }
        if (!search.isFound()) {
            return RouteResult.failure(describeNoRoute(from, to, rule, shortest.isFound()), rule);
        }
        Route route = search.route();
        List<RouteStep> steps = DirectionGenerator.generate(route);
        history.record(new SearchHistoryEntry(from.code(), from.name(), to.code(), to.name(),
                route.getTotalDistanceMeters(), LocalDateTime.now(), rule));
        String notice = describePreferenceEffect(route, shortest.route(), rule, search.usedFallback());
        return RouteResult.success(route, steps, rule, search.usedFallback(), notice);
    }

    /** Re-runs a search from the history list with the same preference (FR-06, "retrieve"). */
    public RouteResult replay(SearchHistoryEntry entry) {
        if (entry == null) {
            return RouteResult.failure("Choose a recent search first.");
        }
        SearchEntry from = searchIndex.findByCode(entry.fromCode());
        SearchEntry to = searchIndex.findByCode(entry.toCode());
        if (from == null || to == null) {
            return RouteResult.failure("That saved search refers to a building that no longer exists.");
        }
        return planRouteBetween(from, to, entry.preference());
    }

    /** Why no route was returned, in words that tell the user what to change. */
    private static String describeNoRoute(SearchEntry from, SearchEntry to, RoutePreference rule,
            boolean anyRouteExists) {
        if (!anyRouteExists) {
            return "No walkable path connects " + from.name() + " and " + to.name()
                    + " in the campus data.";
        }
        // Only Avoid Stairs can make a connected pair unreachable (Covered falls back).
        return "No stair-free route connects " + from.name() + " and " + to.name()
                + ": every route in the campus data uses stairs. Turn off Avoid Stairs to see"
                + " the shortest route.";
    }

    /** The notice shown with a successful route; empty for the shortest preference. */
    private static String describePreferenceEffect(Route route, Route shortest, RoutePreference rule,
            boolean fallback) {
        if (rule == RoutePreference.SHORTEST || shortest == null) {
            return "";
        }
        StringBuilder notice = new StringBuilder();
        if (fallback) {
            notice.append("No fully covered route exists, so this route keeps you under a roof for ")
                    .append(Formatting.preciseDistance(route.getCoveredMeters())).append(" of ")
                    .append(Formatting.preciseDistance(route.getTotalDistanceMeters())).append(". ");
        }
        double extra = route.getTotalDistanceMeters() - shortest.getTotalDistanceMeters();
        if (extra > 0.005) {
            notice.append("It is ").append(Formatting.preciseDistance(extra))
                    .append(" longer than the shortest route (")
                    .append(Formatting.preciseDistance(shortest.getTotalDistanceMeters())).append(").");
        } else {
            notice.append("The shortest route already meets this preference.");
        }
        return notice.toString().trim();
    }

    /** Distinguishes "no such building" from "you were too vague". */
    private String describeUnknown(String text, String role) {
        List<SearchEntry> matches = searchIndex.suggest(text);
        if (matches.isEmpty()) {
            return "No campus building matches \"" + text.trim()
                    + "\". Check the spelling, or start typing and pick from the suggestions.";
        }
        StringBuilder message = new StringBuilder("\"" + text.trim() + "\" matches ")
                .append(matches.size()).append(" buildings. Pick one for your ").append(role).append(": ");
        for (int i = 0; i < Math.min(3, matches.size()); i++) {
            if (i > 0) {
                message.append(", ");
            }
            message.append(matches.get(i).name());
        }
        if (matches.size() > 3) {
            message.append(", ...");
        }
        return message.append('.').toString();
    }

    // ------------------------------------------------------------ search (FR-02, Objective 2)
    public List<SearchEntry> suggest(String text) {
        return searchIndex.suggest(text);
    }

    public SearchEntry resolve(String text) {
        return searchIndex.resolve(text);
    }

    public SearchEntry entryForBuilding(Building building) {
        return building == null ? null : searchIndex.findByBuildingId(building.id());
    }

    public SearchEntry entryForCode(String code) {
        return searchIndex.findByCode(code);
    }

    // ------------------------------------------------------------ directory (FR-02, FR-03)
    public List<Building> getSortedDirectory() {
        return directory.getSortedBuildings();
    }

    public List<Building> searchDirectory(String prefix) {
        if (prefix == null || prefix.isBlank()) {
            return directory.getSortedBuildings();
        }
        return directory.findByPrefix(prefix);
    }

    public Building findInDirectory(String exactName) {
        return directory.findByName(exactName);
    }

    // ------------------------------------------------------------ history (FR-06)
    public List<SearchHistoryEntry> getRecentSearches() {
        return history.newestFirst();
    }

    public void clearHistory() {
        history.clear();
    }

    // ------------------------------------------------------------ accessors for the view
    public CampusGraph getGraph() {
        return graph;
    }

    public List<MapShape> getMapShapes() {
        return mapShapes;
    }

    public List<String> getDataWarnings() {
        return dataWarnings;
    }

    public SearchIndex getSearchIndex() {
        return searchIndex;
    }
}

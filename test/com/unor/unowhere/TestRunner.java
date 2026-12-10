package com.unor.unowhere;

import com.unor.unowhere.algorithm.BinarySearch;
import com.unor.unowhere.algorithm.DijkstraPathfinder;
import com.unor.unowhere.algorithm.DirectionGenerator;
import com.unor.unowhere.algorithm.MergeSort;
import com.unor.unowhere.algorithm.PathSearchOutcome;
import com.unor.unowhere.algorithm.PathSearchResult;
import com.unor.unowhere.algorithm.TravelTimeEstimator;
import com.unor.unowhere.config.AppConfig;
import com.unor.unowhere.controller.NavigationController;
import com.unor.unowhere.controller.SearchEntry;
import com.unor.unowhere.controller.SearchHistory;
import com.unor.unowhere.data.BuildingClassifier;
import com.unor.unowhere.data.CampusDataException;
import com.unor.unowhere.data.CampusDataSet;
import com.unor.unowhere.data.CsvCampusDataLoader;
import com.unor.unowhere.model.Building;
import com.unor.unowhere.model.BuildingType;
import com.unor.unowhere.model.Edge;
import com.unor.unowhere.model.Route;
import com.unor.unowhere.model.RoutePreference;
import com.unor.unowhere.model.RouteResult;
import com.unor.unowhere.model.RouteStep;
import com.unor.unowhere.model.SearchHistoryEntry;
import com.unor.unowhere.structures.CampusGraph;
import com.unor.unowhere.structures.MinHeap;
import com.unor.unowhere.structures.SimpleStack;
import com.unor.unowhere.structures.Trie;
import com.unor.unowhere.util.Formatting;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Automated test harness (Testing Components, Section 4.3).
 *
 * Written without an external testing library, so the project still compiles
 * with the standard javac command alone. Each test case has an identifier
 * (TC-01 ... TC-19) and a category that matches the testing plan in
 * Section 4.7 and the traceability matrix in Section 4.8.
 *
 * Run from the project folder: java -cp build com.unor.unowhere.TestRunner
 * The exit code is non-zero when any check fails.
 */
public final class TestRunner {

    private static int passed = 0;
    private static int failed = 0;
    private static final List<String> failures = new ArrayList<>();
    private static final Map<String, int[]> perCase = new LinkedHashMap<>();
    private static final Map<String, String> caseTitles = new LinkedHashMap<>();
    private static String currentCase = "";

    private TestRunner() {
    }

    public static void main(String[] args) throws Exception {
        System.out.println("==============================================================");
        System.out.println(" UNO-Where automated tests (building-to-building, with route preferences)");
        System.out.println(" Java " + System.getProperty("java.version") + " on " + System.getProperty("os.name"));
        System.out.println("==============================================================");

        // Correctness - data structures and algorithms in isolation
        tc01MinHeap();
        tc02Stack();
        tc03Trie();
        tc04MergeSort();
        tc05BinarySearch();
        tc06Graph();
        tc07Dijkstra();
        tc08Classifier();
        tc09DirectionsAndEta();
        tc10SearchHistory();
        // Invalid input
        tc11InputValidation();
        tc12InvalidDataFiles();
        // Boundary values
        tc13Boundaries();
        // Integration
        tc14RealDataset();
        tc15EndToEnd();
        // Regression
        tc16Regression();
        // Initial performance
        tc17Performance();
        // Multi-criteria routing (stair-free and covered-walkway preferences)
        tc18MultiCriteria();
        tc19PreferencesOnCampus();

        System.out.println();
        System.out.println("--------------------------------------------------------------");
        System.out.println(" Summary by test case");
        for (Map.Entry<String, int[]> entry : perCase.entrySet()) {
            int[] counts = entry.getValue();
            System.out.printf(" %-6s %-48s %3d/%-3d %s%n", entry.getKey(),caseTitles.get(entry.getKey()),
                    counts[0], counts[0] + counts[1], counts[1] == 0 ? "PASS" : "FAIL");
        }
        System.out.println("--------------------------------------------------------------");
        System.out.println(" checks passed: " + passed + " failed: " + failed);
        for (String failure : failures) {
            System.out.println(" FAILED -> " + failure);
        }
        System.out.println("==============================================================");
        if (failed > 0) {
            System.exit(1);
        }
    }

    // ============================================================ TC-01
    private static void tc01MinHeap() {
        begin("TC-01", "Correctness", "Binary min-heap priority queue");
        MinHeap heap = new MinHeap(6);
        check("a new heap is empty", heap.isEmpty());
        heap.insert(3, 30.0);
        heap.insert(1, 10.0);
        heap.insert(5, 50.0);
        heap.insert(0, 20.0);
        check("size follows inserts", heap.size() == 4);
        check("contains reports membership", heap.contains(5) && !heap.contains(2));
        check("keyOf returns the stored key", heap.keyOf(3) == 30.0);
        check("extractMin returns the smallest key first", heap.extractMin() == 1);
        check("extractMin returns the next smallest", heap.extractMin() == 0);
        heap.decreaseKey(5, 1.0);
        check("decreaseKey moves a vertex to the top", heap.extractMin() == 5);
        check("the last vertex comes out", heap.extractMin() == 3);
        check("the heap is empty again", heap.isEmpty());
        expectFailure("extractMin on an empty heap is refused", () -> new MinHeap(2).extractMin());
        expectFailure("inserting the same vertex twice is refused", () -> {
            MinHeap h = new MinHeap(3);
            h.insert(1, 5.0);
            h.insert(1, 7.0);
        });
        expectFailure("decreaseKey cannot raise a key", () -> {
            MinHeap h = new MinHeap(3);
            h.insert(1, 5.0);
            h.decreaseKey(1, 9.0);
        });
        expectFailure("a NaN key is refused", () -> new MinHeap(2).insert(0, Double.NaN));
        int n = 2000;
        MinHeap big = new MinHeap(n);
        Random random = new Random(42);
        double[] keys = new double[n];
        for (int i = 0; i < n; i++) {
            keys[i] = random.nextDouble() * 1000;
            big.insert(i, keys[i]);
        }
        boolean sorted = true;
        double previous = Double.NEGATIVE_INFINITY;
        for (int i = 0; i < n; i++) {
            double current = keys[big.extractMin()];
            sorted &= current >= previous;
            previous = current;
        }
        check("2,000 random keys are extracted in ascending order", sorted);
    }

    // ============================================================ TC-02
    private static void tc02Stack() {
        begin("TC-02", "Correctness", "Stack (LIFO)");
        SimpleStack<String> stack = new SimpleStack<>(2);
        check("a new stack is empty", stack.isEmpty());
        stack.push("a");
        stack.push("b");
        stack.push("c"); // forces the array to grow past its capacity of 2
        check("peek shows the newest item", "c".equals(stack.peek()));
        check("items are popped in reverse order", "c".equals(stack.pop()) && "b".equals(stack.pop()));
        check("size is correct after pops", stack.size() == 1);
        stack.pop();
        check("the stack is empty after popping everything", stack.isEmpty());
        expectFailure("popping an empty stack is refused", () -> new SimpleStack<String>().pop());
        expectFailure("peeking into an empty stack is refused", () -> new SimpleStack<String>().peek());
    }

    // ============================================================ TC-03
    private static void tc03Trie() {
        begin("TC-03", "Correctness", "Prefix tree (trie)");
        Trie trie = new Trie();
        trie.insert("Fray Luis de Leon Library", 1);
        trie.insert("Library", 1);
        trie.insert("Main Gate", 2);
        trie.insert("Mini Gym", 3);
        check("a prefix finds the right entry", trie.findByPrefix("libr", 5).contains(1));
        check("a shared prefix finds both entries", trie.findByPrefix("m", 5).size() == 2);
        check("search is case-insensitive", trie.findByPrefix("MAIN", 5).contains(2));
        check("an entry indexed twice appears once",
                Collections.frequency(trie.findByPrefix("l", 5), 1) == 1);
        check("an unknown prefix returns nothing", trie.findByPrefix("zzz", 5).isEmpty());
        check("an empty prefix returns nothing", trie.findByPrefix("", 5).isEmpty());
        check("a null prefix returns nothing", trie.findByPrefix(null, 5).isEmpty());
        check("the limit is respected", trie.findByPrefix("m", 1).size() == 1);
        check("exact lookup works", trie.findExact("mini gym").contains(3));
        check("exact lookup rejects a partial key", trie.findExact("mini").isEmpty());
        trie.insert(" Extra Spaces ", 4);
        check("extra whitespace is normalised", trie.findByPrefix("extra spaces",5).contains(4));
        expectFailure("a negative entry id is refused", () -> new Trie().insert("x", -1));
    }

    // ============================================================ TC-04
    private static void tc04MergeSort() {
        begin("TC-04", "Correctness", "Merge sort (alphabetical directory)");
        Comparator<String> natural = Comparator.naturalOrder();
        check("an empty list stays empty", MergeSort.sort(new ArrayList<String>(),natural).isEmpty());
        check("a single element is unchanged", MergeSort.sort(List.of("x"),natural).equals(List.of("x")));
        check("a reversed list is sorted",
                MergeSort.sort(List.of("d", "c", "b", "a"), natural).equals(List.of("a", "b","c", "d")));
        check("an already sorted list stays sorted",
                MergeSort.sort(List.of("a", "b", "c"), natural).equals(List.of("a", "b", "c")));
        List<String> original = new ArrayList<>(List.of("b", "a"));
        MergeSort.sort(original, natural);
        check("the input list is not modified", original.equals(List.of("b", "a")));
        // Stability: equal keys keep their original order.
        List<String[]> pairs = List.of(new String[] {"k", "1"}, new String[] {"a", "x"},
                new String[] {"k", "2"}, new String[] {"k", "3"});
        List<String[]> stable = MergeSort.sort(pairs, Comparator.comparing((String[] p) -> p[0]));
        check("the sort is stable for equal keys", stable.get(1)[1].equals("1")
                && stable.get(2)[1].equals("2") && stable.get(3)[1].equals("3"));
        Random random = new Random(7);
        List<Integer> numbers = new ArrayList<>();
        for (int i = 0; i < 1000; i++) {
            numbers.add(random.nextInt(500));
        }
        List<Integer> expected = new ArrayList<>(numbers);
        Collections.sort(expected);
        check("1,000 random values match the library sort", MergeSort.sort(numbers,Integer::compare).equals(expected));
        expectFailure("a null list is refused", () -> MergeSort.sort(null, natural));
        expectFailure("a list containing null is refused",
                () -> MergeSort.sort(java.util.Arrays.asList("a", null), natural));
    }

    // ============================================================ TC-05
    private static void tc05BinarySearch() {
        begin("TC-05", "Correctness", "Binary search (directory look-up)");
        List<String> sorted = List.of("agriculture building", "main gate", "mini gym", "st.augustine hall",
                "st. joseph hall", "sta. monica retreat house");
        check("an existing name is found", BinarySearch.findExact(sorted, "Main Gate", s -> s) == 1);
        check("search ignores case and outer spaces", BinarySearch.findExact(sorted, " MINI GYM ", s -> s) == 2);
        check("a missing name returns -1", BinarySearch.findExact(sorted, "Clinic", s -> s) == -1);
        check("the first element is found", BinarySearch.findExact(sorted, "agriculture building", s -> s) == 0);
        check("the last element is found", BinarySearch.findExact(sorted, "sta. monica retreat house", s -> s) == 5);
        int[] st = BinarySearch.prefixRange(sorted, "st", s -> s);
        check("prefix 'st' covers the three St./Sta. names", st[0] == 3 && st[1] == 6);
        int[] m = BinarySearch.prefixRange(sorted, "m", s -> s);
        check("prefix 'm' covers Main Gate and Mini Gym", m[0] == 1 && m[1] == 3);
        int[] none = BinarySearch.prefixRange(sorted, "zz", s -> s);
        check("an unmatched prefix gives an empty range", none[0] == none[1]);
        int[] blank = BinarySearch.prefixRange(sorted, " ", s -> s);
        check("a blank prefix matches nothing", blank[0] == blank[1]);
        check("an empty list returns -1", BinarySearch.findExact(List.<String>of(), "x", s -> s) == -1);
        check("a null target returns -1", BinarySearch.findExact(sorted, null, s -> s) == -1);
    }

    // ============================================================ TC-06
    private static void tc06Graph() {
        begin("TC-06", "Correctness", "Weighted undirected graph (adjacency list)");
        CampusGraph graph = new CampusGraph();
        int a = graph.addBuilding("1", "Alpha Hall", BuildingType.ACADEMIC, 0, 0, false);
        int b = graph.addBuilding("2", "Bravo Hall", BuildingType.ACADEMIC, 30, 0, false);
        graph.addBuilding("3", "Charlie Hall", BuildingType.ACADEMIC, 60, 0, false);
        check("ids are handed out in order", a == 0 && b == 1);
        check("code lookup ignores case and spaces", graph.findIdByCode(" 2 ") == 1);
        check("name lookup ignores case", graph.findIdByName("bravo hall") == 1);
        check("an unknown code returns -1", graph.findIdByCode("99") == -1);
        graph.addEdge(a, b, 30, "east", "west");
        check("both endpoints see the walkway",
                graph.getNeighbors(a).size() == 1 && graph.getNeighbors(b).size() == 1);
        check("the same Edge object is shared by both endpoints",
                graph.getNeighbors(a).get(0) == graph.getNeighbors(b).get(0));
        check("each walkway is counted once", graph.getEdgeCount() == 1);
        check("a shorter duplicate replaces the original",
                graph.addEdge(a, b, 20, "", "") && graph.findEdge(a, b).distanceMeters() == 20);
        check("a longer duplicate is ignored", !graph.addEdge(a, b, 99, "", "") && graph.getEdgeCount() == 1);
        Edge edge = graph.findEdge(a, b);
        check("otherEnd crosses the walkway from either side", edge.otherEnd(a) == b && edge.otherEnd(b) == a);
        expectFailure("a duplicate building code is refused",
                () -> graph.addBuilding("1", "Another", BuildingType.ACADEMIC, 1, 1, false));
        expectFailure("a duplicate building name is refused",
                () -> graph.addBuilding("9", "alpha hall", BuildingType.ACADEMIC, 1, 1, false));
        expectFailure("a walkway to itself is refused", () -> graph.addEdge(a, a, 5, "", ""));
        expectFailure("a negative distance is refused", () -> graph.addEdge(a, 2, -5, "", ""));
        expectFailure("a zero distance is refused", () -> graph.addEdge(a, 2, 0, "", ""));
        expectFailure("an out-of-range vertex is refused", () -> graph.getNeighbors(99));
        expectFailure("an empty building name is refused",
                () -> graph.addBuilding("8", " ", BuildingType.GATE, 0, 0, false));
        expectFailure("Edge records cannot be built with equal endpoints", () -> new Edge(1, 1,5, "", ""));
        CampusGraph pair = new CampusGraph();
        int p = pair.addBuilding("P", "Papa Hall", BuildingType.ACADEMIC, 0, 0, false);
        int q = pair.addBuilding("Q", "Quebec Hall", BuildingType.ACADEMIC, 10, 0, false);
        pair.addEdge(p, q, 20, "stairs", "stairs", true, false);
        Edge stairway = pair.findEdge(p, q);
        check("an Edge stores its stair and covered attributes", stairway.hasStairs() && !stairway.isCovered());
        check("a longer stair-free walkway between the same buildings is kept as an alternative",
                pair.addEdge(p, q, 35, "ramp", "ramp", false, false) && pair.getEdgeCount() == 2
                && pair.getNeighbors(p).size() == 2);
        check("a walkway that is longer and no more accessible is ignored",
                !pair.addEdge(p, q, 40, "", "", true, false) && pair.getEdgeCount() == 2);
        check("findEdge returns the shortest of parallel walkways", pair.findEdge(p, q).distanceMeters() == 20);
    }

    // ============================================================ TC-07
    /**
     * Verification graph with two competing routes, so the shortest one must be chosen:
     * S --10-- M --10-- D (20 m)
     * S --5--- T --5--- D (10 m) <- shortest
     * S --40-- C --40-- D (80 m)
     * ISO is isolated.
     */
    private static CampusGraph verificationGraph() {
        CampusGraph g = new CampusGraph();
        g.addBuilding("S", "Start", BuildingType.GATE, 0, 0, false); // 0
        g.addBuilding("M", "Middle", BuildingType.ACADEMIC, 10, 0, false); // 1
        g.addBuilding("D", "Destination", BuildingType.ACADEMIC, 20, 0, false); // 2
        g.addBuilding("T", "Terrace", BuildingType.ACADEMIC, 10, 5, false); // 3
        g.addBuilding("C", "Court", BuildingType.SPORTS, 10, 40, false); // 4
        g.addBuilding("ISO", "Isolated Shed", BuildingType.ACADEMIC, 99, 99, false); // 5
        g.addEdge(0, 1, 10, "S to M", "M to S");
        g.addEdge(1, 2, 10, "M to D", "D to M");
        g.addEdge(0, 3, 5, "S to T", "T to S");
        g.addEdge(3, 2, 5, "T to D", "D to T");
        g.addEdge(0, 4, 40, "S to C", "C to S");
        g.addEdge(4, 2, 40, "C to D", "D to C");
        return g;
    }

    private static void tc07Dijkstra() {
        begin("TC-07", "Correctness", "Dijkstra's algorithm with min-heap");
        CampusGraph graph = verificationGraph();
        DijkstraPathfinder finder = new DijkstraPathfinder(graph);
        PathSearchResult best = finder.findRoute(0, 2);
        check("a route is found", best.outcome() == PathSearchOutcome.FOUND);
        check("the 10 m route through T is chosen over 20 m and 80 m",
                best.route().getTotalDistanceMeters() == 10.0);
        check("the route has three stops in start-to-destination order",
                best.route().getStops().size() == 3 && best.route().getStart().code().equals("S")
                && best.route().getStops().get(1).code().equals("T")
                && best.route().getDestination().code().equals("D"));
        check("the reverse search returns the same distance", finder.findRoute(2,0).route().getTotalDistanceMeters() == 10.0);
        PathSearchResult same = finder.findRoute(2, 2);
        check("the same start and destination give a zero-length route",
                same.isFound() && same.route().isTrivial() && same.route().getTotalDistanceMeters() == 0);
        PathSearchResult isolated = finder.findRoute(0, 5);
        check("an isolated building is reported UNREACHABLE",
                isolated.outcome() == PathSearchOutcome.UNREACHABLE && isolated.route() == null);
        check("early exit stops before settling every vertex", best.settledVertices() < graph.getBuildingCount());
        CampusGraph direct = verificationGraph();
        direct.addEdge(0, 2, 15, "S to D", "D to S");
        PathSearchResult fewerWalkways = new DijkstraPathfinder(direct).findRoute(0, 2);
        check("a 15 m route with one walkway loses to the 10 m route with two walkways",
                fewerWalkways.route().getTotalDistanceMeters() == 10.0 && fewerWalkways.route().getSegments().size() == 2);
        // Equal-cost routes: A --5-- B --5-- D and A --4-- C --6-- D are both 10 m.
        CampusGraph tie = new CampusGraph();
        tie.addBuilding("A", "Alpha", BuildingType.GATE, 0, 0, false);
        tie.addBuilding("B", "Bravo", BuildingType.ACADEMIC, 5, 5, false);
        tie.addBuilding("C", "Charlie", BuildingType.ACADEMIC, 5, -5, false);
        tie.addBuilding("D", "Delta", BuildingType.ACADEMIC, 10, 0, false);
        tie.addEdge(0, 1, 5, "A to B", "B to A");
        tie.addEdge(1, 3, 5, "B to D", "D to B");
        tie.addEdge(0, 2, 4, "A to C", "C to A");
        tie.addEdge(2, 3, 6, "C to D", "D to C");
        DijkstraPathfinder tieFinder = new DijkstraPathfinder(tie);
        Route firstTie = tieFinder.findRoute(0, 3).route();
        String middle = firstTie.getStops().get(1).code();
        check("with two equal 10 m routes, a 10 m route through B or C is returned",
                firstTie.getTotalDistanceMeters() == 10.0 && firstTie.getStops().size() == 3
                && (middle.equals("B") || middle.equals("C")));
        check("repeating the search with equal routes returns the same route",
                tieFinder.findRoute(0, 3).route().getStops().get(1).code().equals(middle));
        // A campus with a single walkway.
        CampusGraph single = new CampusGraph();
        single.addBuilding("X", "Xavier Hall", BuildingType.ACADEMIC, 0, 0, false);
        single.addBuilding("Y", "Yuchengco Hall", BuildingType.ACADEMIC, 10, 0, false);
        single.addEdge(0, 1, 12.5, "X to Y", "Y to X");
        PathSearchResult one = new DijkstraPathfinder(single).findRoute(0, 1);
        PathSearchResult oneBack = new DijkstraPathfinder(single).findRoute(1, 0);
        check("a graph with one walkway gives a one-walkway route in both directions",
                one.isFound() && one.route().getSegments().size() == 1 && one.route().getTotalDistanceMeters() == 12.5
                && oneBack.isFound() && oneBack.route().getStart().code().equals("Y"));
        graph.addEdge(0, 2, 7, "S to D", "D to S");
        check("a new shorter walkway changes the answer",
                new DijkstraPathfinder(graph).findRoute(0, 2).route().getTotalDistanceMeters() == 7.0);
        expectFailure("a negative vertex id is refused", () -> finder.findRoute(-1, 2));
        expectFailure("an out-of-range vertex id is refused", () -> finder.findRoute(0, 999));
        expectFailure("a pathfinder needs a graph", () -> new DijkstraPathfinder(null));
    }

    // ============================================================ TC-08
    private static void tc08Classifier() {
        begin("TC-08", "Correctness", "Automatic building classification");
        Object[][] expected = {
            {"Main Gate", BuildingType.GATE}, {"Sports Office", BuildingType.ADMINISTRATIVE},
            {"UNORSSGO Office", BuildingType.ADMINISTRATIVE}, {"Earth Chapel",BuildingType.RELIGIOUS},
            {"OAR Convent", BuildingType.RELIGIOUS}, {"Oratory of St. Nicholas of Tolentine",BuildingType.RELIGIOUS},
            {"Sta. Monica Retreat House", BuildingType.RELIGIOUS},
            {"University and Highschool Canteen", BuildingType.SERVICE},
            {"Gymnasium", BuildingType.SPORTS}, {"Mini Gym", BuildingType.SPORTS},
            {"Covered Court", BuildingType.SPORTS}, {"Tennis Court", BuildingType.SPORTS},
            {"Track and Football Field", BuildingType.SPORTS}, {"University Pool",BuildingType.SPORTS},
            {"Auditorium", BuildingType.EVENT_VENUE}, {"Amphitheatre",BuildingType.EVENT_VENUE},
            {"Park 1606", BuildingType.OPEN_SPACE}, {"University Park",BuildingType.OPEN_SPACE},
            {"Green Heart Heritage Park", BuildingType.OPEN_SPACE},
            {"Fray Luis de Leon Library", BuildingType.ACADEMIC},
            {"Engineering Laboratories", BuildingType.ACADEMIC},
            {"Integrated School Building", BuildingType.ACADEMIC}, {"St. Joseph Hall",BuildingType.ACADEMIC},
        };
        int correct = 0;
        for (Object[] row : expected) {
            if (BuildingClassifier.classify((String) row[0]) == row[1]) {
                correct++;
            } else {
                System.out.println(" misclassified: " + row[0] + " -> " + BuildingClassifier.classify((String) row[0]));
            }
        }
        check(correct + " of " + expected.length + " sample names are classified as expected",correct == expected.length);
        check("'park' does not match inside 'parking'",
                BuildingClassifier.classify("Faculty Parking Building") == BuildingType.ACADEMIC);
        check("an unrecognised name defaults to ACADEMIC", BuildingClassifier.classify("Xyz") == BuildingType.ACADEMIC);
        check("classification ignores case", BuildingClassifier.classify("MAIN GATE") == BuildingType.GATE);
        expectFailure("a blank name cannot be classified", () -> BuildingClassifier.classify(" "));
    }

    // ============================================================ TC-09
    private static void tc09DirectionsAndEta() {
        begin("TC-09", "Correctness", "Turn-by-turn directions and ETA");
        CampusGraph graph = verificationGraph();
        DijkstraPathfinder finder = new DijkstraPathfinder(graph);
        Route forward = finder.findRoute(0, 2).route();
        List<RouteStep> steps = DirectionGenerator.generate(forward);
        check("one step per walkway plus an arrival step", steps.size() == forward.getSegments().size() + 1);
        check("walking source -> target uses the forward text",steps.get(0).instruction().contains("S to T"));
        Route backward = finder.findRoute(2, 0).route();
        List<RouteStep> back = DirectionGenerator.generate(backward);
        check("walking target -> source uses the reverse text",
                back.get(0).instruction().contains("D to T") && back.get(1).instruction().contains("T to S"));
        check("each step names its landmark building",steps.get(0).landmark().equals("Terrace"));
        check("step numbers run 1, 2, 3", steps.get(0).number() == 1 && steps.get(2).number() == 3);
        check("the last step announces arrival", steps.get(steps.size() -1).instruction().contains("arrived"));
        check("the cumulative distance ends at the route total",
                Math.abs(steps.get(steps.size() - 1).cumulativeMeters() -forward.getTotalDistanceMeters()) < 1e-9);
        List<RouteStep> trivial = DirectionGenerator.generate(finder.findRoute(1, 1).route());
        check("a zero-length route still gives one readable line",
                trivial.size() == 1 && trivial.get(0).instruction().contains("already"));
        check("a missing direction text falls back to a generic instruction",DirectionGenerator.generate(
                new Route(List.of(graph.getBuilding(0), graph.getBuilding(1)),
                List.of(new Edge(0, 1, 10, "", "")))).get(0).instruction().contains("Walk to Middle"));
        expectFailure("directions for a null route are refused", () -> DirectionGenerator.generate(null));
        check("130 m at 1.30 m/s takes 100 seconds",Math.abs(TravelTimeEstimator.estimateSeconds(130) - 100) < 1e-9);
        check("zero distance takes zero time", TravelTimeEstimator.estimateSeconds(0) == 0);
        check("a route's ETA equals distance / walking speed",
                Math.abs(forward.getEtaSeconds() - 10 / AppConfig.WALKING_SPEED_MPS) < 1e-9);
        check("arrival time is departure + ETA",
                Formatting.arrivalTime(LocalTime.of(10, 0), 125).equals("10:02 AM"));
        expectFailure("a negative distance is refused", () -> TravelTimeEstimator.estimateSeconds(-1));
        expectFailure("a route with mismatched stops and walkways is refused",
                () -> new Route(List.of(graph.getBuilding(0), graph.getBuilding(1)), List.of()));
    }

    // ============================================================ TC-10
    private static SearchHistoryEntry trip(String from, String to) {
        return new SearchHistoryEntry(from, "B" + from, to, "B" + to, 1.0, LocalDateTime.now());
    }

    private static void tc10SearchHistory() {
        begin("TC-10", "Correctness", "Search history on a stack");
        SearchHistory history = new SearchHistory(3);
        check("a new history is empty", history.isEmpty() && history.mostRecent() == null);
        history.record(trip("1", "2"));
        history.record(trip("1", "3"));
        history.record(trip("2", "3"));
        List<SearchHistoryEntry> list = history.newestFirst();
        check("the newest search is listed first", list.get(0).toCode().equals("3") && list.get(0).fromCode().equals("2"));
        check("viewing the history does not erase it", history.size() == 3 && history.newestFirst().size() == 3);
        history.record(trip("3", "1"));
        check("the oldest search is dropped at capacity", history.size() == 3
                && history.newestFirst().stream().noneMatch(e -> e.fromCode().equals("1") && e.toCode().equals("2")));
        history.record(trip("1", "3"));
        list = history.newestFirst();
        check("repeating a trip moves it to the top without duplicating it",
                list.get(0).sameTripAs(trip("1", "3")) && list.size() == 3
                && list.stream().filter(e -> e.sameTripAs(trip("1", "3"))).count() == 1);
        history.clear();
        check("clear empties the history", history.isEmpty());
        expectFailure("a null entry is refused", () -> new SearchHistory().record(null));
        expectFailure("a capacity below 1 is refused", () -> new SearchHistory(0));
    }

    // ============================================================ TC-11
    private static void tc11InputValidation() {
        begin("TC-11", "Invalid input", "Route request validation");
        NavigationController c = new NavigationController(loadCampus());
        check("two blank fields are rejected with a message",
                failsWith(c.planRoute("", " "), "starting from and where you are going"));
        check("a blank start is rejected", failsWith(c.planRoute(null, "Main Gate"), "starting point"));
        check("a blank destination is rejected", failsWith(c.planRoute("Main Gate", ""),"destination"));
        RouteResult unknown = c.planRoute("Hogwarts", "Main Gate");
        check("an unknown building is rejected and named in the message", failsWith(unknown,"Hogwarts"));
        RouteResult ambiguous = c.planRoute("gym", "Main Gate");
        check("ambiguous text lists the candidates", failsWith(ambiguous, "Mini Gym") && ambiguous.getMessage().contains("Gymnasium"));
        check("the same start and destination is explained, not routed",
                failsWith(c.planRoute("Main Gate", "112"), "already at"));
        check("planRouteBetween with null entries is rejected", !c.planRouteBetween(null,null).isSuccess());
        check("a failed request is not added to the history", c.getRecentSearches().isEmpty());
        check("a building code works like a name", c.planRoute("112", "108").isSuccess());
        check("case and extra spaces are tolerated", c.planRoute(" MAIN gate ", "fray luis de leon library").isSuccess());
        check("a unique prefix is accepted", c.planRoute("Main G", "Oratory").isSuccess());
        check("autocomplete on blank or null text returns nothing", c.suggest("").isEmpty() && c.suggest(null).isEmpty());
        check("a directory search with no match returns an empty list",c.searchDirectory("zzz").isEmpty());
        check("replaying a null history entry is rejected", !c.replay(null).isSuccess());
        expectFailure("a controller without data is refused", () -> new NavigationController(null));
    }

    // ============================================================ TC-12
    private static void tc12InvalidDataFiles() throws IOException {
        begin("TC-12", "Invalid input", "Invalid and incomplete data files");
        String locations = "101,Alpha Hall,0,0,LABELLED\n102,Bravo Hall,10,0,LABELLED\n103,Charlie Hall,20,0,ESTIMATED\n";
        String paths = "Alpha Hall,Bravo Hall,10,go east,go west,false,false\nBravo Hall,Charlie Hall,10.5 m,go east,go west,false,false\n";
        CampusDataSet ok = loadFrom(locations, paths, "BUILDING,RECT,0 0 5 5\n");
        check("a small valid data set loads", ok.graph().getBuildingCount() == 3 && ok.graph().getEdgeCount() == 2
                && ok.warnings().isEmpty());
        check("a distance written as '10.5 m' is accepted", ok.graph().findEdge(1,2).distanceMeters() == 10.5);
        check("has_stairs and is_covered are read from the file",
                !ok.graph().findEdge(0, 1).hasStairs() && !ok.graph().findEdge(1, 2).isCovered());
        CampusDataSet flagged = loadFrom(locations,
                "Alpha Hall,Bravo Hall,10,a,b,TRUE,no\nBravo Hall,Charlie Hall,10,a,b,0,Yes\n", null);
        check("true/false, yes/no and 1/0 are accepted in any letter case",
                flagged.graph().findEdge(0, 1).hasStairs() && !flagged.graph().findEdge(0, 1).isCovered()
                && !flagged.graph().findEdge(1, 2).hasStairs() && flagged.graph().findEdge(1, 2).isCovered());
        expectDataError("a has_stairs value that is not true or false",
                () -> loadFrom(locations, "Alpha Hall,Bravo Hall,10,a,b,maybe,false\n", null));
        expectDataError("an empty is_covered cell",
                () -> loadFrom(locations, "Alpha Hall,Bravo Hall,10,a,b,false,\n", null));
        expectDataError("an old five-column walkway row without the stair and covered columns",
                () -> loadFrom(locations, "Alpha Hall,Bravo Hall,10,a,b\n", null));
        check("a walkway can name a building by code", loadFrom(locations,
                "101,102,10,a,b,false,false\n102,103,10,a,b,false,false\n", null).graph().getEdgeCount() == 2);
        expectDataError("a missing data folder", () -> new CsvCampusDataLoader(new File("no-such-folder")).load());
        expectDataError("an unknown building in paths.csv", () -> loadFrom(locations, "Alpha Hall,Clinic,10,a,b,false,false\n", null));
        expectDataError("a non-numeric distance", () -> loadFrom(locations, "Alpha Hall,Bravo Hall,ten,a,b,false,false\n", null));
        expectDataError("a negative distance", () -> loadFrom(locations, "Alpha Hall,Bravo Hall,-4,a,b,false,false\n", null));
        expectDataError("a row with too few columns", () -> loadFrom(locations, "Alpha Hall,Bravo Hall,10\n", null));
        expectDataError("a duplicate building code",
                () -> loadFrom(locations + "101,Delta Hall,5,5,LABELLED\n", paths, null));
        expectDataError("a duplicate building name",
                () -> loadFrom(locations + "104,alpha hall,5,5,LABELLED\n", paths, null));
        expectDataError("an invalid position_source", () -> loadFrom("101,Alpha Hall,0,0,MAYBE\n", paths, null));
        expectDataError("a non-numeric coordinate", () -> loadFrom("101,Alpha Hall,x,0,LABELLED\n", paths, null));
        expectDataError("an empty locations file", () -> loadFrom("# only a comment\n", paths,null));
        expectDataError("a malformed map shape", () -> loadFrom(locations, paths,"BUILDING,RECT,1 2 3\n"));
        CampusDataSet warned = loadFrom(locations + "104,Delta Hall,30,0,LABELLED\n",
                paths + "Alpha Hall,Alpha Hall,5,a,b,false,false\nAlpha Hall,Bravo Hall,15,a,b,false,false\nBravo Hall,Charlie Hall,12,,,false,false\n", null);
        String all = String.join(" | ", warned.warnings());
        check("a walkway to itself becomes a warning", all.contains("to itself"));
        check("a longer duplicate walkway becomes a warning", all.contains("already connected"));
        check("a building without walkways becomes a warning", all.contains("Delta Hall"));
        check("missing direction text becomes a warning", all.contains("no direction text"));
        check("a missing map layout file becomes a warning", all.contains("map_layout.csv"));
    }

    // ============================================================ TC-13
    private static void tc13Boundaries() throws IOException {
        begin("TC-13", "Boundary", "Boundary values and limits");
        String locations = "1,Alpha Hall,0,0,LABELLED\n2,Bravo Hall,10,0,LABELLED\n";
        check("the minimum distance 0.5 m is accepted",
                loadFrom(locations, "Alpha Hall,Bravo Hall,0.5,a,b,false,false\n",null).graph().getEdgeCount() == 1);
        expectDataError("0.49 m (just below the minimum)", () -> loadFrom(locations, "Alpha Hall,Bravo Hall,0.49,a,b,false,false\n", null));
        check("the maximum distance 5,000 m is accepted",
                loadFrom(locations, "Alpha Hall,Bravo Hall,5000,a,b,false,false\n",null).graph().getEdgeCount() == 1);
        expectDataError("5,000.01 m (just above the maximum)",
                () -> loadFrom(locations, "Alpha Hall,Bravo Hall,5000.01,a,b,false,false\n", null));
        check("a heap of capacity 0 is valid and empty", new MinHeap(0).isEmpty());
        SimpleStack<Integer> stack = new SimpleStack<>();
        for (int i = 0; i < 17; i++) {
            stack.push(i); // the 17th push crosses the default capacity of 16
        }
        check("the stack grows past its default capacity of 16", stack.size() == 17 && stack.peek() == 16);
        SearchHistory history = new SearchHistory();
        for (int i = 0; i < AppConfig.MAX_HISTORY; i++) {
            history.record(trip("A", String.valueOf(i)));
        }
        check("exactly MAX_HISTORY (10) searches are all kept", history.size() == AppConfig.MAX_HISTORY);
        history.record(trip("A", "extra"));
        check("the 11th search pushes out the oldest", history.size() == AppConfig.MAX_HISTORY
                && history.newestFirst().get(AppConfig.MAX_HISTORY - 1).toCode().equals("1"));

        NavigationController c = new NavigationController(loadCampus());
        check("suggestions never exceed MAX_SUGGESTIONS (8)", c.suggest("s").size() <= AppConfig.MAX_SUGGESTIONS);
        check("a one-letter prefix already returns suggestions", !c.suggest("o").isEmpty());
        RouteResult longest = c.planRoute("Integrated School Building", "Gymnasium");
        check("the longest shortest route is 645.52 m over 12 walkways", longest.isSuccess()
                && Math.abs(longest.getRoute().getTotalDistanceMeters() - 645.52) < 0.005
                && longest.getRoute().getSegments().size() == 12);
        RouteResult shortestHop = c.planRoute("Green Heart Heritage Park", "Earth Chapel");
        check("the shortest walkway (10.00 m) is a one-step route", shortestHop.isSuccess()
                && shortestHop.getRoute().getTotalDistanceMeters() == 10.0 && shortestHop.getSteps().size() == 2);
        List<Building> directory = c.getSortedDirectory();
        check("binary search finds the first directory entry",
                c.findInDirectory(directory.get(0).name()) == directory.get(0));
        check("binary search finds the last directory entry",
                c.findInDirectory(directory.get(directory.size() - 1).name()) == directory.get(directory.size() - 1));
        check("a leaf building (one walkway) is routable", c.planRoute("Mini Gym", "Main Gate").isSuccess());
    }

    // ============================================================ TC-14
    private static void tc14RealDataset() {
        begin("TC-14", "Integration", "Loading the UNO-R building data set");
        CampusDataSet data = loadCampus();
        CampusGraph graph = data.graph();
        check("31 buildings are loaded", graph.getBuildingCount() == 31);
        check("32 walkways are loaded (30 original + 2 alternates found on satellite imagery)", graph.getEdgeCount() == 32);
        check("the data loads without warnings", data.warnings().isEmpty());
        check("building codes 101 to 131 are all present", allCodesPresent(graph));
        int estimated = 0;
        for (Building b : graph.getAllBuildings()) {
            estimated += b.estimatedPosition() ? 1 : 0;
        }
        check("5 map positions are flagged as estimated", estimated == 5);
        check("the map layout shapes are loaded", data.mapShapes().size() > 30);
        DijkstraPathfinder finder = new DijkstraPathfinder(graph);
        int gate = graph.findIdByName("Main Gate");
        int unreachable = 0;
        for (Building b : graph.getAllBuildings()) {
            if (!finder.findRoute(gate, b.id()).isFound()) {
                unreachable++;
            }
        }
        check("every building is reachable from the Main Gate", unreachable == 0);
        check("the network has alternate routes (connected and E > V - 1)",
                graph.getEdgeCount() > graph.getBuildingCount() - 1);
        int stairWalkways = 0;
        int coveredWalkways = 0;
        for (Edge e : graph.getAllEdges()) {
            stairWalkways += e.hasStairs() ? 1 : 0;
            coveredWalkways += e.isCovered() ? 1 : 0;
        }
        check("8 walkways have stairs and 22 are covered (survey from satellite imagery)", stairWalkways == 8 && coveredWalkways == 22);
        boolean everyEdgeHasBothTexts = true;
        for (Edge e : graph.getAllEdges()) {
            everyEdgeHasBothTexts &= !e.direction().isEmpty() && !e.reverseDirection().isEmpty();
        }
        check("every walkway has forward and reverse direction text", everyEdgeHasBothTexts);
        NavigationController c = new NavigationController(data);
        check("the directory lists all 31 buildings A to Z",isAlphabetical(c.getSortedDirectory())
                && c.getSortedDirectory().size() == 31);
        check("the search index holds one entry per building", c.getSearchIndex().getEntryCount() == 31);
    }

    // ============================================================ TC-15
    private static void tc15EndToEnd() {
        begin("TC-15", "Integration", "End-to-end user flows through the controller");
        NavigationController c = new NavigationController(loadCampus());
        RouteResult library = c.planRoute("Main Gate", "Fray Luis de Leon Library");
        check("Main Gate -> Library succeeds", library.isSuccess());
        check("its distance is 39.21 + 83.43 = 122.64 m",
                Math.abs(library.getRoute().getTotalDistanceMeters() - 122.64) < 1e-9);
        check("it passes through St. Augustine Hall",
                library.getRoute().getStops().get(1).name().equals("St. Augustine Hall"));
        check("its directions use the surveyed instructions",
                library.getSteps().get(1).instruction().contains("use the stairs"));
        RouteResult back = c.planRoute("Fray Luis de Leon Library", "Main Gate");
        check("the reverse trip uses the reverse direction text",
                back.getSteps().get(0).instruction().contains("From the Library, use the stairs"));
        check("the successful searches are on the history stack, newest first",
                c.getRecentSearches().size() == 2 && c.getRecentSearches().get(0).fromName().startsWith("Fray"));
        RouteResult replayed = c.replay(c.getRecentSearches().get(1));
        check("a history entry can be replayed",
                replayed.isSuccess() && replayed.getRoute().getDestination().name().startsWith("Fray"));
        Building fromDirectory = c.findInDirectory("st. joseph hall");
        SearchEntry entry = c.entryForBuilding(fromDirectory);
        check("a directory pick can be used as a route endpoint",
                c.planRouteBetween(entry, c.entryForCode("112")).isSuccess());
        List<SearchEntry> suggestions = c.suggest("lib");
        check("the trie suggests the library for 'lib'",
                !suggestions.isEmpty() && suggestions.get(0).name().equals("Fray Luis de Leon Library"));
        check("a suggestion resolves to a routable entry",
                c.planRouteBetween(suggestions.get(0), c.resolve("Gymnasium")).isSuccess());
    }

    // ============================================================ TC-18
    /**
     * Verification graph for the route preferences. Each preference has a
     * different best route from S to D:
     *   S --10, stairs------------------ D   shortest (10 m) but has stairs
     *   S --8-- A --8-- D                    stair-free, open (16 m)
     *   S --15 covered-- B --15 covered-- D  fully covered (30 m)
     *   S --5, stairs-- X                    X can only be reached by stairs
     *   D --20, open-- Y                     Y can only be reached in the open
     */
    private static CampusGraph preferenceGraph() {
        CampusGraph g = new CampusGraph();
        g.addBuilding("S", "Start", BuildingType.GATE, 0, 0, false); // 0
        g.addBuilding("D", "Destination", BuildingType.ACADEMIC, 20, 0, false); // 1
        g.addBuilding("A", "Annex", BuildingType.ACADEMIC, 10, -8, false); // 2
        g.addBuilding("B", "Breezeway Hall", BuildingType.ACADEMIC, 10, 10, false); // 3
        g.addBuilding("X", "Stair Tower", BuildingType.ACADEMIC, -5, 0, false); // 4
        g.addBuilding("Y", "Yard", BuildingType.OPEN_SPACE, 40, 0, false); // 5
        g.addEdge(0, 1, 10, "S to D", "D to S", true, false);
        g.addEdge(0, 2, 8, "S to A", "A to S", false, false);
        g.addEdge(2, 1, 8, "A to D", "D to A", false, false);
        g.addEdge(0, 3, 15, "S to B", "B to S", false, true);
        g.addEdge(3, 1, 15, "B to D", "D to B", false, true);
        g.addEdge(0, 4, 5, "S to X", "X to S", true, false);
        g.addEdge(1, 5, 20, "D to Y", "Y to D", false, false);
        return g;
    }

    private static void tc18MultiCriteria() {
        begin("TC-18", "Correctness", "Multi-criteria Dijkstra (stairs and covered)");
        CampusGraph graph = preferenceGraph();
        DijkstraPathfinder finder = new DijkstraPathfinder(graph);
        PathSearchResult shortest = finder.findRoute(0, 1, RoutePreference.SHORTEST);
        check("Shortest takes the 10 m walkway even though it has stairs",
                shortest.outcome() == PathSearchOutcome.FOUND && shortest.route().getTotalDistanceMeters() == 10
                && shortest.route().getStairSegmentCount() == 1);
        check("findRoute without a preference is the Shortest search",
                finder.findRoute(0, 1).route().getTotalDistanceMeters() == 10);
        PathSearchResult stairFree = finder.findRoute(0, 1, RoutePreference.AVOID_STAIRS);
        check("Avoid Stairs skips the stair walkway and takes the 16 m route through A",
                stairFree.outcome() == PathSearchOutcome.FOUND && stairFree.route().getTotalDistanceMeters() == 16
                && stairFree.route().isStairFree() && stairFree.route().getStops().get(1).code().equals("A"));
        PathSearchResult covered = finder.findRoute(0, 1, RoutePreference.COVERED);
        check("Covered takes the 30 m fully covered route through B",
                covered.outcome() == PathSearchOutcome.FOUND && covered.route().getTotalDistanceMeters() == 30
                && covered.route().isFullyCovered() && covered.route().getCoveredMeters() == 30);
        PathSearchResult both = finder.findRoute(0, 1, RoutePreference.COVERED_AVOID_STAIRS);
        check("both switches on give the covered, stair-free route through B",
                both.isFound() && both.route().getTotalDistanceMeters() == 30 && both.route().isStairFree());
        PathSearchResult noStairFree = finder.findRoute(0, 4, RoutePreference.AVOID_STAIRS);
        check("a building reachable only by stairs is UNREACHABLE when avoiding stairs",
                noStairFree.outcome() == PathSearchOutcome.UNREACHABLE && noStairFree.route() == null
                && finder.findRoute(0, 4).isFound());
        check("Avoid Stairs has no fallback, even with Covered also on",
                finder.findRoute(0, 4, RoutePreference.COVERED_AVOID_STAIRS).outcome() == PathSearchOutcome.UNREACHABLE);
        PathSearchResult exposed = finder.findRoute(0, 5, RoutePreference.COVERED);
        check("with no fully covered route, Covered falls back (FOUND_WITH_FALLBACK)",
                exposed.outcome() == PathSearchOutcome.FOUND_WITH_FALLBACK && exposed.usedFallback() && exposed.isFound());
        check("the fallback route is the least exposed one: 50 m with 30 m covered, not the 30 m shortest",
                exposed.route().getTotalDistanceMeters() == 50 && exposed.route().getCoveredMeters() == 30
                && exposed.route().getUncoveredMeters() == 20
                && finder.findRoute(0, 5).route().getTotalDistanceMeters() == 30);
        check("the fallback counts the vertices settled by both passes",
                exposed.settledVertices() > finder.findRoute(0, 5, RoutePreference.SHORTEST).settledVertices());
        check("the result remembers the preference it applied", exposed.preference() == RoutePreference.COVERED);
        check("same start and destination is a zero-length route under any preference",
                finder.findRoute(3, 3, RoutePreference.COVERED_AVOID_STAIRS).route().isTrivial());
        check("filtering never changes the graph (no filtered copy is built)",
                graph.getEdgeCount() == 7 && graph.getNeighbors(0).size() == 4);
        check("the switches map to the four preferences",
                RoutePreference.of(false, false) == RoutePreference.SHORTEST
                && RoutePreference.of(true, false) == RoutePreference.AVOID_STAIRS
                && RoutePreference.of(false, true) == RoutePreference.COVERED
                && RoutePreference.of(true, true) == RoutePreference.COVERED_AVOID_STAIRS);
        check("the uncovered penalty is at least 1, so every cost stays positive",
                AppConfig.UNCOVERED_PENALTY_MULTIPLIER >= 1.0);
    }

    // ============================================================ TC-19
    private static void tc19PreferencesOnCampus() {
        begin("TC-19", "Integration", "Route preferences on the UNO-R data set");
        NavigationController c = new NavigationController(loadCampus());
        RouteResult shortest = c.planRoute("Gymnasium", "Sta. Monica Retreat House");
        check("Gymnasium -> Sta. Monica: the shortest route is 536.65 m and uses 4 stair walkways",
                shortest.isSuccess() && Math.abs(shortest.getRoute().getTotalDistanceMeters() - 536.65) < 0.005
                        && shortest.getRoute().getStairSegmentCount() == 4 && shortest.getMessage().isEmpty());
        RouteResult stairFree = c.planRoute("Gymnasium", "Sta. Monica Retreat House", RoutePreference.AVOID_STAIRS);
        check("the stair-free route is 687.47 m through the Engineering Laboratories and Park 1606",
                stairFree.isSuccess() && Math.abs(stairFree.getRoute().getTotalDistanceMeters() - 687.47) < 0.005
                        && stairFree.getRoute().isStairFree()
                        && stairFree.getRoute().getStops().stream().anyMatch(b -> b.name().equals("Park 1606"))
                        && stairFree.getRoute().getStops().stream().anyMatch(b -> b.name().equals("Engineering Laboratories")));
        check("its notice says how much longer it is than the shortest route",
                stairFree.getMessage().contains("150.82 m longer than the shortest route (536.65 m)"));
        RouteResult covered = c.planRoute("Auditorium", "Gymnasium", RoutePreference.COVERED);
        check("Auditorium -> Gymnasium: a fully covered route of 386.91 m through St. Augustine Hall",
                covered.isSuccess() && !covered.usedFallback() && covered.getRoute().isFullyCovered()
                        && Math.abs(covered.getRoute().getTotalDistanceMeters() - 386.91) < 0.005
                        && covered.getRoute().getStops().get(1).name().equals("St. Augustine Hall")
                        && covered.getMessage().contains("92.89 m longer"));
        RouteResult exposed = c.planRoute("Gymnasium", "Tennis Court", RoutePreference.COVERED);
        RouteResult exposedShortest = c.planRoute("Gymnasium", "Tennis Court");
        check("Gymnasium -> Tennis Court falls back to the least exposed route (50.35 m uncovered instead of 110.95 m)",
                exposed.isSuccess() && exposed.usedFallback()
                        && exposed.getMessage().startsWith("No fully covered route exists")
                        && Math.abs(exposed.getRoute().getUncoveredMeters() - 50.35) < 0.005
                        && Math.abs(exposedShortest.getRoute().getUncoveredMeters() - 110.95) < 0.005);
        RouteResult alreadyCovered = c.planRoute("Main Gate", "Auditorium", RoutePreference.COVERED);
        check("Main Gate -> Auditorium (139.85 m) is already fully covered",
                alreadyCovered.isSuccess() && alreadyCovered.getRoute().isFullyCovered()
                        && Math.abs(alreadyCovered.getRoute().getTotalDistanceMeters() - 139.85) < 0.005
                        && alreadyCovered.getMessage().contains("already meets"));
        int before = c.getRecentSearches().size();
        RouteResult library = c.planRoute("Main Gate", "Fray Luis de Leon Library", RoutePreference.AVOID_STAIRS);
        check("Main Gate -> Library has no stair-free route and the message says what to do",
                failsWith(library, "No stair-free route connects Main Gate and Fray Luis de Leon Library")
                        && library.getMessage().contains("Turn off Avoid Stairs"));
        check("a request that fails under a filter is not added to the history",
                c.getRecentSearches().size() == before);
        CampusGraph graph = c.getGraph();
        DijkstraPathfinder finder = new DijkstraPathfinder(graph);
        int gate = graph.findIdByName("Main Gate");
        int stairFreeFromGate = 0;
        for (Building b : graph.getAllBuildings()) {
            if (b.id() != gate && finder.findRoute(gate, b.id(), RoutePreference.AVOID_STAIRS).isFound()) {
                stairFreeFromGate++;
            }
        }
        check("from the Main Gate only St. Augustine Hall is reachable without stairs", stairFreeFromGate == 1);
        check("the history keeps the preference and lists the same trip once per preference",
                c.getRecentSearches().get(0).preference() == RoutePreference.COVERED
                        && c.getRecentSearches().stream().filter(e -> e.toName().equals("Sta. Monica Retreat House")).count() == 2);
        RouteResult replayed = c.replay(c.getRecentSearches().stream()
                .filter(e -> e.preference() == RoutePreference.AVOID_STAIRS).findFirst().orElse(null));
        check("replaying a stair-free search gives the stair-free route again",
                replayed.isSuccess() && replayed.getPreference() == RoutePreference.AVOID_STAIRS
                        && replayed.getRoute().isStairFree()
                        && Math.abs(replayed.getRoute().getTotalDistanceMeters() - 687.47) < 0.005);
    }

    // ============================================================ TC-16
    private static void tc16Regression() throws IOException {
        begin("TC-16", "Regression", "930 pairs x 4 preferences against the baseline");
        NavigationController c = new NavigationController(loadCampus());
        CampusGraph graph = c.getGraph();
        DijkstraPathfinder finder = new DijkstraPathfinder(graph);
        File baseline = new File("test/regression_baseline.csv");
        check("the regression baseline file exists", baseline.exists());
        if (!baseline.exists()) {
            return;
        }
        int compared = 0;
        int outcomeMismatches = 0;
        int distanceMismatches = 0;
        int walkwayMismatches = 0;
        int brokenChains = 0;
        int ruleViolations = 0;
        for (String line : Files.readAllLines(baseline.toPath(), StandardCharsets.UTF_8)) {
            if (line.isBlank() || line.startsWith("#")) {
                continue;
            }
            String[] cells = line.split(",", -1);
            RoutePreference preference = RoutePreference.valueOf(cells[2]);
            PathSearchResult result = finder.findRoute(graph.findIdByCode(cells[0]),
                    graph.findIdByCode(cells[1]), preference);
            compared++;
            if (result.outcome() != PathSearchOutcome.valueOf(cells[3])) {
                outcomeMismatches++;
                continue;
            }
            Route route = result.route();
            if (route == null) {
                continue; // UNREACHABLE in both
            }
            if (Math.abs(route.getTotalDistanceMeters() - Double.parseDouble(cells[4])) > 0.005) {
                distanceMismatches++;
                continue;
            }
            if (route.getSegments().size() != Integer.parseInt(cells[5])) {
                walkwayMismatches++;
            }
            List<Building> stops = route.getStops();
            for (int i = 0; i < route.getSegments().size(); i++) {
                if (!route.getSegments().get(i).connects(stops.get(i).id(), stops.get(i + 1).id())) {
                    brokenChains++;
                }
            }
            if (preference.avoidStairs() && !route.isStairFree()) {
                ruleViolations++;
            }
            if (preference.coveredOnly() && result.outcome() == PathSearchOutcome.FOUND && !route.isFullyCovered()) {
                ruleViolations++;
            }
        }
        check("all 3,720 pair-and-preference rows were compared (" + compared + ")", compared == 3720);
        check("every outcome (FOUND, FOUND_WITH_FALLBACK, UNREACHABLE) matches", outcomeMismatches == 0);
        check("every distance matches the independent baseline", distanceMismatches == 0);
        check("every walkway count matches the baseline", walkwayMismatches == 0);
        check("every route is a connected chain of walkways", brokenChains == 0);
        check("no stair-free route uses stairs and no strict covered route is exposed", ruleViolations == 0);
        boolean symmetric = true;
        for (RoutePreference preference : RoutePreference.values()) {
            for (Building a : graph.getAllBuildings()) {
                for (Building b : graph.getAllBuildings()) {
                    if (a.id() < b.id()) {
                        PathSearchResult ab = finder.findRoute(a.id(), b.id(), preference);
                        PathSearchResult ba = finder.findRoute(b.id(), a.id(), preference);
                        symmetric &= ab.outcome() == ba.outcome() && (!ab.isFound()
                                || Math.abs(ab.route().getTotalDistanceMeters()
                                - ba.route().getTotalDistanceMeters()) < 1e-9);
                    }
                }
            }
        }
        check("A -> B and B -> A agree under every preference", symmetric);
        double first = c.planRoute("Gymnasium", "Sta. Monica Retreat House").getRoute().getTotalDistanceMeters();
        boolean stable = true;
        for (int i = 0; i < 25; i++) {
            stable &= c.planRoute("Gymnasium", "Sta. Monica Retreat House").getRoute().getTotalDistanceMeters() == first;
        }
        check("25 repeated queries give the same answer", stable);
    }

    // ============================================================ TC-17
    private static void tc17Performance() {
        begin("TC-17", "Performance", "Initial performance measurements");
        long t0 = System.nanoTime();
        CampusDataSet data = loadCampus();
        double loadMs = (System.nanoTime() - t0) / 1e6;
        check(String.format("loading and validating the data takes under 1 s (%.2f ms)", loadMs),loadMs < 1000);

        CampusGraph graph = data.graph();
        DijkstraPathfinder finder = new DijkstraPathfinder(graph);
        for (int warm = 0; warm < 3; warm++) {
            allPairs(finder, graph); // warm-up so the JIT compiler does not distort the timing
        }
        long t1 = System.nanoTime();
        int queries = allPairs(finder, graph);
        double totalMs = (System.nanoTime() - t1) / 1e6;
        double perQueryMicros = totalMs * 1000 / queries;
        check(String.format("930 campus routes in %.2f ms (%.1f microseconds per route)",totalMs, perQueryMicros),
                queries == 930 && totalMs < 1000);

        long tp = System.nanoTime();
        int preferenceQueries = 0;
        for (RoutePreference preference : RoutePreference.values()) {
            for (int a = 0; a < graph.getBuildingCount(); a++) {
                for (int b = 0; b < graph.getBuildingCount(); b++) {
                    if (a != b) {
                        finder.findRoute(a, b, preference);
                        preferenceQueries++;
                    }
                }
            }
        }
        double preferenceMs = (System.nanoTime() - tp) / 1e6;
        check(String.format("3,720 routes under the 4 preferences in %.2f ms (%.1f microseconds each)",
                preferenceMs, preferenceMs * 1000 / preferenceQueries), preferenceQueries == 3720 && preferenceMs < 2000);

        NavigationController c = new NavigationController(data);
        long t2 = System.nanoTime();
        int suggestions = 0;
        for (int i = 0; i < 1000; i++) {
            suggestions += c.suggest("st").size();
        }
        double suggestMicros = (System.nanoTime() - t2) / 1e3 / 1000;
        check(String.format("one autocomplete keystroke takes %.1f microseconds on average",suggestMicros),
                suggestions > 0 && suggestMicros < 10_000);

        List<Integer> numbers = new ArrayList<>();
        Random random = new Random(3);
        for (int i = 0; i < 10_000; i++) {
            numbers.add(random.nextInt());
        }
        long t3 = System.nanoTime();
        List<Integer> sorted = MergeSort.sort(numbers, Integer::compare);
        double sortMs = (System.nanoTime() - t3) / 1e6;
        check(String.format("merge sort of 10,000 values takes %.2f ms", sortMs), sorted.size() == 10_000 && sortMs < 2000);

        int side = 40;
        CampusGraph grid = new CampusGraph();
        for (int r = 0; r < side; r++) {
            for (int col = 0; col < side; col++) {
                grid.addBuilding("N" + r + "_" + col, "Node " + r + "-" + col,BuildingType.ACADEMIC, col, r, false);
            }
        }
        for (int r = 0; r < side; r++) {
            for (int col = 0; col < side; col++) {
                int id = r * side + col;
                if (col + 1 < side) {
                    grid.addEdge(id, id + 1, 10, "", "");
                }
                if (r + 1 < side) {
                    grid.addEdge(id, id + side, 10, "", "");
                }
            }
        }
        DijkstraPathfinder gridFinder = new DijkstraPathfinder(grid);
        gridFinder.findRoute(0, side * side - 1);
        long t4 = System.nanoTime();
        PathSearchResult far = gridFinder.findRoute(0, side * side - 1);
        double gridMs = (System.nanoTime() - t4) / 1e6;
        check(String.format("a 1,600-building, 3,120-walkway grid is routed correctly in %.2f ms", gridMs),
                far.isFound() && far.route().getTotalDistanceMeters() == (side - 1) * 2 * 10 && gridMs < 1000);
    }

    private static int allPairs(DijkstraPathfinder finder, CampusGraph graph) {
        int count = 0;
        for (int a = 0; a < graph.getBuildingCount(); a++) {
            for (int b = 0; b < graph.getBuildingCount(); b++) {
                if (a != b && finder.findRoute(a, b).isFound()) {
                    count++;
                }
            }
        }
        return count;
    }

    // ============================================================ helpers
    private static CampusDataSet loadCampus() {
        try {
            return new CsvCampusDataLoader().load();
        } catch (CampusDataException problem) {
            System.out.println(" Could not load campus data: " + problem.getMessage());
            System.out.println(" Run the tests from the project folder.");
            System.exit(2);
            return null;
        }
    }

    private static CampusDataSet loadFrom(String locations, String paths, String layout) throws IOException {
        Path dir = Files.createTempDirectory("unowhere-test");
        Files.writeString(dir.resolve(AppConfig.LOCATIONS_FILE), locations,StandardCharsets.UTF_8);
        Files.writeString(dir.resolve(AppConfig.PATHS_FILE), paths, StandardCharsets.UTF_8);
        if (layout != null) {
            Files.writeString(dir.resolve(AppConfig.MAP_LAYOUT_FILE), layout,StandardCharsets.UTF_8);
        }
        return new CsvCampusDataLoader(dir.toFile()).load();
    }

    private interface ThrowingAction {
        void run() throws Exception;
    }

    private static void expectDataError(String description, ThrowingAction action) {
        try {
            action.run();
            record(false, "rejects " + description + " (no error was raised)");
        } catch (CampusDataException expected) {
            record(true, "rejects " + description + " with a clear message");
        } catch (Exception other) {
            record(false, "rejects " + description + " (wrong error: " + other + ")");
        }
    }

    private static boolean failsWith(RouteResult result, String fragment) {
        return !result.isSuccess() && result.getMessage().contains(fragment);
    }

    private static boolean allCodesPresent(CampusGraph graph) {
        for (int code = 101; code <= 131; code++) {
            if (graph.findIdByCode(String.valueOf(code)) < 0) {
                return false;
            }
        }
        return true;
    }

    private static boolean isAlphabetical(List<Building> buildings) {
        for (int i = 0; i + 1 < buildings.size(); i++) {
            if (CampusGraph.normalise(buildings.get(i).name())
                    .compareTo(CampusGraph.normalise(buildings.get(i + 1).name())) > 0) {
                return false;
            }
        }
        return true;
    }

    private static void begin(String id, String category, String title) {
        currentCase = id;
        caseTitles.put(id, title);
        perCase.put(id, new int[2]);
        System.out.println();
        System.out.println("-- " + id + " [" + category + "] " + title);
    }

    private static void check(String description, boolean condition) {
        record(condition, description);
    }

    private static void record(boolean ok, String description) {
        int[] counts = perCase.get(currentCase);
        if (ok) {
            passed++;
            counts[0]++;
            System.out.println(" PASS " + description);
        } else {
            failed++;
            counts[1]++;
            failures.add(currentCase + ": " + description);
            System.out.println(" FAIL " + description);
        }
    }

    private static void expectFailure(String description, Runnable action) {
        try {
            action.run();
            record(false, description + " (no error was raised)");
        } catch (RuntimeException expected) {
            record(true, description);
        }
    }
}

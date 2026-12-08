package com.unor.unowhere;

import com.unor.unowhere.algorithm.DijkstraPathfinder;
import com.unor.unowhere.algorithm.MergeSort;
import com.unor.unowhere.algorithm.PathSearchResult;
import com.unor.unowhere.data.CampusDataSet;
import com.unor.unowhere.data.CsvCampusDataLoader;
import com.unor.unowhere.model.BuildingType;
import com.unor.unowhere.model.RoutePreference;
import com.unor.unowhere.structures.CampusGraph;
import com.unor.unowhere.structures.Trie;

import java.io.IOException;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;

/**
 * Initial performance benchmarking harness (Initial Performance
 * Benchmarking in the paper; NFR-01).
 *
 * Five experiments measure how the main structures and algorithms behave
 * as their input grows:
 * B1 Dijkstra's algorithm with the indexed min-heap on the campus graph
 * and on grid graphs of increasing size (graph traversal).
 * B2 Trie insertion and prefix search under balanced (random) and
 * skewed (long shared prefix) keys (tree operations).
 * B3 Hash-map look-up under different load factors (hash table).
 * B4 Recursive Merge Sort with increasing problem size.
 * B5 Multi-criteria Dijkstra's algorithm under the four route preferences
 * (Shortest, Avoid Stairs, Covered, both) on the campus and on grid
 * graphs whose walkways carry seeded random stair and covered attributes.
 *
 * Before B1 and B5, Dijkstra's algorithm runs for one second on a large
 * grid so that the JIT compiler has compiled it before any timing starts.
 * Every configuration is run WARMUP times untimed (so the JIT compiler has
 * compiled the code) and then TRIALS times timed with System.nanoTime().
 * The console shows the median, mean, minimum and maximum of each
 * configuration; every individual trial is written to
 * test/benchmark_results.csv. Fixed random seeds make the inputs identical
 * on every run.
 *
 * Run from the project folder: java -cp build com.unor.unowhere.PerformanceBenchmark
 */
public final class PerformanceBenchmark {

    static final int WARMUP = 5;
    static final int TRIALS = 20;
    /** Time-based JIT warm-up before the graph benchmarks B1 and B5 (1 s). */
    static final long JIT_WARMUP_NANOS = 1_000_000_000L;
    private static final Path OUTPUT = Paths.get("test", "benchmark_results.csv");

    private static final List<String> rows = new ArrayList<>();
    private static long sink = 0; // consumes results so the JIT cannot discard the measured work

    private PerformanceBenchmark() {
    }

    /** One timed unit of work; returns a value that is added to the sink. */
    private interface Work {
        long run();
    }

    public static void main(String[] args) throws Exception {
        Locale.setDefault(Locale.US);
        System.out.println("==============================================================");
        System.out.println(" UNO-Where initial performance benchmarks");
        System.out.println(" Java " + System.getProperty("java.version") + " (" + System.getProperty("java.vm.name") + ")");
        System.out.println(" " + System.getProperty("os.name") + " " + System.getProperty("os.version") + " "
                + System.getProperty("os.arch") + ", " + Runtime.getRuntime().availableProcessors()
                + " logical processors, max heap " + Runtime.getRuntime().maxMemory() / (1024 * 1024) + " MB");
        System.out.println(" " + WARMUP + " warm-up runs and " + TRIALS + " timed trials per configuration;"
                + " 1 s JIT warm-up before B1 and B5");
        System.out.println("==============================================================");
        rows.add("experiment,configuration,size,trial,nanoseconds");

        benchmarkDijkstra();
        benchmarkTrie();
        benchmarkHashMap();
        benchmarkMergeSort();
        benchmarkPreferences();

        Files.createDirectories(OUTPUT.getParent());
        try (PrintWriter out = new PrintWriter(Files.newBufferedWriter(OUTPUT,StandardCharsets.UTF_8))) {
            for (String row : rows) {
                out.println(row);
            }
        }
        System.out.println();
        System.out.println(" raw trials written to " + OUTPUT + " (" + (rows.size() - 1) + " rows); checksum " + sink);
    }

    /**
     * Runs Dijkstra's algorithm, under every preference, on an 80 x 80 grid for
     * about one second before B1 and B5, so the JIT compiler has fully compiled
     * the search loop before any graph is timed. Without it the smaller grids
     * were sometimes timed before compilation finished, which made their
     * normalized cost swing between runs (December 2026).
     */
    private static void jitWarmup() {
        CampusGraph grid = attributedGrid(80);
        DijkstraPathfinder finder = new DijkstraPathfinder(grid);
        int last = 80 * 80 - 1;
        long end = System.nanoTime() + JIT_WARMUP_NANOS;
        while (System.nanoTime() < end) {
            for (RoutePreference preference : RoutePreference.values()) {
                sink += finder.findRoute(0, last, preference).settledVertices();
            }
        }
    }

    // ============================================================ B1
    private static void benchmarkDijkstra() throws IOException {
        jitWarmup();
        header("B1 Dijkstra's algorithm with the indexed binary min-heap",
                "graph", "V", "E", "median ms", "mean ms", "min ms", "max ms", "ns per (V+E)log2V");
        CampusDataSet data;
        try {
            data = new CsvCampusDataLoader().load();
        } catch (Exception e) {
            throw new IOException("Run the benchmark from the project folder so data/ can be found", e);
        }
        CampusGraph campus = data.graph();
        DijkstraPathfinder campusFinder = new DijkstraPathfinder(campus);
        int n = campus.getBuildingCount();
        double[] t = measure("B1", "campus all 930 pairs", n, () -> {
            long found = 0;
            for (int a = 0; a < n; a++) {
                for (int b = 0; b < n; b++) {
                    if (a != b && campusFinder.findRoute(a, b).isFound()) {
                        found++;
                    }
                }
            }
            return found;
        });
        int pairs = n * (n - 1);
        printDijkstra("UNO-R campus (930 routes, per route)", n, campus.getEdgeCount(), scale(t,1.0 / pairs));

        for (int side : new int[] {20, 40, 80, 160}) {
            CampusGraph grid = grid(side);
            DijkstraPathfinder finder = new DijkstraPathfinder(grid);
            int last = side * side - 1;
            double[] g = measure("B1", "grid corner to corner", side * side, () -> {
                PathSearchResult r = finder.findRoute(0, last);
                return r.settledVertices();
            });
            printDijkstra("grid " + side + " x " + side + " (corner to corner)",grid.getBuildingCount(),
                    grid.getEdgeCount(), g);
        }
    }

    private static void printDijkstra(String label, int v, int e, double[] t) {
        double units = (v + e) * (Math.log(v) / Math.log(2));
        System.out.printf(" %-38s %7d %7d %10.4f %9.4f %9.4f %9.4f %12.2f%n", label, v, e,
                ms(t[0]), ms(t[1]), ms(t[2]), ms(t[3]), t[0] / units);
    }

    /** side x side grid of buildings, neighbours joined by 10 m walkways. */
    static CampusGraph grid(int side) {
        CampusGraph g = new CampusGraph();
        for (int r = 0; r < side; r++) {
            for (int c = 0; c < side; c++) {
                g.addBuilding("N" + r + "_" + c, "Node " + r + "-" + c, BuildingType.ACADEMIC, c,r, false);
            }
        }
        for (int r = 0; r < side; r++) {
            for (int c = 0; c < side; c++) {
                int id = r * side + c;
                if (c + 1 < side) {
                    g.addEdge(id, id + 1, 10, "", "");
                }
                if (r + 1 < side) {
                    g.addEdge(id, id + side, 10, "", "");
                }
            }
        }
        return g;
    }

    // ============================================================ B5
    private static void benchmarkPreferences() throws IOException {
        jitWarmup();
        header("B5 Multi-criteria Dijkstra under the four route preferences",
                "graph / preference", "V", "E", "median ms", "mean ms", "min ms", "max ms", "ns per (V+E)log2V");
        CampusGraph campus;
        try {
            campus = new CsvCampusDataLoader().load().graph();
        } catch (Exception e) {
            throw new IOException("Run the benchmark from the project folder so data/ can be found", e);
        }
        DijkstraPathfinder campusFinder = new DijkstraPathfinder(campus);
        int n = campus.getBuildingCount();
        int pairs = n * (n - 1);
        for (RoutePreference preference : RoutePreference.values()) {
            double[] t = measure("B5", "campus all pairs " + preference.name(), n, () -> {
                long found = 0;
                for (int a = 0; a < n; a++) {
                    for (int b = 0; b < n; b++) {
                        if (a != b && campusFinder.findRoute(a, b, preference).isFound()) {
                            found++;
                        }
                    }
                }
                return found;
            });
            printDijkstra("campus, " + preference.label() + " (per route)", n, campus.getEdgeCount(),
                    scale(t, 1.0 / pairs));
        }
        for (int side : new int[] {40, 160}) {
            CampusGraph grid = attributedGrid(side);
            DijkstraPathfinder finder = new DijkstraPathfinder(grid);
            int last = side * side - 1;
            for (RoutePreference preference : RoutePreference.values()) {
                double[] g = measure("B5", "attributed grid " + preference.name(), side * side,
                        () -> finder.findRoute(0, last, preference).settledVertices());
                printDijkstra("grid " + side + " x " + side + ", " + preference.label(),
                        grid.getBuildingCount(), grid.getEdgeCount(), g);
            }
        }
    }

    /**
     * side x side grid of 10 m walkways where, with a fixed seed, 20% of the
     * walkways have stairs and 30% are covered. The first row and column are
     * stair-free so a stair-free corner-to-corner route always exists.
     */
    static CampusGraph attributedGrid(int side) {
        CampusGraph g = new CampusGraph();
        Random random = new Random(5);
        for (int r = 0; r < side; r++) {
            for (int c = 0; c < side; c++) {
                g.addBuilding("N" + r + "_" + c, "Node " + r + "-" + c, BuildingType.ACADEMIC, c, r, false);
            }
        }
        for (int r = 0; r < side; r++) {
            for (int c = 0; c < side; c++) {
                int id = r * side + c;
                if (c + 1 < side) {
                    boolean stairs = r != 0 && r != side - 1 && random.nextDouble() < 0.2;
                    g.addEdge(id, id + 1, 10, "", "", stairs, random.nextDouble() < 0.3);
                }
                if (r + 1 < side) {
                    boolean stairs = c != 0 && c != side - 1 && random.nextDouble() < 0.2;
                    g.addEdge(id, id + side, 10, "", "", stairs, random.nextDouble() < 0.3);
                }
            }
        }
        return g;
    }

    // ============================================================ B2
    private static void benchmarkTrie() {
        header("B2 Trie insertion and prefix search", "input", "keys", "", "build median ms",
                "build mean ms", "ns per key", "query median us", "query mean us");
        for (String shape : new String[] {"balanced", "skewed"}) {
            for (int keys : new int[] {1_000, 10_000, 100_000}) {
                String[] input = trieKeys(shape, keys);
                String[] prefixes = new String[1_000];
                Random pick = new Random(11);
                for (int i = 0; i < prefixes.length; i++) {
                    String k = input[pick.nextInt(keys)];
                    prefixes[i] = k.substring(0, shape.equals("skewed") ? 26 : 3);
                }
                double[] build = measure("B2", shape + " build", keys, () -> {
                    Trie trie = new Trie();
                    for (int i = 0; i < input.length; i++) {
                        trie.insert(input[i], i);
                    }
                    return trie.getKeyCount();
                });
                Trie trie = new Trie();
                for (int i = 0; i < input.length; i++) {
                    trie.insert(input[i], i);
                }
                double[] query = measure("B2", shape + " prefix search x1000", keys, () -> {
                    long found = 0;
                    for (String p : prefixes) {
                        found += trie.findByPrefix(p, 8).size();
                    }
                    return found;
                });
                System.out.printf(" %-38s %7d %7s %10.3f %9.3f %9.1f %9.3f %12.3f%n", shape,keys, "",
                        ms(build[0]), ms(build[1]), build[0] / keys, query[0] / 1_000 / 1_000.0,
                        query[1] / 1_000 / 1_000.0);
            }
        }
    }

    /**
     * Balanced keys: 8 random lowercase letters, so the branches spread evenly.
     * Skewed keys: a 24-letter shared prefix followed by 8 random letters, so
     * every key first walks the same long chain of nodes.
     */
    static String[] trieKeys(String shape, int count) {
        Random random = new Random(7);
        String shared = "a".repeat(24);
        String[] keys = new String[count];
        for (int i = 0; i < count; i++) {
            StringBuilder sb = new StringBuilder(shape.equals("skewed") ? shared : "");
            for (int j = 0; j < 8; j++) {
                sb.append((char) ('a' + random.nextInt(26)));
            }
            keys[i] = sb.toString();
        }
        return keys;
    }

    // ============================================================ B3
    private static void benchmarkHashMap() {
        int keys = 100_000;
        header("B3 Hash-map look-up, " + keys + " building-code keys, " + keys + " look-ups per trial",
                "load factor", "buckets", "keys/bucket", "median ms", "mean ms", "min ms", "max ms", "ns per look-up");
        String[] codes = new String[keys];
        for (int i = 0; i < keys; i++) {
            codes[i] = "BLDG-" + i;
        }
        int[] order = new int[keys];
        Random random = new Random(5);
        for (int i = 0; i < keys; i++) {
            order[i] = random.nextInt(keys);
        }
        for (float loadFactor : new float[] {0.25f, 0.5f, 0.75f, 1.0f, 2.0f, 4.0f}) {
            Map<String, Integer> map = new HashMap<>(16, loadFactor);
            for (int i = 0; i < keys; i++) {
                map.put(codes[i], i);
            }
            int buckets = buckets(keys, loadFactor);
            double[] t = measure("B3", "load factor " + loadFactor, keys, () -> {
                long total = 0;
                for (int i : order) {
                    total += map.get(codes[i]);
                }
                return total;
            });
            System.out.printf(" %-38s %7d %7.2f %10.3f %9.3f %9.3f %9.3f %12.2f%n",String.valueOf(loadFactor),
                    buckets, (double) keys / buckets, ms(t[0]), ms(t[1]), ms(t[2]), ms(t[3]),t[0] / keys);
        }
    }

    /** Bucket-array length java.util.HashMap reaches after `keys` insertions from the default 16. */
    static int buckets(int keys, float loadFactor) {
        int capacity = 16;
        while (keys > (int) (capacity * loadFactor)) {
            capacity *= 2;
        }
        return capacity;
    }

    // ============================================================ B4
    private static void benchmarkMergeSort() {
        header("B4 Recursive Merge Sort of random integers", "n", "depth", "", "median ms", "mean ms",
                "min ms", "max ms", "ns per n log2 n");
        for (int n : new int[] {1_000, 10_000, 100_000, 1_000_000}) {
            List<Integer> values = new ArrayList<>(n);
            Random random = new Random(3);
            for (int i = 0; i < n; i++) {
                values.add(random.nextInt());
            }
            double[] t = measure("B4", "random integers", n, () -> MergeSort.sort(values,Integer::compare).size());
            double units = n * (Math.log(n) / Math.log(2));
            int depth = (int) Math.ceil(Math.log(n) / Math.log(2));
            System.out.printf(" %-38s %7d %7s %10.3f %9.3f %9.3f %9.3f %12.2f%n",String.format("%,d", n), depth, "",
                    ms(t[0]), ms(t[1]), ms(t[2]), ms(t[3]), t[0] / units);
        }
    }

    // ============================================================ helpers
    /** Runs the warm-ups and timed trials; returns {median, mean, min, max} in nanoseconds. */
    private static double[] measure(String experiment, String configuration, int size, Work work) {
        for (int i = 0; i < WARMUP; i++) {
            sink += work.run();
        }
        long[] times = new long[TRIALS];
        for (int i = 0; i < TRIALS; i++) {
            long start = System.nanoTime();
            sink += work.run();
            times[i] = System.nanoTime() - start;
            rows.add(experiment + "," + configuration + "," + size + "," + (i + 1) + "," + times[i]);
        }
        long[] sorted = times.clone();
        Arrays.sort(sorted);
        double median = (sorted[TRIALS / 2 - 1] + sorted[TRIALS / 2]) / 2.0;
        double mean = Arrays.stream(times).average().orElse(0);
        return new double[] {median, mean, sorted[0], sorted[TRIALS - 1]};
    }

    private static double[] scale(double[] t, double factor) {
        double[] out = new double[t.length];
        for (int i = 0; i < t.length; i++) {
            out[i] = t[i] * factor;
        }
        return out;
    }

    private static double ms(double nanos) {
        return nanos / 1e6;
    }

    private static void header(String title, String... columns) {
        System.out.println();
        System.out.println(" " + title);
        System.out.printf(" %-38s %7s %7s %10s %9s %9s %9s %12s%n", (Object[]) columns);
    }
}

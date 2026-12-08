package com.unor.unowhere.algorithm;

import com.unor.unowhere.config.AppConfig;
import com.unor.unowhere.model.Building;
import com.unor.unowhere.model.Edge;
import com.unor.unowhere.model.Route;
import com.unor.unowhere.model.RoutePreference;
import com.unor.unowhere.structures.CampusGraph;
import com.unor.unowhere.structures.MinHeap;
import com.unor.unowhere.structures.SimpleStack;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * MULTI-CRITERIA DIJKSTRA'S ALGORITHM, optimised with the indexed Binary
 * Min-Heap Priority Queue (Objective 3).
 *
 * All edge weights are measured walking distances, so they are positive,
 * which is exactly the condition under which Dijkstra's algorithm always
 * returns the optimal path. The route preference is applied INSIDE the
 * relaxation loop, so no filtered copy of the graph is ever built:
 *
 *   isEdgeAllowed(edge)  decides whether a walkway may be used at all
 *                        (Avoid Stairs skips every walkway with stairs;
 *                        the strict Covered pass skips every uncovered one);
 *   edgeCost(edge)       decides what a walkway costs: its length in metres,
 *                        except in the relaxed Covered pass, where each
 *                        uncovered metre costs UNCOVERED_PENALTY_MULTIPLIER.
 *
 * Covered preference: a strict pass looks for a route made only of covered
 * walkways. If none exists, a relaxed pass allows uncovered walkways at the
 * penalised cost, which returns the route with the least exposed walking
 * (outcome FOUND_WITH_FALLBACK). Penalties keep every cost positive, so
 * Dijkstra's algorithm stays correct.
 *
 * Avoid Stairs has NO fallback: sending a wheelchair user over a staircase
 * is worse than saying that no stair-free route exists (UNREACHABLE).
 *
 * Per-vertex state lives in primitive tracking arrays indexed by vertex id,
 * as described in the Technical Literature of Chapter 2:
 *   distance[]   tentative cost from the start (dist[] in the paper)
 *   parent[]     vertex the best path arrived from
 *   parentEdge[] walkway the best path arrived on
 *   settled[]    whether the cost is final
 *
 * Complexity: time O((V + E) log V) per pass, at most two passes;
 * space O(V) per search plus the graph.
 */
public class DijkstraPathfinder {

    private final CampusGraph graph;

    public DijkstraPathfinder(CampusGraph graph) {
        if (graph == null) {
            throw new IllegalArgumentException("The pathfinder needs a campus graph");
        }
        this.graph = graph;
    }

    /** Finds the shortest walking route between two buildings. */
    public PathSearchResult findRoute(int startId, int destinationId) {
        return findRoute(startId, destinationId, RoutePreference.SHORTEST);
    }

    /** Finds the best walking route between two buildings under a route preference. */
    public PathSearchResult findRoute(int startId, int destinationId, RoutePreference preference) {
        validateVertex(startId, "start");
        validateVertex(destinationId, "destination");
        RoutePreference rule = preference == null ? RoutePreference.SHORTEST : preference;

        // Same building: a valid zero-length answer, returned without searching.
        if (startId == destinationId) {
            Route trivial = new Route(List.of(graph.getBuilding(startId)), List.of());
            return new PathSearchResult(PathSearchOutcome.FOUND, trivial, 1, rule);
        }

        // Pass 1 (strict): every rule of the preference is enforced.
        Pass strict = search(startId, destinationId, rule, true);
        if (strict.route != null) {
            return new PathSearchResult(PathSearchOutcome.FOUND, strict.route, strict.settled, rule);
        }
        if (!rule.coveredOnly()) {
            return new PathSearchResult(PathSearchOutcome.UNREACHABLE, null, strict.settled, rule);
        }

        // Pass 2 (relaxed, Covered only): uncovered walkways allowed but penalised.
        Pass relaxed = search(startId, destinationId, rule, false);
        int settled = strict.settled + relaxed.settled;
        if (relaxed.route == null) {
            return new PathSearchResult(PathSearchOutcome.UNREACHABLE, null, settled, rule);
        }
        return new PathSearchResult(PathSearchOutcome.FOUND_WITH_FALLBACK, relaxed.route, settled, rule);
    }

    /** Result of one Dijkstra pass: the route (or null) and the vertices settled. */
    private record Pass(Route route, int settled) {
    }

    private Pass search(int startId, int destinationId, RoutePreference rule, boolean strict) {
        int vertexCount = graph.getBuildingCount();
        double[] distance = new double[vertexCount];
        int[] parent = new int[vertexCount];
        Edge[] parentEdge = new Edge[vertexCount];
        boolean[] settled = new boolean[vertexCount];
        Arrays.fill(distance, Double.POSITIVE_INFINITY);
        Arrays.fill(parent, -1);

        MinHeap heap = new MinHeap(vertexCount);
        distance[startId] = 0.0;
        heap.insert(startId, 0.0);

        int settledCount = 0;
        while (!heap.isEmpty()) {
            int current = heap.extractMin();
            settled[current] = true;
            settledCount++;

            // Early exit: once the destination is settled its cost is final.
            if (current == destinationId) {
                break;
            }

            for (Edge edge : graph.getNeighbors(current)) {
                if (!isEdgeAllowed(edge, rule, strict)) {
                    continue; // multi-criteria edge filtering
                }
                int neighbour = edge.otherEnd(current);
                if (settled[neighbour]) {
                    continue;
                }
                double candidate = distance[current] + edgeCost(edge, rule, strict);
                if (candidate < distance[neighbour]) { // relaxation
                    distance[neighbour] = candidate;
                    parent[neighbour] = current;
                    parentEdge[neighbour] = edge;
                    if (heap.contains(neighbour)) {
                        heap.decreaseKey(neighbour, candidate);
                    } else {
                        heap.insert(neighbour, candidate);
                    }
                }
            }
        }

        if (!settled[destinationId]) {
            return new Pass(null, settledCount);
        }
        return new Pass(reconstructRoute(startId, destinationId, parent, parentEdge), settledCount);
    }

    /**
     * Whether a walkway may be used under the preference. Stairs are never
     * allowed when Avoid Stairs is on; uncovered walkways are refused only in
     * the strict pass of the Covered preference. O(1).
     */
    static boolean isEdgeAllowed(Edge edge, RoutePreference rule, boolean strict) {
        if (rule.avoidStairs() && edge.hasStairs()) {
            return false;
        }
        return !(rule.coveredOnly() && strict && !edge.isCovered());
    }

    /**
     * The cost of crossing a walkway: its length in metres, multiplied by
     * UNCOVERED_PENALTY_MULTIPLIER for an uncovered walkway in the relaxed
     * Covered pass. Always positive. O(1).
     */
    static double edgeCost(Edge edge, RoutePreference rule, boolean strict) {
        if (rule.coveredOnly() && !strict && !edge.isCovered()) {
            return edge.distanceMeters() * AppConfig.UNCOVERED_PENALTY_MULTIPLIER;
        }
        return edge.distanceMeters();
    }

    /**
     * PATH RECONSTRUCTION USING A STACK.
     *
     * The parent links point backwards, so following them from the destination
     * gives destination -> ... -> start. Pushing every step onto a stack and
     * popping them all gives start -> ... -> destination. O(P) for P stops.
     */
    private Route reconstructRoute(int startId, int destinationId, int[] parent, Edge[] parentEdge) {
        SimpleStack<Integer> vertexStack = new SimpleStack<>();
        SimpleStack<Edge> edgeStack = new SimpleStack<>();

        int cursor = destinationId;
        int guard = 0;
        int maxSteps = graph.getBuildingCount() + 1; // a simple path is never longer
        while (cursor != -1) {
            vertexStack.push(cursor);
            if (parentEdge[cursor] != null) {
                edgeStack.push(parentEdge[cursor]);
            }
            if (cursor == startId) {
                break;
            }
            cursor = parent[cursor];
            guard++;
            if (guard > maxSteps) {
                throw new IllegalStateException("Path reconstruction did not terminate - "
                        + "the parent links contain a cycle");
            }
        }

        List<Building> stops = new ArrayList<>();
        while (!vertexStack.isEmpty()) {
            stops.add(graph.getBuilding(vertexStack.pop()));
        }
        List<Edge> segments = new ArrayList<>();
        while (!edgeStack.isEmpty()) {
            segments.add(edgeStack.pop());
        }
        return new Route(stops, segments);
    }

    private void validateVertex(int id, String role) {
        if (id < 0 || id >= graph.getBuildingCount()) {
            throw new IllegalArgumentException("Invalid " + role + " building id: " + id);
        }
    }
}

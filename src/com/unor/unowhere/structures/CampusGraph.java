package com.unor.unowhere.structures;

import com.unor.unowhere.model.Building;
import com.unor.unowhere.model.BuildingType;
import com.unor.unowhere.model.Edge;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * CUSTOM WEIGHTED UNDIRECTED GRAPH, stored as an ADJACENCY LIST
 * (Objective 1; Chapter 2, Synthesis and Project Gap).
 *
 * Buildings are vertices, walkways are edges, and the measured walking
 * distance is the edge weight. Each edge also carries the Boolean stair and
 * covered attributes used by the multi-criteria search. The adjacency list is a resizable array
 * (ArrayList) holding one resizable array of edges per vertex, so it stores
 * only the walkways that exist: O(V + E) space instead of the O(V^2) of a
 * matrix.
 *
 * Two HashMaps translate human-readable text into vertex ids in O(1) average
 * time: one keyed by building code ("112") and one keyed by building name
 * ("main gate"). Keys are normalised to lower case.
 *
 * Complexity
 * addBuilding O(1) amortised
 * addEdge O(degree) because duplicate walkways are checked
 * getNeighbors O(1)
 * findIdByCode O(1) average
 * findIdByName O(1) average
 * space O(V + E)
 */
public class CampusGraph {

    private final List<Building> buildings = new ArrayList<>();
    private final List<List<Edge>> adjacency = new ArrayList<>();
    private final List<Edge> uniqueEdges = new ArrayList<>();
    private final Map<String, Integer> codeToId = new HashMap<>();
    private final Map<String, Integer> nameToId = new HashMap<>();

    /**
     * Adds a vertex and returns its id. Ids are handed out in order starting
     * at 0, which lets Dijkstra's algorithm use primitive arrays indexed by id.
     */
    public int addBuilding(String code, String name, BuildingType type,
            double x, double y, boolean estimatedPosition) {
        String codeKey = normalise(code);
        String nameKey = normalise(name);
        if (codeKey.isEmpty()) {
            throw new IllegalArgumentException("Building code cannot be empty");
        }
        if (codeToId.containsKey(codeKey)) {
            throw new IllegalArgumentException("Duplicate building code: " + code);
        }
        if (nameToId.containsKey(nameKey)) {
            throw new IllegalArgumentException("Duplicate building name: " + name);
        }
        int id = buildings.size();
        Building building = new Building(id, code, name, type, x, y, estimatedPosition);
        buildings.add(building);
        adjacency.add(new ArrayList<>());
        codeToId.put(codeKey, id);
        nameToId.put(nameKey, id);
        return id;
    }

    /**
     * Adds an undirected walkway with no stairs and no roof. See the full
     * method below for the duplicate rule.
     */
    public boolean addEdge(int fromId, int toId, double distanceMeters,
            String direction, String reverseDirection) {
        return addEdge(fromId, toId, distanceMeters, direction, reverseDirection, false, false);
    }

    /**
     * Adds an undirected walkway with its stair and covered attributes
     * (Objective 1). The SAME Edge object is placed in both adjacency lists, so
     * the two directions can never disagree.
     *
     * Two buildings may be joined by more than one walkway (for example a short
     * stairway and a longer ramp), because each can be the best choice under a
     * different route preference. A new walkway is ignored, and false is
     * returned, only when an existing walkway between the same buildings
     * DOMINATES it: at least as short, no stairs if the new one has none, and
     * covered if the new one is covered. An existing walkway that the new one
     * dominates is replaced. A duplicated data row therefore becomes a warning
     * instead of a silently doubled neighbour list.
     */
    public boolean addEdge(int fromId, int toId, double distanceMeters,
            String direction, String reverseDirection, boolean hasStairs, boolean isCovered) {
        requireValidVertex(fromId);
        requireValidVertex(toId);
        if (fromId == toId) {
            throw new IllegalArgumentException("A walkway cannot connect "
                    + buildings.get(fromId).name() + " to itself");
        }
        Edge edge = new Edge(fromId, toId, distanceMeters, direction, reverseDirection,
                hasStairs, isCovered);
        List<Edge> dominated = new ArrayList<>();
        for (Edge existing : adjacency.get(fromId)) {
            if (!existing.connects(fromId, toId)) {
                continue;
            }
            if (dominates(existing, edge)) {
                return false; // keep the existing, better walkway
            }
            if (dominates(edge, existing)) {
                dominated.add(existing);
            }
        }
        for (Edge old : dominated) {
            removeEdge(old);
        }
        adjacency.get(fromId).add(edge);
        adjacency.get(toId).add(edge);
        uniqueEdges.add(edge);
        return true;
    }

    /** True when walkway a is never a worse choice than walkway b under any preference. */
    static boolean dominates(Edge a, Edge b) {
        return a.distanceMeters() <= b.distanceMeters()
                && (!a.hasStairs() || b.hasStairs())
                && (a.isCovered() || !b.isCovered());
    }

    /**
     * Returns the shortest walkway between two vertices, or null when there is
     * none. O(degree).
     */
    public Edge findEdge(int a, int b) {
        if (a < 0 || a >= buildings.size()) {
            return null;
        }
        Edge best = null;
        for (Edge edge : adjacency.get(a)) {
            if (edge.connects(a, b) && (best == null || edge.distanceMeters() < best.distanceMeters())) {
                best = edge;
            }
        }
        return best;
    }

    private void removeEdge(Edge edge) {
        adjacency.get(edge.fromId()).remove(edge);
        adjacency.get(edge.toId()).remove(edge);
        uniqueEdges.remove(edge);
    }

    /** All walkways leaving a vertex. Never null. */
    public List<Edge> getNeighbors(int vertexId) {
        requireValidVertex(vertexId);
        return Collections.unmodifiableList(adjacency.get(vertexId));
    }

    public Building getBuilding(int vertexId) {
        requireValidVertex(vertexId);
        return buildings.get(vertexId);
    }

    /** Vertex lookup by building code. Returns -1 when the code is unknown. */
    public int findIdByCode(String code) {
        Integer id = codeToId.get(normalise(code));
        return id == null ? -1 : id;
    }

    /** Vertex lookup by exact building name. Returns -1 when the name is unknown. */
    public int findIdByName(String name) {
        Integer id = nameToId.get(normalise(name));
        return id == null ? -1 : id;
    }

    public List<Building> getAllBuildings() {
        return Collections.unmodifiableList(buildings);
    }

    /** Each walkway exactly once - used by the map for drawing. */
    public List<Edge> getAllEdges() {
        return Collections.unmodifiableList(uniqueEdges);
    }

    /** Number of vertices, written V in the complexity notes. */
    public int getBuildingCount() {
        return buildings.size();
    }

    /** Number of undirected walkways, written E in the complexity notes. */
    public int getEdgeCount() {
        return uniqueEdges.size();
    }

    public boolean isEmpty() {
        return buildings.isEmpty();
    }

    private void requireValidVertex(int vertexId) {
        if (vertexId < 0 || vertexId >= buildings.size()) {
            throw new IllegalArgumentException("No building with id " + vertexId
                    + " (the campus has " + buildings.size() + " buildings)");
        }
    }

    /** Lower case with single spaces, so "Main Gate" and "main gate" match. */
    public static String normalise(String text) {
        return text == null ? "" : text.trim().toLowerCase().replaceAll("\\s+", " ");
    }
}

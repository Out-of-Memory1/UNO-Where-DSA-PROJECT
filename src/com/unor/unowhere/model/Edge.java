package com.unor.unowhere.model;

/**
 * One walkway between two buildings, declared as an immutable Java record as
 * described in the Technical Literature of Chapter 2.
 *
 * The graph is UNDIRECTED: a single Edge object is stored in the adjacency
 * list of both endpoints. Because the walking instructions depend on the
 * direction of travel, the record keeps the instruction for each direction.
 *
 * The two Boolean attributes of Objective 1 describe the walkway itself and
 * are read by the multi-criteria Dijkstra's algorithm during edge relaxation:
 * hasStairs excludes the walkway from stair-free routes, and isCovered marks
 * it as protected from rain and intense sun.
 *
 * @param fromId           vertex id of the source building
 * @param toId             vertex id of the target building
 * @param distanceMeters   measured walking distance (the edge weight)
 * @param direction        instruction for walking source -> target
 * @param reverseDirection instruction for walking target -> source
 * @param hasStairs        true when any part of the walkway needs stair climbing
 * @param isCovered        true when the whole walkway is under a roof
 */
public record Edge(int fromId, int toId, double distanceMeters,
        String direction, String reverseDirection,
        boolean hasStairs, boolean isCovered) {

    public Edge {
        if (fromId < 0 || toId < 0) {
            throw new IllegalArgumentException("Walkway endpoints must be valid vertex ids");
        }
        if (fromId == toId) {
            throw new IllegalArgumentException("A walkway cannot start and end at the same building");
        }
        // Dijkstra's algorithm is only correct for non-negative weights, so a
        // zero, negative or non-numeric distance is rejected immediately.
        if (!(distanceMeters > 0) || Double.isInfinite(distanceMeters)) {
            throw new IllegalArgumentException("Walkway distance must be a positive number, got "
                    + distanceMeters);
        }
        direction = direction == null ? "" : direction.trim();
        reverseDirection = reverseDirection == null ? "" : reverseDirection.trim();
    }

    /** A walkway with no stairs and no roof (used by tests and synthetic graphs). */
    public Edge(int fromId, int toId, double distanceMeters, String direction, String reverseDirection) {
        this(fromId, toId, distanceMeters, direction, reverseDirection, false, false);
    }

    /** Given one endpoint, returns the other one (how an undirected edge is crossed). */
    public int otherEnd(int vertexId) {
        if (vertexId == fromId) {
            return toId;
        }
        if (vertexId == toId) {
            return fromId;
        }
        throw new IllegalArgumentException("Vertex " + vertexId + " is not an endpoint of this walkway");
    }

    /** True when this walkway joins exactly the two given vertices, in either order. */
    public boolean connects(int a, int b) {
        return (fromId == a && toId == b) || (fromId == b && toId == a);
    }

    /** The instruction for leaving the given endpoint along this walkway. */
    public String directionFrom(int vertexId) {
        if (vertexId == fromId) {
            return direction;
        }
        if (vertexId == toId) {
            return reverseDirection;
        }
        throw new IllegalArgumentException("Vertex " + vertexId + " is not an endpoint of this walkway");
    }
}

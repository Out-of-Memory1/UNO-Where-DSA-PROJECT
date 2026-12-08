package com.unor.unowhere.model;

/**
 * One vertex of the campus graph: a building (or the Main Gate).
 *
 * Declared as a Java record, so every field is final and the object cannot be
 * changed after the data file is loaded. The id is the vertex number used by
 * the graph and by Dijkstra's algorithm; ids run 0, 1, 2, ... so the algorithm
 * can use plain primitive arrays.
 *
 * @param id vertex identifier (index in the graph)
 * @param code building code from the data set, e.g. "112"
 * @param name building name, e.g. "Main Gate"
 * @param type category derived from the name
 * @param x map x coordinate (drawing only)
 * @param y map y coordinate (drawing only)
 * @param estimatedPosition true when the building is not labelled on the
 * reference map and its position was estimated
 */
public record Building(int id, String code, String name, BuildingType type,
        double x, double y, boolean estimatedPosition) {

    public Building {
        if (id < 0) {
            throw new IllegalArgumentException("Building id cannot be negative: " + id);
        }
        if (code == null || code.isBlank()) {
            throw new IllegalArgumentException("Building code cannot be empty");
        }
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Building name cannot be empty (code " + code + ")");
        }
        if (type == null) {
            throw new IllegalArgumentException("Building type cannot be null (code " + code + ")");
        }
        if (!Double.isFinite(x) || !Double.isFinite(y)) {
            throw new IllegalArgumentException("Building " + code + " has invalid map coordinates");
        }
        code = code.trim();
        name = name.trim();
    }

    @Override
    public String toString() {
        return name;
    }
}

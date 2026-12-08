package com.unor.unowhere.model;

import java.util.List;

/**
 * One background shape of the campus map (outline, river, field or building
 * footprint), read from map_layout.csv. Shapes are used for drawing only and
 * never affect routing.
 *
 * @param kind what the shape represents, e.g. BOUNDARY, WATER, BUILDING
 * @param shape POLYGON, POLYLINE, RECT or OVAL
 * @param points for POLYGON and POLYLINE the vertices as x,y pairs;
 * for RECT and OVAL a single list of x, y, width, height
 */
public record MapShape(String kind, String shape, List<Double> points) {

    public MapShape {
        if (kind == null || shape == null || points == null || points.isEmpty()) {
            throw new IllegalArgumentException("A map shape needs a kind, a shape and coordinates");
        }
        kind = kind.trim().toUpperCase();
        shape = shape.trim().toUpperCase();
        points = List.copyOf(points);
    }
}

package com.unor.unowhere.model;

import com.unor.unowhere.algorithm.TravelTimeEstimator;

import java.util.List;

/**
 * A computed route: the ordered buildings to walk through, the walkways
 * between them, the total distance and the estimated time of arrival.
 *
 * The lists are copied with List.copyOf, so a route handed to the map or to
 * the directions list can never be altered by another component.
 */
public final class Route {

    private final List<Building> stops;
    private final List<Edge> segments;
    private final double totalDistanceMeters;
    private final double coveredMeters;
    private final int stairSegments;
    private final double etaSeconds;

    public Route(List<Building> stops, List<Edge> segments) {
        if (stops == null || stops.isEmpty()) {
            throw new IllegalArgumentException("A route must contain at least one stop");
        }
        if (segments == null) {
            throw new IllegalArgumentException("Route segments cannot be null");
        }
        // N stops are always joined by exactly N - 1 walkways. Checking it here
        // exposes any bug in path reconstruction immediately.
        if (segments.size() != stops.size() - 1) {
            throw new IllegalArgumentException("Route has " + stops.size() + " stops but "
                    + segments.size() + " walkways; expected " + (stops.size() - 1));
        }
        this.stops = List.copyOf(stops);
        this.segments = List.copyOf(segments);

        double total = 0;
        double covered = 0;
        int stairs = 0;
        for (Edge segment : this.segments) {
            total += segment.distanceMeters();
            if (segment.isCovered()) {
                covered += segment.distanceMeters();
            }
            if (segment.hasStairs()) {
                stairs++;
            }
        }
        this.totalDistanceMeters = total;
        this.coveredMeters = covered;
        this.stairSegments = stairs;
        this.etaSeconds = TravelTimeEstimator.estimateSeconds(total);
    }

    public List<Building> getStops() {
        return stops;
    }

    public List<Edge> getSegments() {
        return segments;
    }

    public Building getStart() {
        return stops.get(0);
    }

    public Building getDestination() {
        return stops.get(stops.size() - 1);
    }

    public double getTotalDistanceMeters() {
        return totalDistanceMeters;
    }

    /** Metres of the route that are under a roof (covered walkways). */
    public double getCoveredMeters() {
        return coveredMeters;
    }

    /** Metres of the route that are exposed to rain and sun. */
    public double getUncoveredMeters() {
        return totalDistanceMeters - coveredMeters;
    }

    /** Number of walkways on the route that need stair climbing. */
    public int getStairSegmentCount() {
        return stairSegments;
    }

    /** True when no walkway on the route has stairs. */
    public boolean isStairFree() {
        return stairSegments == 0;
    }

    /** True when every walkway on the route is covered. */
    public boolean isFullyCovered() {
        for (Edge segment : segments) {
            if (!segment.isCovered()) {
                return false;
            }
        }
        return true;
    }

    public double getEtaSeconds() {
        return etaSeconds;
    }

    /** Number of buildings passed between the start and the destination. */
    public int getIntermediateStopCount() {
        return Math.max(0, stops.size() - 2);
    }

    /** True when the start and the destination are the same building. */
    public boolean isTrivial() {
        return segments.isEmpty();
    }
}

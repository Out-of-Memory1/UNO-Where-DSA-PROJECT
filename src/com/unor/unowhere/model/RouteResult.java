package com.unor.unowhere.model;

import java.util.List;

/**
 * What the user interface receives after asking for a route.
 *
 * "No route exists" and "you typed a building that does not exist" are normal
 * outcomes, not programming errors, so they are reported through this object
 * instead of exceptions (Non-Functional Requirement NFR-05, Reliability).
 *
 * A successful result can carry a notice, for example that no fully covered
 * route exists and the least exposed route is shown instead, or how much
 * longer a stair-free route is than the shortest route.
 */
public final class RouteResult {

    private final boolean success;
    private final String message;
    private final Route route;
    private final List<RouteStep> steps;
    private final RoutePreference preference;
    private final boolean fallback;

    private RouteResult(boolean success, String message, Route route, List<RouteStep> steps,
            RoutePreference preference, boolean fallback) {
        this.success = success;
        this.message = message == null ? "" : message;
        this.route = route;
        this.steps = steps == null ? List.of() : List.copyOf(steps);
        this.preference = preference == null ? RoutePreference.SHORTEST : preference;
        this.fallback = fallback;
    }

    public static RouteResult success(Route route, List<RouteStep> steps) {
        return success(route, steps, RoutePreference.SHORTEST, false, "");
    }

    /**
     * @param fallback true when the Covered preference had to accept uncovered walkways
     * @param notice   optional explanation shown above the directions
     */
    public static RouteResult success(Route route, List<RouteStep> steps, RoutePreference preference,
            boolean fallback, String notice) {
        if (route == null) {
            throw new IllegalArgumentException("A successful result needs a route");
        }
        return new RouteResult(true, notice, route, steps, preference, fallback);
    }

    public static RouteResult failure(String message) {
        return failure(message, RoutePreference.SHORTEST);
    }

    public static RouteResult failure(String message, RoutePreference preference) {
        return new RouteResult(false, message, null, null, preference, false);
    }

    public boolean isSuccess() {
        return success;
    }

    /**
     * Explanation shown to the user: the reason when the request failed, or
     * an optional notice (possibly empty) when it succeeded.
     */
    public String getMessage() {
        return message;
    }

    public Route getRoute() {
        return route;
    }

    public List<RouteStep> getSteps() {
        return steps;
    }

    /** The preference the route was planned with. */
    public RoutePreference getPreference() {
        return preference;
    }

    /** True when the Covered preference found no fully covered route. */
    public boolean usedFallback() {
        return fallback;
    }
}

package com.unor.unowhere.algorithm;

import com.unor.unowhere.model.Route;
import com.unor.unowhere.model.RoutePreference;

/**
 * Raw output of the pathfinder, before directions are written.
 *
 * @param outcome         FOUND, FOUND_WITH_FALLBACK or UNREACHABLE
 * @param route           the route when one was found, otherwise null
 * @param settledVertices how many vertices Dijkstra settled, over all passes
 *                        (shows the effect of early exit)
 * @param preference      the route preference the search applied
 */
public record PathSearchResult(PathSearchOutcome outcome, Route route, int settledVertices,
        RoutePreference preference) {

    public PathSearchResult {
        if (outcome == null) {
            throw new IllegalArgumentException("A search result needs an outcome");
        }
        if (outcome != PathSearchOutcome.UNREACHABLE && route == null) {
            throw new IllegalArgumentException("A " + outcome + " result needs a route");
        }
        if (preference == null) {
            preference = RoutePreference.SHORTEST;
        }
    }

    /** A shortest-path result (no accessibility preference). */
    public PathSearchResult(PathSearchOutcome outcome, Route route, int settledVertices) {
        this(outcome, route, settledVertices, RoutePreference.SHORTEST);
    }

    /** True when a route was returned, with or without the covered fallback. */
    public boolean isFound() {
        return outcome != PathSearchOutcome.UNREACHABLE;
    }

    /** True when the covered preference had to accept uncovered walkways. */
    public boolean usedFallback() {
        return outcome == PathSearchOutcome.FOUND_WITH_FALLBACK;
    }
}

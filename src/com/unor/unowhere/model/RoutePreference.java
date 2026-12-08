package com.unor.unowhere.model;

/**
 * The route preference chosen with the two accessibility toggles on the
 * Routes screen (Objective 3).
 *
 * The toggles are independent, so there are four preferences:
 * <pre>
 *   Avoid Stairs  Covered Walkway  preference
 *   off           off              SHORTEST              distance only
 *   on            off              AVOID_STAIRS          walkways with stairs are skipped
 *   off           on               COVERED               uncovered walkways are skipped; if no
 *                                                       fully covered route exists they are
 *                                                       allowed but penalised
 *   on            on               COVERED_AVOID_STAIRS  both rules together
 * </pre>
 */
public enum RoutePreference {

    SHORTEST(false, false, "Shortest"),
    AVOID_STAIRS(true, false, "Stair-free"),
    COVERED(false, true, "Covered walkway"),
    COVERED_AVOID_STAIRS(true, true, "Stair-free, covered");

    private final boolean avoidStairs;
    private final boolean coveredOnly;
    private final String label;

    RoutePreference(boolean avoidStairs, boolean coveredOnly, String label) {
        this.avoidStairs = avoidStairs;
        this.coveredOnly = coveredOnly;
        this.label = label;
    }

    /** The preference that matches the two toggles on the Routes screen. */
    public static RoutePreference of(boolean avoidStairs, boolean coveredOnly) {
        if (avoidStairs) {
            return coveredOnly ? COVERED_AVOID_STAIRS : AVOID_STAIRS;
        }
        return coveredOnly ? COVERED : SHORTEST;
    }

    /** True when walkways with stairs must never be used. */
    public boolean avoidStairs() {
        return avoidStairs;
    }

    /** True when the route should stay under a roof. */
    public boolean coveredOnly() {
        return coveredOnly;
    }

    /** Short label for the interface, e.g. "Stair-free". */
    public String label() {
        return label;
    }
}

package com.unor.unowhere.model;

import java.time.LocalDateTime;

/**
 * One remembered route search (Functional Requirement FR-06), stored on the
 * search-history stack.
 *
 * @param fromCode building code of the starting point
 * @param fromName building name of the starting point
 * @param toCode building code of the destination
 * @param toName building name of the destination
 * @param distanceMeters total distance of the route that was found
 * @param searchedAt when the search was made
 * @param preference the route preference (toggles) used, so a replay gives the same route
 */
public record SearchHistoryEntry(String fromCode, String fromName, String toCode, String toName,
        double distanceMeters, LocalDateTime searchedAt, RoutePreference preference) {

    public SearchHistoryEntry {
        if (fromCode == null || toCode == null) {
            throw new IllegalArgumentException("A history entry needs both building codes");
        }
        if (searchedAt == null) {
            searchedAt = LocalDateTime.now();
        }
        if (preference == null) {
            preference = RoutePreference.SHORTEST;
        }
    }

    /** A shortest-path search (no accessibility toggle on). */
    public SearchHistoryEntry(String fromCode, String fromName, String toCode, String toName,
            double distanceMeters, LocalDateTime searchedAt) {
        this(fromCode, fromName, toCode, toName, distanceMeters, searchedAt, RoutePreference.SHORTEST);
    }

    /** True when the entry describes the same trip (same start, destination and preference). */
    public boolean sameTripAs(SearchHistoryEntry other) {
        return other != null && fromCode.equals(other.fromCode) && toCode.equals(other.toCode)
                && preference == other.preference;
    }
}

package com.unor.unowhere.controller;

/**
 * One row of the autocomplete drop-down: a building that resolves to exactly
 * one graph vertex. This is the bridge described in Objective 2 - readable
 * text in, internal vertex id out.
 *
 * @param entryId position of the entry in the search index
 * @param buildingId the graph vertex this entry routes to
 * @param code building code, e.g. "112"
 * @param name building name, e.g. "Main Gate"
 * @param subtitle short context line, e.g. "Gate - code 112"
 */
public record SearchEntry(int entryId, int buildingId, String code, String name, String subtitle) {

    public SearchEntry {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("A search entry needs a name");
        }
        subtitle = subtitle == null ? "" : subtitle;
    }

    @Override
    public String toString() {
        return name;
    }
}

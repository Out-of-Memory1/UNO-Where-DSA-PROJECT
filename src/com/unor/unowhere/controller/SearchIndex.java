package com.unor.unowhere.controller;

import com.unor.unowhere.config.AppConfig;
import com.unor.unowhere.model.Building;
import com.unor.unowhere.structures.CampusGraph;
import com.unor.unowhere.structures.Trie;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The PREFIX TREE (TRIE) MAPPED TO A HASHMAP of Objective 2.
 *
 * Trie - "which buildings start with what I have typed so far?" O(L)
 * HashMap - "this is an exact building name or code - which one?" O(1) average
 *
 * Every building is indexed under its full name, its building code and
 * every word of its name, so "fray", "library" and "108" all reach the
 * Fray Luis de Leon Library. Scope is building-to-building, so only
 * buildings are indexed.
 */
public class SearchIndex {

    /** Words too generic to be worth indexing on their own. */
    private static final String[] STOP_WORDS = {"the", "of", "and", "de", "a", "an"};

    private final List<SearchEntry> entries = new ArrayList<>();
    private final Trie trie = new Trie();
    private final Map<String, Integer> exactKeyToEntry = new HashMap<>();

    public SearchIndex(CampusGraph graph) {
        if (graph == null) {
            throw new IllegalArgumentException("The search index needs a campus graph");
        }
        for (Building building : graph.getAllBuildings()) {
            addEntry(building);
        }
    }

    private void addEntry(Building building) {
        int entryId = entries.size();
        String subtitle = building.type().getLabel() + " - code " + building.code();
        entries.add(new SearchEntry(entryId, building.id(), building.code(), building.name(),subtitle));

        trie.insert(building.name(), entryId);
        trie.insert(building.code(), entryId);
        for (String word : building.name().split("[^\\p{L}\\p{N}]+")) {
            if (word.length() >= 2 && !isStopWord(word)) {
                trie.insert(word, entryId);
            }
        }
        exactKeyToEntry.put(CampusGraph.normalise(building.name()), entryId);
        exactKeyToEntry.put(CampusGraph.normalise(building.code()), entryId);
    }

    /** Autocomplete suggestions for partially typed text. Never returns null. */
    public List<SearchEntry> suggest(String query) {
        List<SearchEntry> suggestions = new ArrayList<>();
        if (query == null || query.isBlank()) {
            return suggestions;
        }
        for (Integer entryId : trie.findByPrefix(query, AppConfig.MAX_SUGGESTIONS)) {
            suggestions.add(entries.get(entryId));
        }
        return suggestions;
    }

    /**
     * Turns typed text into exactly one entry, or null when it is not conclusive:
     * 1. exact name or code through the HashMap - O(1) average
     * 2. a trie prefix search that matches exactly ONE building
     * Anything vaguer returns null and the caller asks the user to choose.
     */
    public SearchEntry resolve(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }
        Integer exact = exactKeyToEntry.get(CampusGraph.normalise(text));
        if (exact != null) {
            return entries.get(exact);
        }
        List<SearchEntry> matches = suggest(text);
        return matches.size() == 1 ? matches.get(0) : null;
    }

    /** Entry for a building code, or null. */
    public SearchEntry findByCode(String code) {
        Integer id = exactKeyToEntry.get(CampusGraph.normalise(code));
        if (id == null) {
            return null;
        }
        SearchEntry entry = entries.get(id);
        return entry.code().equalsIgnoreCase(code == null ? "" : code.trim()) ? entry : null;
    }

    /** Entry for a graph vertex id, or null. */
    public SearchEntry findByBuildingId(int buildingId) {
        for (SearchEntry entry : entries) {
            if (entry.buildingId() == buildingId) {
                return entry;
            }
        }
        return null;
    }

    public List<SearchEntry> getAllEntries() {
        return List.copyOf(entries);
    }

    public int getEntryCount() {
        return entries.size();
    }

    public Trie getTrie() {
        return trie;
    }

    private static boolean isStopWord(String word) {
        for (String stopWord : STOP_WORDS) {
            if (stopWord.equalsIgnoreCase(word)) {
                return true;
            }
        }
        return false;
    }
}

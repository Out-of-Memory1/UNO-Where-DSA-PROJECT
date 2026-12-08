package com.unor.unowhere.controller;

import com.unor.unowhere.algorithm.BinarySearch;
import com.unor.unowhere.algorithm.MergeSort;
import com.unor.unowhere.model.Building;
import com.unor.unowhere.structures.CampusGraph;

import java.util.Comparator;
import java.util.List;

/**
 * The CAMPUS DIRECTORY (Functional Requirements FR-02 and FR-03).
 *
 * At start-up the buildings are sorted alphabetically with Merge Sort
 * ("System: Merge Sort Nodes" in the Section 4.4 user flow). Look-ups in the
 * sorted directory then use Binary Search: an exact name in O(log n) and all
 * names that start with a typed prefix in O(log n) plus the matches returned.
 */
public class CampusDirectory {

    /** Case-insensitive alphabetical order, the same order BinarySearch assumes. */
    public static final Comparator<Building> BY_NAME =
            Comparator.comparing((Building b) -> CampusGraph.normalise(b.name()));

    private final List<Building> sorted;

    public CampusDirectory(CampusGraph graph) {
        if (graph == null) {
            throw new IllegalArgumentException("The directory needs a campus graph");
        }
        this.sorted = List.copyOf(MergeSort.sort(graph.getAllBuildings(), BY_NAME));
    }

    /** All buildings in alphabetical order. */
    public List<Building> getSortedBuildings() {
        return sorted;
    }

    /** The building with exactly this name (case-insensitive), or null. */
    public Building findByName(String name) {
        int index = BinarySearch.findExact(sorted, name, Building::name);
        return index < 0 ? null : sorted.get(index);
    }

    /** Every building whose name starts with the prefix, in alphabetical order. */
    public List<Building> findByPrefix(String prefix) {
        int[] range = BinarySearch.prefixRange(sorted, prefix, Building::name);
        return sorted.subList(range[0], range[1]);
    }

    public int size() {
        return sorted.size();
    }
}

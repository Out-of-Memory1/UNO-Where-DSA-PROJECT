package com.unor.unowhere.algorithm;

import java.util.List;
import java.util.function.Function;

/**
 * BINARY SEARCH over the alphabetically sorted campus directory
 * (Functional Requirement FR-02; Section 4.1, Prelim iteration).
 *
 * Because the directory is sorted by Merge Sort, a name can be found by
 * repeatedly halving the search range instead of checking every entry.
 *
 * Keys are compared case-insensitively, matching the order produced by
 * CampusDirectory.
 *
 * Complexity: O(log n) comparisons per search, O(1) extra space.
 */
public final class BinarySearch {

    private BinarySearch() {
    }

    /**
     * Index of the element whose key equals the target, or -1 when absent.
     *
     * @param sorted list sorted by keyOf (case-insensitive)
     * @param target the key to find
     * @param keyOf extracts the comparison key from an element
     */
    public static <T> int findExact(List<T> sorted, String target, Function<T, String> keyOf) {
        if (sorted == null || keyOf == null || target == null) {
            return -1;
        }
        String wanted = normalise(target);
        if (wanted.isEmpty()) {
            return -1;
        }
        int index = lowerBound(sorted, wanted, keyOf);
        if (index < sorted.size() && normalise(keyOf.apply(sorted.get(index))).equals(wanted)) {
            return index;
        }
        return -1;
    }

    /**
     * Half-open range [start, end) of elements whose key starts with the
     * prefix. Two binary searches find the two ends, so the cost is O(log n)
     * however many elements match. An empty prefix matches nothing.
     *
     * @return an array {start, end}; start == end when nothing matches
     */
    public static <T> int[] prefixRange(List<T> sorted, String prefix, Function<T, String> keyOf) {
        if (sorted == null || keyOf == null || prefix == null) {
            return new int[] {0, 0};
        }
        String wanted = normalise(prefix);
        if (wanted.isEmpty()) {
            return new int[] {0, 0};
        }
        int start = lowerBound(sorted, wanted, keyOf);
        // Every key that starts with the prefix sorts before prefix + '\uFFFF'.
        int end = lowerBound(sorted, wanted + '\uFFFF', keyOf);
        return new int[] {start, end};
    }

    /** First index whose key is >= target (classic lower-bound binary search). */
    public static <T> int lowerBound(List<T> sorted, String target, Function<T, String> keyOf) {
        int low = 0;
        int high = sorted.size();
        while (low < high) {
            int middle = (low + high) >>> 1;
            if (normalise(keyOf.apply(sorted.get(middle))).compareTo(target) < 0) {
                low = middle + 1;
            } else {
                high = middle;
            }
        }
        return low;
    }

    private static String normalise(String text) {
        return text == null ? "" : text.trim().toLowerCase().replaceAll("\\s+", " ");
    }
}

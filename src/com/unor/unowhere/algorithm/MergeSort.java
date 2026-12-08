package com.unor.unowhere.algorithm;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * MERGE SORT - organises the campus directory alphabetically
 * (Functional Requirement FR-03; Section 4.1, Prelim iteration).
 *
 * The list is split in half, each half is sorted recursively, and the two
 * sorted halves are merged. Merge sort is chosen because it is always
 * O(n log n), even for already sorted input, and because it is STABLE:
 * buildings that compare equal keep their original order.
 *
 * Complexity: time O(n log n) in every case; space O(n) for the merge buffer.
 */
public final class MergeSort {

    private MergeSort() {
    }

    /**
     * Returns a new sorted list; the input list is not modified.
     *
     * @param items the elements to sort (null elements are not allowed)
     * @param comparator defines the order
     */
    public static <T> List<T> sort(List<T> items, Comparator<? super T> comparator) {
        if (items == null) {
            throw new IllegalArgumentException("Cannot sort a null list");
        }
        if (comparator == null) {
            throw new IllegalArgumentException("Merge sort needs a comparator");
        }
        List<T> working = new ArrayList<>(items);
        for (T item : working) {
            if (item == null) {
                throw new IllegalArgumentException("Cannot sort a list that contains null");
            }
        }
        List<T> buffer = new ArrayList<>(working);
        sortRange(working, buffer, 0, working.size(), comparator);
        return working;
    }

    /** Sorts working[low, high) using buffer as scratch space. */
    private static <T> void sortRange(List<T> working, List<T> buffer, int low, int high,
            Comparator<? super T> comparator) {
        if (high - low < 2) {
            return; // zero or one element is already sorted
        }
        int middle = (low + high) >>> 1;
        sortRange(working, buffer, low, middle, comparator);
        sortRange(working, buffer, middle, high, comparator);
        merge(working, buffer, low, middle, high, comparator);
    }

    private static <T> void merge(List<T> working, List<T> buffer, int low, int middle, int high,
            Comparator<? super T> comparator) {
        for (int i = low; i < high; i++) {
            buffer.set(i, working.get(i));
        }
        int left = low;
        int right = middle;
        int out = low;
        while (left < middle && right < high) {
            // "<= 0" takes from the left half on ties, which keeps the sort stable.
            if (comparator.compare(buffer.get(left), buffer.get(right)) <= 0) {
                working.set(out++, buffer.get(left++));
            } else {
                working.set(out++, buffer.get(right++));
            }
        }
        while (left < middle) {
            working.set(out++, buffer.get(left++));
        }
        while (right < high) {
            working.set(out++, buffer.get(right++));
        }
    }
}

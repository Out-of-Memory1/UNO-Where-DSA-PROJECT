package com.unor.unowhere.controller;

import com.unor.unowhere.config.AppConfig;
import com.unor.unowhere.model.SearchHistoryEntry;
import com.unor.unowhere.structures.SimpleStack;

import java.util.ArrayList;
import java.util.List;

/**
 * SEARCH HISTORY kept on a STACK (Section 4.3; Functional Requirement FR-06).
 *
 * The most recent search is always on top, which is exactly the order a
 * "Recent searches" list is shown in. Following the user flow in Section 4.4,
 * the history is displayed by POPPING the recent searches; the popped entries
 * are then pushed back so that viewing the history does not erase it.
 *
 * The history lives in memory only; it is cleared when the application closes.
 *
 * Complexity: record O(n) because the capacity and duplicate checks pass
 * through the stack once (n <= MAX_HISTORY, which is 10); newestFirst O(n).
 */
public class SearchHistory {

    private final SimpleStack<SearchHistoryEntry> stack = new SimpleStack<>();
    private final int capacity;

    public SearchHistory() {
        this(AppConfig.MAX_HISTORY);
    }

    public SearchHistory(int capacity) {
        if (capacity < 1) {
            throw new IllegalArgumentException("History capacity must be at least 1");
        }
        this.capacity = capacity;
    }

    /**
     * Pushes a new search on top. An older copy of the same trip is removed so
     * it appears only once, and the oldest entry is dropped once the capacity
     * is reached.
     */
    public void record(SearchHistoryEntry entry) {
        if (entry == null) {
            throw new IllegalArgumentException("Cannot record a null search");
        }
        // Pop everything onto a temporary stack, leaving out an older copy of this trip.
        SimpleStack<SearchHistoryEntry> temporary = new SimpleStack<>();
        while (!stack.isEmpty()) {
            SearchHistoryEntry top = stack.pop();
            if (!top.sameTripAs(entry)) {
                temporary.push(top);
            }
        }
        // The bottom of the history is now on top of the temporary stack: drop
        // the oldest entries until there is room for the new one.
        while (temporary.size() > capacity - 1) {
            temporary.pop();
        }
        while (!temporary.isEmpty()) {
            stack.push(temporary.pop());
        }
        stack.push(entry);
    }

    /** The most recent search, or null when the history is empty. */
    public SearchHistoryEntry mostRecent() {
        return stack.isEmpty() ? null : stack.peek();
    }

    /**
     * Pops every recent search (newest first) to build the list that the
     * History screen shows, then pushes them back in the original order.
     */
    public List<SearchHistoryEntry> newestFirst() {
        List<SearchHistoryEntry> list = new ArrayList<>();
        SimpleStack<SearchHistoryEntry> temporary = new SimpleStack<>();
        while (!stack.isEmpty()) {
            SearchHistoryEntry top = stack.pop();
            list.add(top);
            temporary.push(top);
        }
        while (!temporary.isEmpty()) {
            stack.push(temporary.pop());
        }
        return list;
    }

    public int size() {
        return stack.size();
    }

    public boolean isEmpty() {
        return stack.isEmpty();
    }

    public void clear() {
        while (!stack.isEmpty()) {
            stack.pop();
        }
    }
}

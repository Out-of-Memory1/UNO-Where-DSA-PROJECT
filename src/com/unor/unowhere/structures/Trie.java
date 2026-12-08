package com.unor.unowhere.structures;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Set;
import java.util.TreeMap;

/**
 * PREFIX TREE (TRIE) - the autocomplete engine behind the search fields
 * (Objective 2).
 *
 * A linear scan of every building name costs O(N * L) on every keystroke. A
 * trie walks one node per typed character, so locating the branch for a
 * prefix costs O(L) however many buildings the campus has.
 *
 * The trie maps a text key to a set of search-entry ids. A building is
 * indexed under several keys - its full name, its building code and each
 * word of its name - so "lib", "fray" and "108" all reach the
 * Fray Luis de Leon Library.
 *
 * Complexity: insert O(L); findByPrefix O(L + k) where k is the number of
 * nodes visited while collecting up to `limit` results; findExact O(L);
 * space O(total characters inserted).
 */
public class Trie {

    /** One character position in the tree. */
    private static final class TrieNode {
        // TreeMap keeps children in alphabetical order, so suggestions are
        // stable from one run to the next.
        private final Map<Character, TrieNode> children = new TreeMap<>();
        // Entry ids whose key ends exactly at this node.
        private final Set<Integer> entryIds = new LinkedHashSet<>();
    }

    private final TrieNode root = new TrieNode();
    private int keyCount = 0;

    /** Indexes one key against one entry id. Blank keys are ignored. */
    public void insert(String key, int entryId) {
        if (entryId < 0) {
            throw new IllegalArgumentException("Entry id cannot be negative");
        }
        String normalised = normalise(key);
        if (normalised.isEmpty()) {
            return;
        }
        TrieNode current = root;
        for (int i = 0; i < normalised.length(); i++) {
            current = current.children.computeIfAbsent(normalised.charAt(i), c -> new TrieNode());
        }
        if (current.entryIds.add(entryId)) {
            keyCount++;
        }
    }

    /**
     * Up to `limit` entry ids whose key starts with the prefix. Collection is
     * breadth-first, so the shortest completions are offered first. An empty
     * prefix returns an empty list.
     */
    public List<Integer> findByPrefix(String prefix, int limit) {
        List<Integer> results = new ArrayList<>();
        String normalised = normalise(prefix);
        if (limit <= 0 || normalised.isEmpty()) {
            return results;
        }
        TrieNode current = root; // step 1: descend, O(L)
        for (int i = 0; i < normalised.length(); i++) {
            current = current.children.get(normalised.charAt(i));
            if (current == null) {
                return results; // nothing starts like this
            }
        }
        Set<Integer> unique = new LinkedHashSet<>(); // step 2: breadth-first sweep
        Queue<TrieNode> queue = new ArrayDeque<>();
        queue.add(current);
        while (!queue.isEmpty() && unique.size() < limit) {
            TrieNode node = queue.poll();
            for (Integer entryId : node.entryIds) {
                unique.add(entryId);
                if (unique.size() >= limit) {
                    break;
                }
            }
            queue.addAll(node.children.values());
        }
        results.addAll(unique);
        return results;
    }

    /** Entry ids stored under exactly this key (no prefix matching). */
    public List<Integer> findExact(String key) {
        List<Integer> results = new ArrayList<>();
        String normalised = normalise(key);
        if (normalised.isEmpty()) {
            return results;
        }
        TrieNode current = root;
        for (int i = 0; i < normalised.length(); i++) {
            current = current.children.get(normalised.charAt(i));
            if (current == null) {
                return results;
            }
        }
        results.addAll(current.entryIds);
        return results;
    }

    /** Number of distinct key/entry pairs indexed. */
    public int getKeyCount() {
        return keyCount;
    }

    private static String normalise(String text) {
        return text == null ? "" : text.trim().toLowerCase().replaceAll("\\s+", " ");
    }
}

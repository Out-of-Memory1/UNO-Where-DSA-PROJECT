package com.unor.unowhere.structures;

/**
 * BINARY MIN-HEAP PRIORITY QUEUE used inside Dijkstra's algorithm (Objective 3).
 *
 * Dijkstra repeatedly asks "which unsettled building has the smallest
 * tentative distance?". Scanning an array costs O(V) per question, O(V^2) in
 * total. A binary heap answers in O(log V), bringing the search down to
 * O((V + E) log V).
 *
 * The positionOf[] index makes decreaseKey O(log V) as well; without it the
 * heap would first have to search for the vertex in O(V).
 *
 * Layout: children of index i are at 2i + 1 and 2i + 2, the parent of i is at
 * (i - 1) / 2. A parent's key is never larger than its children's keys, so
 * the smallest key is always at index 0.
 *
 * Complexity: insert, extractMin, decreaseKey O(log n); contains O(1); space O(n).
 */
public class MinHeap {

    private static final int ABSENT = -1;

    private final int[] heap; // heap[i] = vertex id stored at position i
    private final double[] key; // key[vertexId] = current tentative distance
    private final int[] positionOf; // positionOf[vertexId] = index in heap, or ABSENT
    private int size;

    /** @param capacity number of vertices; vertex ids must be 0 .. capacity - 1 */
    public MinHeap(int capacity) {
        if (capacity < 0) {
            throw new IllegalArgumentException("Heap capacity cannot be negative");
        }
        heap = new int[capacity];
        key = new double[capacity];
        positionOf = new int[capacity];
        for (int i = 0; i < capacity; i++) {
            positionOf[i] = ABSENT;
        }
        size = 0;
    }

    public boolean isEmpty() {
        return size == 0;
    }

    public int size() {
        return size;
    }

    public boolean contains(int vertexId) {
        requireValidVertex(vertexId);
        return positionOf[vertexId] != ABSENT;
    }

    /** Current key of a vertex that is in the heap. */
    public double keyOf(int vertexId) {
        requireValidVertex(vertexId);
        if (positionOf[vertexId] == ABSENT) {
            throw new IllegalStateException("Vertex " + vertexId + " is not in the heap");
        }
        return key[vertexId];
    }

    public void insert(int vertexId, double newKey) {
        requireValidVertex(vertexId);
        if (positionOf[vertexId] != ABSENT) {
            throw new IllegalStateException("Vertex " + vertexId + " is already in the heap");
        }
        if (Double.isNaN(newKey)) {
            throw new IllegalArgumentException("Heap key cannot be NaN");
        }
        key[vertexId] = newKey;
        heap[size] = vertexId;
        positionOf[vertexId] = size;
        size++;
        siftUp(size - 1);
    }

    /** Removes and returns the vertex with the smallest key. */
    public int extractMin() {
        if (isEmpty()) {
            throw new IllegalStateException("Cannot extract from an empty heap");
        }
        int smallest = heap[0];
        swap(0, size - 1); // move the last element to the root
        positionOf[smallest] = ABSENT;
        size--;
        if (size > 0) {
            siftDown(0); // and push it back down
        }
        return smallest;
    }

    /** Lowers the key of a vertex already in the heap and restores the heap order. */
    public void decreaseKey(int vertexId, double newKey) {
        requireValidVertex(vertexId);
        if (positionOf[vertexId] == ABSENT) {
            throw new IllegalStateException("Vertex " + vertexId + " is not in the heap");
        }
        if (newKey > key[vertexId]) {
            throw new IllegalArgumentException("decreaseKey cannot raise a key: "
                    + key[vertexId] + " -> " + newKey);
        }
        key[vertexId] = newKey;
        siftUp(positionOf[vertexId]); // a smaller key can only move upward
    }

    private void siftUp(int index) {
        while (index > 0) {
            int parent = (index - 1) / 2;
            if (key[heap[index]] < key[heap[parent]]) {
                swap(index, parent);
                index = parent;
            } else {
                return;
            }
        }
    }

    private void siftDown(int index) {
        while (true) {
            int left = 2 * index + 1;
            int right = 2 * index + 2;
            int smallest = index;
            if (left < size && key[heap[left]] < key[heap[smallest]]) {
                smallest = left;
            }
            if (right < size && key[heap[right]] < key[heap[smallest]]) {
                smallest = right;
            }
            if (smallest == index) {
                return;
            }
            swap(index, smallest);
            index = smallest;
        }
    }

    /** Swaps two heap positions and keeps positionOf[] consistent. */
    private void swap(int i, int j) {
        int a = heap[i];
        int b = heap[j];
        heap[i] = b;
        heap[j] = a;
        positionOf[b] = i;
        positionOf[a] = j;
    }

    private void requireValidVertex(int vertexId) {
        if (vertexId < 0 || vertexId >= heap.length) {
            throw new IllegalArgumentException("Vertex id " + vertexId
                    + " is outside the heap capacity of " + heap.length);
        }
    }
}

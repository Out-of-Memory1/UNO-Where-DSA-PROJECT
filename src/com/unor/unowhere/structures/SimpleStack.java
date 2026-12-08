package com.unor.unowhere.structures;

import java.util.NoSuchElementException;

/**
 * STACK (last in, first out), written by hand on a resizable array.
 *
 * It is used in two places described in the paper:
 * 1. DijkstraPathfinder - reverses the predecessor chain so the route reads
 * from start to destination (Objective 4).
 * 2. SearchHistory - keeps the user's recent searches, newest on top
 * (Section 4.3 and Functional Requirement FR-06).
 *
 * The generic type parameter T gives compile-time type safety.
 *
 * Complexity: push O(1) amortised, pop / peek / isEmpty / size O(1); space O(n).
 */
public class SimpleStack<T> {

    private static final int DEFAULT_CAPACITY = 16;

    private Object[] items;
    private int size;

    public SimpleStack() {
        this(DEFAULT_CAPACITY);
    }

    public SimpleStack(int initialCapacity) {
        items = new Object[Math.max(1, initialCapacity)];
        size = 0;
    }

    public void push(T item) {
        if (size == items.length) {
            grow();
        }
        items[size] = item;
        size++;
    }

    @SuppressWarnings("unchecked")
    public T pop() {
        if (isEmpty()) {
            throw new NoSuchElementException("Cannot pop from an empty stack");
        }
        size--;
        T item = (T) items[size];
        items[size] = null; // release the reference for the garbage collector
        return item;
    }

    @SuppressWarnings("unchecked")
    public T peek() {
        if (isEmpty()) {
            throw new NoSuchElementException("Cannot peek into an empty stack");
        }
        return (T) items[size - 1];
    }

    public boolean isEmpty() {
        return size == 0;
    }

    public int size() {
        return size;
    }

    /** Doubles the capacity of the underlying array when it is full. */
    private void grow() {
        Object[] bigger = new Object[items.length * 2];
        System.arraycopy(items, 0, bigger, 0, items.length);
        items = bigger;
    }
}

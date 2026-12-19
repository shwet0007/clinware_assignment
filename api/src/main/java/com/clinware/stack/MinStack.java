package com.clinware.stack;

public class MinStack {
    private long[] values = new long[16];
    // Each depth remembers the minimum of the entire prefix ending there.
    private long[] minimums = new long[values.length];
    private int size;

    public synchronized void push(long value) {
        if (size == values.length) grow();
        values[size] = value;
        minimums[size] = size == 0 ? value : Math.min(value, minimums[size - 1]);
        size++;
    }

    private void grow() {
        // Double in long arithmetic and publish both buffers only after copying.
        int capacity = (int) Math.min(2L * size, Integer.MAX_VALUE);
        if (capacity == size) throw new OutOfMemoryError("Stack exceeds Java array limit");
        long[] nextValues = new long[capacity];
        long[] nextMinimums = new long[capacity];
        System.arraycopy(values, 0, nextValues, 0, size);
        System.arraycopy(minimums, 0, nextMinimums, 0, size);
        values = nextValues;
        minimums = nextMinimums;
    }

    private void requireValue() {
        if (size == 0) throw new IllegalStateException("Stack is empty");
    }

    public synchronized long pop() {
        requireValue();
        return values[--size];
    }

    public synchronized long peek() {
        requireValue();
        return values[size - 1];
    }

    public synchronized long min() {
        requireValue();
        return minimums[size - 1];
    }

    public synchronized int size() {
        return size;
    }

    public synchronized boolean isEmpty() {
        return size == 0;
    }

    public synchronized void clear() {
        size = 0;
    }

    public synchronized long[] toArray() {
        long[] copy = new long[size];
        System.arraycopy(values, 0, copy, 0, size);
        return copy;
    }
}

package com.clinware.stack;

public record StackState(String[] items, int size, String top, String min) {
    public static StackState of(MinStack stack) {
        synchronized (stack) {
            long[] values = stack.toArray();
            String[] items = new String[values.length];
            for (int i = 0; i < values.length; i++) {
                items[i] = Long.toString(values[i]);
            }
            return new StackState(items, items.length,
                    stack.isEmpty() ? null : items[items.length - 1],
                    stack.isEmpty() ? null : Long.toString(stack.min()));
        }
    }
}

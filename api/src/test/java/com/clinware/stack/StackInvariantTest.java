package com.clinware.stack;

import java.util.Arrays;
import java.util.Random;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class StackInvariantTest {
    private final MinStack stack = new MinStack();

    @Test
    void emptyAndReuse() {
        for (int i = 0; i < 3; i++) {
            assertTrue(stack.isEmpty());
            assertThrows(IllegalStateException.class, stack::pop);
            assertThrows(IllegalStateException.class, stack::peek);
            assertThrows(IllegalStateException.class, stack::min);
            assertEquals(0, stack.size());
            assertArrayEquals(new long[0], stack.toArray());
            stack.clear();
            stack.push(-5);
            assertEquals(-5, stack.peek());
            assertEquals(-5, stack.peek());
            assertEquals(-5, stack.min());
            stack.clear();
        }
    }

    @Test
    void growthAndMinimumRestoration() {
        for (int sign : new int[]{1, -1, 0}) {
            for (int i = 1; i <= 10000; i++) {
                stack.push(sign * i);
                assertEquals(Math.min(sign, sign * i), stack.min());
            }
            for (int i = 10000; i > 0; i--) {
                assertEquals(Math.min(sign, sign * i), stack.min());
                assertEquals(sign * i, stack.pop());
            }
        }
    }

    @Test
    void snapshotsAndDuplicateExtremes() {
        stack.push(Long.MAX_VALUE);
        stack.push(Long.MIN_VALUE);
        stack.push(Long.MIN_VALUE);
        long[] copy = stack.toArray();
        copy[0] = 0;
        StackState snapshot = StackState.of(stack);
        stack.pop();
        assertEquals(Long.MIN_VALUE, stack.min());
        stack.pop();
        assertEquals(Long.MAX_VALUE, stack.min());
        stack.clear();
        stack.push(1);
        assertArrayEquals(new String[]{"9223372036854775807", "-9223372036854775808",
                "-9223372036854775808"}, snapshot.items());
    }

    @Test
    void randomizedReference() {
        long seed = 20261219L;
        Random random = new Random(seed);
        long[] oracle = new long[10000];
        int size = 0;
        for (int i = 0; i < oracle.length; i++) {
            String context = "seed=" + seed + ", step=" + i;
            int action = random.nextInt(12);
            if (size == 0 || action < 6) {
                long value = switch (random.nextInt(5)) {
                    case 0 -> Long.MIN_VALUE;
                    case 1 -> Long.MAX_VALUE;
                    case 2 -> 0;
                    case 3 -> random.nextInt(11) - 5;
                    default -> random.nextLong();
                };
                oracle[size++] = value;
                stack.push(value);
            } else if (action < 9) {
                assertEquals(oracle[--size], stack.pop(), context);
            } else if (action == 9) {
                size = 0;
                stack.clear();
            }
            assertEquals(size, stack.size(), context);
            assertEquals(size == 0, stack.isEmpty(), context);
            assertArrayEquals(Arrays.copyOf(oracle, size), stack.toArray(), context);
            if (size > 0) {
                assertEquals(oracle[size - 1], stack.peek(), context);
                long min = oracle[0];
                for (int j = 1; j < size; j++) min = Math.min(min, oracle[j]);
                assertEquals(min, stack.min(), context);
            }
        }
    }
}

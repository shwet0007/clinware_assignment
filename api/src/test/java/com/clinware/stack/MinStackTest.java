package com.clinware.stack;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MinStackTest {

    @Test
    void pushPopIsLastInFirstOut() {
        MinStack s = new MinStack();
        s.push(1);
        s.push(2);
        s.push(3);
        assertEquals(3, s.pop());
        assertEquals(2, s.pop());
        assertEquals(1, s.pop());
        assertTrue(s.isEmpty());
    }

    @Test
    void peekDoesNotRemove() {
        MinStack s = new MinStack();
        s.push(10);
        assertEquals(10, s.peek());
        assertEquals(1, s.size());
    }

    @Test
    void minTracksSmallestValue() {
        MinStack s = new MinStack();
        s.push(5);
        s.push(2);
        s.push(8);
        assertEquals(2, s.min());
        s.pop();
        s.pop();
        assertEquals(5, s.min());
    }
}

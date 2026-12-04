package com.nextstop.dsa;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class MinHeapTest {
    @Test void removesValuesInAscendingOrderAndGrows() {
        MinHeap heap = new MinHeap(1);
        heap.insert(9); heap.insert(2); heap.insert(7); heap.insert(1);
        assertEquals(1, heap.removeMin());
        assertEquals(2, heap.removeMin());
        assertEquals(7, heap.removeMin());
        assertEquals(9, heap.removeMin());
        assertTrue(heap.isEmpty());
    }
    @Test void rejectsRemovingFromEmptyHeap() {
        assertThrows(IllegalStateException.class, () -> new MinHeap(0).removeMin());
    }
}

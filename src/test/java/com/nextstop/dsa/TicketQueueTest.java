package com.nextstop.dsa;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class TicketQueueTest {
    @Test void preservesFifoOrderAndCanBeReusedAfterEmpty() {
        TicketQueue<String> queue = new TicketQueue<>();
        assertNull(queue.dequeue());
        queue.enqueue("first"); queue.enqueue("second");
        assertEquals("first", queue.dequeue());
        assertEquals("second", queue.dequeue());
        assertTrue(queue.isEmpty());
        queue.enqueue("third");
        assertEquals("third", queue.dequeue());
        assertNull(queue.dequeue());
    }
}

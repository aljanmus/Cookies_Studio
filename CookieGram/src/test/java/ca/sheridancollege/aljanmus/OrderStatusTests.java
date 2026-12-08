package ca.sheridancollege.aljanmus;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

import ca.sheridancollege.aljanmus.models.OrderStatus;

public class OrderStatusTests {

    @Test
    public void testPendingStatus() {

        assertEquals(OrderStatus.PENDING,
                OrderStatus.valueOf("PENDING"));
    }

    @Test
    public void testCompletedStatus() {

        assertEquals(OrderStatus.COMPLETED,
                OrderStatus.valueOf("COMPLETED"));
    }

    @Test
    public void testCancelledStatus() {

        assertEquals(OrderStatus.CANCELLED,
                OrderStatus.valueOf("CANCELLED"));
    }

    @Test
    public void testTotalOrderStatuses() {

        assertEquals(3, OrderStatus.values().length);
    }

    @Test
    public void testInvalidOrderStatus() {

        assertThrows(IllegalArgumentException.class, () -> {
            OrderStatus.valueOf("INVALID");
        });
    }
}
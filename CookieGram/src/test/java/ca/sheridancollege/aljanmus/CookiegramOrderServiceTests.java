package ca.sheridancollege.aljanmus;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import ca.sheridancollege.aljanmus.beans.CookiegramOrder;
import ca.sheridancollege.aljanmus.models.OrderStatus;
import ca.sheridancollege.aljanmus.repositories.CookiegramOrderRepository;
import ca.sheridancollege.aljanmus.services.CookiegramOrderService;

public class CookiegramOrderServiceTests {

    private CookiegramOrderRepository orderRepository;
    private CookiegramOrderService orderService;

    @BeforeEach
    public void setUp() {

        orderRepository = mock(CookiegramOrderRepository.class);

        orderService = new CookiegramOrderService(orderRepository);

        when(orderRepository.save(any(CookiegramOrder.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    public void testPlaceOrder() {

        CookiegramOrder order = orderService.placeOrder(
                "Bhagya", "Mustafa", "Happy Birthday!");

        assertNotNull(order);

        assertEquals("Bhagya", order.getSenderName());

        assertEquals("Mustafa", order.getRecipientName());

        assertEquals("Happy Birthday!", order.getMessage());
    }

    @Test
    public void testDefaultOrderStatus() {

        CookiegramOrder order = orderService.placeOrder(
                "Bhagya", "Muhammad", "Thank you!");

        assertEquals(OrderStatus.PENDING, order.getStatus());
    }

    @Test
    public void testOrderCreationTime() {

        CookiegramOrder order = orderService.placeOrder(
                "Bhagya", "Mustafa", "Congratulations!");

        assertNotNull(order.getCreatedAt());
    }

    @Test
    public void testOrderSavedToRepository() {

        CookiegramOrder order = orderService.placeOrder(
                "Bhagya", "Muhammad", "Best wishes!");

        verify(orderRepository, times(1)).save(order);
    }

    @Test
    public void testOrderWithoutMessage() {

        CookiegramOrder order = orderService.placeOrder(
                "Bhagya", "Mustafa", null);

        assertNotNull(order);

        assertNull(order.getMessage());

        assertEquals(OrderStatus.PENDING, order.getStatus());
    }

    @Test
    public void testMultipleOrders() {

        CookiegramOrder firstOrder = orderService.placeOrder(
                "Bhagya", "Mustafa", "Happy Birthday!");

        CookiegramOrder secondOrder = orderService.placeOrder(
                "Mustafa", "Muhammad", "Thank you!");

        assertNotSame(firstOrder, secondOrder);

        assertEquals("Bhagya", firstOrder.getSenderName());

        assertEquals("Mustafa", secondOrder.getSenderName());

        verify(orderRepository, times(2))
                .save(any(CookiegramOrder.class));
    }
}
package ca.sheridancollege.aljanmus;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.security.Principal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.ui.ExtendedModelMap;
import org.springframework.web.servlet.mvc.support.RedirectAttributesModelMap;

import ca.sheridancollege.aljanmus.beans.Product;
import ca.sheridancollege.aljanmus.beans.ShopOrder;
import ca.sheridancollege.aljanmus.controllers.ShopController;
import ca.sheridancollege.aljanmus.models.Cart;
import ca.sheridancollege.aljanmus.repositories.ShopOrderRepository;
import ca.sheridancollege.aljanmus.services.DeliveryDateService;
import ca.sheridancollege.aljanmus.services.EmailReceiptService;
import ca.sheridancollege.aljanmus.services.ProductCatalog;

public class ShopControllerTests {

    private Cart cart;
    private ProductCatalog productCatalog;
    private DeliveryDateService deliveryDateService;
    private EmailReceiptService emailReceiptService;
    private ShopOrderRepository orderRepository;

    private ShopController controller;
    private ExtendedModelMap model;
    private RedirectAttributesModelMap redirectAttributes;
    private Principal principal;
    private Product product;

    @BeforeEach
    public void setUp() {

        cart = new Cart();

        productCatalog = mock(ProductCatalog.class);

        deliveryDateService = mock(DeliveryDateService.class);

        emailReceiptService = mock(EmailReceiptService.class);

        orderRepository = mock(ShopOrderRepository.class);

        controller = new ShopController(
                cart,
                productCatalog,
                deliveryDateService,
                emailReceiptService,
                orderRepository);

        model = new ExtendedModelMap();

        redirectAttributes = new RedirectAttributesModelMap();

        principal = () -> "bhagya@example.com";

        product = new Product(
                "cookie1",
                "Cookies",
                "Chocolate Cookie",
                "Chocolate chip cookie",
                new BigDecimal("2.50"),
                "cookie.jpg",
                "Flour, sugar, chocolate",
                "Wheat",
                "Milk");

        when(productCatalog.getProducts())
                .thenReturn(List.of(product));

        when(emailReceiptService.generateReceiptNumber())
                .thenReturn("CG-1234ABCD");

        when(deliveryDateService.format(
                LocalDate.of(2026, 12, 10)))
                .thenReturn("Thursday, December 10");
    }

    private ShopOrder createSampleOrder() {

        return new ShopOrder(
                "Customer",
                "Bhagya",
                "bhagya@example.com",
                "Brampton",
                "2 × Chocolate Cookie",
                new BigDecimal("5.00"),
                "",
                "CG-1234ABCD",
                "bhagya@example.com",
                "Pickup",
                "Thursday, December 10",
                null);
    }

    // Test 1: Product display and grouping.

    @Test
    public void testProductDisplay() {

        String result = controller.products(model);

        assertEquals("products", result);

        assertEquals(
                Map.of("Cookies", List.of(product)),
                model.get("productsByCategory"));

        assertEquals(0, model.get("cartCount"));
    }

    // Test 2: Add a valid product.

    @Test
    public void testAddValidProduct() {

        String result = controller.addToCart(
                "cookie1", 2, redirectAttributes);

        assertEquals("redirect:/products", result);

        assertEquals(2, cart.getCount());

        assertTrue(redirectAttributes.getFlashAttributes()
                .containsKey("success"));
    }

    // Test 3: Reject an invalid product.

    @Test
    public void testAddInvalidProduct() {

        String result = controller.addToCart(
                "invalid-cookie", 2, redirectAttributes);

        assertEquals("redirect:/products", result);

        assertTrue(cart.isEmpty());

        assertTrue(redirectAttributes.getFlashAttributes()
                .containsKey("error"));
    }

    // Test 4: Update a valid quantity.

    @Test
    public void testUpdateValidQuantity() {

        cart.add("cookie1", 2);

        String result = controller.updateCartQuantity(
                "cookie1", 5, redirectAttributes);

        assertEquals("redirect:/cart", result);

        assertEquals(5, cart.getCount());

        assertTrue(redirectAttributes.getFlashAttributes()
                .containsKey("success"));
    }

    // Test 5: Reject an invalid quantity.

    @Test
    public void testUpdateInvalidQuantity() {

        cart.add("cookie1", 2);

        String result = controller.updateCartQuantity(
                "cookie1", 51, redirectAttributes);

        assertEquals("redirect:/cart", result);

        assertEquals(2, cart.getCount());

        assertTrue(redirectAttributes.getFlashAttributes()
                .containsKey("error"));
    }

    // Test 6: Remove a product from the cart.

    @Test
    public void testRemoveProduct() {

        cart.add("cookie1", 2);

        String result = controller.removeFromCart("cookie1");

        assertEquals("redirect:/cart", result);

        assertTrue(cart.isEmpty());
    }

    // Test 7: Prevent checkout with an empty cart.

    @Test
    public void testEmptyCartCheckout() {

        String result = controller.guestCheckout(
                model, redirectAttributes);

        assertEquals("redirect:/cart", result);

        assertTrue(redirectAttributes.getFlashAttributes()
                .containsKey("error"));
    }

    // Test 8: Place a guest pickup order.

    @Test
    public void testGuestPickupOrder() {

        cart.add("cookie1", 2);

        String result = controller.placeGuestOrder(
                "Bhagya",
                "bhagya@example.com",
                "Brampton",
                "",
                "pickup",
                "2026-12-10",
                redirectAttributes);

        assertEquals("redirect:/guest/confirmation", result);

        ArgumentCaptor<ShopOrder> captor =
                ArgumentCaptor.forClass(ShopOrder.class);

        verify(orderRepository).save(captor.capture());

        ShopOrder order = captor.getValue();

        assertEquals("Guest", order.getType());

        assertEquals("Pickup", order.getFulfillment());

        assertEquals("Pending", order.getStatus());

        assertEquals(new BigDecimal("5.00"), order.getTotal());

        assertEquals("CG-1234ABCD", order.getOrderNumber());

        assertNull(order.getCustomerUsername());

        assertNull(order.getTrackingNumber());

        assertTrue(cart.isEmpty());
    }

    // Test 9: Place a customer delivery order.

    @Test
    public void testCustomerDeliveryOrder() {

        cart.add("cookie1", 3);

        String result = controller.placeCustomerOrder(
                "Bhagya",
                "bhagya@example.com",
                "Brampton",
                "Leave at the door",
                "delivery",
                "2026-12-10",
                principal,
                redirectAttributes);

        assertEquals("redirect:/customer/delivery", result);

        ArgumentCaptor<ShopOrder> captor =
                ArgumentCaptor.forClass(ShopOrder.class);

        verify(orderRepository).save(captor.capture());

        ShopOrder order = captor.getValue();

        assertEquals("Customer", order.getType());

        assertEquals("Delivery", order.getFulfillment());

        assertEquals("bhagya@example.com",
                order.getCustomerUsername());

        assertEquals(new BigDecimal("7.50"), order.getTotal());

        assertEquals("Leave at the door",
                order.getSpecialInstructions());

        assertNotNull(order.getTrackingNumber());

        assertTrue(order.getTrackingNumber()
                .matches("DD-[A-F0-9]{8}"));

        assertTrue(cart.isEmpty());
    }

    // Test 10: Reject an invalid email address.

    @Test
    public void testInvalidEmail() {

        cart.add("cookie1", 2);

        String result = controller.placeGuestOrder(
                "Bhagya",
                "invalid-email",
                "Brampton",
                "",
                "pickup",
                "2026-12-10",
                redirectAttributes);

        assertEquals("redirect:/guest/checkout", result);

        assertTrue(redirectAttributes.getFlashAttributes()
                .containsKey("error"));

        verify(orderRepository, never())
                .save(any(ShopOrder.class));

        assertEquals(2, cart.getCount());
    }

    // Test 11: Reject an invalid delivery date.

    @Test
    public void testInvalidDeliveryDate() {

        cart.add("cookie1", 2);

        when(deliveryDateService.checkDate(null))
                .thenReturn("Please choose a delivery date.");

        String result = controller.placeGuestOrder(
                "Bhagya",
                "bhagya@example.com",
                "Brampton",
                "",
                "delivery",
                "invalid-date",
                redirectAttributes);

        assertEquals("redirect:/guest/checkout", result);

        assertEquals(
                "Please choose a delivery date.",
                redirectAttributes.getFlashAttributes()
                        .get("error"));

        verify(orderRepository, never())
                .save(any(ShopOrder.class));

        assertEquals(2, cart.getCount());
    }

    // Test 12: Employee updates order status.

    @Test
    public void testUpdateOrderStatus() {

        ShopOrder order = createSampleOrder();

        when(orderRepository.findById(1L))
                .thenReturn(Optional.of(order));

        String result = controller.updateOrderStatus(
                1L, "Preparing", redirectAttributes);

        assertEquals("redirect:/employee/orders", result);

        assertEquals("Preparing", order.getStatus());

        verify(orderRepository).save(order);

        assertTrue(redirectAttributes.getFlashAttributes()
                .containsKey("success"));
    }

    // Test 13: Employee cancels an order.

    @Test
    public void testCancelOrder() {

        ShopOrder order = createSampleOrder();

        when(orderRepository.findById(1L))
                .thenReturn(Optional.of(order));

        String result = controller.cancelOrder(
                1L, redirectAttributes);

        assertEquals(
                "redirect:/employee/orders/details?orderIndex=1",
                result);

        assertEquals("Cancelled", order.getStatus());

        verify(orderRepository).save(order);
    }

    // Test 14: Prevent unauthorized order cancellation.

    @Test
    public void testUnauthorizedCustomerCancellation() {

        ShopOrder order = createSampleOrder();

        Principal anotherCustomer =
                () -> "another@example.com";

        when(orderRepository.findById(1L))
                .thenReturn(Optional.of(order));

        String result = controller.cancelCustomerOrder(
                1L, anotherCustomer, redirectAttributes);

        assertEquals("redirect:/customer/orders", result);

        assertEquals("Pending", order.getStatus());

        assertEquals(
                "You are not allowed to cancel this order.",
                redirectAttributes.getFlashAttributes()
                        .get("error"));

        verify(orderRepository, never())
                .save(any(ShopOrder.class));
    }

    // Test 15: Display customer order history.

    @Test
    public void testCustomerOrderHistory() {

        ShopOrder order = createSampleOrder();

        when(orderRepository
                .findByCustomerUsernameOrderByIdAsc(
                        "bhagya@example.com"))
                .thenReturn(List.of(order));

        String result = controller.viewCustomerOrders(
                principal, model);

        assertEquals("customer-orders", result);

        assertEquals(List.of(order), model.get("orders"));

        verify(orderRepository)
                .findByCustomerUsernameOrderByIdAsc(
                        "bhagya@example.com");
    }
}
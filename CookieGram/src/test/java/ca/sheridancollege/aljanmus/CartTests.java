package ca.sheridancollege.aljanmus;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import ca.sheridancollege.aljanmus.models.Cart;

public class CartTests {

    private Cart cart;

    @BeforeEach
    public void setUp() {
        cart = new Cart();
    }

    @Test
    public void testEmptyCart() {
        assertTrue(cart.isEmpty());
        assertEquals(0, cart.getCount());
    }

    @Test
    public void testAddProduct() {
        cart.add("cookie1", 2);

        assertFalse(cart.isEmpty());
        assertEquals(2, cart.getItems().get("cookie1"));
    }

    @Test
    public void testAddSameProduct() {
        cart.add("cookie1", 2);
        cart.add("cookie1", 3);

        assertEquals(5, cart.getItems().get("cookie1"));
    }

    @Test
    public void testAddMultipleProducts() {
        cart.add("cookie1", 2);
        cart.add("cookie2", 3);

        assertEquals(2, cart.getItems().size());
        assertEquals(5, cart.getCount());
    }

    @Test
    public void testMaximumQuantity() {
        cart.add("cookie1", 50);

        assertEquals(50, cart.getItems().get("cookie1"));
    }

    @Test
    public void testExceedMaximumQuantity() {
        cart.add("cookie1", 51);

        assertEquals(50, cart.getItems().get("cookie1"));
    }

    @Test
    public void testCombinedQuantityLimit() {
        cart.add("cookie1", 40);
        cart.add("cookie1", 20);

        assertEquals(50, cart.getItems().get("cookie1"));
    }

    @Test
    public void testRemoveProduct() {
        cart.add("cookie1", 2);
        cart.remove("cookie1");

        assertTrue(cart.isEmpty());
    }

    @Test
    public void testRemoveNonExistingProduct() {
        cart.add("cookie1", 2);
        cart.remove("cookie2");

        assertEquals(2, cart.getCount());
    }

    @Test
    public void testUpdateQuantity() {
        cart.add("cookie1", 2);
        cart.updateQuantity("cookie1", 5);

        assertEquals(5, cart.getItems().get("cookie1"));
    }

    @Test
    public void testUpdateMinimumQuantity() {
        cart.add("cookie1", 2);
        cart.updateQuantity("cookie1", 1);

        assertEquals(1, cart.getItems().get("cookie1"));
    }

    @Test
    public void testUpdateMaximumQuantity() {
        cart.add("cookie1", 2);
        cart.updateQuantity("cookie1", 50);

        assertEquals(50, cart.getItems().get("cookie1"));
    }

    @Test
    public void testUpdateZeroQuantity() {
        cart.add("cookie1", 2);
        cart.updateQuantity("cookie1", 0);

        assertEquals(2, cart.getItems().get("cookie1"));
    }

    @Test
    public void testUpdateNegativeQuantity() {
        cart.add("cookie1", 2);
        cart.updateQuantity("cookie1", -1);

        assertEquals(2, cart.getItems().get("cookie1"));
    }

    @Test
    public void testUpdateAboveMaximumQuantity() {
        cart.add("cookie1", 2);
        cart.updateQuantity("cookie1", 51);

        assertEquals(2, cart.getItems().get("cookie1"));
    }

    @Test
    public void testUpdateNonExistingProduct() {
        cart.updateQuantity("cookie1", 5);

        assertTrue(cart.isEmpty());
    }

    @Test
    public void testClearCart() {
        cart.add("cookie1", 2);
        cart.add("cookie2", 3);
        cart.clear();

        assertTrue(cart.isEmpty());
        assertEquals(0, cart.getCount());
    }

    @Test
    public void testCartItemsCopy() {
        cart.add("cookie1", 2);
        cart.getItems().clear();

        assertEquals(2, cart.getCount());
        assertFalse(cart.isEmpty());
    }

    @Test
    public void testSeparateCartInstances() {
        Cart secondCart = new Cart();

        cart.add("cookie1", 2);

        assertTrue(secondCart.isEmpty());
        assertEquals(2, cart.getCount());
    }
}
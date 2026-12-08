package ca.sheridancollege.aljanmus;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import ca.sheridancollege.aljanmus.beans.Product;
import ca.sheridancollege.aljanmus.models.CartItem;

public class CartItemTests {

    private Product product;

    @BeforeEach
    public void setUp() {

        product = new Product(
                "cookie1",
                "Cookies",
                "Chocolate Chip",
                "Chocolate chip cookie",
                new BigDecimal("2.50"),
                "cookie.jpg",
                "Flour, sugar, chocolate",
                "Wheat",
                "Nuts"
        );
    }

    @Test
    public void testGetProduct() {

        CartItem item = new CartItem(product, 2);

        assertSame(product, item.getProduct());
        assertEquals("Chocolate Chip", item.getProduct().getName());
    }

    @Test
    public void testGetQuantity() {

        CartItem item = new CartItem(product, 3);

        assertEquals(3, item.getQuantity());
    }

    @Test
    public void testSubtotalSingleCookie() {

        CartItem item = new CartItem(product, 1);

        assertEquals(new BigDecimal("2.50"), item.getSubtotal());
    }

    @Test
    public void testSubtotalMultipleCookies() {

        CartItem item = new CartItem(product, 4);

        assertEquals(new BigDecimal("10.00"), item.getSubtotal());
    }

    @Test
    public void testSubtotalMaximumQuantity() {

        CartItem item = new CartItem(product, 50);

        assertEquals(new BigDecimal("125.00"), item.getSubtotal());
    }

    @Test
    public void testSubtotalDecimalPrice() {

        product.updatePrice(new BigDecimal("2.99"));

        CartItem item = new CartItem(product, 3);

        assertEquals(new BigDecimal("8.97"), item.getSubtotal());
    }

    @Test
    public void testSubtotalZeroPrice() {

        product.updatePrice(new BigDecimal("0.00"));

        CartItem item = new CartItem(product, 5);

        assertEquals(new BigDecimal("0.00"), item.getSubtotal());
    }
}
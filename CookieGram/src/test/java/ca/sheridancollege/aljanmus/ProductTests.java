package ca.sheridancollege.aljanmus;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import ca.sheridancollege.aljanmus.beans.Product;

public class ProductTests {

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
    public void testProductId() {
        assertEquals("cookie1", product.getId());
    }

    @Test
    public void testProductCategory() {
        assertEquals("Cookies", product.getCategory());
    }

    @Test
    public void testProductName() {
        assertEquals("Chocolate Chip", product.getName());
    }

    @Test
    public void testProductDescription() {
        assertEquals("Chocolate chip cookie",
                product.getDescription());
    }

    @Test
    public void testProductPrice() {
        assertEquals(new BigDecimal("2.50"),
                product.getPrice());
    }

    @Test
    public void testProductImage() {
        assertEquals("cookie.jpg", product.getImage());
    }

    @Test
    public void testProductIngredients() {
        assertEquals("Flour, sugar, chocolate",
                product.getIngredients());
    }

    @Test
    public void testProductAllergens() {
        assertEquals("Wheat", product.getAllergens());
    }

    @Test
    public void testProductMayContain() {
        assertEquals("Nuts", product.getMayContain());
    }

    @Test
    public void testUpdatePrice() {

        product.updatePrice(new BigDecimal("3.50"));

        assertEquals(new BigDecimal("3.50"),
                product.getPrice());
    }

    @Test
    public void testUpdateIngredientInformation() {

        product.setIngredientInformation(
                "Oats, sugar",
                "Oats",
                "Milk"
        );

        assertEquals("Oats, sugar", product.getIngredients());
        assertEquals("Oats", product.getAllergens());
        assertEquals("Milk", product.getMayContain());
    }

    @Test
    public void testNullIngredients() {

        assertThrows(IllegalArgumentException.class, () -> {
            product.setIngredientInformation(
                    null, "Wheat", "Nuts");
        });
    }

    @Test
    public void testEmptyIngredients() {

        assertThrows(IllegalArgumentException.class, () -> {
            product.setIngredientInformation(
                    "", "Wheat", "Nuts");
        });
    }

    @Test
    public void testBlankIngredients() {

        assertThrows(IllegalArgumentException.class, () -> {
            product.setIngredientInformation(
                    "   ", "Wheat", "Nuts");
        });
    }

    @Test
    public void testNullAllergens() {

        product.setIngredientInformation(
                "Flour, sugar", null, "Nuts");

        assertEquals("", product.getAllergens());
    }

    @Test
    public void testNullMayContain() {

        product.setIngredientInformation(
                "Flour, sugar", "Wheat", null);

        assertEquals("", product.getMayContain());
    }

    @Test
    public void testInvalidUpdatePreservesIngredients() {

        assertThrows(IllegalArgumentException.class, () -> {
            product.setIngredientInformation("", null, null);
        });

        assertEquals("Flour, sugar, chocolate",
                product.getIngredients());

        assertEquals("Wheat", product.getAllergens());
        assertEquals("Nuts", product.getMayContain());
    }
}
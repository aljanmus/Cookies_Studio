package ca.sheridancollege.aljanmus;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Sort;

import ca.sheridancollege.aljanmus.beans.Product;
import ca.sheridancollege.aljanmus.repositories.ProductRepository;
import ca.sheridancollege.aljanmus.services.ProductCatalog;

public class ProductCatalogTests {

    private ProductRepository productRepository;
    private ProductCatalog productCatalog;
    private Product product;

    @BeforeEach
    public void setUp() {

        productRepository = mock(ProductRepository.class);

        productCatalog = new ProductCatalog(productRepository);

        product = new Product(
                "chocolate-chip",
                "Classic",
                "Chocolate Chip",
                "Classic chocolate chip cookie",
                new BigDecimal("2.50"),
                "chocolate.jpeg",
                "Flour, sugar, chocolate",
                "Wheat, Milk, Eggs, Soy",
                "Peanuts, Tree nuts");
    }

    @Test
    public void testGetProducts() {

        when(productRepository.findAll(
                Sort.by("category", "name")))
                .thenReturn(List.of(product));

        List<Product> products = productCatalog.getProducts();

        assertEquals(1, products.size());

        assertEquals("Chocolate Chip",
                products.get(0).getName());
    }

    @Test
    public void testGetEmptyProductList() {

        when(productRepository.findAll(
                Sort.by("category", "name")))
                .thenReturn(List.of());

        assertTrue(productCatalog.getProducts().isEmpty());
    }

    @Test
    public void testGetMultipleProducts() {

        Product secondProduct = new Product(
                "sugar",
                "Classic",
                "Sugar Cookie",
                "Soft sugar cookie",
                new BigDecimal("2.25"),
                "Sugar Cookie.jpeg",
                "Flour, butter, sugar",
                "Wheat, Milk, Eggs",
                "Peanuts, Tree nuts");

        when(productRepository.findAll(
                Sort.by("category", "name")))
                .thenReturn(List.of(product, secondProduct));

        List<Product> products = productCatalog.getProducts();

        assertEquals(2, products.size());

        assertEquals("chocolate-chip",
                products.get(0).getId());

        assertEquals("sugar",
                products.get(1).getId());
    }

    @Test
    public void testProductSortingRequest() {

        when(productRepository.findAll(
                Sort.by("category", "name")))
                .thenReturn(List.of(product));

        productCatalog.getProducts();

        verify(productRepository).findAll(
                Sort.by("category", "name"));
    }

    @Test
    public void testUpdateExistingProductPrice() {

        when(productRepository.findById("chocolate-chip"))
                .thenReturn(Optional.of(product));

        boolean result = productCatalog.updatePrice(
                "chocolate-chip", new BigDecimal("3.00"));

        assertTrue(result);

        assertEquals(new BigDecimal("3.00"),
                product.getPrice());
    }

    @Test
    public void testUpdateNonExistingProduct() {

        when(productRepository.findById("invalid-product"))
                .thenReturn(Optional.empty());

        boolean result = productCatalog.updatePrice(
                "invalid-product", new BigDecimal("3.00"));

        assertFalse(result);
    }

    @Test
    public void testUpdatedProductIsSaved() {

        when(productRepository.findById("chocolate-chip"))
                .thenReturn(Optional.of(product));

        productCatalog.updatePrice(
                "chocolate-chip", new BigDecimal("3.50"));

        verify(productRepository).save(product);
    }

    @Test
    public void testMissingProductIsNotSaved() {

        when(productRepository.findById("missing"))
                .thenReturn(Optional.empty());

        productCatalog.updatePrice(
                "missing", new BigDecimal("4.00"));

        verify(productRepository, never())
                .save(any(Product.class));
    }

    @Test
    public void testUpdatePriceWithDecimalValue() {

        when(productRepository.findById("chocolate-chip"))
                .thenReturn(Optional.of(product));

        assertTrue(productCatalog.updatePrice(
                "chocolate-chip", new BigDecimal("2.99")));

        assertEquals(new BigDecimal("2.99"),
                product.getPrice());
    }

    @Test
    public void testUpdatePriceToSameValue() {

        when(productRepository.findById("chocolate-chip"))
                .thenReturn(Optional.of(product));

        assertTrue(productCatalog.updatePrice(
                "chocolate-chip", new BigDecimal("2.50")));

        assertEquals(new BigDecimal("2.50"),
                product.getPrice());
    }

    @Test
    public void testMultiplePriceUpdates() {

        when(productRepository.findById("chocolate-chip"))
                .thenReturn(Optional.of(product));

        productCatalog.updatePrice(
                "chocolate-chip", new BigDecimal("3.00"));

        productCatalog.updatePrice(
                "chocolate-chip", new BigDecimal("4.00"));

        assertEquals(new BigDecimal("4.00"),
                product.getPrice());

        verify(productRepository, times(2)).save(product);
    }

    @Test
    public void testPriceUpdatePreservesProductInformation() {

        when(productRepository.findById("chocolate-chip"))
                .thenReturn(Optional.of(product));

        productCatalog.updatePrice(
                "chocolate-chip", new BigDecimal("4.50"));

        assertEquals("chocolate-chip", product.getId());

        assertEquals("Chocolate Chip", product.getName());

        assertEquals("Classic", product.getCategory());

        assertEquals("Flour, sugar, chocolate",
                product.getIngredients());

        assertEquals("Wheat, Milk, Eggs, Soy",
                product.getAllergens());

        assertEquals("Peanuts, Tree nuts",
                product.getMayContain());
    }
}
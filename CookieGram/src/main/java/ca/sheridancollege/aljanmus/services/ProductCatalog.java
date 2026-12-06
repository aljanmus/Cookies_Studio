package ca.sheridancollege.aljanmus.services;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;

import ca.sheridancollege.aljanmus.beans.Product;
import ca.sheridancollege.aljanmus.repositories.ProductRepository;

@Component
public class ProductCatalog {

    private static final String CLASSIC = "Classic";
    private static final String CHOCOLATE = "Chocolate";
    private static final String DIETARY = "Dietary";

    private final ProductRepository productRepository;

    public ProductCatalog(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    @Bean
    CommandLineRunner seedProducts() {
        return args -> {
            if (productRepository.count() == 0) {
                productRepository.saveAll(startingProducts());
            }
        };
    }

    public List<Product> getProducts() {
        return productRepository.findAll(Sort.by("category", "name"));
    }

    public boolean updatePrice(String productId, BigDecimal price) {
        return productRepository.findById(productId)
                .map(product -> {
                    product.updatePrice(price);
                    productRepository.save(product);
                    return true;
                })
                .orElse(false);
    }

    private List<Product> startingProducts() {
        return List.of(
            // Classic base
            new Product(
                "chocolate-chip", CLASSIC,
                "Chocolate Chip",
                "Our classic soft cookie loaded with chocolate chips.",
                new BigDecimal("2.50"),
                "chocolate.jpeg"
            ),
            new Product(
                "sugar", CLASSIC,
                "Sugar Cookie",
                "Soft and buttery, finished with a light sugar sparkle.",
                new BigDecimal("2.25"),
                "Sugar Cookie.jpeg"
            ),
            new Product(
                "oatmeal", CLASSIC,
                "Oatmeal",
                "Chewy oats with brown sugar and a hint of cinnamon.",
                new BigDecimal("2.50"),
                "Oatmeal.jpeg"
            ),
            new Product(
                "peanut-butter", CLASSIC,
                "Peanut Butter",
                "Rich peanut butter cookie with the classic fork-press top.",
                new BigDecimal("2.75"),
                "Peanut Butter.jpeg"
            ),

            // Chocolate base
            new Product(
                "double-chocolate", CHOCOLATE,
                "Double Chocolate",
                "Rich chocolate dough with dark chocolate chunks.",
                new BigDecimal("3.00"),
                "Double Chocolate.jpeg"
            ),
            new Product(
                "brownie", CHOCOLATE,
                "Brownie",
                "Crackly on top and fudgy inside, like a brownie in cookie form.",
                new BigDecimal("3.25"),
                "Brownie.jpeg"
            ),
            new Product(
                "fudge", CHOCOLATE,
                "Fudge",
                "Soft chocolate cookie with a gooey fudge centre.",
                new BigDecimal("3.25"),
                "Fudge.jpeg"
            ),
            new Product(
                "salted-caramel-chocolate", CHOCOLATE,
                "Salted Caramel Chocolate",
                "Chocolate cookie with caramel pieces and a pinch of sea salt.",
                new BigDecimal("3.50"),
                "Salted Caramel Chocolate.jpeg"
            ),

            // Dietary base
            new Product(
                "vegan-chocolate-chip", DIETARY,
                "Vegan Chocolate Chip",
                "Our chocolate chip cookie made with no eggs or dairy.",
                new BigDecimal("3.25"),
                "Vegan Chocolate Chip.jpeg"
            ),
            new Product(
                "vegan-double-chocolate", DIETARY,
                "Vegan Double Chocolate",
                "Rich double chocolate cookie made with no eggs or dairy.",
                new BigDecimal("3.50"),
                "Vegan Double Chocolate.jpeg"
            ),
            new Product(
                "gluten-free-chocolate-chip", DIETARY,
                "Gluten-Free Chocolate Chip",
                "Our chocolate chip cookie made with a gluten-free flour blend.",
                new BigDecimal("3.50"),
                "Gluten-Free Chocolate Chip.jpeg"
            ),
            new Product(
                "dairy-free-oatmeal", DIETARY,
                "Dairy-Free Oatmeal",
                "Chewy oatmeal cookie made without milk or butter.",
                new BigDecimal("3.25"),
                "Dairy-Free Oatmeal.jpeg"
            )
        );
    }
}
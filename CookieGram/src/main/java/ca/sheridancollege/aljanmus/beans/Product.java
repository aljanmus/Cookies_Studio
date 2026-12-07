package ca.sheridancollege.aljanmus.beans;

import java.math.BigDecimal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "products")
public class Product {

    @Id
    private String id;

    @Column(nullable = false)
    private String category;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private String description;

    @Column(nullable = false, precision = 8, scale = 2)
    private BigDecimal price;

    @Column(nullable = false)
    private String image;

    @Column(length = 1000)
    private String ingredients;

    private String allergens;
    private String mayContain;

    protected Product() {
        // Required by JPA.
    }

    public Product(String id, String category, String name,
                   String description, BigDecimal price, String image,
                   String ingredients, String allergens, String mayContain) {
        this.id = id;
        this.category = category;
        this.name = name;
        this.description = description;
        this.price = price;
        this.image = image;
        setIngredientInformation(ingredients, allergens, mayContain);
    }

    public String getId() {
        return id;
    }

    public String getCategory() {
        return category;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public String getImage() {
        return image;
    }

    public String getIngredients() {
        return ingredients;
    }

    public String getAllergens() {
        return allergens;
    }

    public String getMayContain() {
        return mayContain;
    }

    public void setIngredientInformation(String ingredients, String allergens, String mayContain) {
        if (ingredients == null || ingredients.isBlank()) {
            throw new IllegalArgumentException("Product '" + id + "' must have an ingredient list.");
        }
        this.ingredients = ingredients;
        this.allergens = allergens == null ? "" : allergens;
        this.mayContain = mayContain == null ? "" : mayContain;
    }

    public void updatePrice(BigDecimal price) {
        this.price = price;
    }
}

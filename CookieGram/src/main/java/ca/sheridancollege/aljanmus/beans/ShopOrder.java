package ca.sheridancollege.aljanmus.beans;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/* An order placed by a customer or a guest (stored in H2). */
@Entity
@Table(name = "shop_orders")
public class ShopOrder {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // "Customer" or "Guest"
    @Column(name = "order_type", nullable = false, length = 20)
    private String type;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(nullable = false, length = 150)
    private String email;

    @Column(nullable = false, length = 300)
    private String address;

    @Column(nullable = false, length = 2000)
    private String items;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal total;

    @Column(nullable = false, length = 20)
    private String status;

    @Column(length = 500)
    private String specialInstructions;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    protected ShopOrder() {
        // Required by JPA.
    }

    public ShopOrder(String type, String name, String email, String address,
                     String items, BigDecimal total,
                     String specialInstructions) {
        this.type = type;
        this.name = name;
        this.email = email;
        this.address = address;
        this.items = items;
        this.total = total;
        this.status = "Pending";
        this.specialInstructions = specialInstructions;
        this.createdAt = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public String getType() {
        return type;
    }

    public String getName() {
        return name;
    }

    public String getEmail() {
        return email;
    }

    public String getAddress() {
        return address;
    }

    public String getItems() {
        return items;
    }

    public BigDecimal getTotal() {
        return total;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getSpecialInstructions() {
        return specialInstructions;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
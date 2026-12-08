package ca.sheridancollege.aljanmus;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;

import ca.sheridancollege.aljanmus.beans.Account;
import ca.sheridancollege.aljanmus.beans.ContactMessage;
import ca.sheridancollege.aljanmus.beans.CookiegramOrder;
import ca.sheridancollege.aljanmus.beans.ShopOrder;
import ca.sheridancollege.aljanmus.models.OrderStatus;
import ca.sheridancollege.aljanmus.repositories.AccountRepository;
import ca.sheridancollege.aljanmus.repositories.ContactMessageRepository;
import ca.sheridancollege.aljanmus.repositories.CookiegramOrderRepository;
import ca.sheridancollege.aljanmus.repositories.ShopOrderRepository;

import jakarta.persistence.EntityManager;

@SpringBootTest(properties = {
    "spring.datasource.url=jdbc:h2:mem:cookiegram-integration-tests;DB_CLOSE_DELAY=-1",
    "spring.jpa.hibernate.ddl-auto=create-drop"
})
@Transactional
public class DatabaseIntegrationTests {

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private ContactMessageRepository contactMessageRepository;

    @Autowired
    private CookiegramOrderRepository cookiegramOrderRepository;

    @Autowired
    private ShopOrderRepository shopOrderRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private EntityManager entityManager;

    // Test 1: Save and retrieve a customer account.

    @Test
    public void testSaveCustomerAccount() {

        Account account = new Account(
                "integration@example.com",
                "Bhagya",
                passwordEncoder.encode("Password123"),
                Account.CUSTOMER);

        Account saved = accountRepository.saveAndFlush(account);

        assertNotNull(saved.getId());

        entityManager.clear();

        Account retrieved = accountRepository
                .findByUsernameIgnoreCase("integration@example.com")
                .orElseThrow();

        assertEquals("Bhagya", retrieved.getName());

        assertEquals(Account.CUSTOMER, retrieved.getRole());

        assertNotEquals("Password123",
                retrieved.getPasswordHash());

        assertTrue(passwordEncoder.matches(
                "Password123", retrieved.getPasswordHash()));
    }

    // Test 2: Save and retrieve a contact message.

    @Test
    public void testSaveContactMessage() {

        ContactMessage message = new ContactMessage(
                "Bhagya",
                "integration@example.com",
                "1234567890",
                "I would like to order cookies.");

        ContactMessage saved =
                contactMessageRepository.saveAndFlush(message);

        assertNotNull(saved.getId());

        entityManager.clear();

        ContactMessage retrieved = contactMessageRepository
                .findById(saved.getId())
                .orElseThrow();

        assertEquals("Bhagya", retrieved.getName());

        assertEquals("integration@example.com",
                retrieved.getEmail());

        assertEquals("I would like to order cookies.",
                retrieved.getMessage());
    }

    // Test 3: Save and retrieve a CookieGram order.

    @Test
    public void testSaveCookiegramOrder() {

        CookiegramOrder order = new CookiegramOrder(
                "Bhagya",
                "Mustafa",
                "Happy Birthday!");

        CookiegramOrder saved =
                cookiegramOrderRepository.saveAndFlush(order);

        assertNotNull(saved.getId());

        entityManager.clear();

        CookiegramOrder retrieved = cookiegramOrderRepository
                .findById(saved.getId())
                .orElseThrow();

        assertEquals("Bhagya", retrieved.getSenderName());

        assertEquals("Mustafa", retrieved.getRecipientName());

        assertEquals("Happy Birthday!", retrieved.getMessage());

        assertEquals(OrderStatus.PENDING, retrieved.getStatus());
    }

    private ShopOrder createSampleOrder() {

        return new ShopOrder(
                "Customer",
                "Bhagya",
                "integration@example.com",
                "Brampton",
                "2 Chocolate Cookies",
                new BigDecimal("5.00"),
                "",
                "CG-1234ABCD",
                "integration@example.com",
                "Pickup",
                "Thursday, December 10",
                null);
    }

    // Test 4: Save and retrieve a shopping order.

    @Test
    public void testSaveShopOrder() {

        ShopOrder saved = shopOrderRepository
                .saveAndFlush(createSampleOrder());

        assertNotNull(saved.getId());

        entityManager.clear();

        ShopOrder retrieved = shopOrderRepository
                .findById(saved.getId())
                .orElseThrow();

        assertEquals("Bhagya", retrieved.getName());

        assertEquals("Customer", retrieved.getType());

        assertEquals("Pickup", retrieved.getFulfillment());

        assertEquals("Pending", retrieved.getStatus());

        assertEquals(new BigDecimal("5.00"),
                retrieved.getTotal());

        assertEquals("CG-1234ABCD",
                retrieved.getOrderNumber());
    }

    // Test 5: Update and retrieve an order status.

    @Test
    public void testUpdateShopOrderStatus() {

        ShopOrder saved = shopOrderRepository
                .saveAndFlush(createSampleOrder());

        saved.setStatus("Completed");

        shopOrderRepository.saveAndFlush(saved);

        entityManager.clear();

        ShopOrder retrieved = shopOrderRepository
                .findById(saved.getId())
                .orElseThrow();

        assertEquals("Completed", retrieved.getStatus());
    }
}
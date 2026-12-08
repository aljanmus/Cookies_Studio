package ca.sheridancollege.aljanmus;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.servlet.mvc.support.RedirectAttributesModelMap;

import ca.sheridancollege.aljanmus.beans.Account;
import ca.sheridancollege.aljanmus.beans.ContactMessage;
import ca.sheridancollege.aljanmus.controllers.MainController;
import ca.sheridancollege.aljanmus.repositories.AccountRepository;
import ca.sheridancollege.aljanmus.repositories.ContactMessageRepository;
import ca.sheridancollege.aljanmus.repositories.PromotionRepository;
import ca.sheridancollege.aljanmus.services.ProductCatalog;

public class MainControllerBusinessTests {

    private AccountRepository accountRepository;
    private PasswordEncoder passwordEncoder;
    private ProductCatalog productCatalog;
    private PromotionRepository promotionRepository;
    private ContactMessageRepository contactMessageRepository;

    private MainController controller;
    private RedirectAttributesModelMap redirectAttributes;

    @BeforeEach
    public void setUp() {

        accountRepository = mock(AccountRepository.class);

        passwordEncoder = mock(PasswordEncoder.class);

        productCatalog = mock(ProductCatalog.class);

        promotionRepository = mock(PromotionRepository.class);

        contactMessageRepository =
                mock(ContactMessageRepository.class);

        controller = new MainController(
                accountRepository,
                passwordEncoder,
                productCatalog,
                promotionRepository,
                contactMessageRepository);

        redirectAttributes = new RedirectAttributesModelMap();

        when(passwordEncoder.encode("Password123"))
                .thenReturn("encoded-password");
    }

    // Test 1: Valid customer registration.

    @Test
    public void testValidCustomerRegistration() {

        String result = controller.createCustomer(
                "Bhagya",
                "bhagya@example.com",
                "Password123",
                "Password123",
                redirectAttributes);

        assertEquals("redirect:/login?registered", result);

        ArgumentCaptor<Account> captor =
                ArgumentCaptor.forClass(Account.class);

        verify(accountRepository).save(captor.capture());

        Account account = captor.getValue();

        assertEquals("Bhagya", account.getName());

        assertEquals("bhagya@example.com",
                account.getUsername());

        assertEquals(Account.CUSTOMER, account.getRole());

        assertEquals("encoded-password",
                account.getPasswordHash());

        verify(passwordEncoder).encode("Password123");
    }

    // Test 2: Reject duplicate email registration.

    @Test
    public void testDuplicateEmailRegistration() {

        when(accountRepository.existsByUsernameIgnoreCase(
                "bhagya@example.com"))
                .thenReturn(true);

        String result = controller.createCustomer(
                "Bhagya",
                "bhagya@example.com",
                "Password123",
                "Password123",
                redirectAttributes);

        assertEquals("redirect:/register", result);

        assertEquals(
                "An account with this email already exists. Please log in.",
                redirectAttributes.getFlashAttributes()
                        .get("error"));

        verify(accountRepository, never())
                .save(any(Account.class));
    }

    // Test 3: Reject mismatched passwords.

    @Test
    public void testPasswordMismatch() {

        String result = controller.createCustomer(
                "Bhagya",
                "bhagya@example.com",
                "Password123",
                "Password456",
                redirectAttributes);

        assertEquals("redirect:/register", result);

        assertEquals(
                "The passwords do not match.",
                redirectAttributes.getFlashAttributes()
                        .get("error"));

        verify(accountRepository, never())
                .save(any(Account.class));
    }

    // Test 4: Valid employee account creation.

    @Test
    public void testValidEmployeeCreation() {

        String result = controller.createEmployee(
                "Mustafa",
                "mustafa@example.com",
                "Password123",
                redirectAttributes);

        assertEquals("redirect:/admin", result);

        ArgumentCaptor<Account> captor =
                ArgumentCaptor.forClass(Account.class);

        verify(accountRepository).save(captor.capture());

        Account account = captor.getValue();

        assertEquals("Mustafa", account.getName());

        assertEquals("mustafa@example.com",
                account.getUsername());

        assertEquals(Account.EMPLOYEE, account.getRole());

        assertEquals("encoded-password",
                account.getPasswordHash());

        assertTrue(redirectAttributes.getFlashAttributes()
                .containsKey("success"));
    }

    // Test 5: Valid cookie price update.

    @Test
    public void testValidCookiePriceUpdate() {

        when(productCatalog.updatePrice(
                "cookie1", new BigDecimal("3.50")))
                .thenReturn(true);

        String result = controller.savePrice(
                "cookie1",
                "3.50",
                redirectAttributes);

        assertEquals(
                "redirect:/admin#cookie-prices", result);

        assertEquals(
                "Cookie price updated.",
                redirectAttributes.getFlashAttributes()
                        .get("priceSuccess"));

        verify(productCatalog).updatePrice(
                "cookie1", new BigDecimal("3.50"));
    }

    // Test 6: Reject an invalid cookie price.

    @Test
    public void testInvalidCookiePrice() {

        String result = controller.savePrice(
                "cookie1",
                "-5.00",
                redirectAttributes);

        assertEquals(
                "redirect:/admin#cookie-prices", result);

        assertTrue(redirectAttributes.getFlashAttributes()
                .containsKey("priceError"));

        verify(productCatalog, never())
                .updatePrice(anyString(), any(BigDecimal.class));
    }

    // Test 7: Save a valid contact message.

    @Test
    public void testValidContactMessage() {

        String result = controller.sendContactMessage(
                "Bhagya",
                "bhagya@example.com",
                "1234567890",
                "I would like to order cookies.",
                redirectAttributes);

        assertEquals("redirect:/contact", result);

        ArgumentCaptor<ContactMessage> captor =
                ArgumentCaptor.forClass(ContactMessage.class);

        verify(contactMessageRepository)
                .save(captor.capture());

        ContactMessage message = captor.getValue();

        assertEquals("Bhagya", message.getName());

        assertEquals("bhagya@example.com",
                message.getEmail());

        assertEquals("1234567890", message.getPhone());

        assertEquals(
                "I would like to order cookies.",
                message.getMessage());

        assertTrue(redirectAttributes.getFlashAttributes()
                .containsKey("success"));
    }

    // Test 8: Reject an empty contact message.

    @Test
    public void testEmptyContactMessage() {

        String result = controller.sendContactMessage(
                "Bhagya",
                "bhagya@example.com",
                "",
                "",
                redirectAttributes);

        assertEquals("redirect:/contact", result);

        assertEquals(
                "Please enter your name and message.",
                redirectAttributes.getFlashAttributes()
                        .get("error"));

        verify(contactMessageRepository, never())
                .save(any(ContactMessage.class));
    }
}
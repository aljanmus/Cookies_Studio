package ca.sheridancollege.aljanmus;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import ca.sheridancollege.aljanmus.services.EmailReceiptService;

public class EmailReceiptServiceTests {

    private EmailReceiptService emailReceiptService;

    @BeforeEach
    public void setUp() {

        emailReceiptService = new EmailReceiptService();
    }

    @Test
    public void testGenerateReceiptNumber() {

        String receiptNumber =
                emailReceiptService.generateReceiptNumber();

        assertNotNull(receiptNumber);

        assertFalse(receiptNumber.isEmpty());
    }

    @Test
    public void testReceiptNumberPrefix() {

        String receiptNumber =
                emailReceiptService.generateReceiptNumber();

        assertTrue(receiptNumber.startsWith("CG-"));
    }

    @Test
    public void testReceiptNumberLength() {

        String receiptNumber =
                emailReceiptService.generateReceiptNumber();

        assertEquals(11, receiptNumber.length());
    }

    @Test
    public void testReceiptNumberUppercase() {

        String receiptNumber =
                emailReceiptService.generateReceiptNumber();

        assertEquals(
                receiptNumber.toUpperCase(java.util.Locale.ROOT),
                receiptNumber);
    }

    @Test
    public void testReceiptNumberFormat() {

        String receiptNumber =
                emailReceiptService.generateReceiptNumber();

        assertTrue(receiptNumber.matches("CG-[A-F0-9]{8}"));
    }

    @Test
    public void testDifferentReceiptNumbers() {

        String firstReceipt =
                emailReceiptService.generateReceiptNumber();

        String secondReceipt =
                emailReceiptService.generateReceiptNumber();

        assertNotEquals(firstReceipt, secondReceipt);
    }
}
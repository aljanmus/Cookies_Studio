package ca.sheridancollege.aljanmus;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.ui.ExtendedModelMap;
import org.springframework.ui.Model;

import ca.sheridancollege.aljanmus.beans.Promotion;
import ca.sheridancollege.aljanmus.controllers.MainController;

@SpringBootTest(properties =
        "spring.datasource.url=jdbc:h2:mem:controller-tests;DB_CLOSE_DELAY=-1")
public class MainControllerTests {

    @Autowired
    private MainController controller;

    @Test
    void testLoginPage() {
        assertEquals("login", controller.login());
    }

    @Test
    void testAdminPage() {
        assertEquals("admin", controller.admin(new ExtendedModelMap()));
    }

    @Test
    void testEmployeePage() {
        assertEquals("employee", controller.employee());
    }

    @Test
    void testCustomerPage() {
        assertEquals("customer", controller.customer(new ExtendedModelMap()));
    }

    @Test
    void testCustomerPromotions() {
        Model model = new ExtendedModelMap();
        controller.customer(model);

        List<?> promotions = assertInstanceOf(
                List.class, model.getAttribute("promotions"));

        Map<String, String> titlesAndImages = promotions.stream()
                .map(item -> assertInstanceOf(Promotion.class, item))
                .collect(Collectors.toMap(Promotion::getTitle, Promotion::getImage));

        assertEquals(Map.of(
                "20% off Chocolate Chip Cookies", "chocolate.jpeg",
                "Buy 12 cookies, get 2 free", "dozen.jpeg",
                "Free delivery on orders over $30", "delivery.jpeg"
        ), titlesAndImages);
    }
}
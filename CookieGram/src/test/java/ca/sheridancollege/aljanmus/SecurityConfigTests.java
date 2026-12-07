package ca.sheridancollege.aljanmus;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;

@SpringBootTest(properties =
        "spring.datasource.url=jdbc:h2:mem:security-tests;DB_CLOSE_DELAY=-1")
public class SecurityConfigTests {

    @Autowired
    private PasswordEncoder encoder;

    @Autowired
    private UserDetailsService users;

    @Test
    void testCustomerCredentials() {
        assertCredentials("customer", "Customer123!", "ROLE_CUSTOMER");
    }

    @Test
    void testEmployeeCredentials() {
        assertCredentials("employee", "Employee123!", "ROLE_EMPLOYEE");
    }

    @Test
    void testAdminCredentials() {
        assertCredentials("admin", "Admin123!", "ROLE_ADMIN");
    }

    @Test
    void testInvalidPassword() {
        UserDetails customer = users.loadUserByUsername("customer");
        assertFalse(encoder.matches("WrongPassword", customer.getPassword()));
    }

    @Test
    void testUnknownUsername() {
        assertThrows(UsernameNotFoundException.class,
                () -> users.loadUserByUsername("unknown"));
    }

    @Test
    void testPasswordEncoding() {
        String password = "TestPassword123!";
        String encoded = encoder.encode(password);

        assertNotEquals(password, encoded);
        assertTrue(encoder.matches(password, encoded));
    }

    private void assertCredentials(String username, String password, String role) {
        UserDetails user = users.loadUserByUsername(username);

        assertTrue(encoder.matches(password, user.getPassword()));
        assertTrue(user.getAuthorities().stream()
                .anyMatch(authority -> role.equals(authority.getAuthority())));
    }
}
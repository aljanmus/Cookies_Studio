package ca.sheridancollege.aljanmus.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

import ca.sheridancollege.aljanmus.beans.Account;
import ca.sheridancollege.aljanmus.repositories.AccountRepository;


@Configuration
public class AccountInitializer {

    @Bean
    CommandLineRunner seedAccounts(AccountRepository repository,
                                   PasswordEncoder encoder,
                                   @Value("${cookiegram.seed.admin-password:Admin123!}") String adminPassword,
                                   @Value("${cookiegram.seed.employee-password:Employee123!}") String employeePassword,
                                   @Value("${cookiegram.seed.customer-password:Customer123!}") String customerPassword) {
        return args -> {
            seed(repository, encoder, "admin", "Admin",
                    adminPassword, Account.ADMIN);
            seed(repository, encoder, "employee", "Employee",
                    employeePassword, Account.EMPLOYEE);
            seed(repository, encoder, "customer", "Customer",
                    customerPassword, Account.CUSTOMER);
        };
    }

    private void seed(AccountRepository repository, PasswordEncoder encoder,
                      String username, String name,
                      String password, String role) {
        if (!password.isBlank() && !repository.existsByUsernameIgnoreCase(username)) {
            repository.save(new Account(
                    username, name, encoder.encode(password), role));
        }
    }
}

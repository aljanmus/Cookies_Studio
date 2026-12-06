package ca.sheridancollege.aljanmus.config;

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
                                   PasswordEncoder encoder) {
        return args -> {
            seed(repository, encoder, "admin", "Admin",
                    "Admin123!", Account.ADMIN);
            seed(repository, encoder, "employee", "Employee",
                    "Employee123!", Account.EMPLOYEE);
            seed(repository, encoder, "customer", "Customer",
                    "Customer123!", Account.CUSTOMER);
        };
    }

    private void seed(AccountRepository repository, PasswordEncoder encoder,
                      String username, String name,
                      String password, String role) {
        if (!repository.existsByUsernameIgnoreCase(username)) {
            repository.save(new Account(
                    username, name, encoder.encode(password), role));
        }
    }
}
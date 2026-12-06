package ca.sheridancollege.aljanmus.config;



import java.util.List;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import ca.sheridancollege.aljanmus.beans.Promotion;
import ca.sheridancollege.aljanmus.repositories.PromotionRepository;

@Configuration
public class PromotionInitializer {

    @Bean
    CommandLineRunner seedPromotions(PromotionRepository repository) {
        return args -> {
            if (repository.count() == 0) {
                repository.saveAll(List.of(
                    new Promotion("20% off Chocolate Chip Cookies", "chocolate.jpeg"),
                    new Promotion("Buy 12 cookies, get 2 free", "dozen.jpeg"),
                    new Promotion("Free delivery on orders over $30", "delivery.jpeg")
                ));
            }
        };
    }
}

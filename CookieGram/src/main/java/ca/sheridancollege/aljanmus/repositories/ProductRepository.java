package ca.sheridancollege.aljanmus.repositories;



import ca.sheridancollege.aljanmus.controllers.Product;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProductRepository extends JpaRepository<Product, String> {
}
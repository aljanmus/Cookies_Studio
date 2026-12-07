package ca.sheridancollege.aljanmus.repositories;



import org.springframework.data.jpa.repository.JpaRepository;

import ca.sheridancollege.aljanmus.beans.Product;

public interface ProductRepository extends JpaRepository<Product, String> {
}
package ca.sheridancollege.aljanmus.repositories;

import org.springframework.data.jpa.repository.JpaRepository;

import ca.sheridancollege.aljanmus.beans.Promotion;

public interface PromotionRepository extends JpaRepository<Promotion, Long> {
}
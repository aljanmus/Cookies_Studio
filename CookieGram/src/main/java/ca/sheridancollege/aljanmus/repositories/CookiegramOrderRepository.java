package ca.sheridancollege.aljanmus.repositories;

import org.springframework.data.jpa.repository.JpaRepository;

import ca.sheridancollege.aljanmus.beans.CookiegramOrder;

public interface CookiegramOrderRepository
        extends JpaRepository<CookiegramOrder, Long> {
}
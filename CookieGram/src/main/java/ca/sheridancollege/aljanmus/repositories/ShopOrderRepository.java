package ca.sheridancollege.aljanmus.repositories;

import org.springframework.data.jpa.repository.JpaRepository;

import ca.sheridancollege.aljanmus.beans.ShopOrder;

public interface ShopOrderRepository extends JpaRepository<ShopOrder, Long> {
}
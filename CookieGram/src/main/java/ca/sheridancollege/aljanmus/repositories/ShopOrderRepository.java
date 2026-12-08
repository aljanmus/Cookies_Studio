package ca.sheridancollege.aljanmus.repositories;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import ca.sheridancollege.aljanmus.beans.ShopOrder;

public interface ShopOrderRepository extends JpaRepository<ShopOrder, Long> {

    @Query("""
            select sum(o.total) from ShopOrder o
            where o.status = 'Completed'
              and o.createdAt >= :start
              and o.createdAt < :end
            """)
    Optional<BigDecimal> sumCompletedRevenue(
            @Param("start") LocalDateTime start,
            @Param("end") LocalDateTime end);

    List<ShopOrder> findByCustomerUsernameOrderByIdAsc(String customerUsername);
}
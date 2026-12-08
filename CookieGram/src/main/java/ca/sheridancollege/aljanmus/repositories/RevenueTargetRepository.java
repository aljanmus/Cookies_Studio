package ca.sheridancollege.aljanmus.repositories;

import org.springframework.data.jpa.repository.JpaRepository;

import ca.sheridancollege.aljanmus.beans.RevenueTarget;

public interface RevenueTargetRepository extends JpaRepository<RevenueTarget, Integer> {
}
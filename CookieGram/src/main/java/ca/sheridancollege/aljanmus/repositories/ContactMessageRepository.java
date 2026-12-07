package ca.sheridancollege.aljanmus.repositories;

import org.springframework.data.jpa.repository.JpaRepository;

import ca.sheridancollege.aljanmus.beans.ContactMessage;

public interface ContactMessageRepository extends JpaRepository<ContactMessage, Long> {
}
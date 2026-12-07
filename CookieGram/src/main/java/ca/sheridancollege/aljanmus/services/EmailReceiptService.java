package ca.sheridancollege.aljanmus.services;

import java.util.Locale;
import java.util.UUID;

import org.springframework.stereotype.Service;

/**
 * Creates a demo email receipt reference.
 */
@Service
public class EmailReceiptService {

    public String generateReceiptNumber() {
        return "CG-" + UUID.randomUUID()
                .toString()
                .substring(0, 8)
                .toUpperCase(Locale.ROOT);
    }
}



package ca.sheridancollege.aljanmus.services;


import org.springframework.stereotype.Service;

import ca.sheridancollege.aljanmus.beans.CookiegramOrder;
import ca.sheridancollege.aljanmus.repositories.CookiegramOrderRepository;

@Service
public class CookiegramOrderService {

    private final CookiegramOrderRepository orderRepository;

    public CookiegramOrderService(CookiegramOrderRepository orderRepository) {
        this.orderRepository = orderRepository;
    }

    public CookiegramOrder placeOrder(String senderName, String recipientName,
                                     String message) {
        CookiegramOrder order = new CookiegramOrder(senderName, recipientName, message);
        return orderRepository.save(order);
    }
}
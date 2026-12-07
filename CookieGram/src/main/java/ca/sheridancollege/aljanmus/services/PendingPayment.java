package ca.sheridancollege.aljanmus.services;

import java.util.Map;
import java.util.LinkedHashMap;

// Sprint 3 - Secure Online Payment
public class PendingPayment {

    private final String orderId;
    private final Map<String, Object> order;
    private final Map<String, Integer> cartItems;

    private String stripeSessionId;
    private boolean completed;

    public PendingPayment(
            String orderId,
            Map<String, Object> order,
            Map<String, Integer> cartItems) {

        this.orderId = orderId;
        this.order = new LinkedHashMap<>(order);
        this.cartItems = new LinkedHashMap<>(cartItems);
        this.completed = false;
    }

    public String getOrderId() {
        return orderId;
    }

    public Map<String, Object> getOrder() {
        return new LinkedHashMap<>(order);
    }

    public Map<String, Integer> getCartItems() {
        return new LinkedHashMap<>(cartItems);
    }

    public String getStripeSessionId() {
        return stripeSessionId;
    }

    public void setStripeSessionId(String stripeSessionId) {
        this.stripeSessionId = stripeSessionId;
    }

    public boolean isCompleted() {
        return completed;
    }

    public void setCompleted(boolean completed) {
        this.completed = completed;
    }
}
// End of Sprint 3 - Secure Online Payment
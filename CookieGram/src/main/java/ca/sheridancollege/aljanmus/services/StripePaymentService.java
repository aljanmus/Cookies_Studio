package ca.sheridancollege.aljanmus.services;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.stereotype.Service;

import com.stripe.exception.StripeException;
import com.stripe.model.checkout.Session;
import com.stripe.net.RequestOptions;
import com.stripe.param.checkout.SessionCreateParams;

// Sprint 3 - Secure Online Payment
@Service
public class StripePaymentService {

    // Read the Stripe test secret key from environment variables
    private String getSecretKey() {

        String secretKey = System.getenv("STRIPE_SECRET_KEY");

        if (secretKey == null || !secretKey.startsWith("sk_test_")) {
            throw new IllegalStateException(
                    "Stripe test secret key is not configured.");
        }

        return secretKey;
    }

    private RequestOptions getRequestOptions() {

        return RequestOptions.builder()
                .setApiKey(getSecretKey())
                .build();
    }

    // Create a secure Stripe Checkout session
    public Session createCheckoutSession(
            BigDecimal total,
            String email,
            String orderId,
            String successUrl,
            String cancelUrl) throws StripeException {

        if (total == null || total.signum() <= 0) {
            throw new IllegalArgumentException(
                    "Order total must be greater than zero.");
        }

        // Convert Canadian dollars into cents
        long amount = total.movePointRight(2).longValueExact();

        SessionCreateParams params =
                SessionCreateParams.builder()

                .setMode(SessionCreateParams.Mode.PAYMENT)

                // Sprint 3 - Stripe card payment configuration
                .putExtraParam(
                        "payment_method_types", List.of("card"))

                .setCustomerEmail(email)

                .setClientReferenceId(orderId)

                .setSuccessUrl(successUrl)

                .setCancelUrl(cancelUrl)

                .addLineItem(
                    SessionCreateParams.LineItem.builder()

                    .setQuantity(1L)

                    .setPriceData(
                        SessionCreateParams.LineItem.PriceData.builder()

                        .setCurrency("cad")

                        .setUnitAmount(amount)

                        .setProductData(
                            SessionCreateParams.LineItem.PriceData
                                .ProductData.builder()
                                .setName("CookieGram Order")
                                .build()
                        )

                        .build()
                    )

                    .build()
                )

                .build();

        // Prevent duplicate checkout sessions for the same order
        RequestOptions options = RequestOptions.builder()
                .setApiKey(getSecretKey())
                .setIdempotencyKey(orderId)
                .build();

        return Session.create(params, options);
    }

    // Retrieve payment information directly from Stripe
    public Session retrieveCheckoutSession(
            String sessionId) throws StripeException {

        return Session.retrieve(
                sessionId, getRequestOptions());
    }

    // Verify that the correct order has been paid
    public boolean isPaymentSuccessful(
            Session session,
            String orderId,
            BigDecimal expectedTotal) {

        long expectedAmount =
                expectedTotal.movePointRight(2).longValueExact();

        return Boolean.FALSE.equals(session.getLivemode())
                && "complete".equals(session.getStatus())
                && "paid".equals(session.getPaymentStatus())
                && orderId.equals(session.getClientReferenceId())
                && "cad".equals(session.getCurrency())
                && Long.valueOf(expectedAmount)
                    .equals(session.getAmountTotal());
    }

    // Cancel an unpaid checkout session
    public Session cancelCheckoutSession(
            String sessionId) throws StripeException {

        Session session = retrieveCheckoutSession(sessionId);

        if ("open".equals(session.getStatus())) {
            return session.expire(getRequestOptions());
        }

        return session;
    }
}
// End of Sprint 3 - Secure Online Payment
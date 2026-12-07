package ca.sheridancollege.aljanmus.controllers;

import java.math.BigDecimal;
import java.security.Principal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.stream.Collectors;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

// Sprint 3 - Secure Online Payment
import com.stripe.exception.StripeException;
import com.stripe.model.checkout.Session;

import ca.sheridancollege.aljanmus.services.StripePaymentService;
import ca.sheridancollege.aljanmus.services.PendingPayment;

/*
 * Products, cart and checkout (for customers and guests).
 */
@Controller
public class ShopController {

    private static final String EMAIL_PATTERN =
            "^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$";

    // Sprint 3 - Pickup configuration
    private static final LocalTime PICKUP_OPEN =
            LocalTime.of(9, 0);

    private static final LocalTime PICKUP_CLOSE =
            LocalTime.of(18, 0);

    private static final int PICKUP_INTERVAL = 30;

    private static final int MAX_ADVANCE_DAYS = 7;

    private static final int MAX_ORDERS_PER_SLOT = 5;

    // Sprint 3 - Secure Online Payment
    private static final String BASE_URL =
            "http://localhost:8081";

    private static final String PENDING_PAYMENT =
            "pendingPayment";

    // The visitor's cart (one per session)
    private final Cart cart;

    /*
     * Stores all placed orders (customers and guests).
     * This list resets when the application restarts.
     */
    private final List<Map<String, Object>> orders =
            new CopyOnWriteArrayList<>();

    private final ProductCatalog productCatalog;

    // Sprint 3 - Secure Online Payment
    private final StripePaymentService stripePaymentService;

    private final List<PendingPayment> pendingPayments =
            new CopyOnWriteArrayList<>();

    public ShopController(
            Cart cart,
            ProductCatalog productCatalog,
            StripePaymentService stripePaymentService) {

        this.cart = cart;
        this.productCatalog = productCatalog;
        this.stripePaymentService = stripePaymentService;
    }

    // Product list page (open to everyone)
    @GetMapping("/products")
    public String products(Model model) {

        Map<String, List<Product>> productsByCategory =
                productCatalog.getProducts().stream()
                .collect(Collectors.groupingBy(
                    Product::getCategory,
                    LinkedHashMap::new,
                    Collectors.toList()
                ));

        model.addAttribute(
                "productsByCategory", productsByCategory);

        model.addAttribute("cartCount", cart.getCount());

        return "products";
    }

    // Add a product to the cart
    @PostMapping("/cart/add")
    public String addToCart(
            @RequestParam String productId,
            @RequestParam(defaultValue = "1") int quantity,
            RedirectAttributes redirectAttributes) {

        Product product = findProduct(productId);

        if (product == null || quantity < 1 || quantity > 20) {

            redirectAttributes.addFlashAttribute(
                "error",
                "Please choose a valid cookie and a quantity between 1 and 20."
            );

            return "redirect:/products";
        }

        cart.add(productId, quantity);

        redirectAttributes.addFlashAttribute(
            "success",
            quantity + " × " + product.getName()
                    + " added to your cart."
        );

        return "redirect:/products";
    }

    // Cart page (open to everyone)
    @GetMapping("/cart")
    public String viewCart(
            Model model,
            HttpServletRequest request) {

        addCartDetails(model);

        model.addAttribute(
                "isCustomer",
                request.isUserInRole("CUSTOMER"));

        return "cart";
    }

    // Remove a product from the cart
    @PostMapping("/cart/remove")
    public String removeFromCart(
            @RequestParam String productId) {

        cart.remove(productId);

        return "redirect:/cart";
    }

    // Update the quantity of an existing item
    @PostMapping("/cart/update")
    public String updateCartQuantity(
            @RequestParam String productId,
            @RequestParam int quantity,
            RedirectAttributes redirectAttributes) {

        if (findProduct(productId) == null
                || !cart.getItems().containsKey(productId)) {

            redirectAttributes.addFlashAttribute(
                    "error",
                    "That cookie is not in your cart.");

            return "redirect:/cart";
        }

        if (quantity < 1 || quantity > 50) {

            redirectAttributes.addFlashAttribute(
                    "error",
                    "Please enter a valid quantity between 1 and 50.");

            return "redirect:/cart";
        }

        cart.updateQuantity(productId, quantity);

        redirectAttributes.addFlashAttribute(
                "success",
                "Cart quantity updated successfully.");

        return "redirect:/cart";
    }

    // Checkout page for logged-in customers
    @GetMapping("/customer/payment")
    public String customerCheckout(
            Model model,
            Principal principal,
            RedirectAttributes redirectAttributes) {

        if (cart.isEmpty()) {
            return emptyCartRedirect(redirectAttributes);
        }

        addCartDetails(model);

        // Sprint 3 - Pickup
        addPickupDetails(model);

        String username = principal.getName();

        model.addAttribute(
                "email",
                username.contains("@") ? username : "");

        return "payment";
    }

    // Place an order as a logged-in customer
    @PostMapping("/customer/payment")
    public String placeCustomerOrder(
            @RequestParam String name,
            @RequestParam String email,
            @RequestParam(defaultValue = "") String address,
            @RequestParam(defaultValue = "") String specialInstructions,
            @RequestParam(defaultValue = "Delivery") String fulfillmentType,
            @RequestParam(defaultValue = "") String pickupDate,
            @RequestParam(defaultValue = "") String pickupTime,
            @RequestParam(defaultValue = "Offline") String paymentMethod,
            HttpSession httpSession,
            RedirectAttributes redirectAttributes) {

        return placeOrder(
            name, email, address, specialInstructions,
            fulfillmentType, pickupDate, pickupTime,
            "Customer",
            "/customer/payment",
            "/customer/confirmation",
            paymentMethod,
            httpSession,
            redirectAttributes
        );
    }

    // Order confirmation for customers
    @GetMapping("/customer/confirmation")
    public String customerConfirmation() {

        return "order-confirmation";
    }

    // Checkout page for guests
    @GetMapping("/guest/checkout")
    public String guestCheckout(
            Model model,
            RedirectAttributes redirectAttributes) {

        if (cart.isEmpty()) {
            return emptyCartRedirect(redirectAttributes);
        }

        addCartDetails(model);

        // Sprint 3 - Pickup
        addPickupDetails(model);

        return "guest-checkout";
    }

    // Place an order as a guest
    @PostMapping("/guest/checkout")
    public String placeGuestOrder(
            @RequestParam String name,
            @RequestParam String email,
            @RequestParam(defaultValue = "") String address,
            @RequestParam(defaultValue = "") String specialInstructions,
            @RequestParam(defaultValue = "Delivery") String fulfillmentType,
            @RequestParam(defaultValue = "") String pickupDate,
            @RequestParam(defaultValue = "") String pickupTime,
            @RequestParam(defaultValue = "Offline") String paymentMethod,
            HttpSession httpSession,
            RedirectAttributes redirectAttributes) {

        return placeOrder(
            name, email, address, specialInstructions,
            fulfillmentType, pickupDate, pickupTime,
            "Guest",
            "/guest/checkout",
            "/guest/confirmation",
            paymentMethod,
            httpSession,
            redirectAttributes
        );
    }

    // Order confirmation for guests
    @GetMapping("/guest/confirmation")
    public String guestConfirmation() {

        return "order-confirmation";
    }

    // View all customer and guest orders (Baker dashboard)
    @GetMapping("/employee/orders")
    public String viewEmployeeOrders(
            Model model,
            HttpServletRequest request) {

        // Final Sprint - Owner Access
        model.addAttribute(
                "isAdmin", request.isUserInRole("ADMIN"));

        model.addAttribute(
                "isEmployee", request.isUserInRole("EMPLOYEE"));
        // End of Final Sprint - Owner Access

        model.addAttribute("orders", orders);

        return "employee-orders";
    }

    // Update an order's status
    @PostMapping("/employee/orders/status")
    public String updateOrderStatus(
            @RequestParam int orderIndex,
            @RequestParam String status,
            RedirectAttributes redirectAttributes) {

        List<String> validStatuses =
                List.of("Pending", "Preparing", "Ready", "Completed");

        if (orderIndex < 0 || orderIndex >= orders.size()) {

            redirectAttributes.addFlashAttribute(
                    "error", "Order could not be found.");

            return "redirect:/employee/orders";
        }

        if (!validStatuses.contains(status)) {

            redirectAttributes.addFlashAttribute(
                    "error",
                    "Please select a valid order status.");

            return "redirect:/employee/orders";
        }

        orders.get(orderIndex).put("status", status);

        redirectAttributes.addFlashAttribute(
                "success",
                "Order status updated successfully.");

        return "redirect:/employee/orders";
    }

    /*
     * Shared order logic for customers and guests:
     * check the form, save the order, empty the cart.
     */
    private String placeOrder(
            String name,
            String email,
            String address,
            String specialInstructions,
            String fulfillmentType,
            String pickupDate,
            String pickupTime,
            String orderType,
            String formUrl,
            String confirmationUrl,
            String paymentMethod,
            HttpSession httpSession,
            RedirectAttributes redirectAttributes) {

        // Sprint 3 - Secure Online Payment
        // Prevent a new order while payment is still pending
        synchronized (httpSession) {

            PendingPayment existingPayment =
                    (PendingPayment) httpSession.getAttribute(
                            PENDING_PAYMENT);

            if (existingPayment != null
                    && !existingPayment.isCompleted()) {

                return resumePayment(
                        existingPayment,
                        httpSession,
                        formUrl,
                        redirectAttributes);
            }

            // The cart may be empty if the form was submitted twice
            if (cart.isEmpty()) {
                return emptyCartRedirect(redirectAttributes);
            }

            name = name.trim();
            email = email.trim().toLowerCase(Locale.ROOT);
            address = address.trim();
            specialInstructions = specialInstructions.trim();

            // Check required fields and email format
            if (name.isBlank()
                    || email.isBlank()
                    || !email.matches(EMAIL_PATTERN)) {

                redirectAttributes.addFlashAttribute(
                    "error",
                    "Please enter your name and a valid email."
                );

                return "redirect:" + formUrl;
            }

            // Sprint 3 - Validate fulfillment type
            if (!fulfillmentType.equals("Delivery")
                    && !fulfillmentType.equals("Pickup")) {

                redirectAttributes.addFlashAttribute(
                    "error",
                    "Please select Delivery or Pickup."
                );

                return "redirect:" + formUrl;
            }

            // Delivery orders require an address
            if (fulfillmentType.equals("Delivery")
                    && address.isBlank()) {

                redirectAttributes.addFlashAttribute(
                    "error",
                    "Please enter your delivery address."
                );

                return "redirect:" + formUrl;
            }

            // Check field lengths
            if (name.length() > 100
                    || email.length() > 150
                    || address.length() > 300
                    || specialInstructions.length() > 500) {

                redirectAttributes.addFlashAttribute(
                    "error",
                    "One of the fields is too long. Please check your information."
                );

                return "redirect:" + formUrl;
            }

            // Sprint 3 - Validate payment method
            if (!paymentMethod.equals("Online")
                    && !paymentMethod.equals("Offline")) {

                redirectAttributes.addFlashAttribute(
                        "error",
                        "Please select a valid payment method.");

                return "redirect:" + formUrl;
            }

            Map<String, Integer> originalCart = cart.getItems();

            List<CartItem> items = getCartItems(originalCart);

            BigDecimal total = getTotal(items);

            if (items.isEmpty() || total.signum() <= 0) {

                redirectAttributes.addFlashAttribute(
                        "error",
                        "Your cart does not contain a valid order.");

                return "redirect:/cart";
            }

            // Example: "2 × Chocolate Chip, 1 × Sugar Cookie"
            String itemSummary = items.stream()
                    .map(item -> item.getQuantity() + " × "
                            + item.getProduct().getName())
                    .collect(Collectors.joining(", "));

            // Save the order with an initial status
            Map<String, Object> order = new LinkedHashMap<>();

            order.put("type", orderType);
            order.put("name", name);
            order.put("email", email);
            order.put("address", address);
            order.put("items", itemSummary);
            order.put("total", total);
            order.put("status", "Pending");
            order.put("specialInstructions", specialInstructions);

            // Sprint 3 - Save fulfillment information
            order.put("fulfillmentType", fulfillmentType);

            // Sprint 3 - Secure Online Payment
            order.put("paymentMethod", paymentMethod);
            order.put("paymentStatus", "Unpaid");

            PendingPayment pendingPayment = null;

            // Validate and reserve the pickup slot together
            synchronized (orders) {

                if (fulfillmentType.equals("Pickup")) {

                    String pickupError =
                            validatePickup(pickupDate, pickupTime);

                    if (pickupError != null) {

                        redirectAttributes.addFlashAttribute(
                                "error", pickupError);

                        return "redirect:" + formUrl;
                    }

                    pickupDate =
                            LocalDate.parse(pickupDate).toString();

                    pickupTime =
                            LocalTime.parse(pickupTime).toString();

                    order.put("pickupDate", pickupDate);
                    order.put("pickupTime", pickupTime);
                    order.put("address", "Store Pickup");

                } else {

                    order.put("pickupDate", "");
                    order.put("pickupTime", "");
                }

                // Sprint 3 - Secure Online Payment
                if (paymentMethod.equals("Online")) {

                    String orderId =
                            UUID.randomUUID().toString();

                    order.put("orderId", orderId);

                    pendingPayment = new PendingPayment(
                            orderId,
                            order,
                            originalCart);

                    pendingPayments.add(pendingPayment);

                    httpSession.setAttribute(
                            PENDING_PAYMENT, pendingPayment);

                } else {

                    // Existing offline order placement
                    orders.add(order);
                }
            }

            // Online payment must be verified before saving the order
            if (pendingPayment != null) {

                return resumePayment(
                        pendingPayment,
                        httpSession,
                        formUrl,
                        redirectAttributes);
            }

            // Existing offline checkout
            cart.clear();

            addConfirmationDetails(order, redirectAttributes);

            return "redirect:" + confirmationUrl;
        }
    }

    // Sprint 3 - Secure Online Payment
    // Create or resume the same Stripe checkout session
    private String resumePayment(
            PendingPayment pendingPayment,
            HttpSession httpSession,
            String formUrl,
            RedirectAttributes redirectAttributes) {

        try {

            Session stripeSession;

            if (pendingPayment.getStripeSessionId() == null) {

                Map<String, Object> order =
                        pendingPayment.getOrder();

                String prefix =
                        "Customer".equals(order.get("type"))
                        ? "/customer"
                        : "/guest";

                String successUrl =
                        BASE_URL + prefix
                        + "/payment/success"
                        + "?session_id={CHECKOUT_SESSION_ID}";

                String cancelUrl =
                        BASE_URL + prefix + "/payment/cancel";

                stripeSession =
                        stripePaymentService.createCheckoutSession(
                            (BigDecimal) order.get("total"),
                            (String) order.get("email"),
                            pendingPayment.getOrderId(),
                            successUrl,
                            cancelUrl
                        );

                pendingPayment.setStripeSessionId(
                        stripeSession.getId());

            } else {

                stripeSession =
                        stripePaymentService.retrieveCheckoutSession(
                                pendingPayment.getStripeSessionId());
            }

            Map<String, Object> order =
                    pendingPayment.getOrder();

            if (stripePaymentService.isPaymentSuccessful(
                    stripeSession,
                    pendingPayment.getOrderId(),
                    (BigDecimal) order.get("total"))) {

                return completePayment(
                        pendingPayment,
                        stripeSession,
                        redirectAttributes);
            }

            if ("open".equals(stripeSession.getStatus())
                    && stripeSession.getUrl() != null
                    && stripeSession.getUrl().startsWith(
                            "https://checkout.stripe.com/")) {

                return "redirect:" + stripeSession.getUrl();
            }

            if ("expired".equals(stripeSession.getStatus())
                    && "unpaid".equals(
                            stripeSession.getPaymentStatus())) {

                pendingPayments.remove(pendingPayment);

                httpSession.removeAttribute(PENDING_PAYMENT);

                redirectAttributes.addFlashAttribute(
                        "error",
                        "Payment session expired. Please try again.");

                return "redirect:" + formUrl;
            }

            redirectAttributes.addFlashAttribute(
                    "error",
                    "Payment is not confirmed. Please check again.");

        } catch (StripeException | IllegalStateException
                | IllegalArgumentException e) {

            redirectAttributes.addFlashAttribute(
                    "error",
                    "Payment service is unavailable. Please retry to check your payment.");
        }

        return "redirect:" + formUrl;
    }

    // Sprint 3 - Secure Online Payment
    // Stripe redirects here after checkout
    @GetMapping({
        "/customer/payment/success",
        "/guest/payment/success"
    })
    public String paymentSuccess(
            @RequestParam("session_id") String sessionId,
            HttpSession httpSession,
            RedirectAttributes redirectAttributes) {

        synchronized (httpSession) {

            PendingPayment pendingPayment =
                    (PendingPayment) httpSession.getAttribute(
                            PENDING_PAYMENT);

            if (pendingPayment == null
                    || !sessionId.equals(
                            pendingPayment.getStripeSessionId())) {

                redirectAttributes.addFlashAttribute(
                        "error",
                        "Payment session could not be found.");

                return "redirect:/cart";
            }

            try {

                Session stripeSession =
                        stripePaymentService.retrieveCheckoutSession(
                                sessionId);

                Map<String, Object> order =
                        pendingPayment.getOrder();

                boolean successful =
                        stripePaymentService.isPaymentSuccessful(
                            stripeSession,
                            pendingPayment.getOrderId(),
                            (BigDecimal) order.get("total")
                        );

                if (!successful) {

                    redirectAttributes.addFlashAttribute(
                            "error",
                            "Payment has not been confirmed. Please retry.");

                    return "redirect:" + getCheckoutUrl(order);
                }

                return completePayment(
                        pendingPayment,
                        stripeSession,
                        redirectAttributes);

            } catch (StripeException | IllegalStateException e) {

                redirectAttributes.addFlashAttribute(
                        "error",
                        "Unable to verify payment. Please retry checkout to check your payment.");

                return "redirect:"
                        + getCheckoutUrl(pendingPayment.getOrder());
            }
        }
    }

    // Sprint 3 - Secure Online Payment
    // Save the order once payment has been verified
    private String completePayment(
            PendingPayment pendingPayment,
            Session stripeSession,
            RedirectAttributes redirectAttributes) {

        Map<String, Object> order =
                pendingPayment.getOrder();

        order.put("paymentStatus", "Paid");

        order.put("stripeSessionId", stripeSession.getId());

        synchronized (orders) {

            if (!pendingPayment.isCompleted()) {

                orders.add(order);

                pendingPayment.setCompleted(true);

                pendingPayments.remove(pendingPayment);

                // Only clear the cart if it has not changed
                if (cart.getItems().equals(
                        pendingPayment.getCartItems())) {

                    cart.clear();
                }
            }
        }

        addConfirmationDetails(order, redirectAttributes);

        if ("Customer".equals(order.get("type"))) {

            return "redirect:/customer/confirmation";
        }

        return "redirect:/guest/confirmation";
    }

    // Sprint 3 - Secure Online Payment
    // Handle cancellation and check payment status before retry
    @GetMapping({
        "/customer/payment/cancel",
        "/guest/payment/cancel"
    })
    public String paymentCancel(
            HttpSession httpSession,
            RedirectAttributes redirectAttributes) {

        synchronized (httpSession) {

            PendingPayment pendingPayment =
                    (PendingPayment) httpSession.getAttribute(
                            PENDING_PAYMENT);

            if (pendingPayment == null) {

                return "redirect:/cart";
            }

            Map<String, Object> order =
                    pendingPayment.getOrder();

            String formUrl = getCheckoutUrl(order);

            try {

                if (pendingPayment.getStripeSessionId() == null) {

                    redirectAttributes.addFlashAttribute(
                            "error",
                            "Payment status is unknown. Please retry checkout to check your payment.");

                    return "redirect:" + formUrl;
                }

                Session stripeSession =
                        stripePaymentService.cancelCheckoutSession(
                                pendingPayment.getStripeSessionId());

                // Payment may have succeeded before cancellation
                if (stripePaymentService.isPaymentSuccessful(
                        stripeSession,
                        pendingPayment.getOrderId(),
                        (BigDecimal) order.get("total"))) {

                    return completePayment(
                            pendingPayment,
                            stripeSession,
                            redirectAttributes);
                }

                if ("expired".equals(stripeSession.getStatus())
                        && "unpaid".equals(
                                stripeSession.getPaymentStatus())) {

                    pendingPayments.remove(pendingPayment);

                    httpSession.removeAttribute(PENDING_PAYMENT);

                    redirectAttributes.addFlashAttribute(
                            "error",
                            "Payment cancelled. Your cart has been saved.");

                    return "redirect:" + formUrl;
                }

                redirectAttributes.addFlashAttribute(
                        "error",
                        "Payment status is not confirmed. Please check again.");

            } catch (StripeException | IllegalStateException e) {

                redirectAttributes.addFlashAttribute(
                        "error",
                        "Unable to check payment status. Please retry checkout.");
            }

            return "redirect:" + formUrl;
        }
    }

    // Sprint 3 - Secure Online Payment
    private String getCheckoutUrl(Map<String, Object> order) {

        if ("Customer".equals(order.get("type"))) {

            return "/customer/payment";
        }

        return "/guest/checkout";
    }

    // Shared confirmation details
    private void addConfirmationDetails(
            Map<String, Object> order,
            RedirectAttributes redirectAttributes) {

        redirectAttributes.addFlashAttribute(
                "name", order.get("name"));

        redirectAttributes.addFlashAttribute(
                "orderItems", order.get("items"));

        redirectAttributes.addFlashAttribute(
                "orderTotal", order.get("total"));

        // Sprint 3 - Pickup confirmation details
        redirectAttributes.addFlashAttribute(
                "fulfillmentType", order.get("fulfillmentType"));

        if ("Pickup".equals(order.get("fulfillmentType"))) {

            redirectAttributes.addFlashAttribute(
                    "pickupDate", order.get("pickupDate"));

            redirectAttributes.addFlashAttribute(
                    "pickupTime", order.get("pickupTime"));
        }

        // Sprint 3 - Secure Online Payment
        redirectAttributes.addFlashAttribute(
                "paymentMethod", order.get("paymentMethod"));

        redirectAttributes.addFlashAttribute(
                "paymentStatus", order.get("paymentStatus"));
    }

    // Sprint 3 - Generate available pickup dates and times
    private void addPickupDetails(Model model) {

        List<String> pickupDates = new ArrayList<>();

        Map<String, List<String>> availablePickupSlots =
                new LinkedHashMap<>();

        LocalDate today = LocalDate.now();

        for (int i = 0; i <= MAX_ADVANCE_DAYS; i++) {

            LocalDate date = today.plusDays(i);

            List<String> times = new ArrayList<>();

            for (LocalTime time = PICKUP_OPEN;
                    time.isBefore(PICKUP_CLOSE);
                    time = time.plusMinutes(PICKUP_INTERVAL)) {

                if (validatePickup(
                        date.toString(), time.toString()) == null) {

                    times.add(time.toString());
                }
            }

            if (!times.isEmpty()) {

                pickupDates.add(date.toString());

                availablePickupSlots.put(
                        date.toString(), times);
            }
        }

        model.addAttribute("pickupDates", pickupDates);

        model.addAttribute(
                "availablePickupSlots", availablePickupSlots);

        model.addAttribute(
                "minPickupDate", today.toString());

        model.addAttribute(
                "maxPickupDate",
                today.plusDays(MAX_ADVANCE_DAYS).toString());
    }

    // Sprint 3 - Validate selected pickup date and time
    private String validatePickup(
            String pickupDate, String pickupTime) {

        if (pickupDate.isBlank() || pickupTime.isBlank()) {

            return "Please select both a pickup date and time.";
        }

        LocalDate date;
        LocalTime time;

        try {

            date = LocalDate.parse(pickupDate);

            time = LocalTime.parse(pickupTime);

        } catch (DateTimeParseException e) {

            return "Please select a valid pickup date and time.";
        }

        if (date.isBefore(LocalDate.now())) {

            return "Pickup date cannot be in the past.";
        }

        if (date.isAfter(
                LocalDate.now().plusDays(MAX_ADVANCE_DAYS))) {

            return "Please select a pickup date within the next 7 days.";
        }

        if (time.isBefore(PICKUP_OPEN)
                || !time.isBefore(PICKUP_CLOSE)) {

            return "Please select a pickup time within business hours.";
        }

        if (time.getMinute() % PICKUP_INTERVAL != 0
                || time.getSecond() != 0
                || time.getNano() != 0) {

            return "Please select an available pickup time slot.";
        }

        if (!LocalDateTime.of(date, time)
                .isAfter(LocalDateTime.now())) {

            return "Pickup date and time must be in the future.";
        }

        synchronized (orders) {

            long bookedOrders = orders.stream()
                    .filter(order ->
                        "Pickup".equals(order.get("fulfillmentType"))
                        && date.toString().equals(order.get("pickupDate"))
                        && time.toString().equals(order.get("pickupTime")))
                    .count();

            // Sprint 3 - Include pending online payment reservations
            long reservedOrders = pendingPayments.stream()
                    .map(PendingPayment::getOrder)
                    .filter(order ->
                        "Pickup".equals(order.get("fulfillmentType"))
                        && date.toString().equals(order.get("pickupDate"))
                        && time.toString().equals(order.get("pickupTime")))
                    .count();

            if (bookedOrders + reservedOrders
                    >= MAX_ORDERS_PER_SLOT) {

                return "This pickup time is unavailable. Please select another time.";
            }
        }

        return null;
    }

    private String emptyCartRedirect(
            RedirectAttributes redirectAttributes) {

        redirectAttributes.addFlashAttribute(
                "error",
                "Your cart is empty. Please add some cookies first."
        );

        return "redirect:/cart";
    }

    // Adds the cart lines, total and count to the page
    private void addCartDetails(Model model) {

        List<CartItem> items = getCartItems();

        model.addAttribute("cartItems", items);

        model.addAttribute("cartTotal", getTotal(items));

        model.addAttribute("cartCount", cart.getCount());
    }

    // Turns the cart into cart lines with products
    private List<CartItem> getCartItems() {

        return getCartItems(cart.getItems());
    }

    // Sprint 3 - Use the original cart snapshot for payment
    private List<CartItem> getCartItems(
            Map<String, Integer> cartItems) {

        List<CartItem> items = new ArrayList<>();

        cartItems.forEach((productId, quantity) -> {

            Product product = findProduct(productId);

            if (product != null) {

                items.add(new CartItem(product, quantity));
            }
        });

        return items;
    }

    private BigDecimal getTotal(List<CartItem> items) {

        return items.stream()
                .map(CartItem::getSubtotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private Product findProduct(String productId) {

        return productCatalog.getProducts().stream()
                .filter(product -> product.getId().equals(productId))
                .findFirst()
                .orElse(null);
    }

    // View the details of one customer order
    @GetMapping("/employee/orders/details")
    public String viewOrderDetails(
            @RequestParam int orderIndex,
            Model model,
            RedirectAttributes redirectAttributes) {

        if (orderIndex < 0 || orderIndex >= orders.size()) {

            redirectAttributes.addFlashAttribute(
                    "error", "Order could not be found.");

            return "redirect:/employee/orders";
        }

        model.addAttribute("order", orders.get(orderIndex));

        return "order-details";
    }
}
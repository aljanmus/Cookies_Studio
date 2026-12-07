package ca.sheridancollege.aljanmus.controllers;

import java.math.BigDecimal;
import java.security.Principal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;

import ca.sheridancollege.aljanmus.beans.Product;
import ca.sheridancollege.aljanmus.beans.ShopOrder;
import ca.sheridancollege.aljanmus.models.Cart;
import ca.sheridancollege.aljanmus.models.CartItem;
import ca.sheridancollege.aljanmus.repositories.ShopOrderRepository;
import ca.sheridancollege.aljanmus.services.DeliveryDateService;
import ca.sheridancollege.aljanmus.services.EmailReceiptService;
import ca.sheridancollege.aljanmus.services.ProductCatalog;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import jakarta.servlet.http.HttpServletRequest;

@Controller
public class ShopController {

    private static final String EMAIL_PATTERN =
            "^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$";

    private final Cart cart;
    private final ShopOrderRepository orderRepository;

    private final ProductCatalog productCatalog;
    private final DeliveryDateService deliveryDateService;
    private final EmailReceiptService emailReceiptService;

    public ShopController(
            Cart cart,
            ProductCatalog productCatalog,
            DeliveryDateService deliveryDateService,
            EmailReceiptService emailReceiptService,
            ShopOrderRepository orderRepository) {

        this.orderRepository = orderRepository;
        this.cart = cart;
        this.productCatalog = productCatalog;
        this.deliveryDateService = deliveryDateService;
        this.emailReceiptService = emailReceiptService;
    }

    // Displays products grouped by category.
    @GetMapping("/products")
    public String products(Model model) {

        Map<String, List<Product>> productsByCategory =
                productCatalog.getProducts().stream()
                .collect(Collectors.groupingBy(
                        Product::getCategory,
                        LinkedHashMap::new,
                        Collectors.toList()
                ));

        model.addAttribute("productsByCategory", productsByCategory);
        model.addAttribute("cartCount", cart.getCount());

        return "products";
    }

    // Adds a product to the shopping cart.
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
                quantity + " × " + product.getName() + " added to your cart."
        );

        return "redirect:/products";
    }

    // Displays the shopping cart.
    @GetMapping("/cart")
    public String viewCart(Model model, HttpServletRequest request) {

        addCartDetails(model);
        model.addAttribute("isCustomer", request.isUserInRole("CUSTOMER"));

        return "cart";
    }

    // Removes an item from the cart.
    @PostMapping("/cart/remove")
    public String removeFromCart(@RequestParam String productId) {

        cart.remove(productId);
        return "redirect:/cart";
    }

    // Changes the quantity of an item in the cart.
    @PostMapping("/cart/update")
    public String updateCartQuantity(
            @RequestParam String productId,
            @RequestParam int quantity,
            RedirectAttributes redirectAttributes) {

        if (findProduct(productId) == null
                || !cart.getItems().containsKey(productId)) {

            redirectAttributes.addFlashAttribute(
                    "error", "That cookie is not in your cart.");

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
                "success", "Cart quantity updated successfully.");

        return "redirect:/cart";
    }

    // Shows the checkout page for a logged-in customer.
    @GetMapping("/customer/payment")
    public String customerCheckout(
            Model model,
            Principal principal,
            RedirectAttributes redirectAttributes) {

        if (cart.isEmpty()) {
            return emptyCartRedirect(redirectAttributes);
        }

        addCartDetails(model);
        model.addAttribute(
                "availableDates", deliveryDateService.getAvailableDates());

        String username = principal.getName();

        model.addAttribute(
                "email", username.contains("@") ? username : "");

        return "payment";
    }

    // Places an order for a logged-in customer.
    @PostMapping("/customer/payment")
    public String placeCustomerOrder(
            @RequestParam String name,
            @RequestParam String email,
            @RequestParam String address,
            @RequestParam(defaultValue = "") String specialInstructions,
            @RequestParam(defaultValue = "pickup") String fulfillment,
            @RequestParam(defaultValue = "") String deliveryDate,
            Principal principal,
            RedirectAttributes redirectAttributes) {

        return placeOrder(
                name, email, address, specialInstructions,
                fulfillment, deliveryDate,
                "Customer",
                principal.getName(),
                "/customer/payment",
                "/customer/confirmation",
                "/customer/delivery",
                redirectAttributes
        );
    }

    @GetMapping("/customer/confirmation")
    public String customerConfirmation() {
        return "order-confirmation";
    }

    @GetMapping("/customer/delivery")
    public String customerDelivery() {
        return "delivery-status";
    }

    // Shows the guest checkout page.
    @GetMapping("/guest/checkout")
    public String guestCheckout(
            Model model,
            RedirectAttributes redirectAttributes) {

        if (cart.isEmpty()) {
            return emptyCartRedirect(redirectAttributes);
        }

        addCartDetails(model);
        model.addAttribute(
                "availableDates", deliveryDateService.getAvailableDates());

        return "guest-checkout";
    }

    // Places an order for a guest.
    @PostMapping("/guest/checkout")
    public String placeGuestOrder(
            @RequestParam String name,
            @RequestParam String email,
            @RequestParam String address,
            @RequestParam(defaultValue = "") String specialInstructions,
            @RequestParam(defaultValue = "pickup") String fulfillment,
            @RequestParam(defaultValue = "") String deliveryDate,
            RedirectAttributes redirectAttributes) {

        return placeOrder(
                name, email, address, specialInstructions,
                fulfillment, deliveryDate,
                "Guest",
                null,
                "/guest/checkout",
                "/guest/confirmation",
                "/guest/delivery",
                redirectAttributes
        );
    }

    @GetMapping("/guest/confirmation")
    public String guestConfirmation() {
        return "order-confirmation";
    }

    @GetMapping("/guest/delivery")
    public String guestDelivery() {
        return "delivery-status";
    }

    // Displays orders with optional baker filters.
    @GetMapping("/employee/orders")
    public String viewEmployeeOrders(
            @RequestParam(defaultValue = "") String status,
            @RequestParam(defaultValue = "") String customer,
            @RequestParam(defaultValue = "") String date,
            Model model) {

        String selectedStatus = status.trim();
        String selectedCustomer = customer.trim();
        String selectedDate = date.trim();

        List<ShopOrder> filteredOrders = orderRepository.findAll(Sort.by("id")).stream()
                .filter(order -> selectedStatus.isEmpty() || selectedStatus.equalsIgnoreCase(order.getStatus()))
                .filter(order -> order.getName().toLowerCase(Locale.ROOT)
                        .contains(selectedCustomer.toLowerCase(Locale.ROOT)))
                .filter(order -> selectedDate.isEmpty() || selectedDate.equals(order.getOrderDate()))
                .toList();

        model.addAttribute("orders", filteredOrders);
        model.addAttribute("selectedStatus", selectedStatus);
        model.addAttribute("selectedCustomer", selectedCustomer);
        model.addAttribute("selectedDate", selectedDate);

        return "employee-orders";
    }

    // Updates an order's preparation status.
    @PostMapping("/employee/orders/status")
    public String updateOrderStatus(
            @RequestParam long orderIndex,
            @RequestParam String status,
            RedirectAttributes redirectAttributes) {

        List<String> validStatuses =
                List.of("Pending", "Preparing", "Ready", "Completed");

        ShopOrder order = orderRepository.findById(orderIndex).orElse(null);
        if (order == null) {
            redirectAttributes.addFlashAttribute(
                    "error", "Order could not be found.");

            return "redirect:/employee/orders";
        }

        String currentStatus = order.getStatus();

        if ("Cancelled".equals(currentStatus)
                || "Completed".equals(currentStatus)) {

            redirectAttributes.addFlashAttribute(
                    "error", "This order can no longer be updated.");

            return "redirect:/employee/orders";
        }

        if (!validStatuses.contains(status)) {
            redirectAttributes.addFlashAttribute(
                    "error", "Please select a valid order status.");

            return "redirect:/employee/orders";
        }

        order.setStatus(status);
        orderRepository.save(order);

        redirectAttributes.addFlashAttribute(
                "success", "Order status updated successfully.");

        return "redirect:/employee/orders";
    }

    // Allows the baker to cancel an order.
    @PostMapping("/employee/orders/cancel")
    public String cancelOrder(
            @RequestParam long orderIndex,
            RedirectAttributes redirectAttributes) {

        ShopOrder order = orderRepository.findById(orderIndex).orElse(null);
        if (order == null) {
            redirectAttributes.addFlashAttribute(
                    "error", "Order could not be found.");

            return "redirect:/employee/orders";
        }

        String currentStatus = order.getStatus();

        if ("Completed".equals(currentStatus)
                || "Cancelled".equals(currentStatus)) {

            redirectAttributes.addFlashAttribute(
                    "error", "This order cannot be cancelled.");

            return "redirect:/employee/orders/details?orderIndex="
                    + orderIndex;
        }

        order.setStatus("Cancelled");
        orderRepository.save(order);

        redirectAttributes.addFlashAttribute(
                "success", "Order cancelled successfully.");

        return "redirect:/employee/orders/details?orderIndex="
                + orderIndex;
    }

    // Displays orders belonging to the logged-in customer.
    @GetMapping("/customer/orders")
    public String viewCustomerOrders(
            Principal principal,
            Model model) {

        model.addAttribute("orders",
                orderRepository.findByCustomerUsernameOrderByIdAsc(principal.getName()));

        return "customer-orders";
    }

    // Allows customers to cancel only their own orders.
    @PostMapping("/customer/orders/cancel")
    public String cancelCustomerOrder(
            @RequestParam long orderIndex,
            Principal principal,
            RedirectAttributes redirectAttributes) {

        ShopOrder order = orderRepository.findById(orderIndex).orElse(null);
        if (order == null) {
            redirectAttributes.addFlashAttribute(
                    "error", "Order could not be found.");

            return "redirect:/customer/orders";
        }


        if (!principal.getName().equals(order.getCustomerUsername())) {
            redirectAttributes.addFlashAttribute(
                    "error", "You are not allowed to cancel this order.");

            return "redirect:/customer/orders";
        }

        String currentStatus = order.getStatus();

        if ("Completed".equals(currentStatus)
                || "Cancelled".equals(currentStatus)) {

            redirectAttributes.addFlashAttribute(
                    "error", "This order cannot be cancelled.");

            return "redirect:/customer/orders";
        }

        order.setStatus("Cancelled");
        orderRepository.save(order);

        redirectAttributes.addFlashAttribute(
                "success", "Your order has been cancelled successfully.");

        return "redirect:/customer/orders";
    }

    // Shows the details of one order to the baker.
    @GetMapping("/employee/orders/details")
    public String viewOrderDetails(
            @RequestParam long orderIndex,
            Model model,
            RedirectAttributes redirectAttributes) {

        ShopOrder order = orderRepository.findById(orderIndex).orElse(null);
        if (order == null) {
            redirectAttributes.addFlashAttribute(
                    "error", "Order could not be found.");

            return "redirect:/employee/orders";
        }

        model.addAttribute("order", order);
        model.addAttribute("orderIndex", orderIndex);

        return "order-details";
    }

    /**
     * Shared checkout logic for customer and guest orders.
     */
    private String placeOrder(
            String name,
            String email,
            String address,
            String specialInstructions,
            String fulfillment,
            String deliveryDate,
            String orderType,
            String customerUsername,
            String formUrl,
            String confirmationUrl,
            String deliveryUrl,
            RedirectAttributes redirectAttributes) {

        if (cart.isEmpty()) {
            return emptyCartRedirect(redirectAttributes);
        }

        name = name.trim();
        email = email.trim().toLowerCase(Locale.ROOT);
        address = address.trim();
        specialInstructions = specialInstructions.trim();

        boolean isDelivery = "delivery".equalsIgnoreCase(fulfillment);

        if (name.isBlank()
                || email.isBlank()
                || address.isBlank()
                || !email.matches(EMAIL_PATTERN)) {

            redirectAttributes.addFlashAttribute(
                    "error",
                    "Please enter your name, a valid email and your address.");

            return "redirect:" + formUrl;
        }

        if (name.length() > 100
                || email.length() > 150
                || address.length() > 300
                || specialInstructions.length() > 500) {

            redirectAttributes.addFlashAttribute(
                    "error",
                    "One of the fields is too long. Please check your information.");

            return "redirect:" + formUrl;
        }

        LocalDate chosenDate;

        try {
            chosenDate = LocalDate.parse(deliveryDate);
        } catch (DateTimeParseException e) {
            chosenDate = null;
        }

        String dateError = deliveryDateService.checkDate(chosenDate);

        if (dateError != null) {
            redirectAttributes.addFlashAttribute("error", dateError);
            return "redirect:" + formUrl;
        }

        String dateLabel = deliveryDateService.format(chosenDate);

        List<CartItem> items = getCartItems();
        BigDecimal total = getTotal(items);

        String itemSummary = items.stream()
                .map(item -> item.getQuantity() + " × "
                        + item.getProduct().getName())
                .collect(Collectors.joining(", "));

        // Create the order and generate a demo receipt number.
        String orderNumber = emailReceiptService.generateReceiptNumber();

        String trackingNumber = null;
        if (isDelivery) {
            trackingNumber = "DD-" + UUID.randomUUID().toString()
                    .substring(0, 8).toUpperCase(Locale.ROOT);
        }

        orderRepository.save(new ShopOrder(orderType, name, email, address,
                itemSummary, total, specialInstructions, orderNumber,
                customerUsername, isDelivery ? "Delivery" : "Pickup",
                dateLabel, trackingNumber));
        cart.clear();

        // Values displayed on the confirmation or delivery page.
        redirectAttributes.addFlashAttribute("name", name);
        redirectAttributes.addFlashAttribute("orderItems", itemSummary);
        redirectAttributes.addFlashAttribute("orderTotal", total);
        redirectAttributes.addFlashAttribute("deliveryDate", dateLabel);
        redirectAttributes.addFlashAttribute("specialInstructions",
                specialInstructions);

        // Simulated email receipt information.
        redirectAttributes.addFlashAttribute("receiptGenerated", true);
        redirectAttributes.addFlashAttribute("receiptEmail", email);
        redirectAttributes.addFlashAttribute("orderNumber", orderNumber);

        if (isDelivery) {
            redirectAttributes.addFlashAttribute("address", address);
            redirectAttributes.addFlashAttribute(
                    "trackingNumber", trackingNumber);

            return "redirect:" + deliveryUrl;
        }

        return "redirect:" + confirmationUrl;
    }

    private String emptyCartRedirect(
            RedirectAttributes redirectAttributes) {

        redirectAttributes.addFlashAttribute(
                "error",
                "Your cart is empty. Please add some cookies first.");

        return "redirect:/cart";
    }

    // Adds cart information to a page.
    private void addCartDetails(Model model) {

        List<CartItem> items = getCartItems();

        model.addAttribute("cartItems", items);
        model.addAttribute("cartTotal", getTotal(items));
        model.addAttribute("cartCount", cart.getCount());
    }

    // Converts cart products into cart item objects.
    private List<CartItem> getCartItems() {

        List<CartItem> items = new ArrayList<>();

        cart.getItems().forEach((productId, quantity) -> {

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
}

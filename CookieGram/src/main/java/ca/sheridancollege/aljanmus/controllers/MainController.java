package ca.sheridancollege.aljanmus.controllers;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.YearMonth;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import ca.sheridancollege.aljanmus.beans.Account;
import ca.sheridancollege.aljanmus.beans.ContactMessage;
import ca.sheridancollege.aljanmus.beans.Promotion;
import ca.sheridancollege.aljanmus.beans.RevenueTarget;
import ca.sheridancollege.aljanmus.repositories.AccountRepository;
import ca.sheridancollege.aljanmus.repositories.ContactMessageRepository;
import ca.sheridancollege.aljanmus.repositories.PromotionRepository;
import ca.sheridancollege.aljanmus.repositories.RevenueTargetRepository;
import ca.sheridancollege.aljanmus.services.ProductCatalog;

@Controller
public class MainController {

    private static final String EMAIL_PATTERN =
            "^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$";

    // Accounts (admin, employee, customer) are stored in H2
    private final AccountRepository accountRepository;

    private final PasswordEncoder passwordEncoder;

    // Contact Us messages are stored in H2
    private final ContactMessageRepository contactMessageRepository;

    private static final Map<String, String> PROMOTION_IMAGES = Map.of(
            "chocolate.jpeg", "Chocolate chip cookie",
            "dozen.jpeg", "Box of cookies",
            "delivery.jpeg", "Delivery"
    );

    private static final int REVENUE_TARGET_ID = 1;
    private static final BigDecimal DEFAULT_REVENUE_TARGET = new BigDecimal("5000.00");

    private final RevenueTargetRepository revenueTargetRepository;
    private final ProductCatalog productCatalog;
    private final PromotionRepository promotionRepository;

    public MainController(
            AccountRepository accountRepository,
            PasswordEncoder passwordEncoder,
            ProductCatalog productCatalog,
            PromotionRepository promotionRepository,
            ContactMessageRepository contactMessageRepository,
            RevenueTargetRepository revenueTargetRepository) {

        this.accountRepository = accountRepository;

        this.passwordEncoder = passwordEncoder;

        this.contactMessageRepository = contactMessageRepository;

        this.productCatalog = productCatalog;
        this.promotionRepository = promotionRepository;
        this.revenueTargetRepository = revenueTargetRepository;
    }

    // Home page
    @GetMapping("/")
    public String home(Model model) {

        model.addAttribute("promotions", loadPromotions());

        return "home";
    }

    // Login page
    @GetMapping("/login")
    public String login() {

        return "login";
    }

    // Open the Create Account page
    @GetMapping("/register")
    public String register() {

        return "register";
    }

    // Create a new customer account
    @PostMapping("/register")
    public synchronized String createCustomer(

            @RequestParam String name,

            @RequestParam String email,

            @RequestParam String password,

            @RequestParam String confirmPassword,

            RedirectAttributes redirectAttributes) {

        name = name.trim();

        email = email.trim().toLowerCase(Locale.ROOT);

        // Check required fields and email format
        if (name.isBlank()
                || email.isBlank()
                || password.isBlank()
                || !email.matches(EMAIL_PATTERN)) {

            return registerError(
                redirectAttributes,
                "Please enter your name, a valid email and a password.",
                name, email
            );
        }

        // Check field lengths
        if (name.length() > 100 || email.length() > 150) {

            return registerError(
                redirectAttributes,
                "Your name or email is too long.",
                name, email
            );
        }

        // BCrypt only uses the first 72 characters of a password
        if (password.length() < 8 || password.length() > 72) {

            return registerError(
                redirectAttributes,
                "Your password must be between 8 and 72 characters.",
                name, email
            );
        }

        if (!password.equals(confirmPassword)) {

            return registerError(
                redirectAttributes,
                "The passwords do not match.",
                name, email
            );
        }

        // Check if the email already exists
        if (accountRepository.existsByUsernameIgnoreCase(email)) {

            return registerError(
                redirectAttributes,
                "An account with this email already exists. Please log in.",
                name, email
            );
        }

        // Create the customer login account (email is the username)
        accountRepository.save(new Account(
            email,
            name,
            passwordEncoder.encode(password),
            Account.CUSTOMER
        ));

        return "redirect:/login?registered";
    }

    @GetMapping("/admin")
    public String admin(Model model) {

        model.addAttribute("employees", loadEmployees());

        model.addAttribute("contactMessages",
                contactMessageRepository.findAll(Sort.by("id")));

        model.addAttribute("promotions", loadPromotions());
        model.addAttribute("promotionImages", PROMOTION_IMAGES);
        model.addAttribute("products", productCatalog.getProducts());

        YearMonth month = YearMonth.now();
        RevenueTarget settings = revenueTargetRepository.findById(REVENUE_TARGET_ID)
                .orElseGet(() -> new RevenueTarget(
                        REVENUE_TARGET_ID, DEFAULT_REVENUE_TARGET, BigDecimal.ZERO, month));
        BigDecimal target = settings.getAmount();
        BigDecimal earned = settings.getEarnedFor(month);
        BigDecimal percent = earned.multiply(BigDecimal.valueOf(100))
                .divide(target, 2, RoundingMode.HALF_UP);

        model.addAttribute("revenueTarget", target);
        model.addAttribute("revenueEarned", earned);
        model.addAttribute("revenueRemaining", target.subtract(earned).max(BigDecimal.ZERO));
        model.addAttribute("revenuePercent", percent.stripTrailingZeros().toPlainString());
        model.addAttribute("revenuePieFill", percent.min(BigDecimal.valueOf(100)).toPlainString());

        return "admin";
    }

    @PostMapping("/admin/revenue-target")
    public String saveRevenueTarget(
            @RequestParam(defaultValue = "") String amount,
            @RequestParam(defaultValue = "") String earned,
            RedirectAttributes redirectAttributes) {

        amount = amount.strip();
        earned = earned.strip();
        if (!amount.matches("[0-9]{1,8}(\\.[0-9]{1,2})?")
                || new BigDecimal(amount).signum() <= 0) {
            redirectAttributes.addFlashAttribute(
                    "revenueTargetError", "Enter a target from $0.01 to $99,999,999.99.");
            return "redirect:/admin#revenue-target";
        }

        if (!earned.matches("[0-9]{1,8}(\\.[0-9]{1,2})?")) {
            redirectAttributes.addFlashAttribute(
                    "revenueTargetError", "Enter earned revenue from $0.00 to $99,999,999.99.");
            return "redirect:/admin#revenue-target";
        }

        revenueTargetRepository.save(new RevenueTarget(
                REVENUE_TARGET_ID,
                new BigDecimal(amount).setScale(2),
                new BigDecimal(earned).setScale(2),
                YearMonth.now()));
        redirectAttributes.addFlashAttribute("revenueTargetSuccess", "Target and earned revenue saved.");
        return "redirect:/admin#revenue-target";
    }

    @PostMapping("/admin/promotions")
    public String savePromotion(
            @RequestParam(required = false) Integer promotionIndex,
            @RequestParam String title,
            @RequestParam String image,
            RedirectAttributes redirectAttributes) {

        title = title.strip();
        if (title.isBlank() || title.length() > 150 || !PROMOTION_IMAGES.containsKey(image)) {
            redirectAttributes.addFlashAttribute(
                    "promotionError", "Enter a title up to 150 characters and select an image.");
            return "redirect:/admin#promotions";
        }

        Promotion promotion;
        if (promotionIndex == null) {
            promotion = new Promotion(title, image);
        } else {
            List<Promotion> promotions = loadPromotions();
            if (promotionIndex < 0 || promotionIndex >= promotions.size()) {
                redirectAttributes.addFlashAttribute("promotionError", "Promotion could not be found.");
                return "redirect:/admin#promotions";
            }
            promotion = promotions.get(promotionIndex);
            promotion.update(title, image);
        }

        promotionRepository.save(promotion);
        redirectAttributes.addFlashAttribute("promotionSuccess", "Promotion saved.");
        return "redirect:/admin#promotions";
    }

    // The employee list on the dashboard comes from the accounts table
    private List<Map<String, String>> loadEmployees() {
        return accountRepository.findByRoleOrderByIdAsc(Account.EMPLOYEE)
                .stream()
                .map(account -> Map.of(
                        "name", account.getName(),
                        "email", account.getUsername(),
                        "role", "Employee"))
                .toList();
    }

    private List<Promotion> loadPromotions() {
        return promotionRepository.findAll(Sort.by("id"));
    }

    @PostMapping("/admin/prices")
    public String savePrice(
            @RequestParam String productId,
            @RequestParam String price,
            RedirectAttributes redirectAttributes) {

        price = price.strip();
        if (!price.matches("[0-9]{1,6}(\\.[0-9]{1,2})?")) {
            redirectAttributes.addFlashAttribute(
                    "priceError", "Enter a price from $0.00 to $999,999.99 with up to two decimal places.");
        } else if (!productCatalog.updatePrice(productId, new BigDecimal(price).setScale(2))) {
            redirectAttributes.addFlashAttribute("priceError", "Cookie could not be found.");
        } else {
            redirectAttributes.addFlashAttribute("priceSuccess", "Cookie price updated.");
        }

        return "redirect:/admin#cookie-prices";
    }

    // Open the add employee page
    @GetMapping("/admin/add-employee")
    public String addEmployee() {

        return "add-employee";
    }

    // Create a new employee account
    @PostMapping("/admin/add-employee")
    public synchronized String createEmployee(

            @RequestParam String name,

            @RequestParam String email,

            @RequestParam String password,

            RedirectAttributes redirectAttributes) {

        name = name.trim();

        email = email.trim().toLowerCase(Locale.ROOT);

        // Check required fields and email format
        if (name.isBlank()
                || email.isBlank()
                || password.isBlank()
                || !email.matches(EMAIL_PATTERN)) {

            redirectAttributes.addFlashAttribute(
                "error",
                "Please enter a name, a valid email and a password."
            );

            return "redirect:/admin/add-employee";
        }

        // Check if the email already exists
        if (accountRepository.existsByUsernameIgnoreCase(email)) {

            redirectAttributes.addFlashAttribute(
                "error",
                "An account with this email already exists."
            );

            return "redirect:/admin/add-employee";
        }

        // Create the employee login account
        accountRepository.save(new Account(
            email,
            name,
            passwordEncoder.encode(password),
            Account.EMPLOYEE
        ));

        redirectAttributes.addFlashAttribute(
            "success",
            "Employee account created successfully."
        );

        return "redirect:/admin";
    }

    // Customer page
    @GetMapping("/customer")
    public String customer(Model model) {

        model.addAttribute("promotions", loadPromotions());

        return "customer";
    }

    // Employee page
    @GetMapping("/employee")
    public String employee() {

        return "employee";
    }

    // Open the Contact Us page
    @GetMapping("/contact")
    public String contact() {

        return "contact";
    }

    // Receive a message from the Contact Us page
    @PostMapping("/contact")
    public String sendContactMessage(

            @RequestParam String name,

            @RequestParam(required = false, defaultValue = "") String email,

            @RequestParam(required = false, defaultValue = "") String phone,

            @RequestParam String message,

            RedirectAttributes redirectAttributes) {

        name = name.trim();
        email = email.trim();
        phone = phone.trim();
        message = message.trim();

        if (name.isEmpty() || message.isEmpty()) {

            redirectAttributes.addFlashAttribute(
                "error",
                "Please enter your name and message."
            );

            return "redirect:/contact";
        }

        if (name.length() > 100
                || email.length() > 150
                || phone.length() > 30
                || message.length() > 2000) {

            redirectAttributes.addFlashAttribute(
                "error",
                "One of the fields is too long. Please check your message."
            );

            return "redirect:/contact";
        }

        contactMessageRepository.save(
                new ContactMessage(name, email, phone, message));

        redirectAttributes.addFlashAttribute(
            "success",
            "Your message has been sent. Thank you for contacting us!"
        );

        return "redirect:/contact";
    }

    // Sends the user back to the Create Account form with an error,
    // keeping the name and email they typed (never the password)
    private String registerError(

            RedirectAttributes redirectAttributes,

            String message,

            String name,

            String email) {

        redirectAttributes.addFlashAttribute("error", message);

        redirectAttributes.addFlashAttribute("name", name);

        redirectAttributes.addFlashAttribute("email", email);

        return "redirect:/register";
    }

}
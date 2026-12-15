<<<<<<< Updated upstream
package com.smartfood.presentation;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.smartfood.application.AuthService;
import com.smartfood.application.CatalogService;
import com.smartfood.application.DeliveryAssignmentService;
import com.smartfood.application.OrderFactory;
import com.smartfood.application.OrderRequest;
import com.smartfood.application.OrderService;
import com.smartfood.application.PaymentService;
import com.smartfood.application.notification.CompositeNotificationService;
import com.smartfood.application.notification.ConsoleEmailSender;
import com.smartfood.application.notification.EmailNotificationService;
import com.smartfood.application.notification.EmailSender;
import com.smartfood.application.notification.LoggingNotificationService;
import com.smartfood.application.notification.NotificationService;
import com.smartfood.application.notification.SmtpEmailSender;
import com.smartfood.application.payment.CashPaymentGateway;
import com.smartfood.application.pricing.DeliveryCostCalculator;
import com.smartfood.application.strategy.assignment.NearestDriverStrategy;
import com.smartfood.application.strategy.pricing.NormalPricingStrategy;
import com.smartfood.application.time.SystemClockService;
import com.smartfood.domain.common.Address;
import com.smartfood.domain.driver.MotorcycleDriver;
import com.smartfood.domain.order.Order;
import com.smartfood.domain.order.OrderStatus;
import com.smartfood.domain.order.OrderType;
import com.smartfood.domain.payment.Payment;
import com.smartfood.domain.restaurant.DeliveryZone;
import com.smartfood.domain.restaurant.MenuItem;
import com.smartfood.domain.restaurant.Restaurant;
import com.smartfood.domain.user.Customer;
import com.smartfood.domain.user.Manager;
import com.smartfood.domain.user.User;
import com.smartfood.persistence.memory.InMemoryDriverRepository;
import com.smartfood.persistence.memory.InMemoryOrderRepository;
import com.smartfood.persistence.memory.InMemoryRestaurantRepository;
import com.smartfood.persistence.memory.InMemoryUserRepository;

public final class SmartFoodApplication {
    private SmartFoodApplication() {
    }

    public static void main(String[] args) {
        InMemoryUserRepository users = new InMemoryUserRepository();
        InMemoryRestaurantRepository restaurants = new InMemoryRestaurantRepository();
        InMemoryOrderRepository orders = new InMemoryOrderRepository();
        InMemoryDriverRepository drivers = new InMemoryDriverRepository();

        Address downtown = new Address("1 Main St", "City", 32.0853, 34.7818);
        Address nearby = new Address("12 Oak Ave", "City", 32.0900, 34.7850);
        Restaurant pizzaPlace = new Restaurant("r1", "Open Oven", true, downtown,
                new DeliveryZone(downtown, 10.0), new BigDecimal("15.00"));
        pizzaPlace.addMenuItem(new MenuItem("m1", "Margherita", new BigDecimal("18.00"), true));
        pizzaPlace.addMenuItem(new MenuItem("m2", "Sold Out Special", new BigDecimal("22.00"), false));
        restaurants.save(pizzaPlace);

        Customer customer = new Customer("c1", "alice", "secret", "Alice", demoEmail(), nearby);
        Manager manager = new Manager("mgr1", "bob", "secret", "r1");
        users.save(customer);
        users.save(manager);
        drivers.save(new MotorcycleDriver("d1", "Dana", downtown));

        AuthService auth = new AuthService(users);
        CatalogService catalog = new CatalogService(restaurants);
        NotificationService notifications = new CompositeNotificationService(
                new LoggingNotificationService(),
                new EmailNotificationService(users, createEmailSender()));
        OrderService orderService = new OrderService(users, restaurants, orders, new SystemClockService(),
                notifications, new DeliveryCostCalculator(), new OrderFactory(), new NormalPricingStrategy());
        DeliveryAssignmentService assignment = new DeliveryAssignmentService(orders, drivers, notifications,
                new NearestDriverStrategy());
        PaymentService payments = new PaymentService(orders, new CashPaymentGateway());

        User loggedIn = auth.login("alice", "secret");
        System.out.println("Logged in as " + loggedIn.getUsername() + " (" + loggedIn.getRole() + ")");
        System.out.println("Open restaurants: " + catalog.viewAvailableRestaurants().size());
        System.out.println("Available menu items: " + catalog.viewRestaurantMenu("r1").size());

        OrderRequest request = new OrderRequest("c1", "r1", nearby, OrderType.STANDARD, LocalDateTime.now().plusHours(1));
        request.addItem("m1", 1);
        Order order = orderService.placeOrder(request);
        System.out.println("Placed order " + order.getId() + " status=" + order.getStatus()
                + " total=" + order.getTotal() + " deliveryFee=" + order.getDeliveryFee());

        assignment.assignDriver(order.getId());
        orderService.updateStatus(order.getId(), OrderStatus.CONFIRMED);
        orderService.updateStatus(order.getId(), OrderStatus.PREPARING);
        orderService.updateStatus(order.getId(), OrderStatus.READY);
        orderService.updateStatus(order.getId(), OrderStatus.OUT_FOR_DELIVERY);
        orderService.updateStatus(order.getId(), OrderStatus.DELIVERED);

        Payment payment = payments.processCashPayment(order.getId(), order.getTotal());
        System.out.println("Payment " + payment.getStatus() + " amount=" + payment.getAmount());
    }

    /** Recipient used by the demo; override with the SFDMS_DEMO_EMAIL environment variable. */
    private static String demoEmail() {
        String email = System.getenv("SFDMS_DEMO_EMAIL");
        return email == null || email.trim().isEmpty() ? "alice@example.com" : email.trim();
    }

    /** Real SMTP delivery when SMTP_HOST is configured, otherwise a console simulation. */
    private static EmailSender createEmailSender() {
        SmtpEmailSender smtp = SmtpEmailSender.fromEnvironment();
        return smtp != null ? smtp : new ConsoleEmailSender();
    }
}
=======
package com.smartfood.presentation;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.smartfood.application.AuthService;
import com.smartfood.application.CatalogService;
import com.smartfood.application.DeliveryAssignmentService;
import com.smartfood.application.OrderFactory;
import com.smartfood.application.OrderRequest;
import com.smartfood.application.OrderService;
import com.smartfood.application.PaymentService;
import com.smartfood.application.notification.LoggingNotificationService;
import com.smartfood.application.notification.NotificationService;
import com.smartfood.application.payment.CashPaymentGateway;
import com.smartfood.application.pricing.DeliveryCostCalculator;
import com.smartfood.application.strategy.assignment.NearestDriverStrategy;
import com.smartfood.application.strategy.pricing.NormalPricingStrategy;
import com.smartfood.application.time.SystemClockService;
import com.smartfood.domain.common.Address;
import com.smartfood.domain.driver.MotorcycleDriver;
import com.smartfood.domain.order.Order;
import com.smartfood.domain.order.OrderStatus;
import com.smartfood.domain.order.OrderType;
import com.smartfood.domain.payment.Payment;
import com.smartfood.domain.restaurant.DeliveryZone;
import com.smartfood.domain.restaurant.MenuItem;
import com.smartfood.domain.restaurant.Restaurant;
import com.smartfood.domain.user.Customer;
import com.smartfood.domain.user.Manager;
import com.smartfood.domain.user.User;
import com.smartfood.persistence.memory.InMemoryDriverRepository;
import com.smartfood.persistence.memory.InMemoryOrderRepository;
import com.smartfood.persistence.memory.InMemoryRestaurantRepository;
import com.smartfood.persistence.memory.InMemoryUserRepository;

public final class SmartFoodApplication {
    private static final double DELIVERY_RADIUS_KM = 10.0;

    private SmartFoodApplication() {
    }

    public static void main(String[] args) {
        InMemoryUserRepository users = new InMemoryUserRepository();
        InMemoryRestaurantRepository restaurants = new InMemoryRestaurantRepository();
        InMemoryOrderRepository orders = new InMemoryOrderRepository();
        InMemoryDriverRepository drivers = new InMemoryDriverRepository();

        Address downtown = new Address("1 Main St", "City", 32.0853, 34.7818);
        Address nearby = new Address("12 Oak Ave", "City", 32.0900, 34.7850);
        seedSampleData(users, restaurants, drivers, downtown, nearby);

        NotificationService notifications = new LoggingNotificationService();
        OrderService orderService = new OrderService(users, restaurants, orders, new SystemClockService(),
                notifications, new DeliveryCostCalculator(), new OrderFactory(), new NormalPricingStrategy());
        DeliveryAssignmentService assignment = new DeliveryAssignmentService(orders, drivers, notifications,
                new NearestDriverStrategy());
        PaymentService payments = new PaymentService(orders, new CashPaymentGateway());

        browseCatalog(new AuthService(users), new CatalogService(restaurants));
        Order order = placeSampleOrder(orderService, nearby);
        deliverOrder(orderService, assignment, order);
        payOrder(payments, order);
    }

    private static void seedSampleData(InMemoryUserRepository users, InMemoryRestaurantRepository restaurants,
                                       InMemoryDriverRepository drivers, Address downtown, Address nearby) {
        Restaurant pizzaPlace = new Restaurant("r1", "Open Oven", true, downtown,
                new DeliveryZone(downtown, DELIVERY_RADIUS_KM), new BigDecimal("15.00"));
        pizzaPlace.addMenuItem(new MenuItem("m1", "Margherita", new BigDecimal("18.00"), true));
        pizzaPlace.addMenuItem(new MenuItem("m2", "Sold Out Special", new BigDecimal("22.00"), false));
        restaurants.save(pizzaPlace);

        users.save(new Customer("c1", "alice", "secret", "Alice", "alice@example.com", nearby));
        users.save(new Manager("mgr1", "bob", "secret", "r1"));
        drivers.save(new MotorcycleDriver("d1", "Dana", downtown));
    }

    private static void browseCatalog(AuthService auth, CatalogService catalog) {
        User loggedIn = auth.login("alice", "secret");
        System.out.println("Logged in as " + loggedIn.getUsername() + " (" + loggedIn.getRole() + ")");
        System.out.println("Open restaurants: " + catalog.viewAvailableRestaurants().size());
        System.out.println("Available menu items: " + catalog.viewRestaurantMenu("r1").size());
    }

    private static Order placeSampleOrder(OrderService orderService, Address deliveryAddress) {
        OrderRequest request = new OrderRequest("c1", "r1", deliveryAddress, OrderType.STANDARD,
                LocalDateTime.now().plusHours(1));
        request.addItem("m1", 1);
        Order order = orderService.placeOrder(request);
        System.out.println("Placed order " + order.getId() + " status=" + order.getStatus()
                + " total=" + order.getTotal() + " deliveryFee=" + order.getDeliveryFee());
        return order;
    }

    private static void deliverOrder(OrderService orderService, DeliveryAssignmentService assignment, Order order) {
        assignment.assignDriver(order.getId());
        OrderStatus[] lifecycle = {OrderStatus.CONFIRMED, OrderStatus.PREPARING, OrderStatus.READY,
            OrderStatus.OUT_FOR_DELIVERY, OrderStatus.DELIVERED};
        for (OrderStatus status : lifecycle) {
            orderService.updateStatus(order.getId(), status);
        }
    }

    private static void payOrder(PaymentService payments, Order order) {
        Payment payment = payments.processCashPayment(order.getId(), order.getTotal());
        System.out.println("Payment " + payment.getStatus() + " amount=" + payment.getAmount());
    }
}
>>>>>>> Stashed changes

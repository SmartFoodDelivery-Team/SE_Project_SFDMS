package com.smartfood.presentation.fx;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Base64;
import java.util.UUID;

import com.smartfood.application.AuthService;
import com.smartfood.application.CatalogService;
import com.smartfood.application.DeliveryAssignmentService;
import com.smartfood.application.OrderFactory;
import com.smartfood.application.OrderService;
import com.smartfood.application.PaymentService;
import com.smartfood.application.notification.CompositeNotificationService;
import com.smartfood.application.notification.ConsoleEmailSender;
import com.smartfood.application.notification.EmailNotificationService;
import com.smartfood.application.notification.EmailSender;
import com.smartfood.application.notification.LoggingNotificationService;
import com.smartfood.application.notification.SmtpEmailSender;
import com.smartfood.application.payment.CashPaymentGateway;
import com.smartfood.application.pricing.DeliveryCostCalculator;
import com.smartfood.application.strategy.assignment.DriverSelectionStrategy;
import com.smartfood.application.strategy.assignment.FastestDriverStrategy;
import com.smartfood.application.strategy.assignment.NearestDriverStrategy;
import com.smartfood.application.strategy.pricing.ExpressDeliveryPricingStrategy;
import com.smartfood.application.strategy.pricing.NormalPricingStrategy;
import com.smartfood.application.strategy.pricing.PeakHourPricingStrategy;
import com.smartfood.application.strategy.pricing.PricingStrategy;
import com.smartfood.application.strategy.pricing.PromotionalPricingStrategy;
import com.smartfood.application.time.SystemClockService;
import com.smartfood.domain.common.Address;
import com.smartfood.domain.common.GeoUtils;
import com.smartfood.domain.driver.BicycleDriver;
import com.smartfood.domain.driver.CarDriver;
import com.smartfood.domain.driver.Driver;
import com.smartfood.domain.driver.ElectricVehicleDriver;
import com.smartfood.domain.driver.MotorcycleDriver;
import com.smartfood.domain.order.Order;
import com.smartfood.domain.order.OrderItem;
import com.smartfood.domain.order.OrderStatus;
import com.smartfood.domain.order.OrderStatusMachine;
import com.smartfood.domain.order.OrderType;
import com.smartfood.domain.order.StandardOrder;
import com.smartfood.domain.order.ExpressOrder;
import com.smartfood.domain.order.ScheduledOrder;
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
import com.smartfood.persistence.sqlite.SqliteSnapshotStore;

import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;

/**
 * Composition root and facade for the JavaFX front end.
 * <p>
 * It wires the existing application services to in-memory repositories, seeds demo data and exposes a few
 * convenience queries so the views never have to touch repositories directly.
 * </p>
 */
public final class AppContext {

    /** A selectable pricing strategy with a human-readable description. */
    public static final class PricingOption {
        private final String id;
        private final PricingStrategy strategy;

        PricingOption(String id, PricingStrategy strategy) {
            this.id = id;
            this.strategy = strategy;
        }

        public String getTitle() {
            return I18n.t("pricing." + id + ".title");
        }

        public String getDescription() {
            return I18n.t("pricing." + id + ".desc");
        }

        public String getId() {
            return id;
        }

        public PricingStrategy getStrategy() {
            return strategy;
        }

        public boolean isActive(PricingStrategy current) {
            return current != null && current.getClass() == strategy.getClass();
        }
    }

    /** A selectable driver-selection strategy with a human-readable description. */
    public static final class AssignmentOption {
        private final String id;
        private final DriverSelectionStrategy strategy;

        AssignmentOption(String id, DriverSelectionStrategy strategy) {
            this.id = id;
            this.strategy = strategy;
        }

        public String getTitle() {
            return I18n.t("assign." + id + ".title");
        }

        public String getDescription() {
            return I18n.t("assign." + id + ".desc");
        }

        public String getId() {
            return id;
        }

        public DriverSelectionStrategy getStrategy() {
            return strategy;
        }

        public boolean isActive(DriverSelectionStrategy current) {
            return current != null && current.getClass() == strategy.getClass();
        }
    }

    /** Price breakdown shown to the customer before an order is placed. */
    public static final class Quote {
        private final BigDecimal subtotal;
        private final BigDecimal deliveryFee;
        private final BigDecimal surcharge;
        private final BigDecimal total;
        private final double distanceKm;

        Quote(BigDecimal subtotal, BigDecimal deliveryFee, BigDecimal surcharge, BigDecimal total, double distanceKm) {
            this.subtotal = subtotal;
            this.deliveryFee = deliveryFee;
            this.surcharge = surcharge;
            this.total = total;
            this.distanceKm = distanceKm;
        }

        public BigDecimal getSubtotal() {
            return subtotal;
        }

        public BigDecimal getDeliveryFee() {
            return deliveryFee;
        }

        public BigDecimal getSurcharge() {
            return surcharge;
        }

        public BigDecimal getTotal() {
            return total;
        }

        public double getDistanceKm() {
            return distanceKm;
        }
    }

    /** A selectable delivery neighborhood with a saved map point. */
    public static final class DeliveryArea {
        private final String id;
        private final String city;
        private final double latitude;
        private final double longitude;

        DeliveryArea(String id, String city, double latitude, double longitude) {
            this.id = id;
            this.city = city;
            this.latitude = latitude;
            this.longitude = longitude;
        }

        public String getId() { return id; }
        public String getCity() { return Ui.placeLabel(city); }
        public double getLatitude() { return latitude; }
        public double getLongitude() { return longitude; }
        public String getLabel() { return I18n.t("area." + id); }

        @Override
        public String toString() { return getLabel(); }
    }

    /** Customer-facing restaurant facts used for search and filters. */
    public static final class RestaurantProfile {
        private final String cuisine;
        private final double baseRating;
        private final int baseReviewCount;
        private final int deliveryMinutes;
        private double addedRatingTotal;
        private int addedReviews;

        RestaurantProfile(String cuisine, double rating, int reviewCount, int deliveryMinutes) {
            this.cuisine = cuisine;
            this.baseRating = rating;
            this.baseReviewCount = reviewCount;
            this.deliveryMinutes = deliveryMinutes;
        }

        public String getCuisine() { return cuisine; }
        public double getRating() {
            int count = baseReviewCount + addedReviews;
            return count == 0 ? 0 : (baseRating * baseReviewCount + addedRatingTotal) / count;
        }
        public int getReviewCount() { return baseReviewCount + addedReviews; }
        void addRating(int rating) { addedRatingTotal += rating; addedReviews++; }
        public int getDeliveryMinutes() { return deliveryMinutes; }
    }

    public static final class Review {
        private final int rating;
        private final String comment;
        Review(int rating, String comment) { this.rating = rating; this.comment = comment; }
        public int getRating() { return rating; }
        public String getComment() { return comment; }
    }

    /** Sign-in details for a restaurant manager shown on the demo account cards. */
    public static final class DemoManager {
        private final String username;
        private final String password;
        private final String nameKey;
        private final String restaurantId;

        DemoManager(String username, String password, String nameKey, String restaurantId) {
            this.username = username;
            this.password = password;
            this.nameKey = nameKey;
            this.restaurantId = restaurantId;
        }

        public String getUsername() { return username; }
        public String getPassword() { return password; }
        public String getDisplayName() { return I18n.t(nameKey); }
        public String getRestaurantName() { return I18n.t("restaurant." + restaurantId + ".name"); }
    }

    private static final double DELIVERY_RADIUS_KM = 10.0;

    private final InMemoryUserRepository users = new InMemoryUserRepository();
    private final InMemoryRestaurantRepository restaurants = new InMemoryRestaurantRepository();
    private final InMemoryOrderRepository orders = new InMemoryOrderRepository();
    private final InMemoryDriverRepository drivers = new InMemoryDriverRepository();
    private final Map<String, DeliveryArea> deliveryAreas = new LinkedHashMap<String, DeliveryArea>();
    private final Map<String, RestaurantProfile> restaurantProfiles = new LinkedHashMap<String, RestaurantProfile>();
    private final List<DemoManager> demoManagers = new ArrayList<DemoManager>();
    private final Map<String, Review> reviewsByOrder = new LinkedHashMap<String, Review>();
    private final Map<String, Customer> localCustomers = new LinkedHashMap<String, Customer>();
    private SqliteSnapshotStore snapshotStore;
    private Customer demoCustomer;
    private String demoCustomerPassword;

    private final FxNotificationService notices = new FxNotificationService();
    private final DeliveryCostCalculator costCalculator = new DeliveryCostCalculator();
    private final OrderFactory orderFactory = new OrderFactory();
    private final SystemClockService clock = new SystemClockService();

    private final AuthService authService = new AuthService(users);
    private final CatalogService catalogService = new CatalogService(restaurants);
    private final OrderService orderService;
    private final DeliveryAssignmentService assignmentService;
    private final PaymentService paymentService = new PaymentService(orders, new CashPaymentGateway());

    private final List<PricingOption> pricingOptions = Collections.unmodifiableList(Arrays.asList(
            new PricingOption("standard", new NormalPricingStrategy()),
            new PricingOption("peak", new PeakHourPricingStrategy()),
            new PricingOption("express", new ExpressDeliveryPricingStrategy()),
            new PricingOption("promo", new PromotionalPricingStrategy(new BigDecimal("0.10")))));

    private final List<AssignmentOption> assignmentOptions = Collections.unmodifiableList(Arrays.asList(
            new AssignmentOption("nearest", new NearestDriverStrategy()),
            new AssignmentOption("fastest", new FastestDriverStrategy())));

    private final ObjectProperty<User> currentUser = new SimpleObjectProperty<User>();
    private final EmailSender emailSender;

    private AppContext() {
        EmailSender configuredSender = SmtpEmailSender.fromEnvironment();
        emailSender = configuredSender == null ? new ConsoleEmailSender() : configuredSender;
        CompositeNotificationService channels = new CompositeNotificationService(new LoggingNotificationService(),
                notices, new EmailNotificationService(users, emailSender));
        orderService = new OrderService(users, restaurants, orders, clock, channels, costCalculator, orderFactory,
                pricingOptions.get(0).getStrategy());
        assignmentService = new DeliveryAssignmentService(orders, drivers, channels,
                assignmentOptions.get(0).getStrategy());
    }

    /** Creates a context pre-loaded with demo restaurants, drivers and accounts. */
    public static AppContext withSampleData() {
        AppContext ctx = new AppContext();
        ctx.seed();
        return ctx;
    }

    /** Creates the desktop demo context with its local order history stored outside the source tree. */
    public static AppContext withPersistentSampleData() {
        Path directory = Paths.get(System.getProperty("user.home"), ".smartfood-delivery");
        Path database = directory.resolve("smartfood.db");
        Path legacyFile = directory.resolve("orders.properties");
        boolean migrateLegacy = Files.exists(legacyFile) && !Files.exists(database);
        AppContext context = withPersistentSampleData(database);
        if (migrateLegacy) {
            Properties legacy = new Properties();
            try (InputStream input = Files.newInputStream(legacyFile)) {
                legacy.load(input);
            } catch (IOException e) {
                throw new IllegalStateException("Could not migrate local order history", e);
            }
            context.restoreSavedData(legacy);
            context.persistOrders();
        }
        return context;
    }

    /** Creates a persistent context at an explicit SQLite path, useful for alternate local profiles. */
    public static AppContext withPersistentSampleData(Path databaseFile) {
        AppContext ctx = withSampleData();
        ctx.snapshotStore = new SqliteSnapshotStore(databaseFile);
        ctx.loadSavedOrders();
        return ctx;
    }

    // ------------------------------------------------------------------ seed data

    private void seed() {
        Properties data = loadDemoData();
        int areaCount = Integer.parseInt(data.getProperty("areas.count"));
        for (int i = 1; i <= areaCount; i++) {
            String prefix = "area." + i + ".";
            String id = data.getProperty(prefix + "id");
            deliveryAreas.put(id, new DeliveryArea(id, data.getProperty(prefix + "city"),
                    Double.parseDouble(data.getProperty(prefix + "latitude")),
                    Double.parseDouble(data.getProperty(prefix + "longitude"))));
        }

        int restaurantCount = Integer.parseInt(data.getProperty("restaurants.count"));
        for (int i = 1; i <= restaurantCount; i++) {
            String prefix = "restaurant." + i + ".";
            String id = data.getProperty(prefix + "id");
            Address address = configuredAddress(data, prefix);
            Restaurant restaurant = new Restaurant(id, data.getProperty(prefix + "name"),
                    Boolean.parseBoolean(data.getProperty(prefix + "open")), address,
                    new DeliveryZone(address, DELIVERY_RADIUS_KM), new BigDecimal(data.getProperty(prefix + "minimum")));
            restaurantProfiles.put(id, new RestaurantProfile(data.getProperty(prefix + "cuisine"),
                    Double.parseDouble(data.getProperty(prefix + "rating")),
                    Integer.parseInt(data.getProperty(prefix + "reviewCount", "0")),
                    Integer.parseInt(data.getProperty(prefix + "deliveryMinutes"))));
            int menuCount = Integer.parseInt(data.getProperty(prefix + "menu.count"));
            for (int item = 1; item <= menuCount; item++) {
                String itemPrefix = prefix + "menu." + item + ".";
                restaurant.addMenuItem(new MenuItem(data.getProperty(itemPrefix + "id"),
                        data.getProperty(itemPrefix + "name"), new BigDecimal(data.getProperty(itemPrefix + "price")),
                        Boolean.parseBoolean(data.getProperty(itemPrefix + "available"))));
            }
            restaurants.save(restaurant);
        }

        String customerPrefix = "customer.";
        demoCustomerPassword = data.getProperty(customerPrefix + "password");
        demoCustomer = new Customer(data.getProperty(customerPrefix + "id"),
                data.getProperty(customerPrefix + "username"), demoCustomerPassword,
                data.getProperty(customerPrefix + "name"), data.getProperty(customerPrefix + "email"),
                configuredAddress(data, customerPrefix));
        users.save(demoCustomer);

        int managerCount = Integer.parseInt(data.getProperty("managers.count"));
        for (int i = 1; i <= managerCount; i++) {
            String prefix = "manager." + i + ".";
            String username = data.getProperty(prefix + "username");
            String restaurantId = data.getProperty(prefix + "restaurantId");
            users.save(new Manager(data.getProperty(prefix + "id"), username,
                    data.getProperty(prefix + "password"), restaurantId));
            demoManagers.add(new DemoManager(username, data.getProperty(prefix + "password"),
                    data.getProperty(prefix + "nameKey"), restaurantId));
        }

        int driverCount = Integer.parseInt(data.getProperty("drivers.count"));
        for (int i = 1; i <= driverCount; i++) {
            String prefix = "driver." + i + ".";
            String id = data.getProperty(prefix + "id");
            String name = data.getProperty(prefix + "name");
            Address location = configuredAddress(data, prefix);
            switch (com.smartfood.domain.driver.DriverType.valueOf(data.getProperty(prefix + "type"))) {
                case MOTORCYCLE:
                    drivers.save(new MotorcycleDriver(id, name, location));
                    break;
                case BICYCLE:
                    drivers.save(new BicycleDriver(id, name, location));
                    break;
                case CAR:
                    drivers.save(new CarDriver(id, name, location));
                    break;
                case ELECTRIC_VEHICLE:
                    drivers.save(new ElectricVehicleDriver(id, name, location,
                            Double.parseDouble(data.getProperty(prefix + "rangeKm"))));
                    break;
                default:
                    throw new IllegalArgumentException("Unsupported demo driver type");
            }
        }
    }

    private Address configuredAddress(Properties data, String prefix) {
        DeliveryArea area = deliveryAreas.get(data.getProperty(prefix + "areaId"));
        if (area == null) {
            throw new IllegalStateException("Unknown delivery area for " + prefix);
        }
        return new Address(data.getProperty(prefix + "street"), area.getCity(), area.getLatitude(),
                area.getLongitude());
    }

    private static Properties loadDemoData() {
        InputStream input = AppContext.class.getResourceAsStream("demo-data.properties");
        if (input == null) {
            throw new IllegalStateException("Missing demo-data.properties");
        }
        Properties properties = new Properties();
        try (InputStreamReader reader = new InputStreamReader(input, StandardCharsets.UTF_8)) {
            properties.load(reader);
            return properties;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** Short marketing line for a restaurant (UI-only information). */
    public String taglineOf(Restaurant restaurant) {
        return I18n.t("restaurant." + restaurant.getId() + ".tagline");
    }

    // ------------------------------------------------------------------ accessors

    public ObjectProperty<User> currentUserProperty() {
        return currentUser;
    }

    public User getCurrentUser() {
        return currentUser.get();
    }

    public AuthService auth() {
        return authService;
    }

    public CatalogService catalog() {
        return catalogService;
    }

    public OrderService orders() {
        return orderService;
    }

    public DeliveryAssignmentService assignment() {
        return assignmentService;
    }

    public FxNotificationService notices() {
        return notices;
    }

    public List<PricingOption> pricingOptions() {
        return pricingOptions;
    }

    public List<AssignmentOption> assignmentOptions() {
        return assignmentOptions;
    }

    public List<DeliveryArea> deliveryAreas() {
        return Collections.unmodifiableList(new ArrayList<DeliveryArea>(deliveryAreas.values()));
    }

    public DeliveryArea deliveryAreaFor(Address address) {
        DeliveryArea nearest = null;
        double nearestDistance = Double.MAX_VALUE;
        for (DeliveryArea area : deliveryAreas.values()) {
            double distance = GeoUtils.distanceKm(address,
                    new Address("", area.getCity(), area.getLatitude(), area.getLongitude()));
            if (distance < nearestDistance) {
                nearest = area;
                nearestDistance = distance;
            }
        }
        return nearest;
    }

    public RestaurantProfile restaurantProfile(Restaurant restaurant) {
        return restaurantProfiles.get(restaurant.getId());
    }

    public Review reviewFor(Order order) { return reviewsByOrder.get(order.getId()); }

    public List<Review> reviewsForRestaurant(String restaurantId) {
        List<Review> found = new ArrayList<Review>();
        for (Order order : orders.findAll()) {
            Review review = reviewsByOrder.get(order.getId());
            if (review != null && order.getRestaurant().getId().equals(restaurantId)) found.add(review);
        }
        return Collections.unmodifiableList(found);
    }

    public Customer registerCustomer(String username, String password, String name, String email, Address address) {
        Customer customer = authService.registerCustomer(username, password, name, email, address);
        localCustomers.put(customer.getId(), customer);
        persistOrders();
        try {
            emailSender.send(customer.getEmail(), "Welcome to Smart Food Delivery",
                    "Hello " + customer.getDisplayName() + ", your Smart Food Delivery account is ready.");
        } catch (RuntimeException ex) {
            System.err.println("Account created, but the welcome e-mail could not be sent: " + ex.getMessage());
        }
        return customer;
    }

    public Review submitReview(Order order, int rating, String comment) {
        if (order == null || order.getStatus() != OrderStatus.DELIVERED)
            throw new IllegalArgumentException("Only delivered orders can be reviewed");
        if (rating < 1 || rating > 5) throw new IllegalArgumentException("Rating must be between 1 and 5");
        if (reviewsByOrder.containsKey(order.getId())) throw new IllegalArgumentException("This order was already reviewed");
        Review review = new Review(rating, comment == null ? "" : comment.trim());
        reviewsByOrder.put(order.getId(), review);
        restaurantProfiles.get(order.getRestaurant().getId()).addRating(rating);
        persistOrders();
        return review;
    }

    public Customer demoCustomer() {
        return demoCustomer;
    }

    public String demoCustomerPassword() {
        return demoCustomerPassword;
    }

    public List<DemoManager> demoManagers() {
        return Collections.unmodifiableList(demoManagers);
    }

    // ------------------------------------------------------------------ queries

    public List<Restaurant> allRestaurants() {
        List<Restaurant> all = new ArrayList<Restaurant>(restaurants.findAll());
        Collections.sort(all, new Comparator<Restaurant>() {
            @Override
            public int compare(Restaurant a, Restaurant b) {
                if (a.isOpen() != b.isOpen()) {
                    return a.isOpen() ? -1 : 1;
                }
                return a.getName().compareToIgnoreCase(b.getName());
            }
        });
        return all;
    }

    public Restaurant restaurantById(String id) {
        return restaurants.findById(id);
    }

    public Restaurant restaurantOf(User user) {
        return user instanceof Manager ? restaurants.findById(((Manager) user).getRestaurantId()) : null;
    }

    public List<Driver> allDrivers() {
        List<Driver> all = new ArrayList<Driver>(drivers.findAll());
        Collections.sort(all, new Comparator<Driver>() {
            @Override
            public int compare(Driver a, Driver b) {
                return a.getName().compareToIgnoreCase(b.getName());
            }
        });
        return all;
    }

    public List<Order> ordersForCustomer(String customerId) {
        List<Order> result = new ArrayList<Order>();
        for (Order order : orders.findAll()) {
            if (order.getCustomer().getId().equals(customerId)) {
                result.add(order);
            }
        }
        sortNewestFirst(result);
        return result;
    }

    /** Writes the current demo order history when this context was created with local persistence enabled. */
    public void saveLocalData() { persistOrders(); }

    public void setRestaurantOpen(Restaurant restaurant, boolean open) {
        restaurant.setOpen(open);
        persistOrders();
    }

    public void setMenuAvailability(Restaurant restaurant, MenuItem item, boolean available) {
        item.setAvailable(available);
        persistOrders();
    }

    public List<Order> ordersForRestaurant(String restaurantId) {
        List<Order> result = new ArrayList<Order>();
        for (Order order : orders.findAll()) {
            if (order.getRestaurant().getId().equals(restaurantId)) {
                result.add(order);
            }
        }
        sortNewestFirst(result);
        return result;
    }

    private static void sortNewestFirst(List<Order> list) {
        Collections.sort(list, new Comparator<Order>() {
            @Override
            public int compare(Order a, Order b) {
                return b.getCreatedAt().compareTo(a.getCreatedAt());
            }
        });
    }

    // ------------------------------------------------------------------ commands

    /** Computes the price the customer would pay for the given basket without placing the order. */
    public Quote quote(Customer customer, Restaurant restaurant, List<OrderItem> items, Address address,
                       OrderType type) {
        BigDecimal subtotal = BigDecimal.ZERO;
        for (OrderItem item : items) {
            subtotal = subtotal.add(item.lineTotal());
        }
        double distance = GeoUtils.distanceKm(restaurant.getAddress(), address);
        BigDecimal fee = costCalculator.calculate(distance);
        // The factory only builds an in-memory object here; nothing is stored or notified.
        Order draft = orderFactory.create(type, customer, restaurant, items, address, LocalDateTime.now(),
                LocalDateTime.now().plusHours(1));
        BigDecimal surcharge = draft.typeSpecificSurcharge();
        BigDecimal total = orderService.getPricingStrategy().price(subtotal, fee, surcharge);
        return new Quote(subtotal, fee, surcharge, total, distance);
    }

    /** The next step of the happy-path lifecycle, or {@code null} when the order is finished. */
    public OrderStatus nextStatus(Order order) {
        for (OrderStatus candidate : OrderStatus.values()) {
            if (candidate != OrderStatus.CANCELLED && OrderStatusMachine.isAllowed(order.getStatus(), candidate)) {
                return candidate;
            }
        }
        return null;
    }

    public Order advance(Order order, OrderStatus next) {
        Order updated = orderService.updateStatus(order.getId(), next);
        if (next == OrderStatus.DELIVERED) {
            releaseDriver(updated);
        }
        persistOrders();
        return updated;
    }

    public Order cancel(Order order) {
        Order updated = orderService.cancelOrder(order.getId());
        releaseDriver(updated);
        persistOrders();
        return updated;
    }

    public Driver assignDriver(Order order) {
        Driver driver = assignmentService.assignDriver(order.getId());
        persistOrders();
        return driver;
    }

    public Payment payCash(Order order, BigDecimal tendered) {
        Payment payment = paymentService.processCashPayment(order.getId(), tendered);
        persistOrders();
        return payment;
    }

    public void setPricing(PricingOption option) {
        orderService.setPricingStrategy(option.getStrategy());
        persistOrders();
    }

    public PricingStrategy currentPricing() {
        return orderService.getPricingStrategy();
    }

    public void setAssignment(AssignmentOption option) {
        assignmentService.setSelectionStrategy(option.getStrategy());
        persistOrders();
    }

    public DriverSelectionStrategy currentAssignment() {
        return assignmentService.getSelectionStrategy();
    }

    /** Adds a new dish to a restaurant menu and returns it. */
    public MenuItem addMenuItem(Restaurant restaurant, String name, BigDecimal price) {
        MenuItem item = new MenuItem("m-" + UUID.randomUUID().toString().substring(0, 8), name, price, true);
        restaurant.addMenuItem(item);
        restaurants.save(restaurant);
        persistOrders();
        return item;
    }

    /**
     * Frees the courier once an order is finished. The domain model marks a driver busy on assignment but
     * has no hook to release them, so the front end does it when an order is delivered or cancelled.
     */
    private void releaseDriver(Order order) {
        Driver driver = order.getAssignedDriver();
        if (driver != null) {
            driver.markAvailable();
            drivers.save(driver);
        }
    }

    private void persistOrders() {
        if (snapshotStore == null) return;
        Properties data = new Properties();
        List<Customer> savedCustomers = new ArrayList<Customer>(localCustomers.values());
        data.setProperty("customers.count", String.valueOf(savedCustomers.size()));
        for (int i = 0; i < savedCustomers.size(); i++) {
            Customer customer = savedCustomers.get(i);
            String p = "customer." + i + ".";
            data.setProperty(p + "id", customer.getId());
            data.setProperty(p + "username", encode(customer.getUsername()));
            data.setProperty(p + "credential", encode(customer.credentialForStorage()));
            data.setProperty(p + "name", encode(customer.getDisplayName()));
            data.setProperty(p + "email", encode(customer.getEmail()));
            Address address = customer.getDefaultAddress();
            if (address != null) {
                data.setProperty(p + "street", encode(address.getStreet()));
                data.setProperty(p + "city", encode(address.getCity()));
                data.setProperty(p + "lat", String.valueOf(address.getLatitude()));
                data.setProperty(p + "lon", String.valueOf(address.getLongitude()));
            }
        }
        data.setProperty("restaurants.count", String.valueOf(allRestaurants().size()));
        for (int i = 0; i < allRestaurants().size(); i++) {
            Restaurant restaurant = allRestaurants().get(i);
            String p = "restaurant." + i + ".";
            data.setProperty(p + "id", restaurant.getId());
            data.setProperty(p + "open", String.valueOf(restaurant.isOpen()));
            data.setProperty(p + "items", String.valueOf(restaurant.getMenu().size()));
            for (int n = 0; n < restaurant.getMenu().size(); n++) {
                MenuItem item = restaurant.getMenu().get(n);
                data.setProperty(p + "item." + n + ".id", item.getId());
                data.setProperty(p + "item." + n + ".name", encode(item.getName()));
                data.setProperty(p + "item." + n + ".price", item.getPrice().toPlainString());
                data.setProperty(p + "item." + n + ".available", String.valueOf(item.isAvailable()));
            }
        }
        List<Order> all = orders.findAll();
        data.setProperty("orders.count", String.valueOf(all.size()));
        data.setProperty("pricing.strategy", currentPricingId());
        data.setProperty("assignment.strategy", currentAssignmentId());
        for (int i = 0; i < all.size(); i++) {
            Order order = all.get(i);
            String p = "order." + i + ".";
            data.setProperty(p + "id", order.getId());
            data.setProperty(p + "customer", order.getCustomer().getId());
            data.setProperty(p + "restaurant", order.getRestaurant().getId());
            data.setProperty(p + "type", order.getType().name());
            data.setProperty(p + "status", order.getStatus().name());
            data.setProperty(p + "created", order.getCreatedAt().toString());
            data.setProperty(p + "street", encode(order.getDeliveryAddress().getStreet()));
            data.setProperty(p + "city", encode(order.getDeliveryAddress().getCity()));
            data.setProperty(p + "lat", String.valueOf(order.getDeliveryAddress().getLatitude()));
            data.setProperty(p + "lon", String.valueOf(order.getDeliveryAddress().getLongitude()));
            data.setProperty(p + "subtotal", order.getSubtotal().toPlainString());
            data.setProperty(p + "delivery", order.getDeliveryFee().toPlainString());
            data.setProperty(p + "total", order.getTotal().toPlainString());
            data.setProperty(p + "driver", order.getAssignedDriver() == null ? "" : order.getAssignedDriver().getId());
            if (order instanceof ScheduledOrder)
                data.setProperty(p + "scheduled", ((ScheduledOrder) order).getScheduledFor().toString());
            data.setProperty(p + "items", String.valueOf(order.getItems().size()));
            for (int n = 0; n < order.getItems().size(); n++) {
                OrderItem item = order.getItems().get(n);
                data.setProperty(p + "item." + n + ".id", item.getMenuItem().getId());
                data.setProperty(p + "item." + n + ".name", encode(item.getMenuItem().getName()));
                data.setProperty(p + "item." + n + ".price", item.getMenuItem().getPrice().toPlainString());
                data.setProperty(p + "item." + n + ".quantity", String.valueOf(item.getQuantity()));
            }
            Review review = reviewsByOrder.get(order.getId());
            if (review != null) {
                data.setProperty(p + "review.rating", String.valueOf(review.getRating()));
                data.setProperty(p + "review.comment", encode(review.getComment()));
            }
            Payment payment = order.getPayment();
            if (payment != null) {
                data.setProperty(p + "payment.id", payment.getId());
                data.setProperty(p + "payment.amount", payment.getAmount().toPlainString());
                data.setProperty(p + "payment.method", payment.getMethod().name());
                data.setProperty(p + "payment.status", payment.getStatus().name());
            }
        }
        snapshotStore.save(data);
    }

    private void loadSavedOrders() {
        Properties data = snapshotStore.load();
        if (data == null) {
            return;
        }
        try {
            restoreSavedData(data);
        } catch (RuntimeException e) {
            // A damaged snapshot must not stop the application from starting. Persistence is switched off
            // for this session so the damaged file is not overwritten with a partially restored state.
            System.err.println("Saved data could not be restored and was ignored: " + e.getMessage());
            snapshotStore = null;
        }
    }

    private void restoreSavedData(Properties data) {
        int count = Integer.parseInt(data.getProperty("orders.count", "0"));
        int customerCount = Integer.parseInt(data.getProperty("customers.count", "0"));
        for (int i = 0; i < customerCount; i++) {
            String p = "customer." + i + ".";
            Address address = data.getProperty(p + "street") == null ? null : new Address(
                    decode(data.getProperty(p + "street")), decode(data.getProperty(p + "city")),
                    Double.parseDouble(data.getProperty(p + "lat")), Double.parseDouble(data.getProperty(p + "lon")));
            Customer customer = new Customer(data.getProperty(p + "id"), decode(data.getProperty(p + "username")),
                    decode(data.getProperty(p + "credential")), decode(data.getProperty(p + "name")),
                    decode(data.getProperty(p + "email")), address);
            users.save(customer);
            localCustomers.put(customer.getId(), customer);
        }
        int restaurantCount = Integer.parseInt(data.getProperty("restaurants.count", "0"));
        for (int i = 0; i < restaurantCount; i++) {
            String p = "restaurant." + i + ".";
            Restaurant restaurant = restaurantById(data.getProperty(p + "id"));
            if (restaurant == null) continue;
            restaurant.setOpen(Boolean.parseBoolean(data.getProperty(p + "open", String.valueOf(restaurant.isOpen()))));
            int items = Integer.parseInt(data.getProperty(p + "items", "0"));
            for (int n = 0; n < items; n++) {
                String ip = p + "item." + n + ".";
                String id = data.getProperty(ip + "id");
                MenuItem item = restaurant.findMenuItem(id);
                if (item == null) {
                    item = new MenuItem(id, decode(data.getProperty(ip + "name")),
                            new BigDecimal(data.getProperty(ip + "price")),
                            Boolean.parseBoolean(data.getProperty(ip + "available")));
                    restaurant.addMenuItem(item);
                } else item.setAvailable(Boolean.parseBoolean(data.getProperty(ip + "available")));
            }
        }
        for (int i = 0; i < count; i++) {
            String p = "order." + i + ".";
            User found = users.findById(data.getProperty(p + "customer"));
            Customer customer = found instanceof Customer ? (Customer) found : localCustomers.get(data.getProperty(p + "customer"));
            Restaurant restaurant = restaurantById(data.getProperty(p + "restaurant"));
            if (customer == null || restaurant == null) continue;
            List<OrderItem> items = new ArrayList<OrderItem>();
            int itemCount = Integer.parseInt(data.getProperty(p + "items", "0"));
            for (int n = 0; n < itemCount; n++) {
                String ip = p + "item." + n + ".";
                String id = data.getProperty(ip + "id");
                MenuItem item = restaurant.findMenuItem(id);
                if (item == null) {
                    item = new MenuItem(id, decode(data.getProperty(ip + "name")),
                            new BigDecimal(data.getProperty(ip + "price")), true);
                    restaurant.addMenuItem(item);
                }
                items.add(new OrderItem(item, Integer.parseInt(data.getProperty(ip + "quantity"))));
            }
            Address address = new Address(decode(data.getProperty(p + "street")), decode(data.getProperty(p + "city")),
                    Double.parseDouble(data.getProperty(p + "lat")), Double.parseDouble(data.getProperty(p + "lon")));
            OrderType type = OrderType.valueOf(data.getProperty(p + "type"));
            LocalDateTime created = LocalDateTime.parse(data.getProperty(p + "created"));
            Order order;
            if (type == OrderType.EXPRESS) order = new com.smartfood.domain.order.ExpressOrder(data.getProperty(p + "id"), customer, restaurant, items, address, created);
            else if (type == OrderType.SCHEDULED) order = new ScheduledOrder(data.getProperty(p + "id"), customer, restaurant, items, address, created, LocalDateTime.parse(data.getProperty(p + "scheduled")));
            else order = new StandardOrder(data.getProperty(p + "id"), customer, restaurant, items, address, created);
            order.applyTotals(new BigDecimal(data.getProperty(p + "subtotal")), new BigDecimal(data.getProperty(p + "delivery")), new BigDecimal(data.getProperty(p + "total")));
            OrderStatus status = OrderStatus.valueOf(data.getProperty(p + "status"));
            Driver driver = findDriver(data.getProperty(p + "driver", ""));
            if (driver != null) {
                // The courier must be assigned while the order is still modifiable (PENDING). Delivered or
                // cancelled orders reject assignDriver(), so this has to happen before the status is restored.
                order.assignDriver(driver);
            }
            if (status == OrderStatus.CANCELLED) order.cancel();
            else for (OrderStatus step : OrderStatus.values()) {
                if (step == OrderStatus.CANCELLED) continue;
                if (OrderStatusMachine.isAllowed(order.getStatus(), step)) order.transitionTo(step);
                if (order.getStatus() == status) break;
            }
            if (driver != null) {
                if (status == OrderStatus.DELIVERED || status == OrderStatus.CANCELLED) driver.markAvailable();
                else driver.markBusy();
            }
            if (data.getProperty(p + "payment.id") != null) {
                Payment payment = new Payment(data.getProperty(p + "payment.id"), order.getId(),
                        new BigDecimal(data.getProperty(p + "payment.amount")),
                        com.smartfood.domain.payment.PaymentMethod.valueOf(data.getProperty(p + "payment.method")));
                if ("SUCCESS".equals(data.getProperty(p + "payment.status"))) payment.markSuccess(); else payment.markFailed();
                order.recordPayment(payment);
            }
            orders.save(order);
            if (data.getProperty(p + "review.rating") != null) {
                int rating = Integer.parseInt(data.getProperty(p + "review.rating"));
                reviewsByOrder.put(order.getId(), new Review(rating, decode(data.getProperty(p + "review.comment", ""))));
                restaurantProfiles.get(restaurant.getId()).addRating(rating);
            }
        }
        String savedPricing = data.getProperty("pricing.strategy");
        for (PricingOption option : pricingOptions) {
            if (option.getId().equals(savedPricing)) {
                orderService.setPricingStrategy(option.getStrategy());
                break;
            }
        }
        String savedAssignment = data.getProperty("assignment.strategy");
        for (AssignmentOption option : assignmentOptions) {
            if (option.getId().equals(savedAssignment)) {
                assignmentService.setSelectionStrategy(option.getStrategy());
                break;
            }
        }
    }

    private String currentPricingId() {
        for (PricingOption option : pricingOptions) {
            if (option.isActive(currentPricing())) {
                return option.getId();
            }
        }
        return pricingOptions.get(0).getId();
    }

    private String currentAssignmentId() {
        for (AssignmentOption option : assignmentOptions) {
            if (option.isActive(currentAssignment())) {
                return option.getId();
            }
        }
        return assignmentOptions.get(0).getId();
    }

    private Driver findDriver(String id) {
        for (Driver driver : drivers.findAll()) if (driver.getId().equals(id)) return driver;
        return null;
    }

    private static String encode(String value) {
        return Base64.getEncoder().encodeToString(value.getBytes(StandardCharsets.UTF_8));
    }

    private static String decode(String value) {
        return new String(Base64.getDecoder().decode(value), StandardCharsets.UTF_8);
    }
}

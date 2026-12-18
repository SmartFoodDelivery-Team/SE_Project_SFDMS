package com.smartfood.presentation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.nio.file.Path;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.smartfood.application.OrderRequest;
import com.smartfood.domain.common.Address;
import com.smartfood.domain.driver.Driver;
import com.smartfood.domain.order.Order;
import com.smartfood.domain.order.OrderItem;
import com.smartfood.domain.order.OrderStatus;
import com.smartfood.domain.order.OrderType;
import com.smartfood.domain.restaurant.MenuItem;
import com.smartfood.domain.restaurant.Restaurant;
import com.smartfood.domain.user.Customer;
import com.smartfood.presentation.fx.AppContext;
import com.smartfood.presentation.fx.AppContext.Quote;
import com.smartfood.presentation.fx.I18n;

/** Tests the facade behind the JavaFX screens; none of them needs the JavaFX toolkit to be running. */
class AppContextTest {
    @TempDir Path tempDir;
    private AppContext ctx;
    private Customer alice;
    private Restaurant oven;

    @BeforeEach
    void setUp() {
        I18n.setLocale(I18n.ENGLISH);
        ctx = AppContext.withSampleData();
        alice = (Customer) ctx.auth().login("alice", "secret");
        oven = ctx.restaurantById("r1");
    }

    private Order placeStandardOrder() {
        OrderRequest request = new OrderRequest(alice.getId(), "r1", nablusAddress(), OrderType.STANDARD,
                LocalDateTime.now().plusHours(1));
        request.addItem("m1", 2);
        return ctx.orders().placeOrder(request);
    }

    private Address nablusAddress() {
        return new Address("Old City", "Nablus", 32.2211, 35.2608);
    }

    @Test
    void sampleDataContainsRestaurantsCouriersAndManagers() {
        assertEquals(7, ctx.allRestaurants().size());
        assertEquals(7, ctx.allDrivers().size());
        assertNotNull(ctx.restaurantOf(ctx.auth().login("bob", "secret")));
        assertNull(ctx.restaurantOf(alice));
        assertTrue(ctx.allRestaurants().get(0).isOpen(), "open restaurants are listed first");
    }

    @Test
    void configuredPalestinianAreasAndRestaurantFiltersHaveSampleData() {
        assertEquals(7, ctx.deliveryAreas().size());
        assertEquals("Ramallah", alice.getDefaultAddress().getCity());
        assertEquals("palestinian", ctx.restaurantProfile(oven).getCuisine());
        assertEquals(0.0, ctx.restaurantProfile(oven).getRating(), 0.001);
        assertEquals(25, ctx.restaurantProfile(oven).getDeliveryMinutes());
        assertEquals("Al-Faqeh Restaurant", oven.getName());
        assertEquals(6, ctx.demoManagers().size());
    }

    @Test
    void restaurantAndAreaLabelsSwitchBetweenEnglishAndArabic() {
        I18n.setLocale(I18n.ARABIC);
        assertEquals("مطعم الفقيه", I18n.t("restaurant.r1.name"));
        assertEquals("وسط رام الله", ctx.deliveryAreas().get(0).getLabel());
        assertEquals("فلسطيني", I18n.t("filter.cuisine.palestinian"));

        I18n.setLocale(I18n.ENGLISH);
        assertEquals("Al-Faqeh Restaurant", I18n.t("restaurant.r1.name"));
        assertEquals("Ramallah city centre", ctx.deliveryAreas().get(0).getLabel());
    }

    @Test
    void quoteMatchesThePriceOfTheOrderThatIsActuallyPlaced() {
        MenuItem dish = oven.findMenuItem("m1");
        Quote quote = ctx.quote(alice, oven, Arrays.asList(new OrderItem(dish, 2)), nablusAddress(),
                OrderType.STANDARD);

        Order placed = placeStandardOrder();
        assertEquals(placed.getSubtotal(), quote.getSubtotal());
        assertEquals(placed.getDeliveryFee(), quote.getDeliveryFee());
        assertEquals(placed.getTotal(), quote.getTotal());
    }

    @Test
    void nextStatusWalksTheHappyPathAndEndsAfterDelivery() {
        Order order = placeStandardOrder();
        OrderStatus[] expected = {OrderStatus.CONFIRMED, OrderStatus.PREPARING, OrderStatus.READY,
            OrderStatus.OUT_FOR_DELIVERY, OrderStatus.DELIVERED};
        for (OrderStatus next : expected) {
            assertEquals(next, ctx.nextStatus(order));
            ctx.advance(order, next);
        }
        assertNull(ctx.nextStatus(order));
    }

    @Test
    void courierBecomesAvailableAgainOnceTheOrderIsDelivered() {
        Order order = placeStandardOrder();
        Driver courier = ctx.assignDriver(order);
        assertFalse(courier.isAvailable());

        for (OrderStatus next : Arrays.asList(OrderStatus.CONFIRMED, OrderStatus.PREPARING, OrderStatus.READY,
                OrderStatus.OUT_FOR_DELIVERY, OrderStatus.DELIVERED)) {
            ctx.advance(order, next);
        }
        assertTrue(courier.isAvailable());
    }

    @Test
    void cancellingAnOrderReleasesItsCourier() {
        Order order = placeStandardOrder();
        Driver courier = ctx.assignDriver(order);

        ctx.cancel(order);

        assertEquals(OrderStatus.CANCELLED, order.getStatus());
        assertTrue(courier.isAvailable());
    }

    @Test
    void ordersAreFilteredPerCustomerAndPerRestaurant() {
        Order order = placeStandardOrder();
        List<Order> mine = ctx.ordersForCustomer(alice.getId());
        List<Order> kitchen = ctx.ordersForRestaurant("r1");

        assertEquals(1, mine.size());
        assertEquals(order, mine.get(0));
        assertEquals(1, kitchen.size());
        assertTrue(ctx.ordersForRestaurant("r2").isEmpty());
        assertTrue(ctx.ordersForCustomer("nobody").isEmpty());
    }

    @Test
    void addingADishPutsItOnTheMenu() {
        int before = oven.getMenu().size();
        MenuItem added = ctx.addMenuItem(oven, "Garlic Bread", new java.math.BigDecimal("6.00"));

        assertEquals(before + 1, oven.getMenu().size());
        assertTrue(added.isAvailable());
        assertTrue(ctx.catalog().viewRestaurantMenu("r1").contains(added));
    }

    @Test
    void switchingPricingStrategyChangesTheTotals() {
        Order standard = placeStandardOrder();
        ctx.setPricing(ctx.pricingOptions().get(1)); // peak hour
        Order peak = placeStandardOrder();

        assertTrue(peak.getTotal().compareTo(standard.getTotal()) > 0);
        assertTrue(ctx.pricingOptions().get(1).isActive(ctx.currentPricing()));
    }

    @Test
    void deliveredOrderCanBeReviewedOnceAndUpdatesRestaurantRating() {
        Order order = placeStandardOrder();
        for (OrderStatus next : Arrays.asList(OrderStatus.CONFIRMED, OrderStatus.PREPARING, OrderStatus.READY,
                OrderStatus.OUT_FOR_DELIVERY, OrderStatus.DELIVERED)) ctx.advance(order, next);
        double before = ctx.restaurantProfile(oven).getRating();
        ctx.submitReview(order, 5, "Fresh and delicious");
        assertEquals(5, ctx.reviewFor(order).getRating());
        assertTrue(ctx.restaurantProfile(oven).getRating() > before);
        org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class,
                () -> ctx.submitReview(order, 4, "Second review"));
    }

    @Test
    void persistentContextRestoresRegisteredAccountOrderAndReview() {
        Path file = tempDir.resolve("orders.properties");
        AppContext persistent = AppContext.withPersistentSampleData(file);
        Customer customer = persistent.registerCustomer("palestinian", "secret-pass", "Maha Nasser", "maha@example.test",
                alice.getDefaultAddress());
        OrderRequest request = new OrderRequest(customer.getId(), "r1", nablusAddress(), OrderType.STANDARD,
                LocalDateTime.now().plusHours(1));
        request.addItem("m1", 2);
        Order order = persistent.orders().placeOrder(request);
        persistent.setRestaurantOpen(persistent.restaurantById("r1"), false);
        persistent.setMenuAvailability(persistent.restaurantById("r1"), persistent.restaurantById("r1").findMenuItem("m1"), false);
        persistent.saveLocalData();
        persistent.advance(order, OrderStatus.CONFIRMED);
        for (OrderStatus next : Arrays.asList(OrderStatus.PREPARING, OrderStatus.READY, OrderStatus.OUT_FOR_DELIVERY,
                OrderStatus.DELIVERED)) persistent.advance(order, next);
        persistent.submitReview(order, 5, "Great");

        AppContext restored = AppContext.withPersistentSampleData(file);
        Customer restoredCustomer = (Customer) restored.auth().login("palestinian", "secret-pass");
        assertEquals(customer.getId(), restoredCustomer.getId());
        assertEquals(1, restored.ordersForCustomer(customer.getId()).size());
        Order restoredOrder = restored.ordersForCustomer(customer.getId()).get(0);
        assertEquals(OrderStatus.DELIVERED, restoredOrder.getStatus());
        assertEquals(5, restored.reviewFor(restoredOrder).getRating());
        assertFalse(restored.restaurantById("r1").isOpen());
        assertFalse(restored.restaurantById("r1").findMenuItem("m1").isAvailable());
        assertFalse(restoredCustomer.credentialForStorage().contains("secret-pass"));
    }
}

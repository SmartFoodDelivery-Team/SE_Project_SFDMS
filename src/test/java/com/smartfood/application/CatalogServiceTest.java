package com.smartfood.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.smartfood.domain.common.Address;
import com.smartfood.domain.exception.InvalidOrderException;
import com.smartfood.domain.restaurant.DeliveryZone;
import com.smartfood.domain.restaurant.MenuItem;
import com.smartfood.domain.restaurant.Restaurant;
import com.smartfood.persistence.memory.InMemoryRestaurantRepository;

class CatalogServiceTest {
    private CatalogService catalog;

    @BeforeEach
    void setUp() {
        InMemoryRestaurantRepository restaurants =
                new InMemoryRestaurantRepository();

        Address address = new Address(
                "Main Street", "Nablus", 32.2211, 35.2544);
        DeliveryZone zone = new DeliveryZone(address, 8.0);

        Restaurant open = new Restaurant(
                "r1", "Open Oven", true, address, zone,
                new BigDecimal("15.00"));

        open.addMenuItem(new MenuItem(
                "m1", "Margherita", new BigDecimal("18.00"), true));
        open.addMenuItem(new MenuItem(
                "m2", "Sold Out Special", new BigDecimal("22.00"), false));

        Restaurant closed = new Restaurant(
                "r2", "Night Kitchen", false, address, zone,
                new BigDecimal("10.00"));

        restaurants.save(open);
        restaurants.save(closed);

        catalog = new CatalogService(restaurants);
    }

    @Test
    void openRestaurantsAreDisplayed() {
        List<Restaurant> open = catalog.viewAvailableRestaurants();
        assertEquals(1, open.size());
        assertEquals("Open Oven", open.get(0).getName());
    }

    @Test
    void closedRestaurantsAreHidden() {
        List<Restaurant> open = catalog.viewAvailableRestaurants();
        assertEquals(1, open.size());

        for (Restaurant restaurant : open) {
            assertTrue(restaurant.isOpen());
        }
    }

    @Test
    void availableMenuItemsAreDisplayedWithPrice() {
        List<MenuItem> menu = catalog.viewRestaurantMenu("r1");
        assertEquals(1, menu.size());
        assertEquals("Margherita", menu.get(0).getName());
        assertEquals(new BigDecimal("18.00"), menu.get(0).getPrice());
    }

    @Test
    void unavailableMenuItemsAreHidden() {
        List<MenuItem> menu = catalog.viewRestaurantMenu("r1");
        assertEquals(1, menu.size());

        for (MenuItem item : menu) {
            assertTrue(item.isAvailable());
        }
    }

    @Test
    void unknownRestaurantReturnsError() {
        InvalidOrderException ex = assertThrows(
                InvalidOrderException.class,
                () -> catalog.viewRestaurantMenu("missing"));

        assertEquals("Restaurant not found", ex.getMessage());
    }
}
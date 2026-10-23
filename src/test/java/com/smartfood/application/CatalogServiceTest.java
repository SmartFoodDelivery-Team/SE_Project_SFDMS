package com.smartfood.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.smartfood.domain.exception.InvalidOrderException;
import com.smartfood.domain.restaurant.MenuItem;
import com.smartfood.domain.restaurant.Restaurant;
import com.smartfood.support.TestFixtures;

class CatalogServiceTest {
    private CatalogService catalog;

    @BeforeEach
    void setUp() {
        catalog = new CatalogService(new TestFixtures().restaurants);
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
        for (MenuItem item : menu) {
            assertTrue(item.isAvailable());
        }
    }
    @Test
    void unknownRestaurantMenuIsRejected() {
        assertThrows(InvalidOrderException.class, () -> catalog.viewRestaurantMenu("nope"));
    }
}

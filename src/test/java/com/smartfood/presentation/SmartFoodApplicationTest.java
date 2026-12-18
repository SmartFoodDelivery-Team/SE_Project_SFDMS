package com.smartfood.presentation;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import org.junit.jupiter.api.Test;

class SmartFoodApplicationTest {
    @Test
    void demoRunsWithoutErrors() {
        assertDoesNotThrow(() -> SmartFoodApplication.main(new String[0]));
    }
}
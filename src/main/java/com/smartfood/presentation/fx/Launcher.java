package com.smartfood.presentation.fx;

import javafx.application.Application;

/**
 * Plain entry point for the JavaFX UI.
 * <p>
 * It deliberately does <em>not</em> extend {@link Application}: starting a JavaFX application from a
 * class that does requires the JavaFX modules on the module path, whereas this launcher also works when
 * JavaFX is on the ordinary classpath (IDE run configurations, fat jars, {@code mvn exec:java}).
 * </p>
 */
public final class Launcher {
    private Launcher() {
    }

    public static void main(String[] args) {
        Application.launch(SmartFoodFxApp.class, args);
    }
}

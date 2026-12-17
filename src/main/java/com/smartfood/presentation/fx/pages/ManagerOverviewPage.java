package com.smartfood.presentation.fx.pages;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;

import com.smartfood.domain.order.Order;
import com.smartfood.domain.order.OrderItem;
import com.smartfood.domain.order.OrderStatus;
import com.smartfood.domain.restaurant.Restaurant;
import com.smartfood.presentation.fx.AppContext;
import com.smartfood.presentation.fx.I18n;
import com.smartfood.presentation.fx.Page;
import com.smartfood.presentation.fx.Ui;

import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

/** Live snapshot for the manager's own restaurant. */
public final class ManagerOverviewPage implements Page {
    private final AppContext context;
    private final Restaurant restaurant;
    private final VBox root = new VBox(18);

    public ManagerOverviewPage(AppContext context, Restaurant restaurant) {
        this.context = context;
        this.restaurant = restaurant;
        root.setPadding(new Insets(24));
    }

    @Override public Node getView() { return root; }

    @Override public void refresh() {
        root.getChildren().clear();
        java.util.List<Order> orders = context.ordersForRestaurant(restaurant.getId());
        int active = 0;
        int delivered = 0;
        BigDecimal sales = BigDecimal.ZERO;
        Map<String, Integer> popular = new LinkedHashMap<String, Integer>();
        for (Order order : orders) {
            if (order.getStatus() == OrderStatus.DELIVERED) {
                delivered++;
                sales = sales.add(order.getTotal());
            } else if (order.getStatus() != OrderStatus.CANCELLED) {
                active++;
            }
            for (OrderItem item : order.getItems()) {
                String name = Ui.menuItemName(item.getMenuItem());
                popular.put(name, popular.containsKey(name) ? popular.get(name) + item.getQuantity() : item.getQuantity());
            }
        }
        root.getChildren().add(Ui.pageHeader(I18n.t("dashboard.title"),
                I18n.t("dashboard.subtitle", Ui.restaurantName(restaurant))));
        HBox stats = new HBox(12,
                metric(I18n.t("dashboard.orders"), String.valueOf(orders.size())),
                metric(I18n.t("dashboard.open"), String.valueOf(active)),
                metric(I18n.t("dashboard.delivered"), String.valueOf(delivered)),
                metric(I18n.t("dashboard.revenue"), Ui.money(sales)));
        root.getChildren().add(stats);
        VBox popularBox = new VBox(8, Ui.label(I18n.t("dashboard.popular"), "section-title"));
        popular.entrySet().stream().sorted((a,b) -> b.getValue().compareTo(a.getValue())).limit(5)
                .forEach(e -> popularBox.getChildren().add(new HBox(Ui.label(e.getKey()), Ui.grow(),
                        Ui.badge(String.valueOf(e.getValue()), "brand"))));
        if (popular.isEmpty()) popularBox.getChildren().add(Ui.wrapped(I18n.t("dashboard.noSales"), "muted"));
        popularBox.getStyleClass().add("card");
        VBox recent = new VBox(8, Ui.label(I18n.t("dashboard.recent"), "section-title"));
        for (Order order : orders.stream().limit(6).toArray(Order[]::new)) {
            recent.getChildren().add(new HBox(Ui.label(Ui.shortId(order.getId()), "strong"), Ui.grow(),
                    Ui.pill(order.getStatus()), Ui.label(Ui.money(order.getTotal()), "price")));
        }
        recent.getStyleClass().add("card");
        root.getChildren().addAll(popularBox, recent);
        VBox.setVgrow(recent, Priority.ALWAYS);
    }

    private static VBox metric(String title, String value) {
        VBox box = new VBox(8, Ui.label(title, "muted"), Ui.label(value, "page-title"));
        box.getStyleClass().add("card");
        HBox.setHgrow(box, Priority.ALWAYS);
        return box;
    }
}

package com.smartfood.presentation.fx.pages;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import com.smartfood.domain.order.Order;
import com.smartfood.domain.order.OrderStatus;
import com.smartfood.domain.restaurant.Restaurant;
import com.smartfood.presentation.fx.AppContext;
import com.smartfood.presentation.fx.I18n;
import com.smartfood.presentation.fx.Page;
import com.smartfood.presentation.fx.Ui;

import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Tooltip;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

/** Manager screen: live order board for the manager's restaurant with the full fulfilment workflow. */
public final class ManagerOrdersPage implements Page {
    private final AppContext ctx;
    private final Restaurant restaurant;
    private final OrderTable table = new OrderTable(I18n.t("table.customer"), o -> o.getCustomer().getDisplayName());
    private final OrderDetailPane detail = new OrderDetailPane(I18n.t("manager.orders.select"),
            I18n.t("manager.orders.selectHint"));
    private final ToggleGroup filter = new ToggleGroup();
    private final HBox stats = new HBox(14);
    private final VBox root = new VBox(18);

    public ManagerOrdersPage(AppContext ctx, Restaurant restaurant) {
        this.ctx = ctx;
        this.restaurant = restaurant;

        HBox chips = new HBox(6);
        for (String label : new String[] {I18n.t("manager.filter.all"), I18n.t("manager.filter.new"),
                I18n.t("manager.filter.progress"), I18n.t("manager.filter.done")}) {
            ToggleButton chip = new ToggleButton(label);
            chip.getStyleClass().add("segment");
            chip.setToggleGroup(filter);
            chips.getChildren().add(chip);
        }
        filter.getToggles().get(0).setSelected(true);
        filter.selectedToggleProperty().addListener((o, old, now) -> {
            if (now == null) {
                old.setSelected(true);
            } else {
                refresh();
            }
        });

        VBox left = new VBox(12, chips, table);
        VBox.setVgrow(table, Priority.ALWAYS);
        HBox.setHgrow(left, Priority.ALWAYS);
        HBox body = new HBox(20, left, detail);
        VBox.setVgrow(body, Priority.ALWAYS);

        table.getSelectionModel().selectedItemProperty().addListener((o, a, b) -> showDetail(b));
        root.setPadding(new Insets(24));
        root.getChildren().addAll(
                Ui.pageHeader(I18n.t("manager.orders.title"),
                        I18n.t("manager.orders.subtitle", Ui.restaurantName(restaurant))),
                stats, body);
    }

    @Override
    public Node getView() {
        return root;
    }

    @Override
    public void refresh() {
        List<Order> all = ctx.ordersForRestaurant(restaurant.getId());
        renderStats(all);

        int mode = filter.getToggles().indexOf(filter.getSelectedToggle());
        List<Order> shown = new ArrayList<Order>();
        for (Order order : all) {
            OrderStatus status = order.getStatus();
            boolean isNew = status == OrderStatus.PENDING;
            boolean closed = OrderActions.isClosed(order);
            if (mode == 0 || (mode == 1 && isNew) || (mode == 2 && !isNew && !closed) || (mode == 3 && closed)) {
                shown.add(order);
            }
        }
        table.load(shown);
        showDetail(table.getSelectionModel().getSelectedItem());
    }

    private void renderStats(List<Order> all) {
        int pending = 0;
        int active = 0;
        int delivered = 0;
        BigDecimal collected = BigDecimal.ZERO;
        for (Order order : all) {
            if (order.getStatus() == OrderStatus.PENDING) {
                pending++;
            } else if (!OrderActions.isClosed(order)) {
                active++;
            } else if (order.getStatus() == OrderStatus.DELIVERED) {
                delivered++;
            }
            if (OrderActions.isPaid(order)) {
                collected = collected.add(order.getPayment().getAmount());
            }
        }
        stats.getChildren().setAll(stat(I18n.t("manager.stat.waiting"), String.valueOf(pending)),
                stat(I18n.t("manager.stat.progress"), String.valueOf(active)),
                stat(I18n.t("manager.stat.delivered"), String.valueOf(delivered)),
                stat(I18n.t("manager.stat.cash"), Ui.money(collected)));
    }

    static VBox stat(String caption, String value) {
        VBox card = new VBox(2, Ui.label(value, "stat-value"), Ui.label(caption, "stat-caption"));
        card.getStyleClass().addAll("card", "stat-card");
        HBox.setHgrow(card, Priority.ALWAYS);
        card.setMaxWidth(Double.MAX_VALUE);
        return card;
    }

    private void showDetail(Order order) {
        if (order == null) {
            detail.show(null, null, null);
            return;
        }
        VBox actions = new VBox(8);
        if (!OrderActions.isClosed(order)) {
            OrderStatus next = ctx.nextStatus(order);
            if (next != null) {
                Button advance = Ui.button(advanceText(next), "btn-primary",
                        () -> OrderActions.advance(ctx, order, next, this::refresh));
                advance.setMaxWidth(Double.MAX_VALUE);
                if (next == OrderStatus.OUT_FOR_DELIVERY && order.getAssignedDriver() == null) {
                    advance.setDisable(true);
                    Tooltip.install(advance, new Tooltip(I18n.t("manager.needCourier")));
                    actions.getChildren().add(hint(I18n.t("manager.needCourier")));
                }
                actions.getChildren().add(0, advance);
            }
            if (order.getAssignedDriver() == null) {
                Button assign = Ui.button(I18n.t("manager.assignCourier", assignmentTitle()),
                        "btn-secondary", () -> OrderActions.assignDriver(ctx, order, this::refresh));
                assign.setMaxWidth(Double.MAX_VALUE);
                actions.getChildren().add(assign);
            }
        }
        if (order.getStatus() != OrderStatus.CANCELLED && !OrderActions.isPaid(order)) {
            Button pay = Ui.button(I18n.t("manager.recordCash"), "btn-success",
                    () -> OrderActions.payCash(ctx, order, this::refresh));
            pay.setMaxWidth(Double.MAX_VALUE);
            actions.getChildren().add(pay);
        }
        if (order.getStatus() == OrderStatus.PENDING) {
            Button cancel = Ui.button(I18n.t("manager.reject"), "btn-danger",
                    () -> OrderActions.cancel(ctx, order, this::refresh));
            cancel.setMaxWidth(Double.MAX_VALUE);
            actions.getChildren().add(cancel);
        }
        detail.show(order, order.getCustomer().getDisplayName(), actions.getChildren().isEmpty() ? null : actions);
    }

    private String assignmentTitle() {
        for (com.smartfood.presentation.fx.AppContext.AssignmentOption option : ctx.assignmentOptions()) {
            if (option.isActive(ctx.currentAssignment())) {
                return option.getTitle();
            }
        }
        return ctx.currentAssignment().name();
    }

    private static Label hint(String text) {
        return Ui.wrapped(text, "muted", "small");
    }

    private static String advanceText(OrderStatus next) {
        switch (next) {
            case CONFIRMED:
                return I18n.t("manager.confirm");
            case PREPARING:
                return I18n.t("manager.prepare");
            case READY:
                return I18n.t("manager.ready");
            case OUT_FOR_DELIVERY:
                return I18n.t("manager.sendOut");
            case DELIVERED:
                return I18n.t("manager.delivered");
            default:
                return I18n.t("manager.moveTo", Ui.statusLabel(next).toLowerCase());
        }
    }
}

package com.smartfood.presentation.fx.pages;

import java.util.ArrayList;
import java.util.List;

import com.smartfood.domain.order.Order;
import com.smartfood.domain.order.OrderStatus;
import com.smartfood.presentation.fx.AppContext;
import com.smartfood.presentation.fx.I18n;
import com.smartfood.presentation.fx.Page;
import com.smartfood.presentation.fx.Ui;

import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.TextArea;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

/** Customer screen: order history with live status, cancellation and cash payment. */
public final class MyOrdersPage implements Page {
    private final AppContext ctx;
    private final OrderTable table = new OrderTable(I18n.t("table.restaurant"),
            o -> Ui.restaurantName(o.getRestaurant()));
    private final OrderDetailPane detail = new OrderDetailPane(I18n.t("orders.select"), I18n.t("orders.selectHint"));
    private final ToggleGroup filter = new ToggleGroup();
    private final HBox root = new HBox(20);

    public MyOrdersPage(AppContext ctx) {
        this.ctx = ctx;

        HBox chips = new HBox(6);
        for (String label : new String[] {I18n.t("orders.filter.all"), I18n.t("orders.filter.active"),
                I18n.t("orders.filter.past")}) {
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

        VBox left = new VBox(14, Ui.pageHeader(I18n.t("orders.title"), I18n.t("orders.subtitle")), chips, table);
        VBox.setVgrow(table, Priority.ALWAYS);
        HBox.setHgrow(left, Priority.ALWAYS);

        table.getSelectionModel().selectedItemProperty().addListener((o, a, b) -> showDetail(b));
        root.setPadding(new Insets(24));
        root.getChildren().addAll(left, detail);
    }

    @Override
    public Node getView() {
        return root;
    }

    /** Selects an order, e.g. right after it was placed. */
    public void focus(Order order) {
        filter.getToggles().get(0).setSelected(true);
        refresh();
        table.select(order);
    }

    @Override
    public void refresh() {
        List<Order> all = ctx.ordersForCustomer(ctx.getCurrentUser().getId());
        List<Order> shown = new ArrayList<Order>();
        int mode = filter.getToggles().indexOf(filter.getSelectedToggle());
        for (Order order : all) {
            boolean closed = OrderActions.isClosed(order);
            if (mode == 0 || (mode == 1 && !closed) || (mode == 2 && closed)) {
                shown.add(order);
            }
        }
        table.load(shown);
        showDetail(table.getSelectionModel().getSelectedItem());
    }

    private void showDetail(Order order) {
        if (order == null) {
            detail.show(null, null, null);
            return;
        }
        VBox actions = new VBox(8);
        if (order.getStatus() == OrderStatus.PENDING) {
            Button cancel = Ui.button(I18n.t("orders.cancel"), "btn-danger",
                    () -> OrderActions.cancel(ctx, order, this::refresh));
            cancel.setMaxWidth(Double.MAX_VALUE);
            actions.getChildren().add(cancel);
        }
        if (order.getStatus() != OrderStatus.CANCELLED && !OrderActions.isPaid(order)) {
            Button pay = Ui.button(I18n.t("orders.payCash", Ui.money(order.getTotal())), "btn-success",
                    () -> OrderActions.payCash(ctx, order, this::refresh));
            pay.setMaxWidth(Double.MAX_VALUE);
            actions.getChildren().add(pay);
        }
        if (order.getStatus() == OrderStatus.DELIVERED && ctx.reviewFor(order) == null) {
            Button review = Ui.button(I18n.t("review.action"), "btn-secondary", () -> showReviewDialog(order));
            review.setMaxWidth(Double.MAX_VALUE);
            actions.getChildren().add(review);
        } else if (ctx.reviewFor(order) != null) {
            actions.getChildren().add(Ui.badge(I18n.t("review.saved"), "open"));
        }
        detail.show(order, Ui.restaurantName(order.getRestaurant()), actions.getChildren().isEmpty() ? null : actions);
    }

    private void showReviewDialog(Order order) {
        Dialog<ButtonType> dialog = new Dialog<ButtonType>();
        dialog.setTitle(I18n.t("review.title"));
        dialog.getDialogPane().getButtonTypes().setAll(ButtonType.OK, ButtonType.CANCEL);
        ComboBox<Integer> rating = new ComboBox<Integer>();
        rating.getItems().setAll(5, 4, 3, 2, 1);
        rating.getSelectionModel().selectFirst();
        TextArea comment = new TextArea();
        comment.setPromptText(I18n.t("review.comment"));
        comment.setPrefRowCount(3);
        VBox content = new VBox(10, Ui.label(I18n.t("review.title"), "section-title"), rating, comment);
        dialog.getDialogPane().setContent(content);
        dialog.showAndWait().ifPresent(result -> {
            if (result == ButtonType.OK) {
                try {
                    ctx.submitReview(order, rating.getValue(), comment.getText());
                    Ui.success(I18n.t("review.done"));
                    refresh();
                } catch (RuntimeException e) {
                    Ui.error(I18n.t("review.error"));
                }
            }
        });
    }
}

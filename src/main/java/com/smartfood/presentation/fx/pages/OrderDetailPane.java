package com.smartfood.presentation.fx.pages;

import java.util.Arrays;
import java.util.List;

import com.smartfood.domain.driver.Driver;
import com.smartfood.domain.common.GeoUtils;
import com.smartfood.domain.order.Order;
import com.smartfood.domain.order.OrderItem;
import com.smartfood.domain.order.OrderStatus;
import com.smartfood.domain.order.ScheduledOrder;
import com.smartfood.presentation.fx.I18n;
import com.smartfood.presentation.fx.LeafletMap;
import com.smartfood.presentation.fx.Ui;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

/** Right-hand panel that shows everything about one order plus caller-supplied action buttons. */
final class OrderDetailPane extends VBox {
    private static final List<OrderStatus> FLOW = Arrays.asList(OrderStatus.PENDING, OrderStatus.CONFIRMED,
            OrderStatus.PREPARING, OrderStatus.READY, OrderStatus.OUT_FOR_DELIVERY, OrderStatus.DELIVERED);

    private final String emptyTitle;
    private final String emptyHint;

    OrderDetailPane(String emptyTitle, String emptyHint) {
        this.emptyTitle = emptyTitle;
        this.emptyHint = emptyHint;
        getStyleClass().add("card");
        setSpacing(14);
        setMinWidth(380);
        setPrefWidth(420);
        setMaxWidth(460);
        show(null, null, null);
    }

    /**
     * @param counterpart name shown next to the placement time (customer for managers, restaurant for customers)
     * @param actions     optional node with the buttons that apply to this order
     */
    void show(Order order, String counterpart, Node actions) {
        getChildren().clear();
        if (order == null) {
            Node empty = Ui.emptyState(emptyTitle, emptyHint);
            VBox.setVgrow(empty, Priority.ALWAYS);
            getChildren().add(empty);
            return;
        }

        VBox detailContent = new VBox(14);

        HBox head = new HBox(10, Ui.label(I18n.t("detail.order", Ui.shortId(order.getId())), "section-title"),
                Ui.pill(order.getStatus()), Ui.grow(), Ui.badge(Ui.typeLabel(order.getType()), "brand"));
        head.setAlignment(Pos.CENTER_LEFT);
        detailContent.getChildren().add(head);
        detailContent.getChildren().add(Ui.label(I18n.t("detail.placed", Ui.stamp(order.getCreatedAt()), counterpart), "muted", "small"));
        detailContent.getChildren().add(stepper(order));
        detailContent.getChildren().add(divider());

        VBox items = new VBox(8);
        for (OrderItem item : order.getItems()) {
            HBox row = new HBox(8, Ui.label(item.getQuantity() + " ×", "muted"),
                    Ui.label(Ui.menuItemName(item.getMenuItem())), Ui.grow(),
                    Ui.label(Ui.money(item.lineTotal()), "price"));
            row.setAlignment(Pos.CENTER_LEFT);
            items.getChildren().add(row);
        }
        detailContent.getChildren().add(items);
        detailContent.getChildren().add(divider());

        detailContent.getChildren().add(priceRow(I18n.t("detail.subtotal"), Ui.money(order.getSubtotal()), false));
        detailContent.getChildren().add(priceRow(I18n.t("detail.delivery"), Ui.money(order.getDeliveryFee()), false));
        java.math.BigDecimal adjustment = order.getTotal().subtract(order.getSubtotal()).subtract(order.getDeliveryFee());
        if (adjustment.signum() != 0) {
            detailContent.getChildren().add(priceRow(adjustment.signum() > 0 ? I18n.t("detail.surcharges") : I18n.t("detail.discount"),
                    (adjustment.signum() > 0 ? "+" : "-") + Ui.money(adjustment.abs()), false));
        }
        detailContent.getChildren().add(priceRow(I18n.t("detail.total"), Ui.money(order.getTotal()), true));
        detailContent.getChildren().add(divider());

        VBox info = new VBox(8);
        info.getChildren().add(infoRow(I18n.t("detail.deliverTo"), Ui.placeLabel(order.getDeliveryAddress().getStreet())
                + ", " + Ui.placeLabel(order.getDeliveryAddress().getCity())));
        if (order instanceof ScheduledOrder) {
            info.getChildren().add(infoRow(I18n.t("detail.scheduledFor"),
                    Ui.stamp(((ScheduledOrder) order).getScheduledFor())));
        }
        Driver driver = order.getAssignedDriver();
        info.getChildren().add(infoRow(I18n.t("detail.courier"), driver == null ? I18n.t("detail.notAssigned")
                : driver.getName() + " · " + Ui.title(driver.getType())));
        info.getChildren().add(infoRow(I18n.t("detail.payment"),
                OrderActions.isPaid(order) ? I18n.t("detail.paidCash") : I18n.t("detail.cod")));
        detailContent.getChildren().add(info);

        if (order.getStatus() == OrderStatus.OUT_FOR_DELIVERY || order.getStatus() == OrderStatus.DELIVERED) {
            LeafletMap tracking = new LeafletMap(210);
            tracking.showRoute(order.getRestaurant().getAddress().getLatitude(),
                    order.getRestaurant().getAddress().getLongitude(),
                    driver == null ? order.getRestaurant().getAddress().getLatitude() : driver.getCurrentLocation().getLatitude(),
                    driver == null ? order.getRestaurant().getAddress().getLongitude() : driver.getCurrentLocation().getLongitude(),
                    order.getDeliveryAddress().getLatitude(), order.getDeliveryAddress().getLongitude(), driver != null);
            detailContent.getChildren().add(tracking);
            detailContent.getChildren().add(Ui.wrapped(I18n.t("detail.mapDemoHint"), "muted", "small"));
            if (order.getStatus() == OrderStatus.OUT_FOR_DELIVERY && driver != null) {
                double km = GeoUtils.distanceKm(driver.getCurrentLocation(), order.getDeliveryAddress());
                int minutes = Math.max(1, (int) Math.ceil(driver.estimatedMinutes(km)));
                detailContent.getChildren().add(Ui.label(I18n.t("detail.eta", minutes), "strong"));
            } else if (order.getStatus() == OrderStatus.OUT_FOR_DELIVERY) {
                detailContent.getChildren().add(Ui.wrapped(I18n.t("detail.etaUnavailable"), "muted", "small"));
            }
        }

        ScrollPane scroll = new ScrollPane(detailContent);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        scroll.getStyleClass().add("order-detail-scroll");
        VBox.setVgrow(scroll, Priority.ALWAYS);
        getChildren().add(scroll);
        if (actions != null) {
            getChildren().addAll(divider(), actions);
        }
    }

    private static Node divider() {
        Region line = new Region();
        line.getStyleClass().add("divider");
        return line;
    }

    private static HBox priceRow(String label, String value, boolean emphasised) {
        HBox row = new HBox(Ui.label(label, emphasised ? "section-title" : "muted"), Ui.grow(),
                Ui.label(value, emphasised ? "section-title" : "price"));
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }

    private static HBox infoRow(String label, String value) {
        javafx.scene.control.Label key = Ui.label(label, "muted");
        key.setMinWidth(92);
        javafx.scene.control.Label val = Ui.wrapped(value, "strong");
        HBox row = new HBox(8, key, val);
        row.setAlignment(Pos.TOP_LEFT);
        HBox.setHgrow(val, Priority.ALWAYS);
        return row;
    }

    private static List<String> flowLabels() {
        return Arrays.asList(I18n.t("step.placed"), I18n.t("step.confirmed"), I18n.t("step.preparing"),
                I18n.t("step.ready"), I18n.t("step.enRoute"), I18n.t("step.delivered"));
    }

    private static Node stepper(Order order) {
        if (order.getStatus() == OrderStatus.CANCELLED) {
            javafx.scene.control.Label banner = Ui.wrapped(I18n.t("detail.cancelled"), "badge", "badge-closed");
            banner.setPadding(new Insets(8, 12, 8, 12));
            banner.setMaxWidth(Double.MAX_VALUE);
            return banner;
        }
        List<String> labels = flowLabels();
        int current = FLOW.indexOf(order.getStatus());
        HBox steps = new HBox();
        for (int i = 0; i < FLOW.size(); i++) {
            Region left = line(i > 0 && i <= current);
            Region right = line(i < FLOW.size() - 1 && i < current);
            if (i == 0) {
                left.setVisible(false);
            }
            if (i == FLOW.size() - 1) {
                right.setVisible(false);
            }
            Region dot = new Region();
            dot.getStyleClass().add("step-dot");
            if (i < current || order.getStatus() == OrderStatus.DELIVERED) {
                dot.getStyleClass().add("step-dot-done");
            } else if (i == current) {
                dot.getStyleClass().add("step-dot-current");
            }
            HBox track = new HBox(left, dot, right);
            track.setAlignment(Pos.CENTER);
            HBox.setHgrow(left, Priority.ALWAYS);
            HBox.setHgrow(right, Priority.ALWAYS);

            javafx.scene.control.Label caption = Ui.label(labels.get(i), "step-caption");
            if (i == current && order.getStatus() != OrderStatus.DELIVERED) {
                caption.getStyleClass().add("step-caption-current");
            }
            VBox step = new VBox(5, track, caption);
            step.setAlignment(Pos.TOP_CENTER);
            step.setPrefWidth(10);
            HBox.setHgrow(step, Priority.ALWAYS);
            steps.getChildren().add(step);
        }
        return steps;
    }

    private static Region line(boolean done) {
        Region line = new Region();
        line.getStyleClass().add("step-line");
        if (done) {
            line.getStyleClass().add("step-line-done");
        }
        return line;
    }
}

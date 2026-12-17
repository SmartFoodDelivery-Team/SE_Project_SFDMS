package com.smartfood.presentation.fx.pages;

import java.util.List;
import java.util.function.Function;

import com.smartfood.domain.order.Order;
import com.smartfood.presentation.fx.I18n;
import com.smartfood.presentation.fx.Ui;

import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Pos;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

/** Styled table of orders used by both the customer and the manager screens. */
final class OrderTable extends TableView<Order> {
    private final ObservableList<Order> rows = FXCollections.observableArrayList();

    /**
     * @param counterpartTitle header of the "who" column ("CUSTOMER" or "RESTAURANT")
     * @param counterpart      maps an order to the text for that column
     */
    OrderTable(String counterpartTitle, Function<Order, String> counterpart) {
        setItems(rows);
        setColumnResizePolicy(CONSTRAINED_RESIZE_POLICY);
        setPlaceholder(Ui.emptyState(I18n.t("table.noOrders"), I18n.t("table.noOrdersHint")));

        TableColumn<Order, Order> id = column(I18n.t("table.order"), 1.3);
        id.setCellFactory(c -> new TableCell<Order, Order>() {
            @Override
            protected void updateItem(Order order, boolean empty) {
                super.updateItem(order, empty);
                if (empty || order == null) {
                    setGraphic(null);
                    return;
                }
                VBox box = new VBox(1, Ui.label(Ui.shortId(order.getId()), "strong"),
                        Ui.label(Ui.typeLabel(order.getType()), "muted", "small"));
                setGraphic(box);
            }
        });

        TableColumn<Order, Order> who = column(counterpartTitle, 1.6);
        who.setCellFactory(c -> new TableCell<Order, Order>() {
            @Override
            protected void updateItem(Order order, boolean empty) {
                super.updateItem(order, empty);
                setGraphic(empty || order == null ? null : Ui.label(counterpart.apply(order)));
            }
        });

        TableColumn<Order, Order> status = column(I18n.t("table.status"), 1.4);
        status.setCellFactory(c -> new TableCell<Order, Order>() {
            @Override
            protected void updateItem(Order order, boolean empty) {
                super.updateItem(order, empty);
                if (empty || order == null) {
                    setGraphic(null);
                    return;
                }
                HBox box = new HBox(Ui.pill(order.getStatus()));
                box.setAlignment(Pos.CENTER_LEFT);
                setGraphic(box);
            }
        });

        TableColumn<Order, Order> total = column(I18n.t("table.total"), 0.9);
        total.setCellFactory(c -> new TableCell<Order, Order>() {
            @Override
            protected void updateItem(Order order, boolean empty) {
                super.updateItem(order, empty);
                setGraphic(empty || order == null ? null : Ui.label(Ui.money(order.getTotal()), "price"));
            }
        });

        TableColumn<Order, Order> placed = column(I18n.t("table.placed"), 1.1);
        placed.setCellFactory(c -> new TableCell<Order, Order>() {
            @Override
            protected void updateItem(Order order, boolean empty) {
                super.updateItem(order, empty);
                setGraphic(empty || order == null ? null : Ui.label(Ui.stamp(order.getCreatedAt()), "muted"));
            }
        });

        getColumns().add(id);
        getColumns().add(who);
        getColumns().add(status);
        getColumns().add(total);
        getColumns().add(placed);
    }

    private TableColumn<Order, Order> column(String title, double weight) {
        TableColumn<Order, Order> column = new TableColumn<Order, Order>(title);
        column.setCellValueFactory(cd -> new ReadOnlyObjectWrapper<Order>(cd.getValue()));
        column.setSortable(false);
        column.setPrefWidth(weight * 100);
        return column;
    }

    /** Replaces the rows while keeping the selected order (by id) selected. */
    void load(List<Order> orders) {
        Order selected = getSelectionModel().getSelectedItem();
        String selectedId = selected == null ? null : selected.getId();
        rows.setAll(orders);
        if (selectedId != null) {
            for (Order order : rows) {
                if (order.getId().equals(selectedId)) {
                    getSelectionModel().select(order);
                    return;
                }
            }
        }
        getSelectionModel().clearSelection();
        if (!rows.isEmpty()) {
            getSelectionModel().selectFirst();
        }
    }

    void select(Order order) {
        for (Order candidate : rows) {
            if (candidate.getId().equals(order.getId())) {
                getSelectionModel().select(candidate);
                scrollTo(candidate);
                return;
            }
        }
    }
}

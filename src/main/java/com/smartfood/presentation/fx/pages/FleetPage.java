package com.smartfood.presentation.fx.pages;

import java.util.List;

import com.smartfood.domain.driver.BicycleDriver;
import com.smartfood.domain.driver.CarDriver;
import com.smartfood.domain.driver.Driver;
import com.smartfood.domain.driver.ElectricVehicleDriver;
import com.smartfood.domain.driver.MotorcycleDriver;
import com.smartfood.presentation.fx.AppContext;
import com.smartfood.presentation.fx.I18n;
import com.smartfood.presentation.fx.Page;
import com.smartfood.presentation.fx.Ui;

import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

/** Manager screen: couriers, their vehicles and availability. */
public final class FleetPage implements Page {
    private final AppContext ctx;
    private final ObservableList<Driver> rows = FXCollections.observableArrayList();
    private final HBox stats = new HBox(14);
    private final VBox root = new VBox(18);

    public FleetPage(AppContext ctx) {
        this.ctx = ctx;
        TableView<Driver> table = new TableView<Driver>(rows);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        table.setPlaceholder(Ui.emptyState(I18n.t("fleet.empty"), I18n.t("fleet.emptyHint")));
        table.setSelectionModel(null);

        table.getColumns().add(column(I18n.t("fleet.courier"), 2.0, d -> {
            HBox box = new HBox(10, Ui.avatar(d.getName(), 30), Ui.label(d.getName(), "strong"));
            box.setAlignment(Pos.CENTER_LEFT);
            return box;
        }));
        table.getColumns().add(column(I18n.t("fleet.vehicle"), 1.4, d -> Ui.label(Ui.title(d.getType()))));
        table.getColumns().add(column(I18n.t("fleet.status"), 1.1, d -> Ui.badge(
                d.isAvailable() ? I18n.t("fleet.available") : I18n.t("fleet.onDelivery"),
                d.isAvailable() ? "open" : "busy")));
        table.getColumns().add(column(I18n.t("fleet.speed"), 1.0,
                d -> Ui.label(I18n.t("fleet.speedValue", Math.round(d.getSpeedKmh())), "muted")));
        table.getColumns().add(column(I18n.t("fleet.coverage"), 2.0, d -> Ui.label(coverage(d), "muted")));
        VBox.setVgrow(table, Priority.ALWAYS);

        root.setPadding(new Insets(24));
        root.getChildren().addAll(Ui.pageHeader(I18n.t("fleet.title"), I18n.t("fleet.subtitle")), stats, table);
    }

    private static String coverage(Driver d) {
        if (d instanceof BicycleDriver) {
            return I18n.t("fleet.upTo", (int) BicycleDriver.MAX_DISTANCE_KM);
        }
        if (d instanceof MotorcycleDriver) {
            return I18n.t("fleet.upTo", (int) MotorcycleDriver.MAX_DISTANCE_KM);
        }
        if (d instanceof ElectricVehicleDriver) {
            return I18n.t("fleet.rangeLeft", (int) ((ElectricVehicleDriver) d).getRemainingRangeKm());
        }
        if (d instanceof CarDriver) {
            return I18n.t("fleet.anyDistance", CarDriver.LARGE_ORDER_ITEM_THRESHOLD);
        }
        return "";
    }

    private TableColumn<Driver, Driver> column(String title, double weight,
                                               java.util.function.Function<Driver, Node> graphic) {
        TableColumn<Driver, Driver> column = new TableColumn<Driver, Driver>(title);
        column.setCellValueFactory(cd -> new ReadOnlyObjectWrapper<Driver>(cd.getValue()));
        column.setSortable(false);
        column.setPrefWidth(weight * 100);
        column.setCellFactory(c -> new TableCell<Driver, Driver>() {
            @Override
            protected void updateItem(Driver driver, boolean empty) {
                super.updateItem(driver, empty);
                setGraphic(empty || driver == null ? null : graphic.apply(driver));
            }
        });
        return column;
    }

    @Override
    public Node getView() {
        return root;
    }

    @Override
    public void refresh() {
        List<Driver> drivers = ctx.allDrivers();
        rows.setAll(drivers);
        int available = 0;
        for (Driver driver : drivers) {
            if (driver.isAvailable()) {
                available++;
            }
        }
        stats.getChildren().setAll(ManagerOrdersPage.stat(I18n.t("fleet.stat.couriers"), String.valueOf(drivers.size())),
                ManagerOrdersPage.stat(I18n.t("fleet.stat.available"), String.valueOf(available)),
                ManagerOrdersPage.stat(I18n.t("fleet.stat.busy"), String.valueOf(drivers.size() - available)));
    }
}

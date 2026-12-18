package com.smartfood.presentation.fx.pages;

import com.smartfood.domain.restaurant.Restaurant;
import com.smartfood.presentation.fx.AppContext;
import com.smartfood.presentation.fx.AppContext.AssignmentOption;
import com.smartfood.presentation.fx.AppContext.PricingOption;
import com.smartfood.presentation.fx.I18n;
import com.smartfood.presentation.fx.Page;
import com.smartfood.presentation.fx.Ui;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

/** Manager screen: opening state, pricing strategy and courier-assignment strategy. */
public final class SettingsPage implements Page {
    private final AppContext ctx;
    private final Restaurant restaurant;
    private final VBox content = new VBox(18);
    private final ScrollPane root = new ScrollPane(content);

    public SettingsPage(AppContext ctx, Restaurant restaurant) {
        this.ctx = ctx;
        this.restaurant = restaurant;
        content.setPadding(new Insets(24));
        content.setMaxWidth(900);
        root.setFitToWidth(true);
        root.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
    }

    @Override
    public Node getView() {
        return root;
    }

    @Override
    public void refresh() {
        content.getChildren().setAll(
                Ui.pageHeader(I18n.t("settings.title"),
                        I18n.t("settings.subtitle", Ui.restaurantName(restaurant))),
                openingCard(), pricingCard(), assignmentCard());
    }

    private Node openingCard() {
        CheckBox open = new CheckBox(restaurant.isOpen() ? I18n.t("settings.open") : I18n.t("settings.closed"));
        open.setSelected(restaurant.isOpen());
        open.selectedProperty().addListener((o, was, is) -> {
            ctx.setRestaurantOpen(restaurant, is);
            open.setText(is ? I18n.t("settings.open") : I18n.t("settings.closed"));
            Ui.info(is ? I18n.t("settings.nowOpen", Ui.restaurantName(restaurant))
                    : I18n.t("settings.nowClosed", Ui.restaurantName(restaurant)));
        });
        HBox row = new HBox(14, new VBox(2, Ui.label(I18n.t("settings.status"), "section-title"),
                Ui.label(I18n.t("settings.statusHint"), "muted", "small")), Ui.grow(), open);
        row.setAlignment(Pos.CENTER_LEFT);
        return Ui.card(row);
    }

    private Node pricingCard() {
        FlowPane options = new FlowPane(12, 12);
        for (PricingOption option : ctx.pricingOptions()) {
            boolean active = option.isActive(ctx.currentPricing());
            options.getChildren().add(choice(option.getTitle(), option.getDescription(), active, () -> {
                ctx.setPricing(option);
                Ui.success(I18n.t("settings.pricingSet", option.getTitle()));
                refresh();
            }));
        }
        return Ui.card(Ui.label(I18n.t("settings.pricing"), "section-title"),
                Ui.label(I18n.t("settings.pricingHint"), "muted", "small"), options);
    }

    private Node assignmentCard() {
        FlowPane options = new FlowPane(12, 12);
        for (AssignmentOption option : ctx.assignmentOptions()) {
            boolean active = option.isActive(ctx.currentAssignment());
            options.getChildren().add(choice(option.getTitle(), option.getDescription(), active, () -> {
                ctx.setAssignment(option);
                Ui.success(I18n.t("settings.assignmentSet", option.getTitle()));
                refresh();
            }));
        }
        return Ui.card(Ui.label(I18n.t("settings.assignment"), "section-title"),
                Ui.label(I18n.t("settings.assignmentHint"), "muted", "small"), options);
    }

    private static Node choice(String title, String description, boolean active, Runnable onPick) {
        HBox head = new HBox(8, Ui.label(title, "strong"));
        if (active) {
            head.getChildren().addAll(Ui.grow(), Ui.badge(I18n.t("settings.active"), "brand"));
        }
        VBox box = new VBox(6, head, Ui.wrapped(description, "muted", "small"));
        box.getStyleClass().add("pick-card");
        if (active) {
            box.getStyleClass().add("pick-card-selected");
        }
        box.setPrefWidth(395);
        box.setMinHeight(86);
        box.setOnMouseClicked(e -> {
            if (!active) {
                onPick.run();
            }
        });
        return box;
    }
}

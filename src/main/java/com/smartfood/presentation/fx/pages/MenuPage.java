package com.smartfood.presentation.fx.pages;

import java.math.BigDecimal;

import com.smartfood.domain.restaurant.MenuItem;
import com.smartfood.domain.restaurant.Restaurant;
import com.smartfood.presentation.fx.AppContext;
import com.smartfood.presentation.fx.I18n;
import com.smartfood.presentation.fx.Page;
import com.smartfood.presentation.fx.Ui;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

/** Manager screen: add dishes and switch them between available and sold out. */
public final class MenuPage implements Page {
    private final AppContext ctx;
    private final Restaurant restaurant;
    private final VBox rows = new VBox(10);
    private final VBox root = new VBox(18);
    private final TextField nameField = new TextField();
    private final TextField priceField = new TextField();
    private final Label formError = Ui.label("", "error-text");

    public MenuPage(AppContext ctx, Restaurant restaurant) {
        this.ctx = ctx;
        this.restaurant = restaurant;

        nameField.setPromptText(I18n.t("menu.dishName"));
        priceField.setPromptText(I18n.t("menu.price"));
        priceField.setPrefWidth(110);
        HBox.setHgrow(nameField, Priority.ALWAYS);
        HBox form = new HBox(10, nameField, priceField, Ui.button(I18n.t("menu.addDish"), "btn-primary", this::addDish));
        form.setAlignment(Pos.CENTER_LEFT);
        VBox addCard = Ui.card(Ui.label(I18n.t("menu.add"), "section-title"), form, formError);

        ScrollPane scroll = new ScrollPane(rows);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        VBox.setVgrow(scroll, Priority.ALWAYS);

        root.setPadding(new Insets(24));
        root.setMaxWidth(900);
        root.getChildren().addAll(Ui.pageHeader(I18n.t("menu.title"), I18n.t("menu.subtitle")), addCard, scroll);
    }

    @Override
    public Node getView() {
        return root;
    }

    @Override
    public void refresh() {
        rows.getChildren().clear();
        if (restaurant.getMenu().isEmpty()) {
            rows.getChildren().add(Ui.emptyState(I18n.t("menu.empty"), I18n.t("menu.emptyHint")));
        }
        for (MenuItem item : restaurant.getMenu()) {
            String displayName = Ui.menuItemName(item);
            Label name = Ui.label(displayName, "strong");
            Label price = Ui.label(Ui.money(item.getPrice()), "muted");
            VBox text = new VBox(2, name, price);
            HBox.setHgrow(text, Priority.ALWAYS);

            CheckBox available = new CheckBox(item.isAvailable() ? I18n.t("menu.available") : I18n.t("menu.soldOut"));
            available.setSelected(item.isAvailable());
            available.selectedProperty().addListener((o, was, is) -> {
                ctx.setMenuAvailability(restaurant, item, is);
                available.setText(is ? I18n.t("menu.available") : I18n.t("menu.soldOut"));
                Ui.info(is ? I18n.t("menu.backOn", displayName) : I18n.t("menu.nowSold", displayName));
            });
            HBox row = new HBox(14, Ui.avatar(displayName, 38), text, available);
            row.setAlignment(Pos.CENTER_LEFT);
            row.getStyleClass().add("card-flat");
            rows.getChildren().add(row);
        }
    }

    private void addDish() {
        formError.setText("");
        String name = nameField.getText().trim();
        if (name.isEmpty()) {
            formError.setText(I18n.t("menu.needName"));
            return;
        }
        try {
            BigDecimal price = new BigDecimal(priceField.getText().trim().replace(',', '.'));
            if (price.signum() <= 0) {
                throw new NumberFormatException();
            }
            ctx.addMenuItem(restaurant, name, price.setScale(2, java.math.RoundingMode.HALF_UP));
            nameField.clear();
            priceField.clear();
            Ui.success(I18n.t("menu.added", name));
            refresh();
        } catch (NumberFormatException e) {
            formError.setText(I18n.t("menu.badPrice"));
        }
    }
}

package com.smartfood.presentation.fx;

import java.util.ArrayList;
import java.util.List;

import com.smartfood.domain.restaurant.Restaurant;
import com.smartfood.domain.user.Customer;
import com.smartfood.domain.user.Manager;
import com.smartfood.domain.user.User;
import com.smartfood.presentation.fx.FxNotificationService.Audience;
import com.smartfood.presentation.fx.pages.FleetPage;
import com.smartfood.presentation.fx.pages.ManagerOrdersPage;
import com.smartfood.presentation.fx.pages.ManagerOverviewPage;
import com.smartfood.presentation.fx.pages.MenuPage;
import com.smartfood.presentation.fx.pages.MyOrdersPage;
import com.smartfood.presentation.fx.pages.NotificationsPage;
import com.smartfood.presentation.fx.pages.RestaurantsPage;
import com.smartfood.presentation.fx.pages.SettingsPage;

import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

/** Main window after sign-in: top bar, role-specific navigation and the page host. */
public final class AppShell {
    private static final class Entry {
        final ToggleButton button;
        final Page page;

        Entry(ToggleButton button, Page page) {
            this.button = button;
            this.page = page;
        }
    }

    private final AppContext ctx;
    private final User user;
    private final Runnable onLogout;
    private final BorderPane root = new BorderPane();
    private final StackPane host = new StackPane();
    private final VBox sidebar = new VBox(4);
    private final ToggleGroup nav = new ToggleGroup();
    private final List<Entry> entries = new ArrayList<Entry>();
    private Page current;

    public AppShell(AppContext ctx, User user, Runnable onLogout) {
        this.ctx = ctx;
        this.user = user;
        this.onLogout = onLogout;

        root.setTop(buildTopBar());
        sidebar.getStyleClass().add("sidebar");
        root.setLeft(sidebar);
        root.setCenter(host);

        if (user instanceof Manager) {
            buildManagerPages((Manager) user);
        } else {
            buildCustomerPages((Customer) user);
        }
        nav.selectedToggleProperty().addListener((o, old, now) -> {
            if (now == null) {
                old.setSelected(true);
                return;
            }
            show(entryOf(now).page);
        });
        entries.get(0).button.setSelected(true);
    }

    public Node getView() {
        return root;
    }

    // ------------------------------------------------------------------ pages per role

    private void buildCustomerPages(Customer customer) {
        MyOrdersPage myOrders = new MyOrdersPage(ctx);
        RestaurantsPage restaurants = new RestaurantsPage(ctx, order -> {
            select(1);
            myOrders.focus(order);
        });
        NotificationsPage notices = new NotificationsPage(ctx, I18n.t("notices.customerSubtitle"),
                n -> n.getAudience() == Audience.CUSTOMER && customer.getId().equals(n.getRecipientId()));

        sidebar.getChildren().add(caption(I18n.t("nav.orderFood")));
        add(I18n.t("nav.restaurants"), restaurants, null);
        add(I18n.t("nav.myOrders"), myOrders, null);
        sidebar.getChildren().add(caption(I18n.t("nav.account")));
        add(I18n.t("nav.notifications"), notices, notices);
    }

    private void buildManagerPages(Manager manager) {
        Restaurant restaurant = ctx.restaurantOf(manager);
        NotificationsPage notices = new NotificationsPage(ctx,
                I18n.t("notices.kitchenSubtitle", Ui.restaurantName(restaurant)),
                n -> n.getAudience() == Audience.RESTAURANT && restaurant.getId().equals(n.getRecipientId()));

        sidebar.getChildren().add(caption(I18n.t("nav.operations")));
        add(I18n.t("nav.overview"), new ManagerOverviewPage(ctx, restaurant), null);
        add(I18n.t("nav.orders"), new ManagerOrdersPage(ctx, restaurant), null);
        add(I18n.t("nav.menu"), new MenuPage(ctx, restaurant), null);
        add(I18n.t("nav.fleet"), new FleetPage(ctx), null);
        sidebar.getChildren().add(caption(I18n.t("nav.manage")));
        add(I18n.t("nav.settings"), new SettingsPage(ctx, restaurant), null);
        add(I18n.t("nav.notifications"), notices, notices);
    }

    private static Label caption(String text) {
        return Ui.label(text, "nav-caption");
    }

    private void add(String title, Page page, NotificationsPage withBadge) {
        ToggleButton button = new ToggleButton();
        button.getStyleClass().add("nav-item");
        button.setToggleGroup(nav);

        Label text = new Label(title);
        HBox content = new HBox(8, text, Ui.grow());
        content.setAlignment(Pos.CENTER_LEFT);
        content.prefWidthProperty().bind(button.widthProperty().subtract(30));
        if (withBadge != null) {
            Label badge = Ui.label("", "nav-badge");
            badge.textProperty().bind(withBadge.unreadProperty().asString());
            badge.visibleProperty().bind(withBadge.unreadProperty().greaterThan(0));
            badge.managedProperty().bind(badge.visibleProperty());
            content.getChildren().add(badge);
        }
        button.setGraphic(content);
        sidebar.getChildren().add(button);
        entries.add(new Entry(button, page));
    }

    private Entry entryOf(Object toggle) {
        for (Entry entry : entries) {
            if (entry.button == toggle) {
                return entry;
            }
        }
        throw new IllegalStateException("Unknown navigation item");
    }

    private void select(int index) {
        entries.get(index).button.setSelected(true);
    }

    private void show(Page page) {
        if (current instanceof NotificationsPage) {
            ((NotificationsPage) current).hidden();
        }
        current = page;
        host.getChildren().setAll(page.getView());
        page.refresh();
    }

    // ------------------------------------------------------------------ top bar

    private Node buildTopBar() {
        HBox brandName = new HBox(5, Ui.label(I18n.t("brand.smart"), "brand-mark"),
                Ui.label(I18n.t("brand.food"), "brand-dot"));
        VBox brand = new VBox(0, brandName, Ui.label(I18n.t("brand.subtitle"), "brand-caption"));
        String name;
        String role;
        if (user instanceof Manager) {
            Restaurant restaurant = ctx.restaurantOf(user);
            name = restaurant == null ? user.getUsername() : Ui.restaurantName(restaurant);
            role = I18n.t("role.manager");
        } else {
            name = ((Customer) user).getDisplayName();
            role = I18n.t("role.customer");
        }
        HBox chip = new HBox(8, Ui.avatar(name, 28), Ui.label(name, "strong"), Ui.badge(role, "neutral"));
        chip.setAlignment(Pos.CENTER_LEFT);
        chip.getStyleClass().add("user-chip");

        HBox bar = new HBox(16, brand, Ui.grow(), Ui.languageSwitcher(), chip,
                Ui.button(I18n.t("action.signOut"), "btn-ghost", onLogout));
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.getStyleClass().add("topbar");
        return bar;
    }
}

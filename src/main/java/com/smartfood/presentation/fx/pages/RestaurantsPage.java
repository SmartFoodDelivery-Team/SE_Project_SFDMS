package com.smartfood.presentation.fx.pages;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;

import com.smartfood.application.OrderRequest;
import com.smartfood.domain.common.Address;
import com.smartfood.domain.order.Order;
import com.smartfood.domain.order.OrderItem;
import com.smartfood.domain.order.OrderType;
import com.smartfood.domain.restaurant.MenuItem;
import com.smartfood.domain.restaurant.Restaurant;
import com.smartfood.domain.user.Customer;
import com.smartfood.presentation.fx.AppContext;
import com.smartfood.presentation.fx.AppContext.DeliveryArea;
import com.smartfood.presentation.fx.AppContext.Quote;
import com.smartfood.presentation.fx.AppContext.RestaurantProfile;
import com.smartfood.presentation.fx.I18n;
import com.smartfood.presentation.fx.LeafletMap;
import com.smartfood.presentation.fx.Page;
import com.smartfood.presentation.fx.Ui;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

/** Customer screen: browse restaurants, fill a cart and place an order. */
public final class RestaurantsPage implements Page {
    private static final class FilterChoice {
        private final String id;
        private final String labelKey;

        FilterChoice(String id, String labelKey) {
            this.id = id;
            this.labelKey = labelKey;
        }

        @Override
        public String toString() { return I18n.t(labelKey); }
    }

    private final AppContext ctx;
    private final Consumer<Order> onOrderPlaced;
    private final HBox root = new HBox(20);

    private final VBox restaurantList = new VBox(10);
    private final TextField restaurantSearch = new TextField();
    private final ComboBox<FilterChoice> cuisineFilter = new ComboBox<FilterChoice>();
    private final ComboBox<FilterChoice> ratingFilter = new ComboBox<FilterChoice>();
    private final ComboBox<FilterChoice> deliveryFilter = new ComboBox<FilterChoice>();
    private final Label restaurantCount = Ui.label("", "muted", "small");
    private final VBox menuArea = new VBox(16);
    private final VBox cartRows = new VBox(8);

    private final Map<MenuItem, Integer> cart = new LinkedHashMap<MenuItem, Integer>();
    private Restaurant selected;

    // checkout controls
    private final ToggleGroup typeGroup = new ToggleGroup();
    private final Label typeHint = Ui.wrapped("", "muted", "small");
    private final DatePicker datePicker = new DatePicker(LocalDate.now());
    private final ComboBox<String> timeBox = new ComboBox<String>();
    private final VBox scheduleBox = new VBox(6);
    private final TextField street = new TextField();
    private final ComboBox<DeliveryArea> deliveryArea = new ComboBox<DeliveryArea>();
    private final LeafletMap locationMap = new LeafletMap(190);
    private double destinationLatitude;
    private double destinationLongitude;
    private final VBox summary = new VBox(6);
    private final Label problem = Ui.wrapped("", "error-text");
    private final Label cartTitle = Ui.label(I18n.t("restaurants.yourOrder"), "section-title");
    private final Label cartSubtitle = Ui.label("", "muted", "small");
    private final Button placeButton = Ui.button(I18n.t("restaurants.place"), "btn-primary", this::placeOrder);

    public RestaurantsPage(AppContext ctx, Consumer<Order> onOrderPlaced) {
        this.ctx = ctx;
        this.onOrderPlaced = onOrderPlaced;
        buildLayout();
    }

    // ------------------------------------------------------------------ layout

    private void buildLayout() {
        root.setPadding(new Insets(24));

        restaurantSearch.setPromptText(I18n.t("restaurants.search"));
        restaurantSearch.textProperty().addListener((obs, oldValue, newValue) -> renderRestaurants());
        configureFilters();
        VBox filters = new VBox(8,
                filterField("filter.cuisine.label", cuisineFilter),
                new HBox(8, filterField("filter.rating.label", ratingFilter),
                        filterField("filter.delivery.label", deliveryFilter)));
        ScrollPane listScroll = scroll(restaurantList);
        VBox left = new VBox(12, Ui.pageHeader(I18n.t("restaurants.title"), I18n.t("restaurants.subtitle")),
                restaurantSearch, filters, restaurantCount, listScroll);
        left.setPrefWidth(290);
        left.setMinWidth(260);
        left.setMaxWidth(310);
        VBox.setVgrow(listScroll, Priority.ALWAYS);

        ScrollPane menuScroll = scroll(menuArea);
        HBox.setHgrow(menuScroll, Priority.ALWAYS);

        VBox checkout = buildCheckout();
        ScrollPane checkoutScroll = scroll(checkout);
        checkoutScroll.setPrefWidth(350);
        checkoutScroll.setMinWidth(340);
        checkoutScroll.setMaxWidth(360);

        root.getChildren().addAll(left, menuScroll, checkoutScroll);
    }

    private void configureFilters() {
        cuisineFilter.getItems().setAll(new FilterChoice("all", "filter.cuisine.all"),
                new FilterChoice("palestinian", "filter.cuisine.palestinian"),
                new FilterChoice("grill", "filter.cuisine.grill"),
                new FilterChoice("bakery", "filter.cuisine.bakery"));
        ratingFilter.getItems().setAll(new FilterChoice("all", "filter.rating.all"),
                new FilterChoice("4.5", "filter.rating.45"), new FilterChoice("4.8", "filter.rating.48"));
        deliveryFilter.getItems().setAll(new FilterChoice("all", "filter.delivery.all"),
                new FilterChoice("30", "filter.delivery.30"), new FilterChoice("25", "filter.delivery.25"));
        cuisineFilter.getSelectionModel().selectFirst();
        ratingFilter.getSelectionModel().selectFirst();
        deliveryFilter.getSelectionModel().selectFirst();
        for (ComboBox<?> filter : new ComboBox<?>[] {cuisineFilter, ratingFilter, deliveryFilter}) {
            filter.setMaxWidth(Double.MAX_VALUE);
            filter.valueProperty().addListener((obs, oldValue, newValue) -> renderRestaurants());
            HBox.setHgrow(filter, Priority.ALWAYS);
        }
    }

    private static VBox filterField(String labelKey, ComboBox<FilterChoice> filter) {
        VBox field = new VBox(4, Ui.label(I18n.t(labelKey), "field-label"), filter);
        HBox.setHgrow(field, Priority.ALWAYS);
        return field;
    }

    private static ScrollPane scroll(Node content) {
        ScrollPane pane = new ScrollPane(content);
        pane.setFitToWidth(true);
        pane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        return pane;
    }

    private VBox buildCheckout() {
        // order type
        HBox types = new HBox(6);
        for (OrderType type : OrderType.values()) {
            ToggleButton button = new ToggleButton(Ui.typeLabel(type));
            button.getStyleClass().addAll("segment", "segment-compact");
            button.setMaxWidth(Double.MAX_VALUE);
            button.setMinWidth(javafx.scene.layout.Region.USE_PREF_SIZE);
            HBox.setHgrow(button, Priority.ALWAYS);
            button.setUserData(type);
            button.setToggleGroup(typeGroup);
            types.getChildren().add(button);
        }
        typeGroup.getToggles().get(0).setSelected(true);
        typeGroup.selectedToggleProperty().addListener((obs, old, now) -> {
            if (now == null) {
                old.setSelected(true);
                return;
            }
            onTypeChanged();
        });

        // schedule
        timeBox.getItems().addAll(timeSlots());
        timeBox.getSelectionModel().select(defaultSlot());
        datePicker.setEditable(false);
        datePicker.setMaxWidth(Double.MAX_VALUE);
        timeBox.setMaxWidth(Double.MAX_VALUE);
        datePicker.valueProperty().addListener((o, a, b) -> updateSummary());
        timeBox.valueProperty().addListener((o, a, b) -> updateSummary());
        HBox when = new HBox(8, datePicker, timeBox);
        HBox.setHgrow(datePicker, Priority.ALWAYS);
        scheduleBox.getChildren().addAll(Ui.label(I18n.t("restaurants.deliverAt"), "field-label"), when);
        scheduleBox.setManaged(false);
        scheduleBox.setVisible(false);

        // address
        street.setPromptText(I18n.t("restaurants.street"));
        deliveryArea.getItems().setAll(ctx.deliveryAreas());
        deliveryArea.getSelectionModel().selectFirst();
        if (deliveryArea.getValue() != null) {
            destinationLatitude = deliveryArea.getValue().getLatitude();
            destinationLongitude = deliveryArea.getValue().getLongitude();
        }
        deliveryArea.setMaxWidth(Double.MAX_VALUE);
        deliveryArea.valueProperty().addListener((o, a, b) -> updateSummary());
        deliveryArea.valueProperty().addListener((o, a, b) -> {
            if (b != null) {
                destinationLatitude = b.getLatitude();
                destinationLongitude = b.getLongitude();
                locationMap.setPin(destinationLatitude, destinationLongitude);
                updateSummary();
            }
        });
        locationMap.setPinListener((lat, lon) -> {
            destinationLatitude = lat;
            destinationLongitude = lon;
            updateSummary();
        });
        street.textProperty().addListener((o, a, b) -> updateSummary());
        Button useSaved = Ui.button(I18n.t("restaurants.useSaved"), "btn-ghost", this::fillSavedAddress);
        HBox addressHead = new HBox(Ui.label(I18n.t("restaurants.address"), "field-label"), Ui.grow(), useSaved);
        addressHead.setAlignment(Pos.CENTER_LEFT);
        VBox address = new VBox(6, addressHead, street, deliveryArea,
                Ui.wrapped(I18n.t("restaurants.coordsHint"), "muted", "small"), locationMap);

        placeButton.getStyleClass().add("btn-block");
        placeButton.setMaxWidth(Double.MAX_VALUE);

        VBox titleBox = new VBox(2, cartTitle, cartSubtitle);
        VBox box = new VBox(14, titleBox, cartRows, Ui.label(I18n.t("restaurants.orderType"), "field-label"), types, typeHint,
                scheduleBox, address, summary, problem, placeButton);
        box.getStyleClass().add("card");
        return box;
    }

    // ------------------------------------------------------------------ refresh

    @Override
    public Node getView() {
        return root;
    }

    @Override
    public void refresh() {
        Customer customer = (Customer) ctx.getCurrentUser();
        if (street.getText().isEmpty() && customer != null) {
            fillSavedAddress();
        }
        if (selected != null) {
            selected = ctx.restaurantById(selected.getId());
            if (selected != null && !selected.isOpen()) {
                selected = null;
                cart.clear();
            }
        }
        if (selected == null) {
            for (Restaurant restaurant : ctx.allRestaurants()) {
                if (restaurant.isOpen()) {
                    selected = restaurant;
                    break;
                }
            }
        }
        renderRestaurants();
        renderMenu();
        renderCart();
        onTypeChanged();
    }

    private void fillSavedAddress() {
        Customer customer = (Customer) ctx.getCurrentUser();
        Address saved = customer == null ? null : customer.getDefaultAddress();
        if (saved != null) {
            street.setText(Ui.placeLabel(saved.getStreet()));
            deliveryArea.setValue(ctx.deliveryAreaFor(saved));
        }
    }

    // ------------------------------------------------------------------ restaurants & menu

    private void renderRestaurants() {
        restaurantList.getChildren().clear();
        String query = normalizeSearchText(restaurantSearch.getText());
        FilterChoice cuisine = cuisineFilter.getValue();
        FilterChoice rating = ratingFilter.getValue();
        FilterChoice delivery = deliveryFilter.getValue();
        int matches = 0;
        for (Restaurant restaurant : ctx.allRestaurants()) {
            RestaurantProfile profile = ctx.restaurantProfile(restaurant);
            String localizedName = Ui.restaurantName(restaurant);
            if (!matchesSearch(restaurant, profile, query)
                    || (cuisine != null && !"all".equals(cuisine.id) && !cuisine.id.equals(profile.getCuisine()))
                    || (rating != null && !"all".equals(rating.id)
                            && profile.getRating() < Double.parseDouble(rating.id))
                    || (delivery != null && !"all".equals(delivery.id)
                            && profile.getDeliveryMinutes() > Integer.parseInt(delivery.id))) {
                continue;
            }
            matches++;
            Label name = Ui.label(localizedName, "strong");
            Label tagline = Ui.wrapped(ctx.taglineOf(restaurant), "muted", "small");
            String ratingLabel = profile.getReviewCount() == 0 ? I18n.t("restaurants.new")
                    : "★ " + String.format(Locale.ROOT, "%.1f", profile.getRating());
            HBox highlights = new HBox(5,
                    Ui.badge(restaurant.isOpen() ? I18n.t("restaurants.open") : I18n.t("restaurants.closed"),
                            restaurant.isOpen() ? "open" : "closed"),
                    Ui.badge(ratingLabel, "neutral"),
                    Ui.badge(I18n.t("restaurant.minutes", profile.getDeliveryMinutes()), "neutral"));
            HBox minimum = new HBox(Ui.badge(I18n.t("restaurants.min", Ui.money(restaurant.getMinimumOrderValue())),
                    "neutral"));
            VBox text = new VBox(4, name, tagline, highlights, minimum);
            HBox.setHgrow(text, Priority.ALWAYS);
            HBox card = new HBox(12, Ui.avatar(localizedName, 44), text);
            card.setAlignment(Pos.CENTER_LEFT);
            card.getStyleClass().add("pick-card");
            if (selected != null && selected.getId().equals(restaurant.getId())) {
                card.getStyleClass().add("pick-card-selected");
            }
            if (!restaurant.isOpen()) {
                card.getStyleClass().add("pick-card-disabled");
            } else {
                card.setOnMouseClicked(e -> choose(restaurant));
            }
            restaurantList.getChildren().add(card);
        }
        restaurantCount.setText(I18n.t("restaurants.results", matches));
        if (matches == 0) {
            boolean hasFilter = !query.isEmpty()
                    || (cuisine != null && !"all".equals(cuisine.id))
                    || (rating != null && !"all".equals(rating.id))
                    || (delivery != null && !"all".equals(delivery.id));
            restaurantList.getChildren().add(Ui.emptyState(
                    hasFilter ? I18n.t("restaurants.noMatch") : I18n.t("restaurants.noneOpen"),
                    I18n.t("restaurants.checkBack")));
        }
    }

    private boolean matchesSearch(Restaurant restaurant, RestaurantProfile profile, String query) {
        if (query.isEmpty()) {
            return true;
        }
        StringBuilder searchable = new StringBuilder();
        searchable.append(Ui.restaurantName(restaurant)).append(' ').append(restaurant.getName()).append(' ')
                .append(ctx.taglineOf(restaurant)).append(' ')
                .append(restaurant.getAddress().getCity()).append(' ')
                .append(Ui.placeLabel(restaurant.getAddress().getCity())).append(' ')
                .append(restaurant.getAddress().getStreet()).append(' ')
                .append(Ui.placeLabel(restaurant.getAddress().getStreet())).append(' ')
                .append(profile.getCuisine()).append(' ')
                .append(I18n.t("filter.cuisine." + profile.getCuisine()));
        for (MenuItem item : restaurant.getMenu()) {
            searchable.append(' ').append(item.getName()).append(' ').append(Ui.menuItemName(item));
        }
        String normalizedCatalog = normalizeSearchText(searchable.toString());
        for (String term : query.split("\\s+")) {
            if (!normalizedCatalog.contains(term)) {
                return false;
            }
        }
        return true;
    }

    private static String normalizeSearchText(String value) {
        if (value == null || value.trim().isEmpty()) {
            return "";
        }
        return value.toLowerCase(Locale.ROOT).replaceAll("[\\u064B-\\u065F\\u0670\\u0640]", "")
                .replaceAll("[أإآ]", "ا").replace('ى', 'ي').replace('ة', 'ه').trim()
                .replaceAll("\\s+", " ");
    }

    private void choose(Restaurant restaurant) {
        if (selected != null && selected.getId().equals(restaurant.getId())) {
            return;
        }
        if (!cart.isEmpty() && !Ui.confirm(I18n.t("restaurants.switchTitle"),
                I18n.t("restaurants.switchBody", Ui.restaurantName(selected)), I18n.t("restaurants.switch"))) {
            return;
        }
        cart.clear();
        selected = restaurant;
        renderRestaurants();
        renderMenu();
        renderCart();
    }

    private void renderMenu() {
        menuArea.getChildren().clear();
        menuArea.setPadding(new Insets(0, 4, 0, 0));
        if (selected == null) {
            menuArea.getChildren().add(Ui.emptyState(I18n.t("restaurants.noneOpen"), I18n.t("restaurants.checkBack")));
            return;
        }
        Label meta = Ui.wrapped(I18n.t("restaurants.delivers", (int) selected.getDeliveryZone().getRadiusKm(),
                Ui.money(selected.getMinimumOrderValue())), "muted");
        VBox titles = new VBox(3, Ui.label(Ui.restaurantName(selected), "page-title"),
                Ui.wrapped(ctx.taglineOf(selected), "page-subtitle"), meta);
        HBox.setHgrow(titles, Priority.ALWAYS);
        HBox hero = new HBox(16, Ui.avatar(Ui.restaurantName(selected), 64), titles);
        hero.setAlignment(Pos.CENTER_LEFT);
        hero.getStyleClass().add("card");

        VBox grid = new VBox(10);
        List<MenuItem> items = ctx.catalog().viewRestaurantMenu(selected.getId());
        for (MenuItem item : items) {
            grid.getChildren().add(menuCard(item));
        }
        if (items.isEmpty()) {
            grid.getChildren().add(Ui.emptyState(I18n.t("restaurants.menuEmpty"), I18n.t("restaurants.noDishes")));
        }
        menuArea.getChildren().addAll(hero, Ui.label(I18n.t("restaurants.menu"), "section-title"), grid);
        List<AppContext.Review> reviews = ctx.reviewsForRestaurant(selected.getId());
        if (!reviews.isEmpty()) {
            VBox reviewBox = new VBox(8, Ui.label(I18n.t("reviews.title"), "section-title"));
            for (AppContext.Review review : reviews) {
                reviewBox.getChildren().add(Ui.wrapped("★ " + review.getRating() + "/5"
                        + (review.getComment().isEmpty() ? "" : "  ·  " + review.getComment()), "muted"));
            }
            reviewBox.getStyleClass().add("card");
            menuArea.getChildren().add(reviewBox);
        }
    }

    private Node menuCard(MenuItem item) {
        int quantity = cart.containsKey(item) ? cart.get(item) : 0;
        VBox text = new VBox(3, Ui.label(Ui.menuItemName(item), "strong"), Ui.label(Ui.money(item.getPrice()), "muted"));
        if (quantity > 0) {
            text.getChildren().add(Ui.badge(I18n.t("restaurants.inCart", quantity), "brand"));
        }
        HBox.setHgrow(text, Priority.ALWAYS);
        Button add = Ui.button(quantity == 0 ? I18n.t("restaurants.add") : I18n.t("restaurants.addAnother"),
                quantity == 0 ? "btn-primary" : "btn-secondary",
                () -> changeQuantity(item, 1));
        Button details = Ui.button(I18n.t("detail.dishDetails"), "btn-ghost", () -> showDishDetails(item));
        HBox card = new HBox(10, Ui.avatar(Ui.menuItemName(item), 42), text, details, add);
        card.setAlignment(Pos.CENTER_LEFT);
        card.getStyleClass().add("card-flat");
        return card;
    }

    private void showDishDetails(MenuItem item) {
        Alert dialog = new Alert(Alert.AlertType.INFORMATION);
        dialog.setTitle(I18n.t("detail.dishDetails"));
        dialog.setHeaderText(Ui.menuItemName(item));
        dialog.setContentText(I18n.t("detail.ingredients") + "\n" + Ui.menuItemDescription(item)
                + "\n\n" + I18n.t("detail.allergens") + "\n" + Ui.menuItemAllergens(item));
        dialog.getButtonTypes().setAll(ButtonType.OK);
        dialog.showAndWait();
    }

    // ------------------------------------------------------------------ cart

    private void changeQuantity(MenuItem item, int delta) {
        int next = (cart.containsKey(item) ? cart.get(item) : 0) + delta;
        if (next <= 0) {
            cart.remove(item);
        } else {
            cart.put(item, next);
        }
        renderMenu();
        renderCart();
    }

    private void renderCart() {
        cartSubtitle.setText(selected == null ? "" : I18n.t("restaurants.from", Ui.restaurantName(selected)));
        cartRows.getChildren().clear();
        if (cart.isEmpty()) {
            VBox empty = Ui.emptyState(I18n.t("restaurants.cartEmpty"), I18n.t("restaurants.cartHint"));
            empty.getStyleClass().add("dashed");
            cartRows.getChildren().add(empty);
        }
        for (Map.Entry<MenuItem, Integer> entry : cart.entrySet()) {
            MenuItem item = entry.getKey();
            Button minus = Ui.button("−", "btn-round", () -> changeQuantity(item, -1));
            Button plus = Ui.button("+", "btn-round", () -> changeQuantity(item, 1));
            Label qty = Ui.label(String.valueOf(entry.getValue()), "strong");
            qty.setMinWidth(18);
            qty.setAlignment(Pos.CENTER);
            Label name = Ui.label(Ui.menuItemName(item));
            name.setMaxWidth(Double.MAX_VALUE);
            HBox.setHgrow(name, Priority.ALWAYS);
            Label line = Ui.label(Ui.money(item.getPrice().multiply(java.math.BigDecimal.valueOf(entry.getValue()))), "price");
            HBox row = new HBox(8, minus, qty, plus, name, line);
            row.setAlignment(Pos.CENTER_LEFT);
            cartRows.getChildren().add(row);
        }
        updateSummary();
    }

    private void onTypeChanged() {
        OrderType type = selectedType();
        boolean scheduled = type == OrderType.SCHEDULED;
        scheduleBox.setManaged(scheduled);
        scheduleBox.setVisible(scheduled);
        switch (type) {
            case EXPRESS:
                typeHint.setText(I18n.t("restaurants.hint.express"));
                break;
            case SCHEDULED:
                typeHint.setText(I18n.t("restaurants.hint.scheduled"));
                break;
            default:
                typeHint.setText(I18n.t("restaurants.hint.standard"));
                break;
        }
        updateSummary();
    }

    private OrderType selectedType() {
        return typeGroup.getSelectedToggle() == null ? OrderType.STANDARD
                : (OrderType) typeGroup.getSelectedToggle().getUserData();
    }

    // ------------------------------------------------------------------ pricing summary

    private Address readAddress() {
        DeliveryArea area = deliveryArea.getValue();
        if (area == null) {
            throw new IllegalArgumentException(I18n.t("restaurants.error.area"));
        }
        Address address = new Address(street.getText().trim(), area.getCity(), destinationLatitude,
                destinationLongitude);
        if (!address.isValid()) {
            throw new IllegalArgumentException(I18n.t("restaurants.error.address"));
        }
        return address;
    }

    private List<OrderItem> cartItems() {
        List<OrderItem> items = new ArrayList<OrderItem>();
        for (Map.Entry<MenuItem, Integer> entry : cart.entrySet()) {
            items.add(new OrderItem(entry.getKey(), entry.getValue()));
        }
        return items;
    }

    private void updateSummary() {
        summary.getChildren().clear();
        problem.setText("");
        placeButton.setDisable(cart.isEmpty() || selected == null);
        if (cart.isEmpty() || selected == null) {
            return;
        }
        try {
            Quote quote = ctx.quote((Customer) ctx.getCurrentUser(), selected, cartItems(), readAddress(), selectedType());
            summary.getChildren().add(row(I18n.t("restaurants.subtotal"), Ui.money(quote.getSubtotal()), false));
            summary.getChildren().add(row(I18n.t("restaurants.delivery", String.format("%.1f", quote.getDistanceKm())),
                    Ui.money(quote.getDeliveryFee()), false));
            java.math.BigDecimal adjustment = quote.getTotal().subtract(quote.getSubtotal())
                    .subtract(quote.getDeliveryFee());
            if (adjustment.signum() != 0) {
                summary.getChildren().add(row(adjustment.signum() > 0 ? I18n.t("restaurants.surcharges")
                        : I18n.t("restaurants.discount"),
                        (adjustment.signum() > 0 ? "+" : "-") + Ui.money(adjustment.abs()), false));
            }
            summary.getChildren().add(row(I18n.t("restaurants.totalCash"), Ui.money(quote.getTotal()), true));
            if (quote.getSubtotal().compareTo(selected.getMinimumOrderValue()) < 0) {
                problem.setText(I18n.t("restaurants.minMore",
                        Ui.money(selected.getMinimumOrderValue().subtract(quote.getSubtotal()))));
            } else if (!selected.getDeliveryZone().covers(readAddress())) {
                problem.setText(I18n.t("restaurants.outsideZone"));
            }
        } catch (IllegalArgumentException e) {
            problem.setText(e.getMessage());
        }
    }

    private static HBox row(String label, String value, boolean strong) {
        HBox row = new HBox(Ui.label(label, strong ? "section-title" : "muted"), Ui.grow(),
                Ui.label(value, strong ? "section-title" : "price"));
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }

    // ------------------------------------------------------------------ checkout

    private void placeOrder() {
        try {
            Address address = readAddress();
            OrderType type = selectedType();
            LocalDateTime when = null;
            if (type == OrderType.SCHEDULED) {
                if (datePicker.getValue() == null || timeBox.getValue() == null) {
                    throw new IllegalArgumentException(I18n.t("restaurants.needWhen"));
                }
                when = LocalDateTime.of(datePicker.getValue(), LocalTime.parse(timeBox.getValue()));
            }
            OrderRequest request = new OrderRequest(ctx.getCurrentUser().getId(), selected.getId(), address, type, when);
            for (Map.Entry<MenuItem, Integer> entry : cart.entrySet()) {
                request.addItem(entry.getKey().getId(), entry.getValue());
            }
            Order order = ctx.orders().placeOrder(request);
            ctx.saveLocalData();
            cart.clear();
            Ui.success(I18n.t("restaurants.placed", Ui.shortId(order.getId()), Ui.money(order.getTotal())));
            renderMenu();
            renderCart();
            onOrderPlaced.accept(order);
        } catch (RuntimeException e) {
            problem.setText(Ui.messageOf(e));
            Ui.error(Ui.messageOf(e));
        }
    }

    private static List<String> timeSlots() {
        List<String> slots = new ArrayList<String>();
        for (int hour = 0; hour < 24; hour++) {
            for (int minute = 0; minute < 60; minute += 15) {
                slots.add(String.format("%02d:%02d", hour, minute));
            }
        }
        return slots;
    }

    private static String defaultSlot() {
        LocalTime later = LocalTime.now().plusHours(2).withSecond(0).withNano(0);
        int minute = (later.getMinute() / 15) * 15;
        return String.format("%02d:%02d", later.getHour(), minute);
    }
}

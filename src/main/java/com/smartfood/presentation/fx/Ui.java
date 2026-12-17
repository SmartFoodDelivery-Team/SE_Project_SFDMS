package com.smartfood.presentation.fx;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.smartfood.domain.driver.DriverType;
import com.smartfood.domain.order.OrderStatus;
import com.smartfood.domain.order.OrderType;
import com.smartfood.domain.restaurant.MenuItem;
import com.smartfood.domain.restaurant.Restaurant;

import javafx.animation.FadeTransition;
import javafx.animation.PauseTransition;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.text.Text;
import javafx.util.Duration;

/** Small helpers shared by every view: formatting, styled building blocks, toasts and dialogs. */
public final class Ui {
    public static final String CURRENCY = "₪";
    private static final Pattern UUID_PATTERN = Pattern
            .compile("[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}");
    private static final Pattern NOTICE_CHANGED = Pattern
            .compile("Order (#?[\\w-]+) status changed from (\\w+) to (\\w+)");
    private static final Pattern NOTICE_OUT = Pattern.compile("Order (#?[\\w-]+) is out for delivery");
    private static final Pattern NOTICE_DELIVERED = Pattern.compile("Order (#?[\\w-]+) has been delivered");
    private static final Pattern NOTICE_DRIVER = Pattern.compile("Driver (.+) assigned to order (#?[\\w-]+)");
    private static final Pattern NOTICE_NOW = Pattern.compile("Order (#?[\\w-]+) is now (\\w+)");
    private static final Color[] AVATAR_COLORS = {
        Color.web("#536D50"), Color.web("#68806A"), Color.web("#A47B55"), Color.web("#6F7E62"),
        Color.web("#8C625C"), Color.web("#8A9272")
    };

    /** Overlay that hosts toast messages; registered by the application shell. */
    private static VBox toastLayer;

    private Ui() {
    }

    // ------------------------------------------------------------------ formatting

    public static String money(BigDecimal value) {
        return value == null ? "-" : CURRENCY + String.format(Locale.US, "%,.2f", value);
    }

    public static String restaurantName(Restaurant restaurant) {
        return I18n.t("restaurant." + restaurant.getId() + ".name");
    }

    public static String menuItemName(MenuItem item) {
        String key = "menuItem." + item.getId() + ".name";
        String localized = I18n.t(key);
        return key.equals(localized) ? item.getName() : localized;
    }

    public static String menuItemDescription(MenuItem item) {
        return localizedMenuValue(item, "description", "Prepared fresh with local Palestinian ingredients.",
                "يُحضّر طازجاً بمكونات فلسطينية محلية.");
    }

    public static String menuItemAllergens(MenuItem item) {
        return localizedMenuValue(item, "allergens", "Ask the restaurant about allergens.",
                "يرجى سؤال المطعم عن مسببات الحساسية.");
    }

    private static String localizedMenuValue(MenuItem item, String field, String english, String arabic) {
        String key = "menuItem." + item.getId() + "." + field;
        String value = I18n.t(key);
        if (key.equals(value)) {
            return I18n.isArabic() ? arabic : english;
        }
        return value;
    }

    public static String placeLabel(String value) {
<<<<<<< Updated upstream
        String slug = value.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "_").replaceAll("^_|_$", "");
=======
        String slug = value.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "_")
                .replaceAll("(^_)|(_$)", "");
>>>>>>> Stashed changes
        String key = "place." + slug;
        String localized = I18n.t(key);
        return key.equals(localized) ? value : localized;
    }

    public static String shortId(String id) {
        if (id == null) {
            return "";
        }
        return "#" + id.substring(0, Math.min(6, id.length())).toUpperCase(Locale.ROOT);
    }

    /** Replaces raw UUIDs inside a domain message by their short, readable, translated form. */
    public static String friendlyMessage(String message) {
        Matcher matcher = UUID_PATTERN.matcher(message);
        StringBuffer out = new StringBuffer();
        while (matcher.find()) {
            matcher.appendReplacement(out, Matcher.quoteReplacement(shortId(matcher.group())));
        }
        matcher.appendTail(out);
        String result = out.toString();

        Matcher changed = NOTICE_CHANGED.matcher(result);
        if (changed.matches()) {
            return I18n.t("notice.statusChanged", changed.group(1), namedStatus(changed.group(2)),
                    namedStatus(changed.group(3)));
        }
        Matcher outFor = NOTICE_OUT.matcher(result);
        if (outFor.matches()) {
            return I18n.t("notice.outForDelivery", outFor.group(1));
        }
        Matcher delivered = NOTICE_DELIVERED.matcher(result);
        if (delivered.matches()) {
            return I18n.t("notice.delivered", delivered.group(1));
        }
        Matcher driver = NOTICE_DRIVER.matcher(result);
        if (driver.matches()) {
            String name = "a driver".equals(driver.group(1)) ? I18n.t("notice.aDriver") : driver.group(1);
            return I18n.t("notice.driverAssigned", driver.group(2), name);
        }
        Matcher now = NOTICE_NOW.matcher(result);
        if (now.matches()) {
            return I18n.t("notice.nowStatus", now.group(1), namedStatus(now.group(2)));
        }
        for (OrderStatus status : OrderStatus.values()) {
            result = result.replace(status.name(), statusLabel(status));
        }
        return result;
    }

    private static String namedStatus(String name) {
        try {
            return statusLabel(OrderStatus.valueOf(name));
        } catch (IllegalArgumentException e) {
            return name;
        }
    }

    public static String stamp(LocalDateTime time) {
        if (time == null) {
            return "";
        }
        return DateTimeFormatter.ofPattern("d MMM, HH:mm", I18n.getLocale()).format(time);
    }

    public static String clock(LocalDateTime time) {
        if (time == null) {
            return "";
        }
        return DateTimeFormatter.ofPattern("HH:mm:ss", I18n.getLocale()).format(time);
    }

    public static String title(Enum<?> value) {
        if (value instanceof OrderStatus) {
            return statusLabel((OrderStatus) value);
        }
        if (value instanceof OrderType) {
            return typeLabel((OrderType) value);
        }
        if (value instanceof DriverType) {
            return I18n.t("driver." + value.name());
        }
        String lower = value.name().toLowerCase(Locale.ROOT).replace('_', ' ');
        return Character.toUpperCase(lower.charAt(0)) + lower.substring(1);
    }

    public static String statusLabel(OrderStatus status) {
        return I18n.t("status." + status.name());
    }

    public static String typeLabel(OrderType type) {
        return I18n.t("type." + type.name());
    }

    // ------------------------------------------------------------------ building blocks

    public static Label label(String text, String... styleClasses) {
        Label label = new Label(text);
        label.getStyleClass().addAll(styleClasses);
        return label;
    }

    public static Label wrapped(String text, String... styleClasses) {
        Label label = label(text, styleClasses);
        label.setWrapText(true);
        return label;
    }

    public static Button button(String text, String styleClass, Runnable action) {
        Button button = new Button(text);
        button.getStyleClass().addAll("btn", styleClass);
        if (action != null) {
            button.setOnAction(e -> action.run());
        }
        return button;
    }

    public static Region grow() {
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        VBox.setVgrow(spacer, Priority.ALWAYS);
        return spacer;
    }

    public static VBox card(Node... children) {
        VBox box = new VBox(12, children);
        box.getStyleClass().add("card");
        return box;
    }

    /** A page heading with an optional subtitle. */
    public static VBox pageHeader(String title, String subtitle) {
        VBox box = new VBox(2, label(title, "page-title"));
        if (subtitle != null && !subtitle.isEmpty()) {
            box.getChildren().add(label(subtitle, "page-subtitle"));
        }
        return box;
    }

    public static Label pill(OrderStatus status) {
        Label pill = label(statusLabel(status), "pill", "pill-" + status.name().toLowerCase(Locale.ROOT).replace('_', '-'));
        return pill;
    }

    public static Label badge(String text, String variant) {
        return label(text, "badge", "badge-" + variant);
    }

    /** Round avatar with the first letter of the given name on a deterministic colour. */
    public static StackPane avatar(String name, double size) {
        Color color = AVATAR_COLORS[Math.abs(name.hashCode()) % AVATAR_COLORS.length];
        Circle circle = new Circle(size / 2, color);
        Text letter = new Text(name.isEmpty() ? "?" : name.substring(0, 1).toUpperCase(Locale.ROOT));
        letter.setFill(Color.WHITE);
        letter.setStyle("-fx-font-weight: bold; -fx-font-size: " + Math.round(size * 0.42) + "px;");
        StackPane pane = new StackPane(circle, letter);
        pane.setMinSize(size, size);
        pane.setMaxSize(size, size);
        return pane;
    }

    public static VBox emptyState(String title, String hint) {
        VBox box = new VBox(4, label(title, "empty-title"), wrapped(hint, "empty-hint"));
        box.setAlignment(Pos.CENTER);
        box.setPadding(new Insets(32));
        return box;
    }

    /** Compact English / Arabic toggle used on login and in the top bar. */
    public static Node languageSwitcher() {
        ToggleGroup group = new ToggleGroup();
        ToggleButton english = langButton(I18n.t("lang.en"), group);
        ToggleButton arabic = langButton(I18n.t("lang.ar"), group);
        if (I18n.isArabic()) {
            arabic.setSelected(true);
        } else {
            english.setSelected(true);
        }
        group.selectedToggleProperty().addListener((obs, old, now) -> {
            if (now == null) {
                old.setSelected(true);
                return;
            }
            I18n.setLocale(now == arabic ? I18n.ARABIC : I18n.ENGLISH);
        });
        HBox box = new HBox(4, english, arabic);
        box.getStyleClass().add("lang-switch");
        box.setAlignment(Pos.CENTER);
        return box;
    }

    private static ToggleButton langButton(String text, ToggleGroup group) {
        ToggleButton button = new ToggleButton(text);
        button.getStyleClass().addAll("segment", "lang-btn");
        button.setToggleGroup(group);
        return button;
    }

    public static void applyDialogOrientation(Dialog<?> dialog) {
        dialog.getDialogPane().setNodeOrientation(I18n.orientation());
    }

    // ------------------------------------------------------------------ toasts & dialogs

    public static void registerToastLayer(VBox layer) {
        toastLayer = layer;
    }

    public static void success(String message) {
        toast(message, "toast-success");
    }

    public static void error(String message) {
        toast(message, "toast-error");
    }

    public static void info(String message) {
        toast(message, "toast-info");
    }

    private static void toast(String message, String variant) {
        if (toastLayer == null) {
            return;
        }
        Label toast = wrapped(message, "toast", variant);
        toast.setMaxWidth(380);
        toast.setOpacity(0);
        toastLayer.getChildren().add(toast);

        FadeTransition in = new FadeTransition(Duration.millis(180), toast);
        in.setToValue(1);
        PauseTransition hold = new PauseTransition(Duration.millis(3200));
        FadeTransition out = new FadeTransition(Duration.millis(300), toast);
        out.setToValue(0);
        out.setOnFinished(e -> toastLayer.getChildren().remove(toast));
        in.setOnFinished(e -> hold.play());
        hold.setOnFinished(e -> out.play());
        in.play();
    }

    public static boolean confirm(String header, String message, String confirmText) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION, message,
                new ButtonType(confirmText, ButtonBar.ButtonData.OK_DONE),
                new ButtonType(I18n.t("dialog.cancel"), ButtonBar.ButtonData.CANCEL_CLOSE));
        alert.setTitle(I18n.t("dialog.confirm"));
        alert.setHeaderText(header);
        applyDialogOrientation(alert);
        Optional<ButtonType> result = alert.showAndWait();
        return result.isPresent() && result.get().getButtonData() == ButtonBar.ButtonData.OK_DONE;
    }

    /** Message to show for a failed action: domain exceptions already carry a readable text. */
    public static String messageOf(Exception e) {
        return e.getMessage() == null || e.getMessage().isEmpty() ? e.getClass().getSimpleName() : e.getMessage();
    }
}

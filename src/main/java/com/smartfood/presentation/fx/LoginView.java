package com.smartfood.presentation.fx;

import java.util.function.Consumer;

import com.smartfood.domain.common.Address;
import com.smartfood.domain.user.Customer;
import com.smartfood.domain.user.User;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

/** Sign-in / registration screen with a branded hero panel. */
public final class LoginView {
    private final AppContext ctx;
    private final Consumer<User> onLogin;
    private final HBox root = new HBox();

    private final VBox signInForm = new VBox(12);
    private final VBox registerForm = new VBox(10);
    private final TextField username = new TextField();
    private final PasswordField password = new PasswordField();
    private final Label signInError = Ui.wrapped("", "error-text");

    private final TextField regName = new TextField();
    private final TextField regEmail = new TextField();
    private final TextField regUser = new TextField();
    private final PasswordField regPass = new PasswordField();
    private final TextField regStreet = new TextField();
    private final ComboBox<AppContext.DeliveryArea> regArea = new ComboBox<AppContext.DeliveryArea>();
    private final Label registerError = Ui.wrapped("", "error-text");

    public LoginView(AppContext ctx, Consumer<User> onLogin) {
        this.ctx = ctx;
        this.onLogin = onLogin;

        VBox hero = buildHero();
        hero.prefWidthProperty().bind(root.widthProperty().multiply(0.46));
        hero.setMinWidth(380);

        StackPane formSide = new StackPane(buildFormCard());
        formSide.setPadding(new Insets(32));
        HBox.setHgrow(formSide, Priority.ALWAYS);
        root.getChildren().addAll(hero, formSide);
        root.getStyleClass().add("login-root");
    }

    public Node getView() {
        return root;
    }

    private VBox buildHero() {
        HBox brandName = new HBox(Ui.label(I18n.t("brand.smart"), "hero-title"),
                Ui.label(I18n.t("brand.food"), "hero-title"));
        brandName.setSpacing(10);
        VBox brand = new VBox(2, brandName, Ui.label(I18n.t("brand.subtitle"), "brand-caption"));
        Label headline = Ui.wrapped(I18n.t("login.hero.headline"), "hero-sub");
        headline.setStyle("-fx-font-size: 22px; -fx-font-weight: 800;");

        VBox points = new VBox(14, point(I18n.t("login.hero.p1")), point(I18n.t("login.hero.p2")),
                point(I18n.t("login.hero.p3")), point(I18n.t("login.hero.p4")));
        VBox hero = new VBox(28, brand, headline, points);
        hero.getStyleClass().add("login-hero");
        hero.setAlignment(Pos.CENTER_LEFT);
        return hero;
    }

    private static Node point(String text) {
        HBox row = new HBox(10, Ui.label("●", "hero-bullet"), Ui.wrapped(text, "hero-point"));
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }

    private VBox buildFormCard() {
        ToggleGroup mode = new ToggleGroup();
        ToggleButton signIn = new ToggleButton(I18n.t("login.signIn"));
        ToggleButton register = new ToggleButton(I18n.t("login.register"));
        for (ToggleButton button : new ToggleButton[] {signIn, register}) {
            button.getStyleClass().add("segment");
            button.setToggleGroup(mode);
        }
        signIn.setSelected(true);
        mode.selectedToggleProperty().addListener((o, old, now) -> {
            if (now == null) {
                old.setSelected(true);
                return;
            }
            boolean signingIn = now == signIn;
            signInForm.setVisible(signingIn);
            signInForm.setManaged(signingIn);
            registerForm.setVisible(!signingIn);
            registerForm.setManaged(!signingIn);
        });

        buildSignIn();
        buildRegister();
        registerForm.setVisible(false);
        registerForm.setManaged(false);

        HBox langRow = new HBox(Ui.grow(), Ui.languageSwitcher());
        langRow.setAlignment(Pos.CENTER_RIGHT);

        VBox card = new VBox(18, langRow,
                new VBox(4, Ui.label(I18n.t("login.welcome"), "page-title"),
                        Ui.label(I18n.t("login.subtitle"), "page-subtitle")),
                new HBox(6, signIn, register), signInForm, registerForm);
        card.getStyleClass().add("card");
        card.setPadding(new Insets(28));
        card.setMaxWidth(460);
        card.setMaxHeight(Region_USE_PREF);
        return card;
    }

    private static final double Region_USE_PREF = javafx.scene.layout.Region.USE_PREF_SIZE;

    private void buildSignIn() {
        username.setPromptText(I18n.t("login.username"));
        password.setPromptText(I18n.t("login.password"));
        password.setOnAction(e -> signIn());
        username.setOnAction(e -> password.requestFocus());

        Button submit = Ui.button(I18n.t("login.signIn"), "btn-primary", this::signIn);
        submit.setMaxWidth(Double.MAX_VALUE);

        VBox demo = new VBox(8, Ui.label(I18n.t("login.demo"), "field-label"));
        Customer demoCustomer = ctx.demoCustomer();
        demo.getChildren().add(demoChip(I18n.t("login.demo.customer"), demoCustomer.getUsername(),
                ctx.demoCustomerPassword(),
                demoCustomer.getDisplayName(), Ui.placeLabel(demoCustomer.getDefaultAddress().getCity())));
        for (AppContext.DemoManager manager : ctx.demoManagers()) {
            demo.getChildren().add(demoChip(I18n.t("login.demo.manager"), manager.getUsername(), manager.getPassword(),
                    manager.getDisplayName(), manager.getRestaurantName()));
        }

        javafx.scene.control.ScrollPane demoScroll = new javafx.scene.control.ScrollPane(demo);
        demoScroll.setFitToWidth(true);
        demoScroll.setHbarPolicy(javafx.scene.control.ScrollPane.ScrollBarPolicy.NEVER);
        demoScroll.setPrefViewportHeight(235);
        demoScroll.getStyleClass().add("demo-scroll");

        signInForm.getChildren().addAll(field(I18n.t("login.username"), username),
                field(I18n.t("login.password"), password), signInError, submit, demoScroll);
    }

    private Node demoChip(String role, String user, String pass, String name, String detail) {
        HBox chip = new HBox(10, Ui.avatar(name, 28),
                new VBox(0, Ui.label(role + " · " + name, "strong"),
                        Ui.label(user + " / " + pass + " · " + detail, "muted", "small")));
        chip.setAlignment(Pos.CENTER_LEFT);
        chip.getStyleClass().add("demo-chip");
        chip.setOnMouseClicked(e -> {
            username.setText(user);
            password.setText(pass);
            signInError.setText("");
            password.requestFocus();
        });
        return chip;
    }

    private void buildRegister() {
        regName.setPromptText(I18n.t("login.fullName"));
        regEmail.setPromptText(I18n.t("login.email"));
        regUser.setPromptText(I18n.t("login.username"));
        regPass.setPromptText(I18n.t("login.password"));
        regStreet.setPromptText(I18n.t("login.street"));
        regArea.getItems().setAll(ctx.deliveryAreas());
        regArea.getSelectionModel().select(0);
        regArea.setMaxWidth(Double.MAX_VALUE);

        Button submit = Ui.button(I18n.t("login.register"), "btn-primary", this::register);
        submit.setMaxWidth(Double.MAX_VALUE);
        registerForm.getChildren().addAll(field(I18n.t("login.fullName"), regName), field(I18n.t("login.email"), regEmail),
                field(I18n.t("login.username"), regUser), field(I18n.t("login.password"), regPass),
                field(I18n.t("login.street"), regStreet), field(I18n.t("login.area"), regArea), registerError,
                submit);
    }

    private static VBox field(String label, Node input) {
        VBox box = new VBox(4, Ui.label(label, "field-label"), input);
        if (input instanceof TextField) {
            ((TextField) input).setMaxWidth(Double.MAX_VALUE);
        }
        return box;
    }

    private void signIn() {
        try {
            User user = ctx.auth().login(username.getText().trim(), password.getText());
            signInError.setText("");
            password.clear();
            onLogin.accept(user);
        } catch (RuntimeException e) {
            signInError.setText(Ui.messageOf(e));
        }
    }

    private void register() {
        try {
            AppContext.DeliveryArea area = regArea.getValue();
            if (area == null) {
                throw new IllegalArgumentException(I18n.t("login.error.area"));
            }
            Address address = new Address(regStreet.getText().trim(), area.getCity(), area.getLatitude(),
                    area.getLongitude());
            if (!address.isValid()) {
                throw new IllegalArgumentException(I18n.t("login.error.address"));
            }
            User user = ctx.registerCustomer(regUser.getText(), regPass.getText(), regName.getText(),
                    regEmail.getText(), address);
            registerError.setText("");
            Ui.success(I18n.t("login.welcomeAboard", regName.getText().trim()));
            onLogin.accept(user);
        } catch (RuntimeException e) {
            registerError.setText(Ui.messageOf(e));
        }
    }
}

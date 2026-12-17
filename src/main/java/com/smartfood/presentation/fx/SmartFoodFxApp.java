package com.smartfood.presentation.fx;

import com.smartfood.domain.user.User;

import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

/**
 * JavaFX front end of the Smart Food Delivery Management System.
 * <p>
 * Start it through {@link Launcher} so it also runs when JavaFX is on the plain classpath.
 * </p>
 */
public class SmartFoodFxApp extends Application {
    private AppContext ctx;
    private StackPane content;
    private VBox toasts;
    private Scene scene;
    private Stage stage;
    private User sessionUser;
    private boolean applyingLocale;

    @Override
    public void start(Stage stage) {
        this.stage = stage;
        ctx = AppContext.withPersistentSampleData();

        toasts = new VBox(8);
        toasts.setMouseTransparent(true);
        toasts.setMaxSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);
        Ui.registerToastLayer(toasts);

        content = new StackPane();
        StackPane root = new StackPane(content, toasts);

        scene = new Scene(root, 1320, 820);
        scene.getStylesheets().add(SmartFoodFxApp.class.getResource("styles.css").toExternalForm());

        stage.setMinWidth(1120);
        stage.setMinHeight(700);
        stage.setScene(scene);
        applyChrome();
        showLogin();
        stage.show();

        I18n.localeProperty().addListener((obs, old, neu) -> {
            if (applyingLocale) {
                return;
            }
            applyingLocale = true;
            try {
                applyChrome();
                if (sessionUser == null) {
                    showLogin();
                } else {
                    showApp(sessionUser);
                }
            } finally {
                applyingLocale = false;
            }
        });
    }

    private void applyChrome() {
        boolean arabic = I18n.isArabic();
        scene.getRoot().setNodeOrientation(I18n.orientation());
        scene.getRoot().getStyleClass().remove("rtl");
        if (arabic) {
            scene.getRoot().getStyleClass().add("rtl");
        }
        Pos toastPos = arabic ? Pos.TOP_LEFT : Pos.TOP_RIGHT;
        toasts.setAlignment(toastPos);
<<<<<<< Updated upstream
        toasts.setPadding(arabic ? new Insets(76, 24, 24, 24) : new Insets(76, 24, 24, 24));
=======
        toasts.setPadding(new Insets(76, 24, 24, 24));
>>>>>>> Stashed changes
        StackPane.setAlignment(toasts, toastPos);
        stage.setTitle(I18n.t("app.title"));
    }

    private void showLogin() {
        sessionUser = null;
        ctx.currentUserProperty().set(null);
        setContent(new LoginView(ctx, this::showApp).getView());
    }

    private void showApp(User user) {
        sessionUser = user;
        ctx.currentUserProperty().set(user);
        setContent(new AppShell(ctx, user, this::showLogin).getView());
    }

    private void setContent(Node view) {
        content.getChildren().setAll(view);
    }
}

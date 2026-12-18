package com.smartfood.presentation.fx.pages;

import java.util.function.Predicate;

import com.smartfood.presentation.fx.AppContext;
import com.smartfood.presentation.fx.FxNotificationService.Notice;
import com.smartfood.presentation.fx.I18n;
import com.smartfood.presentation.fx.Page;
import com.smartfood.presentation.fx.Ui;

import javafx.beans.property.IntegerProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.collections.transformation.FilteredList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

/** Live feed of the notifications the domain observers send to the signed-in user. */
public final class NotificationsPage implements Page {
    private final FilteredList<Notice> visible;
    private final IntegerProperty unread = new SimpleIntegerProperty();
    private final VBox root = new VBox(18);
    private int seen;
    private boolean showing;

    public NotificationsPage(AppContext ctx, String subtitle, Predicate<Notice> filter) {
        visible = new FilteredList<Notice>(ctx.notices().getNotices(), filter);
        visible.addListener((javafx.collections.ListChangeListener<Notice>) change -> {
            if (showing) {
                seen = visible.size();
            }
            updateUnread();
        });

        ListView<Notice> list = new ListView<Notice>(visible);
        list.setFixedCellSize(-1);
        list.setPlaceholder(Ui.emptyState(I18n.t("notices.empty"), I18n.t("notices.emptyHint")));
        list.setCellFactory(v -> new ListCell<Notice>() {
            @Override
            protected void updateItem(Notice notice, boolean empty) {
                super.updateItem(notice, empty);
                if (empty || notice == null) {
                    setGraphic(null);
                    return;
                }
                Region dot = new Region();
                dot.getStyleClass().add("notice-dot");
                VBox dotBox = new VBox(dot);
                dotBox.setPadding(new Insets(5, 0, 0, 0));
                javafx.scene.control.Label text = Ui.wrapped(Ui.friendlyMessage(notice.getMessage()), "strong");
                text.setMaxWidth(Double.MAX_VALUE);
                HBox.setHgrow(text, Priority.ALWAYS);
                HBox row = new HBox(12, dotBox, text, Ui.label(Ui.clock(notice.getTime()), "muted", "small"));
                row.setAlignment(Pos.TOP_LEFT);
                row.getStyleClass().add("notice-row");
                VBox wrap = new VBox(row);
                wrap.setPadding(new Insets(0, 0, 8, 0));
                setGraphic(wrap);
                setPrefWidth(0);
            }
        });
        VBox.setVgrow(list, Priority.ALWAYS);

        root.setPadding(new Insets(24));
        root.getChildren().addAll(Ui.pageHeader(I18n.t("notices.title"), subtitle), list);
    }

    /** Number of notices that arrived while the page was not open. */
    public IntegerProperty unreadProperty() {
        return unread;
    }

    private void updateUnread() {
        unread.set(Math.max(0, visible.size() - seen));
    }

    @Override
    public Node getView() {
        return root;
    }

    @Override
    public void refresh() {
        showing = true;
        seen = visible.size();
        updateUnread();
    }

    /** Called by the shell when another page replaces this one. */
    public void hidden() {
        showing = false;
    }
}

package com.smartfood.presentation.fx.pages;

import java.math.BigDecimal;
import java.util.Optional;

import com.smartfood.domain.driver.Driver;
import com.smartfood.domain.order.Order;
import com.smartfood.domain.order.OrderStatus;
import com.smartfood.domain.payment.Payment;
import com.smartfood.domain.payment.PaymentStatus;
import com.smartfood.presentation.fx.AppContext;
import com.smartfood.presentation.fx.I18n;
import com.smartfood.presentation.fx.Ui;

import javafx.scene.control.TextInputDialog;

/** Order commands shared by the customer and manager screens; each reports the outcome with a toast. */
final class OrderActions {
    private OrderActions() {
    }

    static boolean isPaid(Order order) {
        return order.getPayment() != null && order.getPayment().getStatus() == PaymentStatus.SUCCESS;
    }

    static boolean isClosed(Order order) {
        return order.getStatus() == OrderStatus.DELIVERED || order.getStatus() == OrderStatus.CANCELLED;
    }

    static void advance(AppContext ctx, Order order, OrderStatus next, Runnable done) {
        try {
            ctx.advance(order, next);
            Ui.success(I18n.t("action.nowStatus", Ui.shortId(order.getId()), Ui.statusLabel(next)));
        } catch (RuntimeException e) {
            Ui.error(Ui.messageOf(e));
        }
        done.run();
    }

    static void cancel(AppContext ctx, Order order, Runnable done) {
        if (!Ui.confirm(I18n.t("action.cancelTitle", Ui.shortId(order.getId())), I18n.t("action.cancelBody"),
                I18n.t("action.cancelConfirm"))) {
            return;
        }
        try {
            ctx.cancel(order);
            Ui.info(I18n.t("action.cancelled", Ui.shortId(order.getId())));
        } catch (RuntimeException e) {
            Ui.error(Ui.messageOf(e));
        }
        done.run();
    }

    static void assignDriver(AppContext ctx, Order order, Runnable done) {
        try {
            Driver driver = ctx.assignDriver(order);
            Ui.success(I18n.t("action.assigned", driver.getName(), Ui.title(driver.getType())));
        } catch (RuntimeException e) {
            Ui.error(Ui.messageOf(e));
        }
        done.run();
    }

    static void payCash(AppContext ctx, Order order, Runnable done) {
        TextInputDialog dialog = new TextInputDialog(order.getTotal().toPlainString());
        dialog.setTitle(I18n.t("action.cashTitle"));
        dialog.setHeaderText(I18n.t("action.cashHeader", Ui.shortId(order.getId())));
        dialog.setContentText(I18n.t("action.cashPrompt", Ui.CURRENCY, Ui.money(order.getTotal())));
        Ui.applyDialogOrientation(dialog);
        Optional<String> answer = dialog.showAndWait();
        if (!answer.isPresent()) {
            return;
        }
        try {
            BigDecimal tendered = new BigDecimal(answer.get().trim().replace(',', '.'));
            Payment payment = ctx.payCash(order, tendered);
            Ui.success(I18n.t("action.paid", Ui.money(payment.getAmount())));
        } catch (NumberFormatException e) {
            Ui.error(I18n.t("action.badAmount"));
        } catch (RuntimeException e) {
            Ui.error(Ui.messageOf(e));
        }
        done.run();
    }
}

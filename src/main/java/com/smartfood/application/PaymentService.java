package com.smartfood.application;

import java.math.BigDecimal;
import java.util.UUID;

import com.smartfood.application.payment.PaymentGateway;
import com.smartfood.domain.exception.InvalidOrderException;
import com.smartfood.domain.exception.PaymentException;
import com.smartfood.domain.order.Order;
import com.smartfood.domain.payment.Payment;
import com.smartfood.domain.payment.PaymentMethod;
import com.smartfood.persistence.OrderRepository;

public class PaymentService {
    private final OrderRepository orderRepository;
    private final PaymentGateway paymentGateway;

    public PaymentService(OrderRepository orderRepository, PaymentGateway paymentGateway) {
        this.orderRepository = orderRepository;
        this.paymentGateway = paymentGateway;
    }

    public Payment processCashPayment(String orderId, BigDecimal amountTendered) {
        Order order = orderRepository.findById(orderId);
        if (order == null) {
            throw new InvalidOrderException("Order not found");
        }
        Payment payment = new Payment(UUID.randomUUID().toString(), orderId, order.getTotal(), PaymentMethod.CASH);
        boolean accepted = paymentGateway.charge(PaymentMethod.CASH, order.getTotal(), amountTendered);
        if (!accepted) {
            payment.markFailed();
            order.recordPayment(payment);
            orderRepository.save(order);
            throw new PaymentException("Invalid payment rejected");
        }
        payment.markSuccess();
        order.recordPayment(payment);
        orderRepository.save(order);
        return payment;
    }
}

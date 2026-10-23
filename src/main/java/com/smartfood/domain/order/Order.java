package com.smartfood.domain.order;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import com.smartfood.domain.time.ClockService;
import com.smartfood.domain.common.Address;
import com.smartfood.domain.driver.Driver;
import com.smartfood.domain.exception.InvalidStateTransitionException;
import com.smartfood.domain.notification.OrderObserver;
import com.smartfood.domain.payment.Payment;
import com.smartfood.domain.restaurant.Restaurant;
import com.smartfood.domain.user.Customer;

/**
 * Core domain aggregate representing a food delivery order.
 * <p>
 * An order belongs to a {@link Customer} and a {@link Restaurant}, contains one
 * or more {@link OrderItem} lines, and progresses through a strictly validated
 * lifecycle: {@code Pending → Confirmed → Preparing → Ready → Out for Delivery
 * → Delivered}. Cancellation is allowed only while the order is still
 * {@link OrderStatus#PENDING}.
 * </p>
 * Concrete subclasses ({@code StandardOrder}, {@code ExpressOrder},
 * {@code ScheduledOrder}) apply type-specific delivery rules via
 * {@link #validateTypeSpecificRules(ClockService)} and
 * {@link #typeSpecificSurcharge()}.
 *
 * @author zakaria
 */
public abstract class Order {

    /** Unique identifier of this order. */
    private final String id;

    /** Customer who placed the order. */
    private final Customer customer;

    /** Restaurant fulfilling the order. */
    private final Restaurant restaurant;

    /** Line items included in the order. */
    private final List<OrderItem> items;

    /** Address where the order must be delivered. */
    private final Address deliveryAddress;

    /** Instant when the order was created. */
    private final LocalDateTime createdAt;

    /** Current lifecycle status of the order. */
    private OrderStatus status;

    /** Driver assigned to perform the delivery, if any. */
    private Driver assignedDriver;

    /** Distance-based delivery fee before dynamic pricing. */
    private BigDecimal deliveryFee = BigDecimal.ZERO;

    /** Sum of item line totals. */
    private BigDecimal subtotal = BigDecimal.ZERO;

    /** Final bill including fees, surcharges, and discounts. */
    private BigDecimal total = BigDecimal.ZERO;

    /** Latest payment attempt recorded for this order, if any. */
    private Payment payment;

    /** Observers notified whenever the order status changes. */
    private final List<OrderObserver> observers = new ArrayList<OrderObserver>();

    /**
     * Creates a new order in {@link OrderStatus#PENDING} state.
     *
     * @param id               unique order identifier
     * @param customer         ordering customer
     * @param restaurant       restaurant that will prepare the food
     * @param items            non-empty list of order lines
     * @param deliveryAddress  destination address
     * @param createdAt        creation timestamp from the clock service
     */
    protected Order(String id, Customer customer, Restaurant restaurant, List<OrderItem> items,
                    Address deliveryAddress, LocalDateTime createdAt) {
        this.id = id;
        this.customer = customer;
        this.restaurant = restaurant;
        this.items = new ArrayList<OrderItem>(items);
        this.deliveryAddress = deliveryAddress;
        this.createdAt = createdAt;
        this.status = OrderStatus.PENDING;
    }

    /**
     * @return the polymorphic order type of this instance
     */
    public abstract OrderType getType();

    /**
     * Extra fee required by this order type (for example an express surcharge).
     *
     * @return non-negative surcharge amount
     */
    public abstract BigDecimal typeSpecificSurcharge();

    /**
     * Enforces rules that apply only to this order type.
     *
     * @param clock current time source used for scheduled-order validation
     */
    public abstract void validateTypeSpecificRules(ClockService clock);

    /**
     * Registers an observer that will receive status-change events.
     *
     * @param observer observer to add; ignored when {@code null}
     */
    public void addObserver(OrderObserver observer) {
        if (observer != null) {
            observers.add(observer);
        }
    }

    /**
     * Transitions this order to a new status after validating the lifecycle rules.
     *
     * @param nextStatus requested next status
     * @throws InvalidStateTransitionException if the transition is illegal or the
     *                                         order is already delivered
     */
    public void transitionTo(OrderStatus nextStatus) {
        assertModifiable();
        if (!OrderStatusMachine.isAllowed(status, nextStatus)) {
            throw new InvalidStateTransitionException(
                    "Cannot transition from " + status + " to " + nextStatus);
        }
        OrderStatus previous = this.status;
        this.status = nextStatus;
        notifyObservers(previous, nextStatus);
    }

    /**
     * Cancels a pending order and sets status to {@link OrderStatus#CANCELLED}.
     *
     * @throws InvalidStateTransitionException if the order has already entered
     *                                         preparation or a later state
     */
    public void cancel() {
        if (status != OrderStatus.PENDING) {
            throw new InvalidStateTransitionException(
                    "Orders that have entered preparation cannot be cancelled");
        }
        OrderStatus previous = this.status;
        this.status = OrderStatus.CANCELLED;
        notifyObservers(previous, OrderStatus.CANCELLED);
    }

    /**
     * Records the driver responsible for this delivery.
     *
     * @param driver assigned driver
     */
    public void assignDriver(Driver driver) {
        assertModifiable();
        this.assignedDriver = driver;
    }

    /**
     * Stores monetary totals after pricing has been applied.
     *
     * @param subtotal    item subtotal
     * @param deliveryFee distance-based delivery fee
     * @param total       final amount charged to the customer
     */
    public void applyTotals(BigDecimal subtotal, BigDecimal deliveryFee, BigDecimal total) {
        this.subtotal = subtotal;
        this.deliveryFee = deliveryFee;
        this.total = total;
    }

    /**
     * Records a payment attempt (successful or failed) against this order.
     *
     * @param payment payment whose status has already been set
     */
    public void recordPayment(Payment payment) {
        this.payment = payment;
    }

    /**
     * @return {@code true} when this order can no longer be changed
     */
    public boolean isDelivered() {
        return status == OrderStatus.DELIVERED;
    }

    /**
     * Ensures delivered (or cancelled) orders cannot be modified.
     *
     * @throws InvalidStateTransitionException when the order is terminal
     */
    public void assertModifiable() {
        if (status == OrderStatus.DELIVERED) {
            throw new InvalidStateTransitionException("Delivered orders cannot be modified");
        }
        if (status == OrderStatus.CANCELLED) {
            throw new InvalidStateTransitionException("Cancelled orders cannot be modified");
        }
    }

    /**
     * Notifies all registered observers of a status change.
     *
     * @param previous previous status
     * @param current  new status
     */
    private void notifyObservers(OrderStatus previous, OrderStatus current) {
        for (OrderObserver observer : observers) {
            observer.onOrderChanged(this, previous, current);
        }
    }

    /** @return unique identifier */
    public String getId() {
        return id;
    }

    /** @return ordering customer */
    public Customer getCustomer() {
        return customer;
    }

    /** @return fulfilling restaurant */
    public Restaurant getRestaurant() {
        return restaurant;
    }

    /** @return unmodifiable list of line items */
    public List<OrderItem> getItems() {
        return Collections.unmodifiableList(items);
    }

    /** @return delivery destination */
    public Address getDeliveryAddress() {
        return deliveryAddress;
    }

    /** @return creation timestamp */
    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    /** @return current lifecycle status */
    public OrderStatus getStatus() {
        return status;
    }

    /** @return assigned driver, or {@code null} */
    public Driver getAssignedDriver() {
        return assignedDriver;
    }

    /** @return delivery fee included in the bill */
    public BigDecimal getDeliveryFee() {
        return deliveryFee;
    }

    /** @return item subtotal */
    public BigDecimal getSubtotal() {
        return subtotal;
    }

    /** @return final bill amount */
    public BigDecimal getTotal() {
        return total;
    }

    /** @return last recorded payment, or {@code null} if none */
    public Payment getPayment() {
        return payment;
    }
}

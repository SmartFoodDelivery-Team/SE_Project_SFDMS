package com.smartfood.application;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import com.smartfood.application.notification.CustomerNotificationObserver;
import com.smartfood.application.notification.DriverNotificationObserver;
import com.smartfood.application.notification.NotificationService;
import com.smartfood.application.notification.RestaurantNotificationObserver;
import com.smartfood.application.pricing.DeliveryCostCalculator;
import com.smartfood.application.strategy.pricing.PricingStrategy;
import com.smartfood.domain.common.Address;
import com.smartfood.domain.common.GeoUtils;
import com.smartfood.domain.exception.DeliveryPolicyException;
import com.smartfood.domain.exception.InvalidOrderException;
import com.smartfood.domain.exception.InvalidStateTransitionException;
import com.smartfood.domain.order.Order;
import com.smartfood.domain.order.OrderItem;
import com.smartfood.domain.order.OrderStatus;
import com.smartfood.domain.restaurant.MenuItem;
import com.smartfood.domain.restaurant.Restaurant;
import com.smartfood.domain.time.ClockService;
import com.smartfood.domain.user.Customer;
import com.smartfood.domain.user.User;
import com.smartfood.persistence.OrderRepository;
import com.smartfood.persistence.RestaurantRepository;
import com.smartfood.persistence.UserRepository;

public class OrderService {
    private final UserRepository userRepository;
    private final RestaurantRepository restaurantRepository;
    private final OrderRepository orderRepository;
    private final ClockService clockService;
    private final NotificationService notificationService;
    private final DeliveryCostCalculator deliveryCostCalculator;
    private final OrderFactory orderFactory;
    private PricingStrategy pricingStrategy;

    public OrderService(UserRepository userRepository, RestaurantRepository restaurantRepository,
                        OrderRepository orderRepository, ClockService clockService,
                        NotificationService notificationService, DeliveryCostCalculator deliveryCostCalculator,
                        OrderFactory orderFactory, PricingStrategy pricingStrategy) {
        this.userRepository = userRepository;
        this.restaurantRepository = restaurantRepository;
        this.orderRepository = orderRepository;
        this.clockService = clockService;
        this.notificationService = notificationService;
        this.deliveryCostCalculator = deliveryCostCalculator;
        this.orderFactory = orderFactory;
        this.pricingStrategy = pricingStrategy;
    }

    public void setPricingStrategy(PricingStrategy pricingStrategy) {
        this.pricingStrategy = pricingStrategy;
    }

    public Order placeOrder(OrderRequest request) {
        Customer customer = requireCustomer(request.getCustomerId());
        Restaurant restaurant = requireRestaurant(request.getRestaurantId());
        Address address = request.getDeliveryAddress();
        validateDeliveryPolicies(restaurant, address);
        List<OrderItem> items = buildItems(restaurant, request);
        BigDecimal subtotal = calculateSubtotal(items);
        requireMinimumOrderValue(restaurant, subtotal);
        Order order = orderFactory.create(request.getOrderType(), customer, restaurant, items, address,
                clockService.now(), request.getScheduledFor());
        order.validateTypeSpecificRules(clockService);
        applyPricing(order, restaurant, address, subtotal);
        attachObservers(order);
        orderRepository.save(order);
        return order;
    }

    private void validateDeliveryPolicies(Restaurant restaurant, Address address) {
        if (!restaurant.isOpen()) {
            throw new DeliveryPolicyException("Restaurant is currently closed");
        }
        if (address == null || !address.isValid()) {
            throw new DeliveryPolicyException("Invalid delivery address");
        }
        if (!restaurant.getDeliveryZone().covers(address)) {
            throw new DeliveryPolicyException("Restaurant is outside the delivery zone");
        }
    }

    private BigDecimal calculateSubtotal(List<OrderItem> items) {
        BigDecimal subtotal = BigDecimal.ZERO;
        for (OrderItem item : items) {
            subtotal = subtotal.add(item.lineTotal());
        }
        return subtotal;
    }

    private void requireMinimumOrderValue(Restaurant restaurant, BigDecimal subtotal) {
        if (subtotal.compareTo(restaurant.getMinimumOrderValue()) < 0) {
            throw new DeliveryPolicyException("Order is below the minimum order value");
        }
    }

    private void applyPricing(Order order, Restaurant restaurant, Address address, BigDecimal subtotal) {
        double distance = GeoUtils.distanceKm(restaurant.getAddress(), address);
        BigDecimal deliveryFee = deliveryCostCalculator.calculate(distance);
        BigDecimal total = pricingStrategy.price(subtotal, deliveryFee, order.typeSpecificSurcharge());
        order.applyTotals(subtotal, deliveryFee, total);
    }

    public Order cancelOrder(String orderId) {
        Order order = requireOrder(orderId);
        order.cancel();
        orderRepository.save(order);
        return order;
    }

    public Order updateStatus(String orderId, OrderStatus nextStatus) {
        Order order = requireOrder(orderId);
        if (order.isDelivered()) {
            throw new InvalidStateTransitionException("Delivered orders cannot be modified");
        }
        order.transitionTo(nextStatus);
        orderRepository.save(order);
        return order;
    }

    public Order getOrder(String orderId) {
        return requireOrder(orderId);
    }

    public PricingStrategy getPricingStrategy() {
        return pricingStrategy;
    }

    private List<OrderItem> buildItems(Restaurant restaurant, OrderRequest request) {
        if (request.getItems() == null || request.getItems().isEmpty()) {
            throw new InvalidOrderException("Empty orders are rejected");
        }
        List<OrderItem> items = new ArrayList<OrderItem>();
        for (OrderRequest.RequestedItem requested : request.getItems()) {
            if (requested.getQuantity() <= 0) {
                throw new InvalidOrderException("Invalid quantity");
            }
            MenuItem menuItem = restaurant.findMenuItem(requested.getMenuItemId());
            if (menuItem == null) {
                throw new InvalidOrderException("Menu item not found");
            }
            if (!menuItem.isAvailable()) {
                throw new InvalidOrderException("Orders containing unavailable items are rejected");
            }
            items.add(new OrderItem(menuItem, requested.getQuantity()));
        }
        return items;
    }

    private void attachObservers(Order order) {
        order.addObserver(new CustomerNotificationObserver(notificationService));
        order.addObserver(new RestaurantNotificationObserver(notificationService));
        order.addObserver(new DriverNotificationObserver(notificationService));
    }

    private Customer requireCustomer(String customerId) {
        User user = userRepository.findById(customerId);
        if (!(user instanceof Customer)) {
            throw new InvalidOrderException("Customer not found");
        }
        return (Customer) user;
    }

    private Restaurant requireRestaurant(String restaurantId) {
        Restaurant restaurant = restaurantRepository.findById(restaurantId);
        if (restaurant == null) {
            throw new InvalidOrderException("Restaurant not found");
        }
        return restaurant;
    }

    private Order requireOrder(String orderId) {
        Order order = orderRepository.findById(orderId);
        if (order == null) {
            throw new InvalidOrderException("Order not found");
        }
        return order;
    }
}

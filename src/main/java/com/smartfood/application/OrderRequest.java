package com.smartfood.application;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import com.smartfood.domain.common.Address;
import com.smartfood.domain.order.OrderType;

public class OrderRequest {
    private final String customerId;
    private final String restaurantId;
    private final Address deliveryAddress;
    private final OrderType orderType;
    private final LocalDateTime scheduledFor;
    private final List<RequestedItem> items = new ArrayList<RequestedItem>();

    public OrderRequest(String customerId, String restaurantId, Address deliveryAddress, OrderType orderType,
                        LocalDateTime scheduledFor) {
        this.customerId = customerId;
        this.restaurantId = restaurantId;
        this.deliveryAddress = deliveryAddress;
        this.orderType = orderType;
        this.scheduledFor = scheduledFor;
    }

    public void addItem(String menuItemId, int quantity) {
        items.add(new RequestedItem(menuItemId, quantity));
    }

    public String getCustomerId() {
        return customerId;
    }

    public String getRestaurantId() {
        return restaurantId;
    }

    public Address getDeliveryAddress() {
        return deliveryAddress;
    }

    public OrderType getOrderType() {
        return orderType;
    }

    public LocalDateTime getScheduledFor() {
        return scheduledFor;
    }

    public List<RequestedItem> getItems() {
        return items;
    }

    public static class RequestedItem {
        private final String menuItemId;
        private final int quantity;

        public RequestedItem(String menuItemId, int quantity) {
            this.menuItemId = menuItemId;
            this.quantity = quantity;
        }

        public String getMenuItemId() {
            return menuItemId;
        }

        public int getQuantity() {
            return quantity;
        }
    }
}

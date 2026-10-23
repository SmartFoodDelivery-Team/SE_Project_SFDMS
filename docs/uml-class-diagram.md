# UML Class Diagram

The diagram covers the layered Smart Food Delivery design: presentation, application services, strategy/observer collaborators, domain types, and in-memory persistence.

```mermaid
classDiagram
    class SmartFoodApplication {
        +main(args)
    }

    class AuthService {
        +login(username, password) User
    }
    class CatalogService {
        +viewAvailableRestaurants() List
        +viewRestaurantMenu(id) List
    }
    class OrderService {
        +placeOrder(request) Order
        +cancelOrder(id) Order
        +updateStatus(id, status) Order
    }
    class DeliveryAssignmentService {
        +assignDriver(orderId) Driver
    }
    class PaymentService {
        +processCashPayment(orderId, amount) Payment
    }

    class DiscountStrategy {
        <<interface>>
        +apply(subtotal) BigDecimal
    }
    class PercentageDiscountStrategy
    class NoDiscountStrategy

    class PricingStrategy {
        <<interface>>
        +name() String
        +price(subtotal, deliveryFee, surcharge) BigDecimal
    }
    class NormalPricingStrategy
    class PeakHourPricingStrategy
    class ExpressDeliveryPricingStrategy
    class PromotionalPricingStrategy

    class DriverSelectionStrategy {
        <<interface>>
        +name() String
        +select(drivers, order) Driver
    }
    class NearestDriverStrategy
    class FastestDriverStrategy

    class NotificationService {
        <<interface>>
        +notifyCustomer(id, message)
        +notifyRestaurant(id, message)
        +notifyDriver(id, message)
    }
    class PaymentGateway {
        <<interface>>
        +charge(method, due, tendered) boolean
    }
    class ClockService {
        <<interface>>
        +now() LocalDateTime
    }
    class OrderObserver {
        <<interface>>
        +onOrderChanged(order, previous, current)
    }

    class User {
        -id
        -username
        -password
        +credentialsMatch(u, p) boolean
    }
    class Customer
    class Manager
    class Restaurant {
        +getAvailableMenuItems() List
        +isOpen() boolean
    }
    class MenuItem {
        -price
        -available
    }
    class Address
    class DeliveryZone {
        +covers(address) boolean
    }

    class Order {
        <<abstract>>
        -status
        -subtotal
        -deliveryFee
        -total
        +transitionTo(status)
        +cancel()
        +assignDriver(driver)
        +addObserver(observer)
    }
    class StandardOrder
    class ExpressOrder
    class ScheduledOrder
    class OrderItem
    class OrderStatus {
        <<enumeration>>
        PENDING
        CONFIRMED
        PREPARING
        READY
        OUT_FOR_DELIVERY
        DELIVERED
        CANCELLED
    }

    class Driver {
        <<abstract>>
        +isAvailable() boolean
        +canDeliver(order, km) boolean
        +markBusy()
    }
    class BicycleDriver
    class MotorcycleDriver
    class CarDriver
    class ElectricVehicleDriver

    class Payment {
        -status
        +markSuccess()
        +markFailed()
    }

    class UserRepository {
        <<interface>>
    }
    class RestaurantRepository {
        <<interface>>
    }
    class OrderRepository {
        <<interface>>
    }
    class DriverRepository {
        <<interface>>
    }

    SmartFoodApplication --> AuthService
    SmartFoodApplication --> CatalogService
    SmartFoodApplication --> OrderService
    SmartFoodApplication --> DeliveryAssignmentService
    SmartFoodApplication --> PaymentService

    AuthService --> UserRepository
    CatalogService --> RestaurantRepository
    OrderService --> OrderRepository
    OrderService --> PricingStrategy
    OrderService --> ClockService
    OrderService --> NotificationService
    DeliveryAssignmentService --> DriverSelectionStrategy
    DeliveryAssignmentService --> DriverRepository
    PaymentService --> PaymentGateway
    PaymentService --> OrderRepository

    PricingStrategy <|.. NormalPricingStrategy
    PricingStrategy <|.. PeakHourPricingStrategy
    PricingStrategy <|.. ExpressDeliveryPricingStrategy
    PricingStrategy <|.. PromotionalPricingStrategy
    DiscountStrategy <|.. PercentageDiscountStrategy
    DiscountStrategy <|.. NoDiscountStrategy
    PromotionalPricingStrategy --> DiscountStrategy
    DriverSelectionStrategy <|.. NearestDriverStrategy
    DriverSelectionStrategy <|.. FastestDriverStrategy

    User <|-- Customer
    User <|-- Manager
    Restaurant "1" --> "*" MenuItem
    Restaurant --> DeliveryZone
    DeliveryZone --> Address

    Order <|-- StandardOrder
    Order <|-- ExpressOrder
    Order <|-- ScheduledOrder
    Order "1" --> "*" OrderItem
    Order --> Customer
    Order --> Restaurant
    Order --> Driver
    Order --> OrderStatus
    Order --> OrderObserver
    OrderItem --> MenuItem
    OrderObserver <|.. CustomerNotificationObserver
    OrderObserver <|.. RestaurantNotificationObserver
    OrderObserver <|.. DriverNotificationObserver
    CustomerNotificationObserver --> NotificationService

    Driver <|-- BicycleDriver
    Driver <|-- MotorcycleDriver
    Driver <|-- CarDriver
    Driver <|-- ElectricVehicleDriver
```

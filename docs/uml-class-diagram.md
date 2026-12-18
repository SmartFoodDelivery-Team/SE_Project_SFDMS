# Smart Food Delivery - UML Class Diagram

This class diagram reflects the current Java source. It focuses on the application composition, core order domain, strategies, notifications, and persistence adapters rather than listing every JavaFX screen and DTO.

```mermaid
classDiagram
    direction LR

    namespace Presentation {
        class SmartFoodFxApp
        class AppContext
        class SmartFoodApplication
    }

    namespace Application {
        class AuthService
        class CatalogService
        class OrderService
        class OrderFactory
        class DeliveryAssignmentService
        class PaymentService
        class DeliveryCostCalculator
        class PaymentGateway {
            <<interface>>
        }
        class CashPaymentGateway
    }

    namespace Domain {
        class User
        class Customer
        class Manager
        class Restaurant
        class MenuItem
        class DeliveryZone
        class Address
        class Order {
            <<abstract>>
        }
        class StandardOrder
        class ExpressOrder
        class ScheduledOrder
        class OrderItem
        class Driver {
            <<abstract>>
        }
        class BicycleDriver
        class MotorcycleDriver
        class CarDriver
        class ElectricVehicleDriver
        class Payment
        class OrderStatus {
            <<enumeration>>
        }
        class OrderType {
            <<enumeration>>
        }
        class OrderObserver {
            <<interface>>
        }
        class ClockService {
            <<interface>>
        }
    }

    namespace Persistence {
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
        class InMemoryUserRepository
        class InMemoryRestaurantRepository
        class InMemoryOrderRepository
        class InMemoryDriverRepository
        class SqliteSnapshotStore
    }

    namespace Strategies {
        class PricingStrategy {
            <<interface>>
        }
        class NormalPricingStrategy
        class PeakHourPricingStrategy
        class ExpressDeliveryPricingStrategy
        class PromotionalPricingStrategy
        class DiscountStrategy {
            <<interface>>
        }
        class PercentageDiscountStrategy
        class NoDiscountStrategy
        class DriverSelectionStrategy {
            <<interface>>
        }
        class NearestDriverStrategy
        class FastestDriverStrategy
    }

    namespace Notifications {
        class NotificationService {
            <<interface>>
        }
        class CompositeNotificationService
        class LoggingNotificationService
        class FxNotificationService
        class EmailNotificationService
        class EmailSender {
            <<interface>>
        }
        class SmtpEmailSender
        class ConsoleEmailSender
        class CustomerNotificationObserver
        class RestaurantNotificationObserver
        class DriverNotificationObserver
    }

    SmartFoodFxApp --> AppContext : starts UI with
    SmartFoodApplication --> AuthService : console demo
    AppContext *-- AuthService
    AppContext *-- CatalogService
    AppContext *-- OrderService
    AppContext *-- DeliveryAssignmentService
    AppContext *-- PaymentService
    AppContext *-- InMemoryUserRepository
    AppContext *-- InMemoryRestaurantRepository
    AppContext *-- InMemoryOrderRepository
    AppContext *-- InMemoryDriverRepository
    AppContext --> SqliteSnapshotStore : local snapshot
    AppContext --> EmailSender : configured from environment

    AuthService --> UserRepository
    CatalogService --> RestaurantRepository
    OrderService --> UserRepository
    OrderService --> RestaurantRepository
    OrderService --> OrderRepository
    OrderService --> ClockService
    OrderService --> DeliveryCostCalculator
    OrderService --> OrderFactory
    OrderService --> PricingStrategy
    OrderService --> NotificationService
    DeliveryAssignmentService --> OrderRepository
    DeliveryAssignmentService --> DriverRepository
    DeliveryAssignmentService --> DriverSelectionStrategy
    DeliveryAssignmentService --> NotificationService

    PaymentService --> OrderRepository
    PaymentService --> PaymentGateway
    PaymentGateway <|.. CashPaymentGateway
    PaymentService --> Payment

    UserRepository <|.. InMemoryUserRepository
    RestaurantRepository <|.. InMemoryRestaurantRepository
    OrderRepository <|.. InMemoryOrderRepository
    DriverRepository <|.. InMemoryDriverRepository

    User <|-- Customer
    User <|-- Manager
    Restaurant "1" *-- "0..*" MenuItem : menu
    Restaurant --> DeliveryZone
    DeliveryZone --> Address : covers
    Order <|-- StandardOrder
    Order <|-- ExpressOrder
    Order <|-- ScheduledOrder
    Order "1" *-- "1..*" OrderItem : lines
    Order --> Customer : placed by
    Order --> Restaurant : fulfilled by
    Order --> Address : delivery address
    Order --> Driver : assigned courier
    Order --> Payment : latest payment
    Order --> OrderStatus
    Order --> OrderType
    Order --> OrderObserver : notifies on change
    OrderItem --> MenuItem : refers to
    Driver <|-- BicycleDriver
    Driver <|-- MotorcycleDriver
    Driver <|-- CarDriver
    Driver <|-- ElectricVehicleDriver

    PricingStrategy <|.. NormalPricingStrategy
    PricingStrategy <|.. PeakHourPricingStrategy
    PricingStrategy <|.. ExpressDeliveryPricingStrategy
    PricingStrategy <|.. PromotionalPricingStrategy
    PromotionalPricingStrategy --> DiscountStrategy
    DiscountStrategy <|.. PercentageDiscountStrategy
    DiscountStrategy <|.. NoDiscountStrategy
    DriverSelectionStrategy <|.. NearestDriverStrategy
    DriverSelectionStrategy <|.. FastestDriverStrategy

    NotificationService <|.. CompositeNotificationService
    NotificationService <|.. LoggingNotificationService
    NotificationService <|.. FxNotificationService
    NotificationService <|.. EmailNotificationService
    CompositeNotificationService o-- NotificationService : channels
    EmailNotificationService --> UserRepository
    EmailNotificationService --> EmailSender
    EmailSender <|.. SmtpEmailSender
    EmailSender <|.. ConsoleEmailSender
    OrderObserver <|.. CustomerNotificationObserver
    OrderObserver <|.. RestaurantNotificationObserver
    OrderObserver <|.. DriverNotificationObserver
    CustomerNotificationObserver --> NotificationService
    RestaurantNotificationObserver --> NotificationService
    DriverNotificationObserver --> NotificationService
```

`SqliteSnapshotStore` stores the desktop app's local state snapshot. The domain repositories remain in-memory adapters; SQLite is not a shared server database or a repository implementation.
